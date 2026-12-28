"""R22 Deadline Keeper, the closing checklist, and the wire-fraud lock."""
import secrets
from datetime import date, timedelta

import config
import db
from outreach import send

EXITS = ("Assignment", "Double close", "Novation", "Subject-to")
ATTORNEY_EXITS = ("Novation", "Subject-to")
# What kills Las Vegas closings, and what to do about each.
CHECKS = {
    "seller_id": ("Seller identity", "Title verifies ID. Extra care on vacant, paid-off or absentee-owned houses."),
    "title": ("Title search ordered", "Liens, judgments, IRS, missing heirs, divorces."),
    "hoa": ("HOA demand", "Order the statement of demand and resale package. HOA liens can outrank the first mortgage."),
    "sid": ("SID / LID balance", "Ask Assessment Management Group for the payoff in writing."),
    "solar": ("Solar lease or loan", "Pull the UCC-1. A lease needs a buyout or a buyer who qualifies."),
    "utilities": ("Sewer and trash liens", "Clark County Water Reclamation and Republic Services balances."),
    "kitec": ("Plumbing type", "Kitec means a full repipe for most buyers."),
    "roof_hvac": ("Roof underlayment and AC age", "Homes from 1990 to 2009 are due for both."),
    "electrical": ("Panel and permits", "Your call. Note anything unpermitted."),
    "occupancy": ("Who lives there", "Tenant rights, lease copy, access rules."),
    "authority": ("Authority to sign", "Probate needs letters from the court. Trusts need the trustee."),
}
PHONE_SOURCES = ("Their official website", "Met in person", "An email or document")


def sign(conn, lead_id, price, fee, exit, closes, inspection_ends=None, signed_on=None):
    if exit not in EXITS:
        raise ValueError(f"unknown exit: {exit}")
    lead = db.one(conn, "SELECT * FROM leads WHERE id = ?", lead_id)
    if lead["in_foreclosure"] and not (lead["nrs645f_reviewed"] and db.get_fact(conn, "nrs645f_attorney")):
        raise db.NotReady("This home is in foreclosure. Your attorney must clear the NRS 645F package before you sign anything.")
    if exit in ATTORNEY_EXITS and not db.get_fact(conn, f"attorney:{exit}"):
        raise db.NotReady(f"{exit} needs attorney-drafted documents. Record the approval in Setup first.")
    if db.one(conn, "SELECT 1 FROM deals WHERE lead_id = ? AND status = 'open'", lead_id):
        raise ValueError("This lead already has an open deal.")
    start = date.fromisoformat(signed_on or db.local_day())
    ends = inspection_ends or min((start + timedelta(days=config.settings()["inspection_days"])).isoformat(), closes)   # fast closings shorten it
    if not start.isoformat() <= ends <= closes:
        raise ValueError("Dates must run in order: signed, inspection ends, closing.")
    deal = db.insert(conn, "deals", lead_id=lead_id, exit=exit, contract_price=price, fee=fee, sale_price=price + fee,
                     signed_at=start.isoformat(), inspection_ends=ends, closes=closes, status="open",
                     deposit_due=(start + timedelta(days=2)).isoformat(), share_token=secrets.token_urlsafe(16))
    dates = {"Your deposit reaches title": start + timedelta(days=2), "Title, HOA, SID and solar requests sent": start + timedelta(days=2),
             "Buyer picked and deposit in": date.fromisoformat(ends) - timedelta(days=2), "Inspection period ends": date.fromisoformat(ends),
             "Closing": date.fromisoformat(closes)}
    for label, due in dates.items():
        db.insert(conn, "deadlines", deal_id=deal, label=label, due=max(due, start).isoformat())
    for item in CHECKS:
        db.insert(conn, "deal_checks", deal_id=deal, item=item)
    db.update(conn, "leads", lead_id, status="contract", next_touch=None)
    conn.commit()
    return deal


def close(conn, deal_id, sale_price, fee):
    deal = db.one(conn, "SELECT * FROM deals WHERE id = ? AND status = 'open'", deal_id)
    db.update(conn, "deals", deal_id, status="closed", closed_at=db.local_day(), sale_price=sale_price, fee=fee)
    db.update(conn, "leads", deal["lead_id"], status="closed")
    conn.execute("UPDATE deadlines SET done_at = ? WHERE deal_id = ? AND done_at IS NULL", (db.iso(), deal_id))
    if deal["buyer_id"]:
        conn.execute("UPDATE buyers SET closed_with_us = COALESCE(closed_with_us, 0) + 1 WHERE id = ?", (deal["buyer_id"],))
    conn.commit()


