"""County files are messy. These check that nothing is lost, doubled or guessed."""
import httpx
import pytest

import config
import db
import demo_data
import leads
from analysis import score_leads, zip_calibrator
from ingest import buyer_deeds, code_violations, county, driving, matcher, stale_listings, tables


@pytest.mark.parametrize("a,b", [("1234 East Main Street", "1234 E. MAIN ST"), ("55 Oak Avenue, Apt 5, Las Vegas", "55 OAK AVE #5"), ("9 W  Elm Dr.", "9 west elm drive")])
def test_addresses_match_however_they_are_typed(a, b):
    assert matcher.address_key(a) == matcher.address_key(b)


def test_columns_are_recognised_and_the_rest_are_reported():
    rows = tables.read("Parcel Number,Bldg Sqft,Recorded Date,Zoning Code\n16122110045,\"1,480\",12/11/2026,R-1\n")
    assert rows[0] == {"apn": "16122110045", "sqft": "1,480", "sale_date": "12/11/2026"}
    assert rows.ignored == ["Zoning Code"] and "Zoning Code" in rows.note()
    with pytest.raises(ValueError, match="None of the column names"):
        tables.read("foo,bar\n1,2")
    with pytest.raises(ValueError, match="empty"):
        tables.read(b"")


def test_dates_and_money():
    assert {tables.day(d) for d in ("12/11/2026", "2026-12-11", "20261211", "2026-12-11T00:00:00", "12/11/26")} == {"2026-12-11"}
    assert tables.day("soon") is None
    assert tables.money("$1,250.50") == 1250.5 and tables.money("n/a") is None


def test_foreclosure_file_locks_the_lead_and_keeps_its_date(conn, clock):
    apn = matcher.save_property(conn, "161-22-110-001", "1 Test St", "89122")
    lead, _ = leads.open_lead(conn, apn, "driving")
    text = "APN,Document Number,Recorded Date,Doc Type\n16122110001,D1,12/11/2026,Notice of Default\n16122110001,D2,12/20/2026,Notice of Trustee Sale\n"
    assert county.load_notices(conn, text, "foreclosure")["rows"] == 2
    assert county.load_notices(conn, text, "foreclosure")["rows"] == 0                   # same file twice adds nothing
    assert {(r["type"], r["event_date"]) for r in db.all_rows(conn, "SELECT * FROM signals")} == {("notice_default", "2026-12-11"), ("trustee_sale", "2026-12-20")}
    assert db.scalar(conn, "SELECT in_foreclosure FROM leads WHERE id = ?", lead) == 1


def test_a_house_found_by_driving_joins_its_county_record(conn, clock):
    lead, _ = driving.save(conn, "101 Test Street", "89122", "tarp on roof", worst=True)
    assert db.scalar(conn, "SELECT apn FROM leads WHERE id = ?", lead).startswith("TMP-")
    county.load_assessor(conn, "APN,Owner Name,Situs Address,Zip,Mailing Address,Mail State\n161-22-110-001,DOE JANE,101 TEST ST,89122,5 Far Rd,TX\n")
    row = db.one(conn, "SELECT l.apn, o.name, o.out_of_state FROM leads l JOIN owners o ON o.id = l.owner_id")
    assert tuple(row) == ("161-22-110-001", "DOE JANE", 1)
    assert db.scalar(conn, "SELECT COUNT(*) FROM properties") == 1 and db.scalar(conn, "SELECT COUNT(*) FROM signals") == 1


def test_two_houses_at_one_address_are_not_merged(conn):
    matcher.save_property(conn, "161-22-110-001", "1 Test St", "89122")
    matcher.save_property(conn, "161-22-110-002", "1 Test St", "89122")
    assert matcher.find_property(conn, address="1 Test St", zip="89122") is None


def test_tax_list_reads_parcels_out_of_any_text(conn):
    job = county.load_tax_list(conn, b"roll 161-22-110-001 $900.00 and 16122110002, phone 702-555-0100", "2026")
    assert job["rows"] == 2
    with pytest.raises(ValueError, match="scan"):
        county.load_tax_list(conn, b"nothing here", "2026")


def test_stacked_houses_become_leads_once(conn, clock):
    apn = matcher.save_property(conn, "161-22-110-001", "1 Test St", "89122")
    matcher.link_owner(conn, apn, matcher.save_owner(conn, "DOE JANE", "1 Test St", "NV"), "1996-01-01")
    matcher.add_signal(conn, apn, "probate", "t", 1)
    matcher.add_signal(conn, apn, "tax_delinquent", "t", 1)
    score_leads.run(conn)
    score_leads.run(conn)
    assert db.scalar(conn, "SELECT COUNT(*) FROM leads") == 1
    assert db.one(conn, "SELECT points FROM scores")["points"] == 25 + 15 + 10 + 10       # probate, tax, 15 years, two extra signals
    assert db.scalar(conn, "SELECT sensitive FROM leads") == 1


