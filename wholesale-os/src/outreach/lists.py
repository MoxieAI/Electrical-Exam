"""R14 Skip Trace Runner and the DNC scrub. Both work by file, so any vendor will do.

Export a list, run it through your vendor, import what comes back.
"""
import csv
import io

import config
import db
import people
import vault
from ingest import tables


def trace_batch(conn):
    """Best leads with no phone number, inside today's spending cap."""
    caps = config.settings()["caps"]
    spent = db.scalar(conn, "SELECT COALESCE(SUM(amount), 0) FROM spend WHERE channel = 'skip_trace' AND spent_at = ?", db.local_day())
    room = int(max(0, caps["skip_trace_usd_per_day"] - spent) / caps["skip_trace_usd_per_hit"] + 1e-9)
    return db.all_rows(conn, """
        SELECT l.id AS lead_id, o.name AS owner, o.mailing_address, o.mail_state, p.address, p.city, p.state, p.zip, p.apn
        FROM leads l JOIN properties p ON p.apn = l.apn JOIN owners o ON o.id = l.owner_id LEFT JOIN scores s ON s.apn = l.apn
        WHERE l.status IN ('new', 'working') AND l.do_not_contact = 0 AND (l.in_foreclosure = 0 OR l.nrs645f_reviewed = 1)
          AND NOT EXISTS (SELECT 1 FROM contacts c WHERE c.lead_id = l.id AND c.phone_enc IS NOT NULL AND c.bad_number = 0)
          AND NOT EXISTS (SELECT 1 FROM facts f WHERE f.key = 'traced:' || l.id)
        ORDER BY COALESCE(s.points, 0) DESC, l.id LIMIT ?""", room)


def export_trace(conn):
    rows = trace_batch(conn)
    with db.job(conn, "R14") as job:
        if not rows:
            raise db.NotReady("No leads need a phone number, or today's cap is used up")
        cost = round(len(rows) * config.settings()["caps"]["skip_trace_usd_per_hit"], 2)
        db.insert(conn, "spend", channel="skip_trace", amount=cost, spent_at=db.local_day(), note=f"{len(rows)} records (estimate)")
        for r in rows:
            db.set_fact(conn, f"traced:{r['lead_id']}", db.local_day())
        job["rows"], job["cost"] = len(rows), cost
    return to_csv(["lead_id", "owner", "mailing_address", "mail_state", "address", "city", "state", "zip", "apn"], rows)


def import_trace(conn, data):
    rows = tables.read(data)
    tables.need(rows, "lead_id", "phone|email")
    added = 0
    for r in rows:
        lead = db.one(conn, "SELECT l.id, l.owner_id, o.mail_state FROM leads l LEFT JOIN owners o ON o.id = l.owner_id WHERE l.id = ?", tables.whole(r.get("lead_id")))
        if not lead:
            continue
        for field in ("phone", "phone2", "phone3"):
            if r.get(field):
                added += bool(people.add_contact(conn, name=r.get("owner"), phone=r[field], email=r.get("email") if field == "phone" else None,
                                                 lead_id=lead["id"], owner_id=lead["owner_id"], source="skip trace", state=lead["mail_state"]))
    conn.commit()
    return {"rows": added, "status": "ok", "note": "Run the DNC scrub before calling these."}


def export_scrub(conn):
    """Every seller number whose scrub is missing or will expire within a week."""
    rows = db.all_rows(conn, "SELECT DISTINCT phone_fp, phone_enc FROM contacts WHERE phone_enc IS NOT NULL AND kind != 'agent' "
                       "AND opted_out_at IS NULL AND (scrubbed_at IS NULL OR scrubbed_at < datetime('now', '-23 days'))")
    phones = {vault.unlock(r["phone_enc"]) for r in rows}
    return to_csv(["phone", "national_dnc", "litigator"], [{"phone": p} for p in sorted(phones)])


def import_scrub(conn, data):
    """Only a plain "no" in both columns clears a number. Blank or unclear answers leave it unscrubbed, so it can't be called."""
    rows = tables.read(data)
    tables.need(rows, "phone")
    if not {"national_dnc", "litigator"} <= rows.fields:
        raise ValueError("A scrub file needs both a DNC column and a litigator column.")
    updated = unclear = 0
    for r in rows:
        dnc, litigator = tables.answer(r.get("national_dnc")), tables.answer(r.get("litigator"))
        print_of = vault.fingerprint(vault.clean_phone(r.get("phone") or "") or "")
        if dnc or litigator:                              # a yes counts even if the other answer is missing
            conn.execute("UPDATE contacts SET national_dnc = MAX(COALESCE(national_dnc, 0), ?), litigator = MAX(COALESCE(litigator, 0), ?) WHERE phone_fp = ?",
                         (int(bool(dnc)), int(bool(litigator)), print_of))
        if dnc is None or litigator is None:
            unclear += 1
            continue
        updated += conn.execute("UPDATE contacts SET national_dnc = ?, litigator = ?, scrubbed_at = ? WHERE phone_fp = ?",
                                (int(dnc), int(litigator), db.iso(), print_of)).rowcount
    if unclear and not updated:
        raise ValueError(f"None of the {unclear} rows had a clear yes or no in both columns. Was this file run through the scrub yet?")
    db.audit(conn, "owner", "dnc_scrub", f"{updated} contacts, {unclear} unclear")
    conn.commit()
    return {"rows": updated, "status": "ok", "note": f"{unclear} rows had no clear answer and still can't be called." if unclear else None}


def to_csv(fields, rows):
    out = io.StringIO()
    writer = csv.writer(out)
    writer.writerow(fields)
    for r in rows:
        row = dict(r)
        writer.writerow([_safe(row.get(f)) for f in fields])
    return out.getvalue()


def _safe(value):
    """County names are untrusted text. A leading = or + would run as a formula in Excel."""
    text = "" if value is None else str(value)
    return "'" + text if text[:1] in ("=", "+", "-", "@") else text
