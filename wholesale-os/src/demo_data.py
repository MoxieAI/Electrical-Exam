"""Made-up records so you can look around. Every person is fictional and every number is a 555 number."""
from datetime import date, timedelta

import db
import leads
import people
from analysis import call_queue, score_leads
from ingest import county, driving, matcher

ASSESSOR = """Parcel Number,Owner Name,Situs Address,Situs Zip,Mailing Address,Mail City,Mail State,Mail Zip,Bldg Sqft,Bedrooms,Baths,Year Built,Stories,Pool,Sale Date,Sale Price
161-22-110-045,RIVERA ELENA,4821 E Sample Wash Ave,89122,4821 E Sample Wash Ave,Las Vegas,NV,89122,1480,3,2,1988,1,N,03/14/1996,98000
161-15-210-012,ESTATE OF HAROLD PIKE,3306 Placeholder Dr,89121,77 Example Rd,Boise,ID,83702,1610,3,2,1979,1,Y,06/02/1984,71000
140-29-312-008,DESERT TEST HOLDINGS LLC,1190 Fictional Ct,89110,900 Demo Plaza,Phoenix,AZ,85004,1325,3,2,1984,1,N,09/18/2009,84000
161-27-410-031,NGUYEN PAUL & LINH,5540 Notreal St,89122,5540 Notreal St,Las Vegas,NV,89122,1720,4,2,1992,1,N,11/05/2003,179000
139-25-811-019,OKAFOR DANIEL,228 Madeup Ln,89101,18 Pretend Blvd,Dallas,TX,75201,1190,2,1,1961,1,N,02/20/2001,88000
"""
PROBATE = "Address,Zip,Case Number,File Date\n3306 Placeholder Dr,89121,P-26-900001-E,2026-11-19\n"
EVICTION = "APN,Case Number,File Date\n140-29-312-008,26E900002,2026-12-08\n139-25-811-019,26E900003,2026-12-10\n"
FORECLOSURE = "APN,Document Number,Recorded Date,Doc Type\n161-27-410-031,20261211-0000004,2026-12-11,Notice of Default\n"
TAX = "Delinquent roll: 140-29-312-008 and 139-25-811-019 and 161-15-210-012"


def load(conn):
    if db.scalar(conn, "SELECT COUNT(*) FROM leads"):
        return "There are already leads here, so nothing was added."
    county.load_assessor(conn, ASSESSOR.encode())
    county.load_notices(conn, PROBATE.encode(), "probate")
    county.load_notices(conn, EVICTION.encode(), "eviction")
    county.load_notices(conn, FORECLOSURE.encode(), "foreclosure")
    county.load_tax_list(conn, TAX.encode(), "demo")
    matcher.add_signal(conn, "161-22-110-045", "code_violation", "Demo", "CE-900005", "2026-12-01")
    score_leads.run(conn)
    first, _ = driving.save(conn, "4821 E Sample Wash Ave", "89122", "Dead lawn, tarp on the roof, meter looks scorched", worst=True)
    phones = {"161-22-110-045": ("Elena Rivera", "702-555-0111", "NV"), "161-15-210-012": ("Carol Pike", "208-555-0112", "ID"),
              "140-29-312-008": ("Dana Reyes", "602-555-0113", "AZ"), "139-25-811-019": ("Daniel Okafor", "214-555-0114", "TX"),
              "161-27-410-031": ("Paul Nguyen", "702-555-0115", "NV")}
    for apn, (name, phone, state) in phones.items():
        lead, _ = leads.open_lead(conn, apn, "list")
        people.add_contact(conn, name=name, phone=phone, state=state, lead_id=lead, source="demo")
    conn.execute("UPDATE contacts SET scrubbed_at = ? WHERE source = 'demo'", (db.iso(),))
    contact = db.scalar(conn, "SELECT id FROM contacts WHERE lead_id = ?", first)
    leads.log_call(conn, first, "talked", contact_id=contact, summary="Her brother moved out in October and she can't keep up with it. Wants it done before summer.",
                   pillars={"motivation": 3, "condition": 3, "timeline": 2}, notes={"motivation": "Can't keep up with it since her brother moved out",
                   "condition": "Roof leaks, original panel", "timeline": "Before summer"}, callback=db.local_day())
    today = date.fromisoformat(db.local_day())
    for n, (address, price, ago, sqft, fixed) in enumerate([("4790 E Sample Wash Ave", 359000, 34, 1510, 1), ("4955 Imaginary Way", 352000, 51, 1455, 1),
                                                          ("4702 Invented Ct", 366000, 72, 1540, 1), ("4811 E Sample Wash Ave", 291000, 40, 1480, 0)]):
        db.insert(conn, "comps", lead_id=first, address=address, sold_price=price, sold_date=(today - timedelta(days=ago)).isoformat(), sqft=sqft,
                  distance_mi=0.1 * (n + 1), year_built=1988, stories=1, renovated=fixed, source="demo")
    db.insert(conn, "buyers", entity="Example Flips LLC", person="Sam Tester", zips='["89122", "89110"]', price_min=150000, price_max=300000, max_rehab=70000,
              max_arv_pct=0.8, purchases_12mo=6, closed_with_us=0, fell_through=0, pays="Cash", close_days=14, interviewed_at=db.iso(), funds_verified_at=db.iso(), agreed_to_deals_at=db.iso())
    db.insert(conn, "buyers", entity="Pretend Rentals LLC", zips='["89101"]', price_min=80000, price_max=220000, purchases_12mo=2, closed_with_us=0, fell_through=0)
    call_queue.run(conn)
    conn.commit()
    return "Added 5 made-up leads and 2 made-up buyers."
