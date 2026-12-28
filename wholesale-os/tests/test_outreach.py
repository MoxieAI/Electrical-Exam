"""Sending, stopping, scrubbing, mailing, and people who reach out first."""
import csv
import io
import json

import pytest

import config
import db
import people
import vault
from analysis import call_queue
from outreach import inbound, lists, mail_batch, send


@pytest.fixture
def sent(monkeypatch):
    out = []
    monkeypatch.setattr(send, "_transmit", lambda *a: out.append(a) or "ref-1")
    return out


def texter(conn, seller, n=1):
    lead, contact = seller(n)
    people.record_consent(conn, contact, "sms", "test")
    return lead, contact


def test_dry_run_sends_nothing(conn, seller, sent):
    _, contact = texter(conn, seller)
    msg = send.draft(conn, "sms", contact, "Hello")
    assert send.approve_and_send(conn, msg, "owner") == ("dry_run", [])
    assert sent == []


def test_a_double_tap_sends_once(conn, seller, sent, live):
    _, contact = texter(conn, seller)
    msg = send.draft(conn, "sms", contact, "Hello")
    assert send.approve_and_send(conn, msg, "owner", body="Edited")[0] == "sent"
    assert send.approve_and_send(conn, msg, "owner")[0] == "skipped"
    assert len(sent) == 1 and sent[0][3] == "Edited"


def test_no_text_without_consent(conn, seller, sent, live):
    _, contact = seller(1)
    status, why = send.approve_and_send(conn, send.draft(conn, "sms", contact, "Hi"), "owner")
    assert status == "blocked" and "consent" in why[0] and sent == []


def test_a_failed_send_is_not_retried(conn, seller, live, monkeypatch):
    _, contact = texter(conn, seller)
    monkeypatch.setattr(send, "_transmit", lambda *a: 1 / 0)
    msg = send.draft(conn, "sms", contact, "Hi")
    assert send.approve_and_send(conn, msg, "owner")[0] == "failed"
    assert send.approve_and_send(conn, msg, "owner")[0] == "skipped"


def test_stop_reaches_every_channel_lead_and_future_record(conn, seller, live):
    lead, contact = texter(conn, seller)
    db.update(conn, "contacts", contact, email_enc=vault.lock("pat@example.com"), email_fp=vault.fingerprint("pat@example.com"))
    msg = send.draft(conn, "sms", contact, "Hi", lead_id=lead)
    inbound.text_in(conn, "+1 (702) 555-0101", "STOP")
    row = db.one(conn, "SELECT * FROM leads WHERE id = ?", lead)
    assert (row["do_not_contact"], row["status"]) == (1, "stopped")
    for channel in ("manual_call", "sms", "email", "ai_call"):
        assert "opted out" in send.check(conn, channel, contact_id=contact, approved_by="owner")[1]
    assert "opted out" in send.check(conn, "mail", lead_id=lead, approved_by="owner")[1]
    assert db.scalar(conn, "SELECT status FROM messages WHERE id = ?", msg) == "cancelled"
    # The same person turning up later on another list, by phone or by email, is still off limits.
    other, _ = seller(2)
    for again in ({"phone": "702.555.0101"}, {"email": "PAT@example.com"}):
        new = people.add_contact(conn, lead_id=other, **again)
        assert db.one(conn, "SELECT opted_out_at FROM contacts WHERE id = ?", new)["opted_out_at"]


@pytest.mark.parametrize("words,stops", [("STOP", True), ("stop.", True), ("please stop texting me", True), ("take me off your list", True),
                                         ("Wrong number", True), ("don't contact me", True), ("I can stop by the house at 5", False),
                                         ("when does it end", False), ("yes call me", False)])
def test_stop_wording(words, stops):
    assert bool(inbound.STOP.search(words)) is stops


def phones(text):
    return [r["phone"] for r in csv.DictReader(io.StringIO(text))]


