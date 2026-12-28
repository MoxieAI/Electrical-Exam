"""R16 Call Queue Builder. Tonight's calls: people who contacted you, then follow-ups, then new leads."""
import textwrap
from collections import Counter
from datetime import datetime, time, timedelta

import config
import db
import leads
from outreach import send

INBOUND = ("website", "inbound_call", "inbound_text", "referral")


def _candidates(conn, today):
    marks = ",".join("?" * len(leads.OPEN))
    return db.all_rows(conn, f"""
        SELECT l.*, COALESCE(s.points, 0) AS points,
          (SELECT direction FROM conversations c WHERE c.lead_id = l.id AND c.direction IN ('in', 'out') ORDER BY c.id DESC LIMIT 1) AS last_way
        FROM leads l LEFT JOIN scores s ON s.apn = l.apn
        WHERE l.status IN ({marks}) AND l.do_not_contact = 0 AND l.next_touch IS NOT NULL AND l.next_touch <= ?""",
                       *leads.OPEN, today)


def _waiting_on_you(lead):
    return lead["last_way"] == "in" or (lead["channel"] in INBOUND and not lead["touches"])


def _order(lead):
    group = 0 if _waiting_on_you(lead) else 1 if lead["touches"] else 2
    strength = sum(lead[p] or 0 for p in leads.PILLARS)
    return (group, -strength, -lead["points"], lead["next_touch"], lead["id"])


def reason(conn, lead):
    if _waiting_on_you(lead):
        return "They contacted you. Call this one first."
    if lead["touches"]:
        last = db.scalar(conn, "SELECT summary FROM conversations WHERE lead_id = ? AND summary != '' ORDER BY id DESC", lead["id"])
        return f"Follow-up {lead['touches'] + 1}" + (f". Last time: {textwrap.shorten(last, 110, placeholder='...')}" if last else "")
    if lead["channel"] in ("stale_listing", "agent"):
        cut = db.one(conn, "SELECT days_on_market, price_cuts FROM listings WHERE apn = ?", lead["apn"])
        return f"Listed {cut['days_on_market']} days, {cut['price_cuts']} price cuts" if cut else "First call to the agent"
    return f"New lead, {lead['points']} points" if lead["points"] else "New lead"


def callable_contact(conn, lead, when):
    """The first number the gate would allow at calling time, or the reason there is none."""
    rows = db.all_rows(conn, "SELECT id FROM contacts WHERE lead_id = ? AND phone_enc IS NOT NULL ORDER BY bad_number, "
                       "inquiry_at IS NULL, id", lead["id"])
    why = ["no phone number yet"]
    for r in rows:
        ok, why = send.check(conn, "manual_call", contact_id=r["id"], lead_id=lead["id"], approved_by="queue", now=when, log=False)
        if ok:
            return r["id"], []
    return None, why


def calling_time(now):
    """When you will be dialing: 5 p.m., or right now if it is already evening, or tomorrow at 5 if it is too late tonight."""
    five = datetime.combine(now.date(), time(17), now.tzinfo)
    return five if now <= five else now if now.hour < 20 else five + timedelta(days=1)


def build(conn):
    """The gate runs here for the time you will be dialing, and again on every tap."""
    day, when = db.local_day(), calling_time(db.now().astimezone(db.local_tz()))
    size, held = config.settings()["nightly_call_queue"], Counter()
    conn.execute("DELETE FROM call_queue WHERE day = ? AND done_at IS NULL", (day,))
    done = db.scalar(conn, "SELECT COUNT(*) FROM call_queue WHERE day = ?", day)
    rank = done
    for lead in sorted(_candidates(conn, day), key=_order):
        if rank >= size:
            break
        contact, blocked = callable_contact(conn, lead, when)
        if not contact:
            held.update(blocked)
            continue
        added = conn.execute("INSERT OR IGNORE INTO call_queue (day, rank, lead_id, contact_id, why) VALUES (?,?,?,?,?)",
                             (day, rank + 1, lead["id"], contact, reason(conn, lead))).rowcount
        rank += added
    return rank - done, held


def run(conn):
    with db.job(conn, "R16") as job:
        job["rows"], held = build(conn)
        job["note"] = "; ".join(f"{n} held back: {why}" for why, n in held.most_common(4)) or None
    return job
