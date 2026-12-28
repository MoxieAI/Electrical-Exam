"""R3 Code Violation Watcher. City of Las Vegas open data.

The city's column names could not be checked while this was built, so the loader reads them from the
service itself, matches them, and stops with a clear message if it cannot tell which column is which.
"""
import re
from datetime import datetime, timezone

import httpx

import config
import db
from ingest import matcher

WANTED = {"apn": r"apn|parcel", "address": r"address|location|situs", "status": r"status",
          "ref": r"case.?(no|num|id)|violation.?(no|num|id)|record.?(no|id)", "date": r"(open|record|creat|report|issue|violation|case).*date|date"}


def match_fields(names, override=None):
    found = dict(override or {})
    for want, pattern in WANTED.items():
        if want not in found:
            hits = [n for n in names if re.search(pattern, n, re.I)]
            if hits:
                found[want] = min(hits, key=len)
    if "apn" not in found and "address" not in found:
        raise db.NotReady("Could not find a parcel or address column in the city data. Columns are: " + ", ".join(names)
                          + ". Set code_violations.fields in settings.yaml.")
    return found


def _get(client, url, **params):
    reply = client.get(url, params={"f": "json", **params})
    reply.raise_for_status()
    body = reply.json()
    if "error" in body:
        raise RuntimeError(f"City data service said: {body['error'].get('message')}")
    return body


def run(conn, client=None):
    s = config.settings()["code_violations"]
    client = client or httpx.Client(timeout=30)
    with db.job(conn, "R3") as job:
        meta = _get(client, s["service"])
        fields = match_fields([f["name"] for f in meta["fields"]], s["fields"])
        edited = (meta.get("editingInfo") or {}).get("lastEditDate")
        age = (db.now() - datetime.fromtimestamp(edited / 1000, timezone.utc)).days if edited else None
        page, size = 0, min(meta.get("maxRecordCount") or 1000, 2000)
        while True:
            body = _get(client, s["service"] + "/query", where="1=1", outFields=",".join(sorted(set(fields.values()))),
                        returnGeometry="false", resultOffset=page * size, resultRecordCount=size,
                        orderByFields=meta.get("objectIdField", "OBJECTID"))
            for feature in body.get("features", []):
                job["rows"] += _save(conn, feature["attributes"], fields)
            page += 1
            if not body.get("exceededTransferLimit") or page > 500:
                break
        if age is None:
            job["note"] = "The city does not say when this was last updated."
        elif age > s["stale_after_days"]:
            job["note"] = f"Stale: the city last updated this {age} days ago."
    return job


def _save(conn, row, fields):
    get = lambda name: row.get(fields.get(name)) if fields.get(name) else None      # noqa: E731
    if re.search(r"clos|resolv|complied|void", str(get("status") or ""), re.I):
        return 0
    if not matcher.clean_apn(get("apn")) and not get("address"):
        return 0
    apn = matcher.save_property(conn, get("apn"), get("address"))
    when = get("date")
    if isinstance(when, (int, float)):
        when = datetime.fromtimestamp(when / 1000, timezone.utc).date().isoformat()
    ref = get("ref") or f"{apn}:{when}"
    return matcher.add_signal(conn, apn, "code_violation", "City of Las Vegas", ref, when)
