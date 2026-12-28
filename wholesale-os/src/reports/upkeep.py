"""R26 Data Quality and Backup, R27 Cost Meter."""
import sqlite3
import tempfile
from pathlib import Path

import config
import db
import vault

KEEP = 14


def ai_spent_today(conn):
    return db.scalar(conn, "SELECT COALESCE(SUM(cost_usd), 0) FROM job_runs WHERE worker LIKE 'T%' AND started_at >= ?",
                     db.iso(db.parse(db.local_day()).replace(tzinfo=db.local_tz())))


def ai_allowed(conn):
    caps = config.settings()["caps"]
    return ai_spent_today(conn) + caps["ai_usd_per_run"] <= caps["ai_usd_per_day"]


def cost_run(conn):
    with db.job(conn, "R27") as job:
        spent = ai_spent_today(conn)
        ref = f"ai:{db.local_day()}"
        conn.execute("DELETE FROM spend WHERE ref = ?", (ref,))
        if spent:
            db.insert(conn, "spend", channel="ai", amount=round(spent, 4), spent_at=db.local_day(), note="Claude thinkers", ref=ref)
        job["rows"], job["note"] = 1, f"${spent:.2f} on AI today, cap ${config.settings()['caps']['ai_usd_per_day']}"
    return job


def quality(conn):
    """Things that would quietly waste a call or a stamp."""
    return {
        "Leads with no owner on file": db.scalar(conn, "SELECT COUNT(*) FROM leads WHERE owner_id IS NULL AND channel NOT IN "
                                                 "('stale_listing','agent') AND status IN ('new','working')"),
        "Leads with no phone number": db.scalar(conn, "SELECT COUNT(*) FROM leads l WHERE status IN ('new','working') AND NOT EXISTS "
                                                "(SELECT 1 FROM contacts c WHERE c.lead_id = l.id AND c.phone_enc IS NOT NULL AND c.bad_number = 0)"),
        "Seller numbers needing a DNC scrub": db.scalar(conn, "SELECT COUNT(*) FROM contacts WHERE kind = 'seller' AND phone_enc IS NOT NULL AND opted_out_at IS NULL "
                                                        "AND inquiry_at IS NULL AND (scrubbed_at IS NULL OR scrubbed_at < datetime('now','-30 days'))"),
        "Houses still missing a parcel number": db.scalar(conn, "SELECT COUNT(*) FROM properties WHERE apn LIKE 'TMP-%'"),
    }


def backup(conn, folder=None):
    folder = Path(folder or config.db_path().parent / "backups")
    folder.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=folder) as tmp:
        copy = Path(tmp) / "copy.db"
        target = sqlite3.connect(copy)
        conn.backup(target)
        target.close()
        out = folder / f"{db.local_day()}.db.locked"
        out.write_bytes(vault.lock_bytes(copy.read_bytes()))
    for old in sorted(folder.glob("*.db.locked"))[:-KEEP]:
        old.unlink()
    return out


def restore(file, to):
    if Path(to).exists():
        raise FileExistsError(f"{to} already exists. Move it first.")
    Path(to).write_bytes(vault.unlock_bytes(Path(file).read_bytes()))


def backup_run(conn):
    with db.job(conn, "R26") as job:
        conn.commit()
        if db.scalar(conn, "PRAGMA quick_check") != "ok":
            raise RuntimeError("The database failed its health check. Restore the last backup.")
        backup(conn)
        conn.execute("DELETE FROM sessions WHERE expires_at < ?", (db.iso(),))
        job["rows"], job["note"] = 1, "; ".join(f"{k}: {v}" for k, v in quality(conn).items() if v) or None
    return job
