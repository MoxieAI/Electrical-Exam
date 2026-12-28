"""R9 Driving Import. A neglected house, a photo and a note, saved from your phone in seconds."""
import secrets

import config
import db
import leads
from analysis import score_leads
from ingest import matcher

KINDS = {b"\xff\xd8\xff": "jpg", b"\x89PNG": "png", b"RIFF": "webp"}
LIMIT = 15 * 1024 * 1024


def save_photo(data):
    """Only real images, stored under a random name in the private data folder."""
    if not data:
        return None
    if len(data) > LIMIT:
        raise ValueError("That photo is over 15 MB.")
    kind = next((ext for magic, ext in KINDS.items() if data.startswith(magic)), None)
    if not kind:
        raise ValueError("That file is not a JPG, PNG or WebP photo.")
    folder = config.db_path().parent / "photos"
    folder.mkdir(parents=True, exist_ok=True)
    name = f"{secrets.token_hex(12)}.{kind}"
    (folder / name).write_bytes(data)
    return name


def save(conn, address, zip=None, note="", photo=None, lat=None, lng=None, vacant=False, worst=False):
    with db.job(conn, "R9") as job:
        apn = matcher.save_property(conn, address=address, zip=zip, city="Las Vegas", lat=lat, lng=lng, photo=save_photo(photo))
        day = db.local_day()
        if vacant:
            matcher.add_signal(conn, apn, "vacant", "Seen while driving", day, day)
        if worst:
            matcher.add_signal(conn, apn, "worst_on_street", "Seen while driving", day, day)
        lead, new = leads.open_lead(conn, apn, "driving")
        if note:
            db.insert(conn, "conversations", lead_id=lead, direction="note", channel="note", summary=note, at=db.iso())
        score_leads.score_one(conn, apn)
        job["rows"] = 1
    return lead, new