def test_scrub_round_trip(conn, seller):
    contacts = [seller(n, scrubbed=False)[1] for n in (1, 2, 3)]
    assert phones(lists.export_scrub(conn)) == ["7025550101", "7025550102", "7025550103"]
    lists.import_scrub(conn, "Phone,National DNC,Litigator\n702-555-0101,N,N\n7025550102,Y,N\n7025550103,No,Yes\n")
    assert [send.check(conn, "manual_call", contact_id=c, approved_by="owner")[0] for c in contacts] == [True, False, False]


def test_a_blank_or_odd_scrub_answer_never_clears_a_number(conn, seller):
    _, contact = seller(1, scrubbed=False)
    with pytest.raises(ValueError, match="clear yes or no"):
        lists.import_scrub(conn, lists.export_scrub(conn))              # the unscrubbed file, straight back in
    for row in ("7025550101,N,", "7025550101,,N", "7025550101,pending,N", "7025550101,error,error"):
        with pytest.raises(ValueError):
            lists.import_scrub(conn, "phone,dnc,litigator\n" + row)
    assert not send.check(conn, "manual_call", contact_id=contact, approved_by="owner")[0]
    with pytest.raises(ValueError, match="litigator column"):
        lists.import_scrub(conn, "phone,dnc\n7025550101,N\n")


def test_skip_trace_uses_the_owners_state_not_the_houses(conn, seller):
    lead, contact = seller(1, mail_state="TX")
    conn.execute("DELETE FROM contacts WHERE id = ?", (contact,))
    conn.commit()
    row = next(csv.DictReader(io.StringIO(lists.export_trace(conn))))
    assert (row["state"], row["mail_state"]) == ("NV", "TX")
    lists.import_trace(conn, f"lead_id,state,phone1,phone 2\n{lead},NV,7025550150,(702) 555-0151\n")
    assert {r["state"] for r in db.all_rows(conn, "SELECT state FROM contacts")} == {"TX"}
    assert lists.trace_batch(conn) == []                                # nobody is paid for twice


def test_skip_trace_respects_the_daily_cap(conn, seller, monkeypatch):
    monkeypatch.setitem(config.settings()["caps"], "skip_trace_usd_per_day", 0.2)
    for n in (1, 2, 3):
        conn.execute("DELETE FROM contacts WHERE id = ?", (seller(n)[1],))
    assert len(lists.trace_batch(conn)) == 2


def test_exports_cannot_run_formulas():
    assert "'=HYPERLINK" in lists.to_csv(["owner"], [{"owner": "=HYPERLINK(1)"}])


def test_mail_batch(conn, seller, live):
    first, _ = seller(1)
    seller(2)
    gone, _ = seller(3)
    job = mail_batch.build(conn)
    assert job["rows"] == 3
    people.stop_lead(conn, gone)                                        # asked to stop between building and approving
    assert mail_batch.approve(conn, job["batch"], "owner") == ("approved", 2)
    text = mail_batch.export(conn, job["batch"])
    assert "101 Test St" in text and "103 Test St" not in text and "{" not in text
    assert mail_batch.build(conn)["status"] == "waiting"                # nobody hears from us twice in four weeks


def test_dry_run_mail_makes_no_file(conn, seller, live, monkeypatch):
    seller(1)
    monkeypatch.setitem(config.settings(), "dry_run", True)
    job = mail_batch.build(conn)
    assert mail_batch.approve(conn, job["batch"], "owner")[0] == "dry_run"
    with pytest.raises(db.NotReady):
        mail_batch.export(conn, job["batch"])


def test_returned_mail_stops_mail_only(conn, seller, live):
    lead, contact = seller(1)
    mail_batch.build(conn)
    code = db.scalar(conn, "SELECT code FROM mail_pieces")
    assert mail_batch.returned(conn, code.lower()) and not mail_batch.returned(conn, "NOPE")
    assert not send.check(conn, "mail", lead_id=lead, approved_by="owner")[0]
    assert send.check(conn, "manual_call", contact_id=contact, approved_by="owner")[0]


