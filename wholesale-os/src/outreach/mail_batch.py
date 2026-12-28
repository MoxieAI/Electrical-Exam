"""R17 Mail Batcher. Builds the week's letters, skips returns and opt-outs, waits for your approval."""
import re
import secrets
from collections import Counter

import config
import db
from outreach import send
from outreach.lists import to_csv

LETTERS = config.ROOT / "templates/letters"


def letters():
    return sorted(p.stem for p in LETTERS.glob("*.txt"))


def render(letter, owner_name, address, code):
    if letter not in letters():
        raise ValueError(f"no letter called {letter}")
    b = config.brand()
    values = {"owner": owner_name.title() if owner_name.isupper() else owner_name, "address": address, "code": code,
              "company": b["company"], "caller": b["caller_name"], "phone": b["phone"], "return_address": b["mailing_address"]}
    text = (LETTERS / f"{letter}.txt").read_text()
    missing = sorted({k for k in re.findall(r"\{(\w+)\}", text) if not values.get(k)})
    if missing:
        raise db.NotReady("Set these in config/settings.yaml before mailing: " + ", ".join(missing))
    return re.sub(r"\{(\w+)\}", lambda m: str(values[m.group(1)]), text)


def build(conn, letter="plain", limit=None):
    """One letter per owner, at most every four weeks, strongest stacks first."""
    caps = config.settings()["caps"]
    with db.job(conn, "R17") as job:
        week = db.scalar(conn, "SELECT COALESCE(SUM(pieces), 0) FROM mail_batches WHERE status IN ('approved', 'exported') "
                         "AND approved_at >= datetime('now', '-7 days')")
        room = max(0, min(limit or 10 ** 6, caps["mail_pieces_per_week"] - week))
        rows = db.all_rows(conn, """
            SELECT o.id AS owner_id, o.name, l.id AS lead_id, p.address, MAX(COALESCE(s.points, 0)) AS points
            FROM leads l JOIN owners o ON o.id = l.owner_id JOIN properties p ON p.apn = l.apn LEFT JOIN scores s ON s.apn = l.apn
            WHERE l.status IN ('new', 'working') AND l.sensitive = ? AND p.address IS NOT NULL
              AND l.channel NOT IN ('stale_listing', 'agent')
              AND NOT EXISTS (SELECT 1 FROM mail_pieces m JOIN mail_batches b ON b.id = m.batch_id
                              WHERE m.owner_id = o.id AND b.status != 'cancelled' AND b.created_at > datetime('now', '-28 days'))
            GROUP BY o.id ORDER BY points DESC, o.id""", int(letter == "probate"))
        batch, held = db.insert(conn, "mail_batches", letter=letter, pieces=0, est_cost=0, status="draft", created_at=db.iso()), Counter()
        for r in rows:
            if job["rows"] >= room:
                break
            ok, why = send.check(conn, "mail", lead_id=r["lead_id"], owner_id=r["owner_id"], approved_by="batch", log=False)
            if not ok:
                held.update(why)
                continue
            db.insert(conn, "mail_pieces", batch_id=batch, owner_id=r["owner_id"], lead_id=r["lead_id"], code=secrets.token_hex(3).upper())
            job["rows"] += 1
        if not job["rows"]:
            raise db.NotReady("Nothing to mail" + (f": {held.most_common(1)[0][0]}" if held else " right now"))
        db.update(conn, "mail_batches", batch, pieces=job["rows"], est_cost=round(job["rows"] * caps["mail_usd_per_piece"], 2))
        job["note"] = "; ".join(f"{n} held back: {why}" for why, n in held.most_common(3)) or None
        job["batch"] = batch
    return job


def approve(conn, batch_id, approver):
    """The gate runs again on every piece at approval. Only a live system produces a mailing file."""
    batch = db.one(conn, "SELECT * FROM mail_batches WHERE id = ? AND status = 'draft'", batch_id)
    if not batch:
        return "skipped", 0
    good = 0
    for p in db.all_rows(conn, "SELECT * FROM mail_pieces WHERE batch_id = ?", batch_id):
        ok, _ = send.check(conn, "mail", lead_id=p["lead_id"], owner_id=p["owner_id"], approved_by=approver)
        if ok:
            good += 1
        else:
            conn.execute("DELETE FROM mail_pieces WHERE batch_id = ? AND owner_id = ?", (batch_id, p["owner_id"]))
    cost = round(good * config.settings()["caps"]["mail_usd_per_piece"], 2)
    status = "dry_run" if config.dry_run() else "approved"
    db.update(conn, "mail_batches", batch_id, status=status, pieces=good, est_cost=cost, approved_by=approver, approved_at=db.iso())
    if status == "approved":
        db.insert(conn, "spend", channel="mail", amount=cost, spent_at=db.local_day(), note=f"batch {batch_id} (estimate)", ref=f"mail:{batch_id}")
    conn.commit()
    return status, good


def export(conn, batch_id):
    batch = db.one(conn, "SELECT * FROM mail_batches WHERE id = ? AND status IN ('approved', 'exported')", batch_id)
    if not batch:
        raise db.NotReady("Only an approved batch can be exported, and nothing is approved while dry run is on")
    rows = db.all_rows(conn, "SELECT m.code, m.lead_id, o.name, o.mailing_address, p.address FROM mail_pieces m JOIN owners o ON o.id = m.owner_id "
                       "JOIN leads l ON l.id = m.lead_id JOIN properties p ON p.apn = l.apn WHERE m.batch_id = ?", batch_id)
    out = [{**dict(r), "letter": render(batch["letter"], r["name"], r["address"], r["code"])} for r in rows]
    db.update(conn, "mail_batches", batch_id, status="exported", exported_at=db.iso())
    conn.commit()
    return to_csv(["code", "name", "mailing_address", "address", "letter"], out)


def returned(conn, code):
    """A letter came back. Never mail that owner again at that address."""
    piece = db.one(conn, "SELECT * FROM mail_pieces WHERE code = ?", code.strip().upper())
    if not piece:
        return False
    conn.execute("UPDATE mail_pieces SET returned_at = ? WHERE code = ?", (db.iso(), piece["code"]))
    db.update(conn, "owners", piece["owner_id"], mail_returned_at=db.iso())
    conn.commit()
    return True
