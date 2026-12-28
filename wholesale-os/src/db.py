"""SQLite helpers: connect, migrate, audit, and the job log every worker writes to."""
import json
import sqlite3
from contextlib import contextmanager
from datetime import datetime, timezone
from zoneinfo import ZoneInfo

import config


def now():
    return datetime.now(timezone.utc)


def iso(moment=None):
    return (moment or now()).astimezone(timezone.utc).isoformat(timespec="seconds")


def parse(text):
    """ISO text to an aware datetime. Bare dates mean midnight UTC."""
    if not text:
        return None
    moment = datetime.fromisoformat(text)
    return moment if moment.tzinfo else moment.replace(tzinfo=timezone.utc)


def local_tz():
    return ZoneInfo(config.settings()["market"]["tz"])


def local_day(moment=None):
    return (moment or now()).astimezone(local_tz()).date().isoformat()


def connect(path=None):
    path = path or config.db_path()
    if str(path) != ":memory:":
        path.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(path, timeout=15, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    conn.execute("PRAGMA journal_mode = WAL")
    migrate(conn)
    return conn


def migrate(conn):
    files = [config.ROOT / "db/schema.sql", *sorted((config.ROOT / "db/migrations").glob("*.sql"))]
    done = conn.execute("PRAGMA user_version").fetchone()[0]
    for number, file in enumerate(files[done:], done + 1):
        conn.executescript(f"BEGIN;\n{file.read_text()}\nPRAGMA user_version = {number};\nCOMMIT;")


def one(conn, sql, *args):
    return conn.execute(sql, args).fetchone()


def all_rows(conn, sql, *args):
    return conn.execute(sql, args).fetchall()


def scalar(conn, sql, *args):
    row = conn.execute(sql, args).fetchone()
    return row[0] if row else None


def insert(conn, table, **values):
    cols = ", ".join(values)
    marks = ", ".join("?" * len(values))
    return conn.execute(f"INSERT INTO {table} ({cols}) VALUES ({marks})", tuple(values.values())).lastrowid


def update(conn, table, row_id, key="id", **values):
    sets = ", ".join(f"{c} = ?" for c in values)
    conn.execute(f"UPDATE {table} SET {sets} WHERE {key} = ?", (*values.values(), row_id))


def audit(conn, actor, action, target, allowed=True, reasons=()):
    insert(conn, "audit_log", at=iso(), actor=actor, action=action, target=str(target),
           allowed=int(allowed), reasons=json.dumps(list(reasons)))


def get_fact(conn, key, default=None):
    return scalar(conn, "SELECT value FROM facts WHERE key = ?", key) or default


def set_fact(conn, key, value):
    conn.execute("INSERT INTO facts VALUES (?, ?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value, "
                 "updated_at = excluded.updated_at", (key, str(value), iso()))


class NotReady(Exception):
    """A worker is missing a key, a file or a setting. Logged as 'waiting', not as a failure."""


@contextmanager
def job(conn, worker):
    """Records what a worker did. Set run['rows'] and run['cost'] inside the block."""
    run = {"rows": 0, "cost": 0.0, "note": None}
    row = insert(conn, "job_runs", worker=worker, started_at=iso(), status="running", rows=0, cost_usd=0)
    conn.commit()
    try:
        yield run
        status, error = "ok", run["note"]
    except NotReady as gap:
        conn.rollback()
        status, error = "waiting", str(gap)
    except Exception as problem:
        conn.rollback()
        update(conn, "job_runs", row, ended_at=iso(), status="failed", error=f"{type(problem).__name__}: {problem}")
        conn.commit()
        raise
    run["status"], run["note"] = status, error
    update(conn, "job_runs", row, ended_at=iso(), status=status, rows=run["rows"], cost_usd=run["cost"], error=error)
    conn.commit()