def form(**k):
    return {"name": "Web Person", "phone": "7025550188", "email": "", "address": "9 Fake Ln", "zip": "89110", "situation": "", "consented": False,
            "ip": "1.2.3.4", "agent": "test", **k}


def test_a_new_seller_goes_to_the_top_of_the_list(conn, seller):
    seller(1, signal="probate")
    call_queue.run(conn)
    lead = inbound.web_form(conn, **form())
    top = db.one(conn, "SELECT * FROM call_queue ORDER BY rank")
    assert top["lead_id"] == lead and "contacted you" in top["why"]
    assert "New seller" in db.one(conn, "SELECT text FROM alerts ORDER BY id DESC")["text"]


def test_an_old_lead_who_texts_back_jumps_the_line_too(conn, seller):
    seller(1, signal="probate")
    lead, _ = seller(2)
    conn.execute("UPDATE leads SET touches = 3, next_touch = '2027-06-01' WHERE id = ?", (lead,))
    inbound.text_in(conn, "7025550102", "Still interested?")
    assert db.one(conn, "SELECT lead_id FROM call_queue ORDER BY rank")["lead_id"] == lead


def test_consent_is_kept_word_for_word_and_only_when_given(conn, clock):
    inbound.web_form(conn, **form())
    assert db.scalar(conn, "SELECT COUNT(*) FROM consents") == 0
    inbound.web_form(conn, **form(phone="7025550189", address="10 Fake Ln", consented=True))
    proof = json.loads(db.one(conn, "SELECT evidence FROM consents")["evidence"])
    assert proof["text"] == inbound.consent_text() and proof["ip"] == "1.2.3.4" and "not a condition" in proof["text"]


def test_no_recording_without_a_yes(conn, clock):
    inbound.call_in(conn, "7025550170", recording_ok=False, transcript="should not be kept")
    row = db.one(conn, "SELECT * FROM conversations")
    assert row["transcript_enc"] is None and "should not" not in row["summary"]


def test_phone_numbers_are_encrypted_on_disk(conn, seller):
    seller(1)
    conn.execute("PRAGMA wal_checkpoint(TRUNCATE)")
    assert b"7025550101" not in config.db_path().read_bytes()


def test_two_taps_at_the_same_instant_send_once(conn, seller, sent, live, monkeypatch):
    """The other tap wins while the gate is still deciding on this one."""
    _, contact = texter(conn, seller)
    msg, real = send.draft(conn, "sms", contact, "Hello"), send.check

    def slow(c, *a, **k):
        c.execute("UPDATE messages SET status = 'sending' WHERE id = ?", (msg,))
        return real(c, *a, **k)
    monkeypatch.setattr(send, "check", slow)
    assert send.approve_and_send(conn, msg, "owner")[0] == "skipped" and sent == []


def test_agents_and_buyers_can_stop_us_too(conn, clock):
    agent = people.add_contact(conn, name="Alex Agent", phone="7025550160", kind="agent")
    assert send.check(conn, "manual_call", contact_id=agent, approved_by="owner")[0]
    people.opt_out(conn, phone="7025550160", reason="asked", actor="owner")
    assert send.check(conn, "manual_call", contact_id=agent, approved_by="owner")[1] == ["opted out"]


@pytest.mark.parametrize("hour", [6, 12, 17, 19, 21, 23])
def test_a_new_seller_is_first_whatever_time_they_write(conn, seller, clock, hour):
    """The list is judged at 5 p.m. Someone who writes at 7 must not look like a call from the future."""
    seller(1, signal="probate")
    clock(2026, 12, 28, hour, 30)
    lead = inbound.web_form(conn, **form())
    assert db.one(conn, "SELECT lead_id FROM call_queue ORDER BY rank")["lead_id"] == lead
    clock(2026, 12, 29, 5, 30)                                          # and still first the next morning
    call_queue.run(conn)
    assert db.one(conn, "SELECT lead_id FROM call_queue WHERE day = '2026-12-29' ORDER BY rank")["lead_id"] == lead
