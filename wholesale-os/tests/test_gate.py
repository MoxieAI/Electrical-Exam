"""The gate. If any of these fail, nobody gets contacted until they pass."""
from datetime import datetime, timedelta
from zoneinfo import ZoneInfo

import pytest

import config
import db
import people
from compliance import CHANNELS, may_contact
from outreach import send

LA = ZoneInfo("America/Los_Angeles")
NOON = datetime(2026, 12, 28, 12, tzinfo=LA)                      # a Monday


def call(now=NOON, **k):
    return may_contact({"channel": "manual_call", "tz": "America/Los_Angeles", "state": "NV", "approved_by": "owner",
                        "scrubbed_at": now - timedelta(days=1), **k}, now)[0]


@pytest.mark.parametrize("hour,minute,ok", [(8, 59, False), (9, 0, True), (19, 59, True), (20, 0, False), (0, 0, False)])
def test_nevada_hours(hour, minute, ok):
    assert call(NOON.replace(hour=hour, minute=minute)) is ok


def test_texas_sunday_starts_at_noon():
    sunday = datetime(2026, 12, 27, 11, 59, tzinfo=ZoneInfo("America/Chicago"))
    assert not call(sunday, state="TX", tz="America/Chicago")
    assert call(sunday + timedelta(minutes=1), state="TX", tz="America/Chicago")


def test_scrub_lasts_exactly_30_days():
    assert call(scrubbed_at=NOON - timedelta(days=30))
    assert not call(scrubbed_at=NOON - timedelta(days=30, seconds=1))
    assert not call(scrubbed_at=None)


@pytest.mark.parametrize("channel", ["SMS", "AI_CALL", "robocall", "", None, "manual_call "])
def test_unknown_channels_are_blocked(channel):
    assert not call(channel=channel, written_consent=True)


@pytest.mark.parametrize("channel", sorted(CHANNELS))
def test_stop_and_approval_apply_to_every_channel(channel):
    fine = {"channel": channel, "written_consent": True, "has_unsubscribe_and_address": True}
    assert call(**fine)
    assert not call(**fine, opted_out=True)
    assert not call(**fine, approved_by=None)
    assert not call(**fine, in_foreclosure=True)


def test_asking_us_to_call_lasts_90_days_and_never_beats_stop_or_litigator():
    asked = {"scrubbed_at": None, "national_dnc": True}
    assert call(**asked, inquiry_at=NOON - timedelta(days=90))
    assert not call(**asked, inquiry_at=NOON - timedelta(days=91))
    assert not call(**asked, inquiry_at=NOON + timedelta(days=1))
    assert not call(**asked, inquiry_at=NOON, litigator=True)
    assert not call(**asked, inquiry_at=NOON, opted_out=True)
    assert not call(NOON.replace(hour=21), **asked, inquiry_at=NOON)
    assert not call(**asked, inquiry_at=NOON, channel="sms")


def allowed(conn, contact, channel="manual_call", now=None):
    return send.check(conn, channel, contact_id=contact, approved_by="owner", now=now)


def test_both_clocks_count(conn, seller):
    """A Dallas number on a Las Vegas owner. 7:30 p.m. here is 9:30 p.m. there."""
    _, dallas = seller(1, phone="2145550101")
    _, vegas = seller(2)
    evening = NOON.replace(hour=19, minute=30)
    assert allowed(conn, vegas, now=evening)[0]
    assert allowed(conn, dallas, now=evening) == (False, ["quiet hours"])
    assert allowed(conn, dallas, now=NOON)[0]
    _, toll_free = seller(3, phone="8005550199")
    assert allowed(conn, toll_free, now=evening)[0]


def test_every_state_has_a_time_zone():
    assert {s for s in people.STATE_NAMES.values()} == set(people.ZONES)
    for zones in people.ZONES.values():
        [ZoneInfo(z) for z in zones.split(",")]


def test_foreclosure_needs_both_the_approval_and_the_per_house_confirmation(conn, seller):
    lead, contact = seller(1, signal="notice_default")
    assert allowed(conn, contact)[1] == ["foreclosure lead: NRS 645F package not attorney-reviewed"]
    db.update(conn, "leads", lead, nrs645f_reviewed=1)
    assert not allowed(conn, contact)[0]
    db.set_fact(conn, "nrs645f_attorney", "A. Attorney, 2026-12-01")
    assert allowed(conn, contact)[0]


def test_other_states_stay_locked(conn, seller):
    lead, contact = seller(1)
    conn.execute("UPDATE properties SET state = 'AZ'")
    assert allowed(conn, contact)[1] == ["AZ is not an open state"]


def test_every_decision_is_written_down(conn, seller):
    _, contact = seller(1)
    allowed(conn, contact, now=NOON.replace(hour=22))
    row = db.one(conn, "SELECT * FROM audit_log ORDER BY id DESC")
    assert (row["action"], row["allowed"], row["reasons"]) == ("gate:manual_call", 0, '["quiet hours"]')


@pytest.mark.parametrize("value", [None, "false", "no", 0, "", True])
def test_only_an_exact_false_turns_dry_run_off(monkeypatch, value):
    monkeypatch.setitem(config.settings(), "dry_run", value)
    assert config.dry_run()


def test_the_shipped_settings_are_in_dry_run():
    assert config.settings()["dry_run"] is True


def test_nothing_else_in_the_code_can_reach_a_person():
    """Only send.py may hold a texting or email client, and nothing may place calls."""
    for file in (config.ROOT / "src").rglob("*.py"):
        code = file.read_text()
        assert "calls.create" not in code, file
        if file.name != "send.py":
            assert "smtplib" not in code and "twilio.rest" not in code and "messages.create" not in code, file
        for site in ("zillow.com", "propwire.com"):
            assert site not in code.lower(), file
