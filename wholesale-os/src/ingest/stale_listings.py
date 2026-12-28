"""R10 Stale Listing Radar. Listings on the market 45+ days, through RentCast's licensed API.

RentCast does not document a listing-description field, so the playbook's keyword search
("as-is", "needs work") is not possible here. Ask your agent for a saved search to cover that.
"""
import httpx

import config
import db
import leads
import people
from analysis import score_leads
from ingest import matcher

URL = "https://api.rentcast.io/v1/listings/sale"


def price_cuts(history, current):
    """history is keyed by date, each entry with a price."""
    prices = [h["price"] for _, h in sorted((history or {}).items()) if isinstance(h, dict) and h.get("price")]
    prices = prices + [current] if current else prices
    cuts = sum(b < a for a, b in zip(prices, prices[1:]))
    return cuts, (prices[0] if prices else current)


def save(conn, item):
    days, price = item.get("daysOnMarket") or 0, item.get("price")
    if days < config.settings()["stale_listing"]["min_days"] or "condo" in str(item.get("propertyType", "")).lower():
        return False
    apn = matcher.save_property(conn, item.get("assessorID"), item.get("addressLine1") or item["formattedAddress"], item.get("zipCode"),
                                city=item.get("city"), state=item.get("state"), sqft=item.get("squareFootage"), beds=item.get("bedrooms"),
                                baths=item.get("bathrooms"), year_built=item.get("yearBuilt"), lat=item.get("latitude"),
                                lng=item.get("longitude"), property_type=item.get("propertyType"))
    person, agent_id = item.get("listingAgent") or {}, None
    if person.get("name"):
        office = (item.get("listingOffice") or {}).get("name")
        row = db.one(conn, "SELECT id FROM agents WHERE name = ? AND brokerage IS ?", person["name"], office)
        agent_id = row["id"] if row else db.insert(conn, "agents", name=person["name"], brokerage=office)
    cuts, first = price_cuts(item.get("history"), price)
    conn.execute("INSERT INTO listings VALUES (?,?,?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET price = excluded.price, "
                 "days_on_market = excluded.days_on_market, price_cuts = excluded.price_cuts, status = excluded.status, "
                 "seen_at = excluded.seen_at", (item["id"], apn, price, first, days, cuts, item.get("status"), agent_id,
                                                item.get("listedDate"), db.iso()))
    matcher.add_signal(conn, apn, "stale_listing", "RentCast", item["id"], (item.get("listedDate") or "")[:10] or None)
    score_leads.score_one(conn, apn)
    lead, new = leads.open_lead(conn, apn, "stale_listing")
    if price:
        conn.execute("UPDATE leads SET asking = ? WHERE id = ? AND touches = 0", (price, lead))
    if agent_id:
        people.add_contact(conn, name=person["name"], phone=person.get("phone"), email=person.get("email"), kind="agent",
                           source="RentCast", lead_id=lead, agent_id=agent_id, state=item.get("state"))
    return new


def run(conn, client=None):
    s = config.settings()
    with db.job(conn, "R10") as job:
        if not config.connected("RentCast listings"):
            raise db.NotReady("Add RENTCAST_API_KEY to .env")
        month = f"rentcast:{db.local_day()[:7]}"
        client = client or httpx.Client(timeout=30)
        places = [{"zipCode": z} for z in s["market"]["zips"]] or [{"city": "Las Vegas", "state": "NV"}]
        for place in places:
            used = int(db.get_fact(conn, month, 0))
            if used >= s["stale_listing"]["requests_per_month"]:
                job["note"] = f"Stopped at {used} RentCast requests this month"
                break
            db.set_fact(conn, month, used + 1)
            reply = client.get(URL, headers={"X-Api-Key": config.env("RENTCAST_API_KEY")}, params={
                **place, "status": "Active", "propertyType": "Single Family", "limit": s["stale_listing"]["limit"],
                "daysOld": f"{s['stale_listing']['min_days']}:3650"})
            reply.raise_for_status()
            job["rows"] += sum(save(conn, item) for item in reply.json())
    return job
