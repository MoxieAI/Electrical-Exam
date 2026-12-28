"""A lead's life: opened, talked to, followed up until they sell or say stop."""
import json
from datetime import date, timedelta

import config
import db
import people

PILLARS = ("motivation", "condition", "timeline", "price")
OPEN = ("new", "working", "appointment", "offer_out")
FORECLOSURE = ("notice_default", "trustee_sale")
OUTCOMES = {"no_answer": "No answer", "left_voicemail": "Left voicemail", "talked": "Talked",
            "appointment": "Set appointment", "wrong_number": "Wrong number", "not_selling": "Not selling",
            "sold": "Already sold", "stop": "Asked us to stop"}
CONVERSATIONS = ("talked", "appointment", "not_selling", "sold")
CHANNELS = {"driving": "Driving", "stale_listing": "Stale listing", "agent": "Agent", "fsbo": "For sale by owner",
            "mail": "Mail", "website": "Website", "inbound_call": "Inbound call", "inbound_text": "Inbound text",
            "list": "Stacked list", "referral": "Referral"}


SIGNALS = {"trustee_sale": "auction set", "notice_default": "default notice", "probate": "probate", "code_violation": "code violation",
           "tax_delinquent": "behind on taxes", "hoa_lien": "HOA lien", "eviction": "eviction filed", "out_of_state": "owner out of state",
           "absentee": "owner lives elsewhere", "owned_15y": "owned 15+ years", "vacant": "looks vacant", "stale_listing": "listed 45+ days",
           "worst_on_street": "worst on the street"}


def next_touch(created, touches, today):
    """Day 0, 1, 3, 7, 14, 30 from the first day, then monthly. Never in the past."""
    days = config.settings()["followup_days"]
    if touches < len(days):
        due = date.fromisoformat(created) + timedelta(days=days[touches])
        return max(due, today + timedelta(days=1) if touches else today).isoformat()
    return (today + timedelta(days=config.settings()["then_every_days"])).isoformat()


def open_lead(conn, apn, channel, owner_id=None):
    """One open lead per house. Returns (lead_id, is_new)."""
    if channel not in CHANNELS:
        raise ValueError(f"unknown lead channel: {channel}")
    row = db.one(conn, "SELECT id FROM leads WHERE apn = ? AND status NOT IN ('closed', 'dead') ORDER BY id DESC", apn)
    if row:
        return row["id"], False
    owner = db.one(conn, "SELECT owner_id FROM ownership WHERE apn = ?", apn)
    owner_id = owner_id or (owner["owner_id"] if owner else None)
    kinds = {r["type"] for r in conn.execute("SELECT DISTINCT type FROM signals WHERE apn = ?", (apn,))}
    stopped = owner_id and db.scalar(conn, "SELECT mail_opted_out_at FROM owners WHERE id = ?", owner_id)
    lead = db.insert(conn, "leads", apn=apn, channel=channel, status="stopped" if stopped else "new",
                     do_not_contact=int(bool(stopped)), owner_id=owner_id, created_at=db.iso(),
                     motivation=0, condition=0, timeline=0, price=0, pillar_notes="{}", flags="[]",
                     sensitive=int("probate" in kinds), in_foreclosure=int(bool(kinds & set(FORECLOSURE))),
                     next_touch=None if stopped else db.local_day())
    if owner_id:
        conn.execute("UPDATE contacts SET lead_id = ? WHERE owner_id = ? AND lead_id IS NULL AND kind = 'seller'",
                     (lead, owner_id))
    return lead, True


def sync_flags(conn, apn):
    """New county records can make an existing lead sensitive or put it behind the foreclosure lock."""
    kinds = {r["type"] for r in conn.execute("SELECT DISTINCT type FROM signals WHERE apn = ?", (apn,))}
    if "probate" in kinds:
        conn.execute("UPDATE leads SET sensitive = 1 WHERE apn = ?", (apn,))
    if kinds & set(FORECLOSURE):
        conn.execute("UPDATE leads SET in_foreclosure = 1 WHERE apn = ?", (apn,))


def log_call(conn, lead_id, outcome, *, contact_id=None, summary="", pillars=None, notes=None, asking=None,
             callback=None, channel="manual_call", direction="out"):
    if outcome not in OUTCOMES:
        raise ValueError(f"unknown outcome: {outcome}")
    lead = db.one(conn, "SELECT * FROM leads WHERE id = ?", lead_id)
    today = date.fromisoformat(db.local_day())
    conv = db.insert(conn, "conversations", lead_id=lead_id, contact_id=contact_id, direction=direction, channel=channel,
                     recording_notice=0, summary=summary, outcome=outcome, at=db.iso())
    changes = {k: int(v) for k, v in (pillars or {}).items() if k in PILLARS and str(v) in "0123" and v != ""}
    kept = json.loads(lead["pillar_notes"] or "{}") | {k: v for k, v in (notes or {}).items() if v}
    changes["pillar_notes"] = json.dumps(kept)
    if asking:
        changes["asking"] = float(asking)
    if direction == "out":
        changes |= {"touches": lead["touches"] + 1, "last_touch": db.iso()}
        if not lead["first_attempt_at"]:
            changes["first_attempt_at"] = db.iso()
    status = lead["status"]
    if outcome in ("not_selling", "sold"):
        changes |= {"status": "dead" if outcome == "sold" else "working", "dead_reason": OUTCOMES[outcome]}
    elif outcome == "appointment":
        changes["status"] = "appointment"
    elif status == "new":
        changes["status"] = "working"
    changes["next_touch"] = None if outcome == "sold" else callback or next_touch(
        db.local_day(db.parse(lead["created_at"])), lead["touches"] + (direction == "out"), today)
    db.update(conn, "leads", lead_id, **changes)
    conn.execute("UPDATE call_queue SET done_at = ? WHERE lead_id = ? AND done_at IS NULL", (db.iso(), lead_id))
    if outcome == "wrong_number" and contact_id:
        db.update(conn, "contacts", contact_id, bad_number=1)
    if outcome == "stop":
        contact = db.one(conn, "SELECT phone_fp, email_fp FROM contacts WHERE id = ?", contact_id) if contact_id else None
        if contact:
            people.opt_out(conn, fingerprint=contact["phone_fp"] or contact["email_fp"], reason="asked on a call", actor="owner")
        people.stop_lead(conn, lead_id)
    return conv


def temperature(lead):
    """Two or more strong pillars means move toward a yes."""
    scores = [lead[p] or 0 for p in PILLARS]
    if sum(s == 3 for s in scores) >= 2:
        return "Hot"
    if sum(s >= 2 for s in scores) >= 2:
        return "Warm"
    return "Cold" if any(scores) else "Not qualified yet"


def missing_pillars(lead):
    return [p for p in PILLARS if not lead[p]]
