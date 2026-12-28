"""Money math, contracts, closing dates and wire safety."""
from datetime import date, timedelta

import pytest

import config
import db
import leads
from analysis import comps, repairs
from analysis.underwrite import landlord_max, underwrite
from dispo import buyers, contracts, deals


def exits(r):
    return {e["name"]: e for e in r["exits"]}


def test_the_playbook_example():
    r = underwrite(arv=476_000, repairs=45_000, fee=25_000)
    assert (r["open"], r["target"], r["stretch"], r["buyer_price"]) == (263_200, 296_520, 341_350, 321_520)
    assert r["pick"] == "Assignment" and exits(r)["Assignment"]["amount"] == 25_000


def test_zip_data_can_only_lower_the_offer():
    plain = underwrite(arv=476_000, repairs=45_000, fee=25_000)["target"]
    assert underwrite(arv=476_000, repairs=45_000, fee=25_000, zip_pct=.72)["target"] < plain
    assert underwrite(arv=476_000, repairs=45_000, fee=25_000, zip_pct=.95)["target"] <= plain


def test_a_low_asking_price_is_extra_spread_not_a_higher_offer():
    r = underwrite(arv=476_000, repairs=45_000, fee=25_000, asking=250_000)
    assert r["spread"] == 321_520 - 250_000 and r["gap"] == 0


def test_the_tool_says_no_or_says_list_it():
    broke = underwrite(arv=100_000, repairs=95_000, fee=25_000)
    assert broke["pick"] == "No offer" and broke["spread"] == 0
    listed = underwrite(arv=400_000, repairs=40_000, fee=20_000, asking=370_000, as_is=360_000)
    assert listed["pick"] == "Tell them to list" and "$334,800" in listed["why"]


def test_double_close_when_assignment_is_barred():
    r = underwrite(arv=476_000, repairs=45_000, fee=25_000, assignable=False)
    assert r["pick"] == "Double close" and not exits(r)["Assignment"]["ok"] and exits(r)["Double close"]["amount"] < 25_000


def test_warnings():
    r = underwrite(arv=300_000, repairs=0, fee=5_000, confidence="low", in_foreclosure=True, hoa=80)
    assert all(any(word in w for w in r["warnings"]) for word in ("Low-confidence", "Repairs are zero", "under your", "NRS 645F", "HOA demand"))
    for bad in ({"arv": 0, "repairs": 1}, {"arv": 1, "repairs": -1}):
        with pytest.raises(ValueError):
            underwrite(**bad)


def test_repairs_never_count_twice_and_inherited_debt_counts():
    assert underwrite(arv=300_000, repairs=30_000)["target"] - underwrite(arv=300_000, repairs=30_000, inherited=8_000)["target"] == 8_000


def test_landlord_ceiling_drops_when_rent_drops():
    assert landlord_max(300_000, 20_000, 2_200, 350) > landlord_max(300_000, 20_000, 1_900, 350)


TODAY = date(2026, 12, 28)
HOUSE = {"sqft": 1500, "year_built": 1988, "stories": 1}


def sale(price, ago=30, **k):
    return {"address": f"{price}", "sold_price": price, "sold_date": (TODAY - timedelta(days=ago)).isoformat(), "sqft": 1500, "distance_mi": .2, "year_built": 1988,
            "stories": 1, "renovated": 1, "adjustment": 0, **k}


def test_comps_use_the_rules_not_the_highest_price():
    pool = [sale(350_000), sale(360_000), sale(355_000), sale(900_000, distance_mi=3), sale(500_000, ago=400), sale(480_000, sqft=2400), sale(300_000, renovated=0)]
    v = comps.value(HOUSE, pool, today=TODAY)
    assert (v["value"], v["confidence"]) == (355_000, "good") and len(v["dropped"]) == 3
    assert comps.value(HOUSE, pool, renovated=False, today=TODAY)["value"] == 300_000


def test_comp_confidence():
    assert comps.value(HOUSE, [sale(350_000)], today=TODAY)["confidence"] == "low"
    assert comps.value(HOUSE, [sale(p, ago=150) for p in (1, 2, 3)], today=TODAY)["confidence"] == "fair"
    assert comps.value(HOUSE, [], today=TODAY)["confidence"] == "none"
    assert comps.value(HOUSE, [sale(350_000, ago=-5)], today=TODAY)["value"] is None


@pytest.fixture
def deal(conn, seller):
    lead, _ = seller(1)
    return deals.sign(conn, lead, 180_000, 20_000, "Assignment", "2027-01-29")


def test_signing_sets_every_date(conn, deal):
    due = {r["label"]: r["due"] for r in db.all_rows(conn, "SELECT * FROM deadlines")}
    assert due["Your deposit reaches title"] == "2026-12-30" and due["Inspection period ends"] == "2027-01-11" and due["Closing"] == "2027-01-29"
    assert db.scalar(conn, "SELECT COUNT(*) FROM deal_checks WHERE status = 'open'") == len(deals.CHECKS)
    with pytest.raises(ValueError, match="already has"):
        deals.sign(conn, 1, 1, 1, "Assignment", "2027-01-29")


def test_a_ten_day_closing_shortens_inspection(conn, seller):
    deal = deals.sign(conn, seller(1)[0], 180_000, 20_000, "Assignment", "2027-01-07")
    assert db.scalar(conn, "SELECT inspection_ends FROM deals WHERE id = ?", deal) == "2027-01-07"


