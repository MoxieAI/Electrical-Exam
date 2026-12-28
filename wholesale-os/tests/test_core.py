from datetime import datetime, timedelta
from zoneinfo import ZoneInfo
import pytest
from offer_engine import *
from scorer import score, grade
from compliance import may_contact

NOON = datetime(2026, 12, 28, 12, tzinfo=ZoneInfo("America/Los_Angeles"))

def test_offer_math():
    assert seventy(476_000, 45_000) == 288_200
    assert buyer_max(476_000, 45_000) == 321_520
    assert boothe(476_000, 45_000, 57_120) == 335_800
    assert ginn_scale(476_000, 45_000) == 366_350
    assert transfer_tax(300_000) == 1530.00
    l = ladder(476_000, 45_000, 25_000)
    assert (l["open"], l["target"], l["hot_market_reference"]) == (263_200, 296_520, 341_350)
    assert ladder(476_000, 45_000, 25_000, zip_pct=.72)["target"] == 272_720

def test_exits():
    assert novation_spread(440_000, 385_000) == 21_956
    assert subto_monthly(2_300, 1_450) == 298
    assert double_close_cost(300_000, 330_000) == 10_713

def test_scoring():
    assert score({"probate", "out_of_state", "absentee", "code_violation"}) == 70
    assert grade(70, 35_000) == "FIRE" and grade(70, 16_000) == "SOLID"
    assert grade(80, None) == "RESEARCH"
    with pytest.raises(ValueError):
        score({"probate", "age"})

def ok(**k):
    return {"channel": "manual_call", "tz": "America/Los_Angeles", "approved_by": "owner",
            "scrubbed_at": NOON - timedelta(days=1), **k}

def test_gate():
    assert may_contact(ok(), NOON) == (True, [])
    for bad in (ok(channel="ai_call"), ok(channel="sms"), ok(national_dnc=True), ok(litigator=True),
                ok(scrubbed_at=NOON - timedelta(days=31)), ok(approved_by=None),
                ok(in_foreclosure=True), ok(opted_out=True, channel="mail")):
        assert not may_contact(bad, NOON)[0]
    assert may_contact(ok(channel="sms", written_consent=True), NOON)[0]
    assert not may_contact(ok(), NOON.replace(hour=21))[0]
