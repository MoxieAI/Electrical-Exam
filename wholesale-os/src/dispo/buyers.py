"""R23 Buyer Matcher. Ranks buyers on fit and track record, best one first."""
import json
from datetime import timedelta

import config
import db

PROOF_LIFE = timedelta(days=180)


def grade(buyer):
    """A = closed with you or two verified purchases this year. B = current proof of funds. C = everyone else."""
    if (buyer["closed_with_us"] or 0) > 0 or (buyer["purchases_12mo"] or 0) >= 2:
        return "A"
    checked = db.parse(buyer["funds_verified_at"])
    return "B" if checked and db.now() - checked <= PROOF_LIFE else "C"


def regrade(conn):
    for b in db.all_rows(conn, "SELECT * FROM buyers"):
        db.update(conn, "buyers", b["id"], grade=grade(b))


def fit(buyer, zip, price, repairs, arv):
    """0 to 100, with the reasons. A missing answer counts as unknown, never as a yes."""
    points, notes = 0, []

    def judge(weight, known, good, yes, no):
        nonlocal points
        if not known:
            points += weight // 3
            notes.append(f"unknown: {yes}")
        elif good:
            points += weight
            notes.append(yes)
        else:
            notes.append(no)

    zips = json.loads(buyer["zips"] or "[]")
    judge(40, zips, zip in zips, "buys in this zip", "does not buy in this zip")
    judge(25, buyer["price_max"], (buyer["price_min"] or 0) <= price <= (buyer["price_max"] or 0), "price fits", "outside their price range")
    judge(20, buyer["max_rehab"], repairs <= (buyer["max_rehab"] or 0), "handles this much rehab", "too much rehab")
    judge(15, buyer["max_arv_pct"], arv and (price + repairs) / arv <= (buyer["max_arv_pct"] or 0), "margin works", "margin too thin")
    points -= 10 * min(3, buyer["fell_through"] or 0)
    return max(0, points), notes


def rank(conn, zip, price, repairs, arv):
    regrade(conn)
    rows = []
    for b in db.all_rows(conn, "SELECT * FROM buyers"):
        points, notes = fit(b, zip, price, repairs, arv)
        rows.append({"buyer": b, "fit": points, "notes": notes, "ready": bool(b["agreed_to_deals_at"])})
    return sorted(rows, key=lambda r: ("ABC".index(r["buyer"]["grade"] or "C"), -r["fit"]))


def release(conn, deal_id):
    """Best A buyer gets the first look, then the A list, then everyone who agreed to get deals."""
    deal = db.one(conn, "SELECT d.*, p.zip FROM deals d JOIN leads l ON l.id = d.lead_id JOIN properties p ON p.apn = l.apn WHERE d.id = ?", deal_id)
    offer = db.one(conn, "SELECT arv, repairs FROM offers WHERE lead_id = ? ORDER BY id DESC", deal["lead_id"])
    price = deal["sale_price"] or (deal["contract_price"] or 0) + (deal["fee"] or 0)
    with db.job(conn, "R23") as job:
        ready = [r for r in rank(conn, deal["zip"], price, offer["repairs"] if offer else 0, offer["arv"] if offer else 0) if r["ready"] and r["fit"] >= 30]
        if not ready:
            raise db.NotReady("No matching buyers have agreed to receive deals yet")
        first, start = timedelta(hours=config.settings()["buyer_first_look_hours"]), db.now()
        head = ready[0] if ready[0]["buyer"]["grade"] == "A" else None
        for r in ready:
            tier = "First look" if r is head else "A list" if r["buyer"]["grade"] == "A" else "Everyone"
            wait = {"First look": 0, "A list": 1 if head else 0, "Everyone": 2 if head else 1}[tier]
            conn.execute("INSERT OR IGNORE INTO releases (deal_id, buyer_id, tier, fit, opens_at, closes_at) VALUES (?,?,?,?,?,?)",
                         (deal_id, r["buyer"]["id"], tier, r["fit"], db.iso(start + first * wait), db.iso(start + first * (wait + 1))))
            job["rows"] += 1
    return job