def test_attorney_only_exits_and_foreclosures_cannot_be_signed(conn, seller):
    lead, _ = seller(1)
    for exit in ("Novation", "Subject-to"):
        with pytest.raises(db.NotReady, match="attorney"):
            deals.sign(conn, lead, 1, 1, exit, "2027-01-29")
    locked, _ = seller(2, signal="trustee_sale")
    with pytest.raises(db.NotReady, match="NRS 645F"):
        deals.sign(conn, locked, 1, 1, "Assignment", "2027-01-29")


def ready(conn, deal):
    return deals.wire_ready(db.one(conn, "SELECT * FROM deals WHERE id = ?", deal))


def test_wire_lock(conn, deal):
    with pytest.raises(db.NotReady, match="phone number first"):
        deals.verify_wire(conn, deal, True, True)
    with pytest.raises(ValueError, match="never from an email"):
        deals.set_title(conn, deal, "Example Title", "7025550190", "An email or document")
    deals.set_title(conn, deal, "Example Title", "7025550190", "Their official website")
    for half in ((True, False), (False, True)):
        with pytest.raises(ValueError):
            deals.verify_wire(conn, deal, *half)
    deals.verify_wire(conn, deal, True, True)
    assert ready(conn, deal)
    deals.freeze_wire(conn, deal, "new account number by email")
    assert not ready(conn, deal)
    with pytest.raises(db.NotReady, match="frozen"):
        deals.verify_wire(conn, deal, True, True)
    deals.clear_freeze(conn, deal)
    assert not ready(conn, deal)                                         # clearing is not verifying
    deals.verify_wire(conn, deal, True, True)
    deals.set_title(conn, deal, "Example Title", "7025550191", "Their official website")
    assert not ready(conn, deal)                                         # a new number starts over


def test_deadline_alerts_do_not_nag(conn, deal, clock):
    assert deals.deadline_run(conn)["rows"] == 2                         # two things due in two days
    assert deals.deadline_run(conn)["rows"] == 0
    clock(2026, 12, 31, 9)
    assert deals.deadline_run(conn)["rows"] == 2
    assert "1 days late" in db.one(conn, "SELECT text FROM alerts ORDER BY id DESC")["text"]


def test_the_closing_check_adds_up():
    assert deals.split_check(20_000) == {"tax": 6_000, "marketing": 4_000, "reserve": 2_000, "owner": 8_000}
    assert sum(config.settings()["closing_split"].values()) == pytest.approx(1)


def test_contracts_only_fill_the_exact_approved_file(conn, clock, tmp_path, monkeypatch):
    monkeypatch.setattr(contracts, "FOLDER", tmp_path)
    paper = tmp_path / "purchase.txt"
    paper.write_text("Seller {{ seller }} sells for {{ price }}.")
    assert contracts.fill(conn, "purchase.txt", {"seller": "A", "price": "1"})["status"] == "waiting"
    contracts.approve(conn, "purchase.txt", "A. Attorney", "2026-12-01")
    assert "price" in contracts.fill(conn, "purchase.txt", {"seller": "A"})["note"]
    assert contracts.fill(conn, "purchase.txt", {"seller": "A", "price": "$1"})["text"] == "Seller A sells for $1."
    paper.write_text("Seller {{ seller }} sells for {{ price }}!")
    assert contracts.status(conn, "purchase.txt") == "Changed since approval"
    assert contracts.fill(conn, "purchase.txt", {"seller": "A", "price": "1"})["status"] == "waiting"
    assert contracts.fill(conn, "../../.env", {})["status"] == "waiting"
    with pytest.raises(ValueError, match="no contract"):
        contracts.approve(conn, "../../.env", "A. Attorney", "2026-12-01")


def buyer(conn, **k):
    return db.insert(conn, "buyers", **{"entity": "B", "zips": '["89122"]', "price_min": 0, "price_max": 400_000, "max_rehab": 90_000, "max_arv_pct": .9,
                                        "purchases_12mo": 0, "closed_with_us": 0, "fell_through": 0, "agreed_to_deals_at": db.iso(), **k})


def test_buyers_get_deals_in_order_and_only_if_they_agreed(conn, deal):
    best = buyer(conn, closed_with_us=2)
    second = buyer(conn, purchases_12mo=3, max_rehab=None)
    checked = buyer(conn, funds_verified_at=db.iso())
    buyer(conn, closed_with_us=5, agreed_to_deals_at=None)
    buyer(conn, purchases_12mo=9, zips='["89031"]', price_max=100_000)
    buyers.release(conn, deal)
    rows = {r["buyer_id"]: r["tier"] for r in db.all_rows(conn, "SELECT * FROM releases")}
    assert (rows[best], rows[second], rows[checked]) == ("First look", "A list", "Everyone") and 4 not in rows


def test_a_buyer_who_backs_out_is_marked(conn, deal):
    b = buyer(conn)
    db.update(conn, "deals", deal, buyer_id=b)
    deals.fall_through(conn, deal, "no funds", buyers_fault=True)
    assert db.scalar(conn, "SELECT fell_through FROM buyers WHERE id = ?", b) == 1
    assert db.scalar(conn, "SELECT status FROM leads") == "working"


def test_follow_up_rhythm():
    start = "2026-12-01"
    assert [leads.next_touch(start, n, date(2026, 12, 1)) for n in range(7)] == \
        ["2026-12-01", "2026-12-02", "2026-12-04", "2026-12-08", "2026-12-15", "2026-12-31", "2026-12-31"]
    assert leads.next_touch(start, 2, date(2026, 12, 20)) == "2026-12-21"                   # never in the past


def test_repair_prices_include_a_cushion():
    items = repairs.line_items({}, [("Full rewire", 10_000)])
    assert (items["subtotal"], items["contingency"], items["total"]) == (10_000, 1_200, 11_200)
