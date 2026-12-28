"""R1 Orchestrator and the clock. One process runs every worker at its hour."""
import json
from datetime import datetime, time, timedelta

import db
import thinkers
from analysis import call_queue, score_leads, zip_calibrator
from dispo import deals
from ingest import buyer_deeds, code_violations, matcher, stale_listings
from outreach import mail_batch, send
from reports import kpi, upkeep

MORNING = [("Backup", upkeep.backup_run), ("Code violations", code_violations.run), ("Stale listings", stale_listings.run),
           ("Match owners", matcher.run), ("Score leads", score_leads.run), ("Call list", call_queue.run)]


def morning(conn):
    """Runs in order. A missing key is skipped and noted. A real failure stops the run and alerts you."""
    with db.job(conn, "R1") as job:
        waiting = []
        for name, step in MORNING:
            try:
                result = step(conn)
            except Exception as problem:
                send.alert_owner(conn, f"Morning run stopped at '{name}': {problem}", "/panel")
                conn.commit()
                raise
            if result["status"] == "waiting":
                waiting.append(name)
            job["rows"] += 1
        job["note"] = f"Waiting on setup: {', '.join(waiting)}" if waiting else None
    return job


def weekly_review(conn):
    """T14 reads the week and picks one change."""
    try:
        words = thinkers.think(conn, "weekly-strategist", {"last_7_days": kpi.numbers(conn, 7), "last_30_days": kpi.numbers(conn, 30),
                                                            "by_channel": kpi.by_channel(conn)})
    except db.NotReady:
        return
    db.set_fact(conn, "weekly_change", json.dumps(words))
    send.alert_owner(conn, f"One change this week: {words['one_change']}", "/numbers")
    conn.commit()


# (name, when, job). when = (weekday or None, day of month or None, hour or None for every hour)
SCHEDULE = [
    ("deadlines", (None, None, None), deals.deadline_run),
    ("morning", (None, None, 5), morning),
    ("drafts", (None, None, 15), thinkers.draft_followups),
    ("queue", (None, None, 16), call_queue.run),
    ("numbers", (None, None, 18), kpi.run),
    ("costs", (None, None, 23), upkeep.cost_run),
    ("mail", (6, None, 8), mail_batch.build),
    ("weekly review", (6, None, 9), weekly_review),
    ("buyers", (None, 1, 6), buyer_deeds.run),
    ("zip numbers", (None, 1, 7), zip_calibrator.run),
]


def last_slot(when, now):
    """The most recent moment this job should have started, in local time."""
    weekday, monthday, hour = when
    if hour is None:
        return now.replace(minute=0, second=0, microsecond=0)
    slot = datetime.combine(now.date(), time(hour), now.tzinfo)
    while slot > now or (weekday is not None and slot.weekday() != weekday) or (monthday and slot.day != monthday):
        slot = datetime.combine(slot.date() - timedelta(days=1), time(hour), now.tzinfo)
    return slot


def tick(conn, now=None, schedule=None):
    """Run whatever is due. After downtime each job runs once, not once per missed day."""
    now, ran = (now or db.now()).astimezone(db.local_tz()), []
    for name, when, step in schedule or SCHEDULE:
        key, slot = f"slot:{name}", last_slot(when, now)
        last = db.parse(db.get_fact(conn, key))
        if last and last >= slot:
            continue
        db.set_fact(conn, key, db.iso(slot))
        conn.commit()
        if not last and started_late(slot, now):         # first start: do not fire yesterday's jobs
            continue
        try:
            step(conn)
        except Exception as problem:                 # noqa: BLE001 - logged in job_runs; one job must not stop the rest
            conn.rollback()
            if name != "morning":
                send.alert_owner(conn, f"'{name}' failed: {problem}", "/panel")
        conn.commit()
        ran.append(name)
    return ran


def started_late(slot, now):
    return now - slot > timedelta(hours=1)