def test_only_facts_about_the_house_can_score(conn):
    with pytest.raises(ValueError, match="unknown signal"):
        matcher.add_signal(conn, "161-22-110-001", "age", "t", 1)


def web(handler):
    return httpx.Client(transport=httpx.MockTransport(handler))


def test_city_violations_with_unknown_column_names(conn, clock):
    stamp = db.parse("2026-05-24").timestamp() * 1000
    pages = [[{"PARCEL_NO": "16122110001", "SITE_ADDRESS": "1 TEST ST", "CASE_NUM": "C1", "CASE_STATUS": "Open", "OPEN_DATE": stamp}],
             [{"PARCEL_NO": "16122110002", "SITE_ADDRESS": "2 TEST ST", "CASE_NUM": "C2", "CASE_STATUS": "Closed", "OPEN_DATE": stamp}]]

    def city(request):
        if not request.url.path.endswith("/query"):
            return httpx.Response(200, json={"fields": [{"name": n} for n in pages[0][0]], "editingInfo": {"lastEditDate": stamp}, "maxRecordCount": 1})
        n = int(request.url.params["resultOffset"])
        return httpx.Response(200, json={"features": [{"attributes": a} for a in pages[n]], "exceededTransferLimit": n == 0})
    job = code_violations.run(conn, web(city))
    assert job["rows"] == 1 and "Stale" in job["note"]                                     # closed cases skipped, old data flagged
    bad = code_violations.run(conn, web(lambda r: httpx.Response(200, json={"fields": [{"name": "X1"}]})))
    assert bad["status"] == "waiting" and "X1" in bad["note"]
    with pytest.raises(RuntimeError, match="Token Required"):
        code_violations.run(conn, web(lambda r: httpx.Response(200, json={"error": {"message": "Token Required"}})))


LISTING = {"id": "L1", "addressLine1": "1 Test St", "formattedAddress": "1 Test St, Las Vegas, NV", "city": "Las Vegas", "state": "NV", "zipCode": "89122", "propertyType": "Single Family",
           "price": 280000, "daysOnMarket": 61, "listedDate": "2026-10-28T00:00:00Z", "history": {"2026-10-28": {"price": 310000}, "2026-11-20": {"price": 295000}},
           "listingAgent": {"name": "Alex Agent", "phone": "7025550160"}, "listingOffice": {"name": "Example Realty"}}


def test_stale_listings(conn, clock, monkeypatch):
    assert stale_listings.run(conn)["status"] == "waiting"
    monkeypatch.setenv("RENTCAST_API_KEY", "k")
    seen = []
    client = web(lambda r: seen.append(r) or httpx.Response(200, json=[LISTING, {**LISTING, "id": "L2", "addressLine1": "2 Test St", "daysOnMarket": 12},
                                                                       {**LISTING, "id": "L3", "addressLine1": "3 Test St", "propertyType": "Condo"}]))
    assert stale_listings.run(conn, client)["rows"] == 1
    assert seen[0].headers["X-Api-Key"] == "k" and seen[0].url.params["daysOld"] == "45:3650"
    row = db.one(conn, "SELECT * FROM listings")
    assert (row["price_cuts"], row["days_on_market"]) == (2, 61)
    assert db.scalar(conn, "SELECT kind FROM contacts") == "agent"
    stale_listings.run(conn, client)
    assert db.scalar(conn, "SELECT COUNT(*) FROM leads") == 1
    monkeypatch.setitem(config.settings()["stale_listing"], "requests_per_month", 2)
    assert "Stopped at 2" in stale_listings.run(conn, client)["note"] and len(seen) == 2    # never past the free tier


def test_deeds_find_buyers_and_what_they_pay(conn, clock):
    lines = ["APN,Grantor,Grantee,Sale Price,Recording Date"]
    for n in range(1, 6):
        matcher.save_property(conn, f"161-22-110-{n:03}", f"{n} Test St", "89122", sqft=1500)
        lines += [f"161-22-110-{n:03},SELLER {n},FLIP CO LLC,210000,2026-0{n}-10", f"161-22-110-{n:03},FLIP CO LLC,FAMILY {n},300000,2026-0{n + 3}-20"]
    county.load_deeds(conn, "\n".join(lines))
    buyer_deeds.run(conn)
    zip_calibrator.run(conn)
    assert [r["entity"] for r in db.all_rows(conn, "SELECT entity FROM buyers")] == ["FLIP CO LLC"]
    assert zip_calibrator.zip_pct(conn, "89122") == round((210_000 + 30 * 1500) / 300_000, 4) and zip_calibrator.zip_pct(conn, "89101") is None


def test_only_real_photos_are_saved(conn, clock):
    with pytest.raises(ValueError, match="not a JPG"):
        driving.save_photo(b"<svg onload=alert(1)>")
    assert driving.save_photo(b"\xff\xd8\xff" + b"0" * 10).endswith(".jpg")


def test_demo_data_loads_once(conn):
    assert "5 made-up leads" in demo_data.load(conn)
    assert "nothing was added" in demo_data.load(conn)