def fall_through(conn, deal_id, why, buyers_fault=False):
    deal = db.one(conn, "SELECT * FROM deals WHERE id = ? AND status = 'open'", deal_id)
    db.update(conn, "deals", deal_id, status="fell_through", fell_through_reason=why, closed_at=db.local_day())
    db.update(conn, "leads", deal["lead_id"], status="working", next_touch=db.local_day())
    conn.execute("UPDATE deadlines SET done_at = ? WHERE deal_id = ? AND done_at IS NULL", (db.iso(), deal_id))
    if buyers_fault and deal["buyer_id"]:
        conn.execute("UPDATE buyers SET fell_through = COALESCE(fell_through, 0) + 1 WHERE id = ?", (deal["buyer_id"],))
    conn.commit()


def split_check(fee):
    """Where each closing check goes the day it lands."""
    return {name: round(fee * share) for name, share in config.settings()["closing_split"].items()}


def deadline_run(conn):
    """R22. Alerts at two days out, and again when something is due or late."""
    with db.job(conn, "R22") as job:
        today = date.fromisoformat(db.local_day())
        for d in db.all_rows(conn, "SELECT x.*, p.address FROM deadlines x JOIN deals d ON d.id = x.deal_id JOIN leads l ON l.id = d.lead_id "
                             "JOIN properties p ON p.apn = l.apn WHERE x.done_at IS NULL AND d.status = 'open'"):
            left = (date.fromisoformat(d["due"]) - today).days
            if left > 2 or (d["alerted_at"] or "")[:10] == today.isoformat() or (d["alerted_at"] and left > 0):
                continue
            when = f"{-left} days late" if left < 0 else "due today" if left == 0 else "due tomorrow" if left == 1 else "due in 2 days"
            send.alert_owner(conn, f"{d['label']} is {when}: {d['address']}", f"/deals/{d['deal_id']}")
            db.update(conn, "deadlines", d["id"], alerted_at=today.isoformat())
            job["rows"] += 1
    return job


# ---- wire safety ----
def set_title(conn, deal_id, company, phone, source):
    """Changing the title company or its number clears any earlier verification."""
    if source not in PHONE_SOURCES[:2]:
        raise ValueError("Get the title company's number from their official website, never from an email or document.")
    db.update(conn, "deals", deal_id, title_company=company, title_phone=phone, title_phone_source=source, wire_verified_at=None)
    db.audit(conn, "owner", "title_contact_set", f"deal {deal_id}")
    conn.commit()


def verify_wire(conn, deal_id, i_dialed, read_back):
    deal = db.one(conn, "SELECT * FROM deals WHERE id = ?", deal_id)
    if not deal["title_phone"]:
        raise db.NotReady("Save the title company's phone number first.")
    if deal["wire_frozen_reason"]:
        raise db.NotReady("This wire is frozen. Clear the freeze after a live call to the saved number.")
    if not (i_dialed and read_back):
        raise ValueError("You must place the call yourself to the saved number, and read every digit back.")
    db.update(conn, "deals", deal_id, wire_verified_at=db.iso())
    db.audit(conn, "owner", "wire_verified", f"deal {deal_id}")
    conn.commit()


def freeze_wire(conn, deal_id, why):
    db.update(conn, "deals", deal_id, wire_frozen_reason=why or "Wire instructions changed", wire_verified_at=None)
    db.audit(conn, "owner", "wire_frozen", f"deal {deal_id}", False, [why])
    conn.commit()


def clear_freeze(conn, deal_id):
    """Clearing the freeze still leaves the wire unverified. You have to call again."""
    db.update(conn, "deals", deal_id, wire_frozen_reason=None, wire_verified_at=None)
    db.audit(conn, "owner", "wire_freeze_cleared", f"deal {deal_id}")
    conn.commit()


def wire_ready(deal):
    return bool(deal["wire_verified_at"]) and not deal["wire_frozen_reason"]
