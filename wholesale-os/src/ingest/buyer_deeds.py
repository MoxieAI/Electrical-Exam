"""R11 Buyer Deed Finder. Companies that bought two or more houses here in the last 12 months."""
import json
from datetime import date, timedelta

import db
from ingest import matcher


def run(conn):
    with db.job(conn, "R11") as job:
        if not db.scalar(conn, "SELECT COUNT(*) FROM deeds"):
            raise db.NotReady("Import deed records first")
        since = (date.today() - timedelta(days=365)).isoformat()
        for r in db.all_rows(conn, "SELECT buyer_key, MIN(buyer) AS buyer, COUNT(*) AS n, MIN(price) AS low, MAX(price) AS high, "
                             "GROUP_CONCAT(DISTINCT zip) AS zips FROM deeds WHERE recorded_at >= ? GROUP BY buyer_key HAVING n >= 2", since):
            if matcher.entity_type(r["buyer"]) != "company":
                continue
            old = next((b for b in db.all_rows(conn, "SELECT * FROM buyers WHERE entity IS NOT NULL")
                        if matcher.name_key(b["entity"]) == r["buyer_key"]), None)
            if old:
                db.update(conn, "buyers", old["id"], purchases_12mo=r["n"])
            else:
                db.insert(conn, "buyers", entity=r["buyer"], purchases_12mo=r["n"], price_min=r["low"], price_max=r["high"],
                          zips=json.dumps(sorted(filter(None, (r["zips"] or "").split(",")))), closed_with_us=0, fell_through=0, grade="C")
                job["rows"] += 1
    return job
