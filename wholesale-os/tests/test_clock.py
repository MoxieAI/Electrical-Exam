"""The schedule, the AI helpers' limits, and backups."""
import json
from types import SimpleNamespace

import pytest

import config
import db
import orchestrator
import thinkers
import vault
from outreach import send
from reports import kpi, upkeep


def runs(conn, clock, *moment, log):
    now = clock(*moment)
    plan = [(name, when, lambda c, n=name: log.append(n)) for name, when, _ in orchestrator.SCHEDULE]
    return orchestrator.tick(conn, now, plan)


def test_each_job_runs_once_in_its_slot(conn, clock):
    log = []
    assert runs(conn, clock, 2026, 12, 28, 4, 50, log=log) == ["deadlines"]
    assert runs(conn, clock, 2026, 12, 28, 5, 0, log=log) == ["deadlines", "morning"]
    assert runs(conn, clock, 2026, 12, 28, 5, 1, log=log) == []
    assert runs(conn, clock, 2026, 12, 28, 16, 0, log=log) == ["deadlines", "drafts", "queue"]


def test_after_three_days_off_each_job_catches_up_once(conn, clock):
    log = []
    runs(conn, clock, 2026, 12, 28, 23, 0, log=log)
    log.clear()
    runs(conn, clock, 2026, 12, 31, 12, 0, log=log)
    assert sorted(log) == sorted(set(log)) and "morning" in log
    assert runs(conn, clock, 2026, 12, 31, 12, 1, log=log) == []


def test_daylight_saving_days_still_run_once(conn, clock):
    for day in ((2027, 3, 14), (2027, 11, 7)):
        log = []
        for hour in range(24):
            for minute in (0, 30):
                runs(conn, clock, *day, hour, minute, log=log)
                if (hour, minute) == (0, 0):
                    log.clear()                                  # the catch-up from the months in between
        assert log.count("morning") == 1 and log.count("queue") == 1


def test_one_broken_job_does_not_stop_the_others(conn, clock):
    log, now = [], clock(2026, 12, 28, 17)
    ran = orchestrator.tick(conn, now, [("bad", (None, None, 17), lambda c: 1 / 0), ("good", (None, None, 17), lambda c: log.append(1))])
    assert ran == ["bad", "good"] and log == [1]
    assert "'bad' failed" in db.one(conn, "SELECT text FROM alerts")["text"]


def test_the_morning_run_stops_at_a_failure_and_tells_you(conn, clock, monkeypatch):
    done = []

    def fine(c):
        with db.job(c, "R26") as job:
            done.append(1)
        return job

    def broken(c):
        with db.job(c, "R3"):
            raise RuntimeError("disk full")
    monkeypatch.setattr(orchestrator, "MORNING", [("One", fine), ("Two", broken), ("Three", fine)])
    with pytest.raises(RuntimeError):
        orchestrator.morning(conn)
    assert len(done) == 1 and "stopped at 'Two': disk full" in db.one(conn, "SELECT text FROM alerts")["text"]
    assert {r["worker"]: r["status"] for r in db.all_rows(conn, "SELECT * FROM job_runs")} == {"R1": "failed", "R26": "ok", "R3": "failed"}


def test_backup_is_encrypted_and_restores(conn, seller, tmp_path):
    seller(1)
    file = upkeep.backup(conn)
    assert b"SQLite format" not in file.read_bytes()
    upkeep.restore(file, tmp_path / "back.db")
    again = db.connect(tmp_path / "back.db")
    assert vault.unlock(db.scalar(again, "SELECT phone_enc FROM contacts")) == "7025550101"
    with pytest.raises(FileExistsError):
        upkeep.restore(file, tmp_path / "back.db")


def test_fourteen_backups_are_kept(conn, clock):
    for day in range(1, 18):
        clock(2026, 12, day, 5)
        upkeep.backup(conn)
    files = sorted(p.name for p in (config.db_path().parent / "backups").glob("*"))
    assert len(files) == 14 and files[-1] == "2026-12-17.db.locked"


@pytest.fixture
def claude(monkeypatch):
    """A stand-in for the claude command. claude.answer is what it says; claude.calls is what it was asked."""
    monkeypatch.setattr(thinkers.shutil, "which", lambda name: "/bin/claude")
    monkeypatch.setenv("ANTHROPIC_API_KEY", "test")
    fake = SimpleNamespace(answer={"message": "Hi Pat, still thinking about it?", "reason": "r", "based_on": "b"}, cost=0.01, calls=[])

    def run(args, **k):
        fake.calls.append((args, k))
        return SimpleNamespace(stdout=json.dumps({"structured_output": fake.answer, "total_cost_usd": fake.cost}), stderr="")
    fake.run = run
    monkeypatch.setattr(thinkers.think, "__kwdefaults__", None)
    monkeypatch.setattr(thinkers.think, "__defaults__", (None, run))
    return fake


def test_helpers_get_no_tools_no_secrets_and_no_phone_numbers(conn, claude, monkeypatch):
    monkeypatch.setenv("TWILIO_AUTH_TOKEN", "secret")
    thinkers.think(conn, "followup-writer", {"note": "call me at (702) 555-0101 or pat@example.com"})
    args, k = claude.calls[0]
    assert args[args.index("--tools") + 1] == "" and "--strict-mcp-config" in args and "--max-budget-usd" in args
    assert "555-0101" not in k["input"] and "example.com" not in k["input"] and "[phone]" in k["input"]
    assert "TWILIO_AUTH_TOKEN" not in k["env"] and "ENCRYPTION_KEY" not in k["env"]


def test_the_daily_ai_cap_holds(conn, claude):
    claude.cost = 1.5
    thinkers.think(conn, "followup-writer", {})
    thinkers.think(conn, "followup-writer", {})
    with pytest.raises(db.NotReady, match="budget"):
        thinkers.think(conn, "followup-writer", {})
    assert len(claude.calls) == 2


def due_for_followup(conn, seller):
    import people
    lead, contact = seller(1)
    people.record_consent(conn, contact, "sms", "test")
    conn.execute("UPDATE leads SET status = 'working', touches = 2 WHERE id = ?", (lead,))
    return lead


@pytest.mark.parametrize("words,author", [("Hi Pat, still thinking about it?", "followup-writer"), ("Hi [name], still thinking?", "template")])
def test_follow_ups_are_drafts_and_never_have_blanks(conn, seller, claude, words, author):
    due_for_followup(conn, seller)
    claude.answer["message"] = words
    assert thinkers.draft_followups(conn)["rows"] == 1
    msg = db.one(conn, "SELECT * FROM messages")
    assert (msg["status"], msg["drafted_by"]) == ("draft", author) and "[" not in vault.unlock(msg["body_enc"])
    assert thinkers.draft_followups(conn)["rows"] == 0


def test_follow_ups_work_without_claude(conn, seller):
    due_for_followup(conn, seller)
    assert thinkers.draft_followups(conn)["rows"] == 1


def test_every_helper_has_an_agent_file():
    names = {p.stem for p in (config.ROOT / ".claude/agents").glob("*.md")}
    assert set(thinkers.AGENTS) <= names and len(names) == 23


def test_alerts_show_in_the_app_even_in_dry_run(conn, clock, monkeypatch):
    monkeypatch.setattr(send, "_twilio_text", lambda *a: 1 / 0)
    assert send.alert_owner(conn, "hello") == "app"


def test_numbers_on_an_empty_database(conn, clock):
    n = kpi.numbers(conn, 30)
    assert n["closings"] == 0 and n["cost_per_closing"] is None and kpi.by_channel(conn) == []
