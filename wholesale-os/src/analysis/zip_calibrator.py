"""R25 Zip Calibrator. What local flippers really paid, from recorded deeds."""
from datetime import date
from statistics import median

import config
import db
from analysis.repairs import LEVELS


def find_flips(conn):
    """Pair a purchase with the next sale of the same parcel."""
    longest, found = config.settings()["calibration"]["max_hold_days"], 0
    rows = db.all_rows(conn, "SELECT d.*, p.sqft FROM deeds d LEFT JOIN properties p ON p.apn = d.apn "
                       "WHERE d.price > 1000 ORDER BY d.apn, d.recorded_at")
    for bought, sold in zip(rows, rows[1:]):
        if bought["apn"] != sold["apn"] or sold["price"] <= bought["price"]:
            continue
        held = (date.fromisoformat(sold["recorded_at"]) - date.fromisoformat(bought["recorded_at"])).days
        if not 21 <= held <= longest:                 # under three weeks is a wholesale, not a renovation
            continue
        if db.one(conn, "SELECT 1 FROM local_flips WHERE apn = ? AND sold_at = ?", sold["apn"], sold["recorded_at"]):
            continue
        guess = LEVELS["cosmetic"][1] * bought["sqft"] if bought["sqft"] else None
        db.insert(conn, "local_flips", apn=sold["apn"], zip=sold["zip"], bought=bought["price"], bought_at=bought["recorded_at"],
                  sold=sold["price"], sold_at=sold["recorded_at"], est_repairs=guess)
        found += 1
    return found


def calibrate(conn):
    """Median (purchase + repairs) / resale for each zip with enough flips."""
    by_zip = {}
    for r in db.all_rows(conn, "SELECT * FROM local_flips WHERE est_repairs IS NOT NULL AND zip IS NOT NULL AND sold > 0"):
        by_zip.setdefault(r["zip"], []).append((r["bought"] + r["est_repairs"]) / r["sold"])
    done = 0
    for code, pcts in by_zip.items():
        if len(pcts) >= config.settings()["calibration"]["min_flips"]:
            conn.execute("INSERT INTO zip_calibration VALUES (?, ?, ?, ?) ON CONFLICT(zip) DO UPDATE SET "
                         "buyer_pct = excluded.buyer_pct, flips = excluded.flips, updated_at = excluded.updated_at",
                         (code, round(median(pcts), 4), len(pcts), db.iso()))
            done += 1
    return done


def zip_pct(conn, code):
    return db.scalar(conn, "SELECT buyer_pct FROM zip_calibration WHERE zip = ?", code)


def run(conn):
    with db.job(conn, "R25") as job:
        if not db.scalar(conn, "SELECT COUNT(*) FROM deeds"):
            raise db.NotReady("Import deed records first")
        flips = find_flips(conn)
        job["rows"] = calibrate(conn)
        job["note"] = f"{flips} new flips found"
    return job
