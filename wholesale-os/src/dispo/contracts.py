"""R21 Contract Filler. Fills blanks in contracts your attorney approved. It never writes legal language.

The approval is tied to the exact file. Change one letter and it has to be approved again.
"""
import hashlib
import re
from datetime import date

import config
import db

FOLDER = config.ROOT / "templates/contracts"
BLANK = re.compile(r"\{\{\s*(\w+)\s*\}\}")


def files():
    return sorted(p.name for p in FOLDER.glob("*") if p.suffix in (".txt", ".md", ".html") and p.name != "README.md")


def _path(name):
    if name not in files():
        raise ValueError(f"no contract called {name}")
    return FOLDER / name


def _digest(name):
    return hashlib.sha256(_path(name).read_bytes()).hexdigest()


def approve(conn, name, attorney, approved_on):
    if not attorney.strip():
        raise ValueError("Enter the attorney's name.")
    date.fromisoformat(approved_on)
    conn.execute("INSERT OR REPLACE INTO contract_approvals VALUES (?, ?, ?, ?)", (name, _digest(name), attorney.strip(), approved_on))
    db.audit(conn, "owner", "contract_approved", name)
    conn.commit()


def status(conn, name):
    row = db.one(conn, "SELECT * FROM contract_approvals WHERE file = ?", name)
    if not row:
        return "Needs attorney approval"
    return f"Approved by {row['attorney']}" if row["sha256"] == _digest(name) else "Changed since approval"


def blanks(name):
    return sorted(set(BLANK.findall(_path(name).read_text())))


def fill(conn, name, values):
    with db.job(conn, "R21") as job:
        if not status(conn, name).startswith("Approved"):
            raise db.NotReady(f"{name}: {status(conn, name)}")
        missing = [b for b in blanks(name) if not str(values.get(b, "")).strip()]
        if missing:
            raise db.NotReady("Still blank: " + ", ".join(m.replace("_", " ") for m in missing))
        job["text"] = BLANK.sub(lambda m: str(values[m.group(1)]), _path(name).read_text())
        job["rows"] = 1
    return job


def values_for(conn, deal_id):
    d = db.one(conn, "SELECT d.*, p.address, p.city, p.state, p.zip, p.apn, o.name AS owner FROM deals d JOIN leads l ON l.id = d.lead_id "
               "JOIN properties p ON p.apn = l.apn LEFT JOIN owners o ON o.id = l.owner_id WHERE d.id = ?", deal_id)
    buyer = db.one(conn, "SELECT entity FROM buyers WHERE id = ?", d["buyer_id"]) if d["buyer_id"] else None
    money = lambda n: f"${n:,.0f}" if n else ""          # noqa: E731
    return {"company": config.brand()["company"], "company_address": config.brand()["mailing_address"], "seller_name": d["owner"] or "",
            "property_address": ", ".join(x for x in (d["address"], d["city"], d["state"], d["zip"]) if x), "apn": d["apn"],
            "purchase_price": money(d["contract_price"]), "assignment_fee": money(d["fee"]), "buyer_deposit": money(config.settings()["buyer_deposit"]),
            "signed_date": d["signed_at"], "inspection_ends": d["inspection_ends"], "closing_date": d["closes"],
            "title_company": d["title_company"] or "", "buyer_entity": buyer["entity"] if buyer else ""}
