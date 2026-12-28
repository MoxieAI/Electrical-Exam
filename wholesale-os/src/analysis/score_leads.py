"""R13 Stack Scorer. Adds up distress facts per house and opens leads for the strongest stacks."""
import json
from datetime import date

import config
import db
import leads
from scorer import grade, score


def signals_for(conn, apn):
    kinds = {r["type"] for r in conn.execute("SELECT DISTINCT type FROM signals WHERE apn = ?", (apn,))}
    row = db.one(conn, "SELECT o.out_of_state, o.mail_key, p.address_key, w.since FROM properties p "
                 "LEFT JOIN ownership w ON w.apn = p.apn LEFT JOIN owners o ON o.id = w.owner_id WHERE p.apn = ?", apn)
    if row["out_of_state"]:
        kinds.add("out_of_state")
    elif row["mail_key"] and row["address_key"] and row["mail_key"] != row["address_key"]:
        kinds.add("absentee")
    if row["since"] and (date.today() - date.fromisoformat(row["since"][:10])).days >= 15 * 365.25:
        kinds.add("owned_15y")
    return kinds


def score_one(conn, apn):
    kinds = signals_for(conn, apn)
    points = score(kinds)
    fee = db.scalar(conn, "SELECT projected_fee FROM leads WHERE apn = ? AND projected_fee IS NOT NULL ORDER BY id DESC", apn)
    conn.execute("DELETE FROM scores WHERE apn = ?", (apn,))
    db.insert(conn, "scores", apn=apn, points=points, grade=grade(points, fee), reasons=json.dumps(sorted(kinds)), scored_at=db.iso())
    leads.sync_flags(conn, apn)
    return points


def run(conn):
    with db.job(conn, "R13") as job:
        floor, opened = config.settings()["auto_open_points"], 0
        for r in db.all_rows(conn, "SELECT DISTINCT apn FROM signals"):
            points = score_one(conn, r["apn"])
            job["rows"] += 1
            if points >= floor and not db.one(conn, "SELECT 1 FROM leads WHERE apn = ?", r["apn"]):
                leads.open_lead(conn, r["apn"], "list")
                opened += 1
        job["note"] = f"{opened} new leads opened"
    return job
