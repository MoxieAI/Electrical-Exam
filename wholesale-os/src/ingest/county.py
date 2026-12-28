"""R2 Assessor Loader, R4 Tax Delinquent Loader, R5 to R8 county notice intakes, and recorded deeds."""
import hashlib
import io
import re

import db
import leads
from ingest import matcher, tables

# upload type: (worker, signal, plain name)
NOTICES = {"foreclosure": ("R5", "notice_default", "Foreclosure notices"), "probate": ("R6", "probate", "Probate cases"),
           "hoa_lien": ("R7", "hoa_lien", "HOA liens"), "eviction": ("R8", "eviction", "Evictions")}
APN = re.compile(r"\b\d{3}-\d{2}-\d{3}-\d{3}\b|\b\d{11}\b")


def load_assessor(conn, data):
    rows = tables.read(data)
    tables.need(rows, "apn", "owner")
    with db.job(conn, "R2") as job:
        skipped = 0
        for r in rows:
            if not matcher.clean_apn(r.get("apn")):
                skipped += 1
                continue
            apn = matcher.save_property(
                conn, r["apn"], r.get("address"), r.get("zip"), city=r.get("city"), sqft=tables.whole(r.get("sqft")),
                beds=tables.money(r.get("beds")), baths=tables.money(r.get("baths")), year_built=tables.whole(r.get("year_built")),
                stories=tables.whole(r.get("stories")), pool=int(tables.yes(r.get("pool"))), property_type=r.get("property_type"),
                last_sale_date=tables.day(r.get("sale_date")), last_sale_price=tables.money(r.get("sale_price")))
            if r.get("owner"):
                mail = ", ".join(x for x in (r.get("mail_address"), r.get("mail_city"),
                                             " ".join(filter(None, (r.get("mail_state"), r.get("mail_zip"))))) if x)
                owner = matcher.save_owner(conn, r["owner"], mail, r.get("mail_state"))
                matcher.link_owner(conn, apn, owner, tables.day(r.get("sale_date")))
                conn.execute("UPDATE leads SET owner_id = ? WHERE apn = ? AND status NOT IN ('contract','closed')", (owner, apn))
            job["rows"] += 1
        job["note"] = "; ".join(filter(None, (f"{skipped} rows had no usable parcel number" if skipped else None, rows.note()))) or None
    return job


def load_tax_list(conn, data, label):
    """Reads the Treasurer's PDF (or any text or CSV) and flags every parcel number it finds."""
    with db.job(conn, "R4") as job:
        if data[:5] == b"%PDF-":
            from pypdf import PdfReader
            text = "\n".join(page.extract_text() or "" for page in PdfReader(io.BytesIO(data)).pages)
        else:
            text = data.decode("utf-8", errors="replace")
        found = {matcher.clean_apn(m) for m in APN.findall(text)} - {None}
        if not found:
            raise ValueError("No parcel numbers found. If the PDF is a scan, it needs text recognition first.")
        for apn in sorted(found):
            matcher.save_property(conn, apn)
            job["rows"] += matcher.add_signal(conn, apn, "tax_delinquent", "Clark County Treasurer", label)
        job["note"] = f"{len(found)} parcels on the list"
    return job


def load_notices(conn, data, kind):
    worker, signal, name = NOTICES[kind]
    rows = tables.read(data)
    tables.need(rows, "apn|address")
    with db.job(conn, worker) as job:
        unmatched = 0
        for r in rows:
            this = "trustee_sale" if kind == "foreclosure" and re.search(
                r"sale", r.get("doc_type", ""), re.I) else signal
            if not matcher.clean_apn(r.get("apn")) and not r.get("address"):
                unmatched += 1
                continue
            apn = matcher.save_property(conn, r.get("apn"), r.get("address"), r.get("zip"))
            when = tables.day(r.get("date") or r.get("sale_date"))      # the Recorder calls it "Recorded Date"
            ref = r.get("ref") or hashlib.sha256(f"{when}{r.get('owner')}".encode()).hexdigest()[:12]
            job["rows"] += matcher.add_signal(conn, apn, this, name, ref, when)
            leads.sync_flags(conn, apn)
        job["note"] = "; ".join(filter(None, (f"{unmatched} rows had neither a parcel nor an address" if unmatched else None, rows.note()))) or None
    return job


def load_deeds(conn, data):
    """Recorded sales. Feeds the buyer finder (R11) and the zip calibrator (R25)."""
    rows = tables.read(data)
    tables.need(rows, "apn", "buyer", "sale_price", "sale_date|date")
    added = 0
    for r in rows:
        apn, when = matcher.clean_apn(r.get("apn")), tables.day(r.get("sale_date") or r.get("date"))
        if not apn or not when or not r.get("buyer"):
            continue
        code = r.get("zip") or db.scalar(conn, "SELECT zip FROM properties WHERE apn = ?", apn)
        added += conn.execute("INSERT OR IGNORE INTO deeds (apn, zip, seller, buyer, buyer_key, price, recorded_at) "
                              "VALUES (?,?,?,?,?,?,?)", (apn, str(code)[:5] if code else None, r.get("seller"), r["buyer"],
                              matcher.name_key(r["buyer"]), tables.money(r.get("sale_price")), when)).rowcount
    conn.commit()
    return {"rows": added, "status": "ok", "note": rows.note()}
