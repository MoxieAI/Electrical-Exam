"""R24 KPI Reporter. Conversations, offers, contracts and cost per contract, by channel."""
import json
from datetime import timedelta
from statistics import mean, median

import config
import db
import leads
from outreach import send


def _count(conn, sql, since):
    return db.scalar(conn, sql, since) or 0


def numbers(conn, days=30):
    since = db.iso(db.now() - timedelta(days=days))
    marks = ",".join(f"'{o}'" for o in leads.CONVERSATIONS)
    closed = db.all_rows(conn, "SELECT * FROM deals WHERE status = 'closed' AND closed_at >= ?", since[:10])
    ended = len(closed) + _count(conn, "SELECT COUNT(*) FROM deals WHERE status = 'fell_through' AND closed_at >= ?", since[:10])
    waits = [(db.parse(r["first_attempt_at"]) - db.parse(r["created_at"])).total_seconds() / 60 for r in db.all_rows(
        conn, "SELECT created_at, first_attempt_at FROM leads WHERE first_attempt_at IS NOT NULL AND created_at >= ? "
        "AND channel IN ('website', 'inbound_call', 'inbound_text')", since)]
    contracts = _count(conn, "SELECT COUNT(*) FROM deals WHERE signed_at >= ?", since[:10])
    spent = _count(conn, "SELECT SUM(amount) FROM spend WHERE spent_at >= ?", since[:10])
    return {
        "leads": _count(conn, "SELECT COUNT(*) FROM leads WHERE created_at >= ?", since),
        "dials": _count(conn, "SELECT COUNT(*) FROM conversations WHERE direction = 'out' AND channel = 'manual_call' AND at >= ?", since),
        "conversations": _count(conn, f"SELECT COUNT(*) FROM conversations WHERE outcome IN ({marks}) AND at >= ?", since),
        "offers": _count(conn, "SELECT COUNT(*) FROM offers WHERE sent_at >= ?", since),
        "contracts": contracts, "closings": len(closed), "spend": spent, "revenue": sum(d["fee"] or 0 for d in closed),
        "avg_fee": mean(d["fee"] or 0 for d in closed) if closed else None,
        "cost_per_contract": spent / contracts if contracts else None,
        "cost_per_closing": spent / len(closed) if closed else None,
        "fallout": (ended - len(closed)) / ended if ended else None,
        "days_to_close": mean((db.parse(d["closed_at"]) - db.parse(d["signed_at"])).days for d in closed) if closed else None,
        "minutes_to_first_attempt": median(waits) if waits else None,
    }


def by_channel(conn, days=180):
    """Judge a channel over six months, not six weeks."""
    since = db.iso(db.now() - timedelta(days=days))
    rows = []
    for key, name in leads.CHANNELS.items():
        got = {"channel": name,
               "leads": db.scalar(conn, "SELECT COUNT(*) FROM leads WHERE channel = ? AND created_at >= ?", key, since),
               "contracts": db.scalar(conn, "SELECT COUNT(*) FROM deals d JOIN leads l ON l.id = d.lead_id WHERE l.channel = ? AND d.signed_at >= ?", key, since[:10]),
               "closings": db.scalar(conn, "SELECT COUNT(*) FROM deals d JOIN leads l ON l.id = d.lead_id WHERE l.channel = ? AND d.status = 'closed' AND d.closed_at >= ?", key, since[:10]),
               "revenue": db.scalar(conn, "SELECT COALESCE(SUM(d.fee), 0) FROM deals d JOIN leads l ON l.id = d.lead_id WHERE l.channel = ? AND d.status = 'closed' AND d.closed_at >= ?", key, since[:10]),
               "spend": db.scalar(conn, "SELECT COALESCE(SUM(amount), 0) FROM spend WHERE channel = ? AND spent_at >= ?", key, since[:10])}
        got["cost_per_contract"] = got["spend"] / got["contracts"] if got["contracts"] else None
        if got["leads"] or got["spend"] or got["contracts"]:
            rows.append(got)
    return sorted(rows, key=lambda r: (-r["contracts"], -r["leads"]))


def today(conn):
    start = db.local_day()
    midnight = db.iso(db.parse(start).replace(tzinfo=db.local_tz()))
    marks = ",".join(f"'{o}'" for o in leads.CONVERSATIONS)
    return {"conversations": _count(conn, f"SELECT COUNT(*) FROM conversations WHERE outcome IN ({marks}) AND at >= ?", midnight),
            "dials": _count(conn, "SELECT COUNT(*) FROM conversations WHERE direction = 'out' AND channel = 'manual_call' AND at >= ?", midnight),
            "offers": _count(conn, "SELECT COUNT(*) FROM offers WHERE sent_at >= ?", midnight)}


def run(conn):
    with db.job(conn, "R24") as job:
        day, week = today(conn), numbers(conn, 7)
        db.set_fact(conn, f"kpi:{db.local_day()}", json.dumps(week))
        send.alert_owner(conn, f"Today: {day['conversations']} conversations, {day['offers']} offers. This week: {week['conversations']} and "
                         f"{week['offers']} of {config.settings()['goals']['offers_per_week']}.", "/numbers")
        job["rows"] = 1
    return job
