"""R12 Owner Matcher. One record per house, one per owner, however messy the source."""
import hashlib
import re

import db

SUFFIX = {"STREET": "ST", "AVENUE": "AVE", "AV": "AVE", "ROAD": "RD", "DRIVE": "DR", "LANE": "LN", "COURT": "CT",
          "CIRCLE": "CIR", "BOULEVARD": "BLVD", "PLACE": "PL", "TERRACE": "TER", "PARKWAY": "PKWY", "HIGHWAY": "HWY",
          "TRAIL": "TRL", "SQUARE": "SQ", "NORTH": "N", "SOUTH": "S", "EAST": "E", "WEST": "W",
          "NORTHEAST": "NE", "NORTHWEST": "NW", "SOUTHEAST": "SE", "SOUTHWEST": "SW"}
UNIT = r"\b(?:APT|APARTMENT|UNIT|STE|SUITE|BLDG)\b\s*#?|#"
COMPANY = r"\b(LLC|L L C|INC|CORP|LP|LTD|HOLDINGS|PROPERTIES|INVESTMENTS?|CAPITAL|VENTURES|GROUP|COMPANY)\b"
CHILDREN = ("ownership", "signals", "scores", "leads", "listings")


def clean_apn(raw):
    """Clark County parcels are 11 digits, written 161-22-110-045."""
    d = re.sub(r"\D", "", str(raw or ""))
    return f"{d[:3]}-{d[3:5]}-{d[5:8]}-{d[8:]}" if len(d) == 11 else None


def address_key(raw):
    """'1234 East Main Street, Apt 5, Las Vegas NV' -> '1234 E MAIN ST # 5'"""
    text = re.sub(r"[.']", "", str(raw or "").upper())
    parts = [p.strip() for p in text.split(",")]
    street = " ".join(parts[:2]) if len(parts) > 1 and re.match(UNIT, parts[1]) else parts[0]
    street = re.sub(UNIT, " # ", street)
    words = re.sub(r"[^A-Z0-9# ]", " ", street).split()
    return " ".join(SUFFIX.get(w, w) for w in words)


def name_key(raw):
    """Order does not matter: 'SMITH JOHN' and 'John Smith' match."""
    text = re.sub(r"\bL L C\b", "LLC", re.sub(r"[^A-Z0-9 ]", " ", str(raw or "").upper()))
    return " ".join(sorted(w for w in text.split() if w not in {"AND", "THE", "ETAL"}))


def entity_type(name):
    text = str(name or "").upper().replace(".", "")
    if re.search(COMPANY, text):
        return "company"
    if re.search(r"\b(TRUST|TRS|TR)\b", text):
        return "trust"
    if re.search(r"\bEST(ATE)?( OF)?\b", text):
        return "estate"
    return "person"


def find_property(conn, apn=None, address=None, zip=None):
    apn = clean_apn(apn)
    if apn and (row := db.one(conn, "SELECT * FROM properties WHERE apn = ?", apn)):
        return row
    key = address_key(address)
    if not key:
        return None
    rows = db.all_rows(conn, "SELECT * FROM properties WHERE address_key = ?", key)
    if zip:
        rows = [r for r in rows if not r["zip"] or r["zip"][:5] == str(zip)[:5]]
    return rows[0] if len(rows) == 1 else None      # two matches means we do not know which


def save_property(conn, apn=None, address=None, zip=None, **facts):
    """Add or update a house and return its parcel id. Without a parcel number it gets a
    temporary id, and is moved onto the real one when a county file supplies it."""
    apn, key = clean_apn(apn), address_key(address)
    if not apn and not key:
        raise ValueError("a property needs a parcel number or an address")
    found = find_property(conn, apn, address, zip)
    if found and apn and found["apn"] != apn:
        if found["apn"].startswith("TMP-"):
            _rename(conn, found["apn"], apn)
        else:
            found = None                             # same street address, different real parcel
    target = apn or (found["apn"] if found else
                     "TMP-" + hashlib.sha256(f"{key}|{str(zip or '')[:5]}".encode()).hexdigest()[:12])
    conn.execute("INSERT OR IGNORE INTO properties (apn) VALUES (?)", (target,))
    values = {k: v for k, v in facts.items() if v not in (None, "")}
    if key:
        values |= {"address": str(address).strip(), "address_key": key}
    if zip:
        values["zip"] = str(zip)[:5]
    db.update(conn, "properties", target, key="apn", **values, updated_at=db.iso())
    return target


def _rename(conn, old, new):
    if not db.one(conn, "SELECT 1 FROM properties WHERE apn = ?", new):
        cols = [r["name"] for r in conn.execute("PRAGMA table_info(properties)") if r["name"] != "apn"]
        conn.execute(f"INSERT INTO properties (apn, {', '.join(cols)}) SELECT ?, {', '.join(cols)} "
                     "FROM properties WHERE apn = ?", (new, old))
    for table in CHILDREN:
        conn.execute(f"UPDATE OR IGNORE {table} SET apn = ? WHERE apn = ?", (new, old))
        conn.execute(f"DELETE FROM {table} WHERE apn = ?", (old,))
    conn.execute("DELETE FROM properties WHERE apn = ?", (old,))


def save_owner(conn, name, mailing_address=None, mail_state=None):
    """Same name at the same mailing address is one owner, across every parcel they hold."""
    nk, mk = name_key(name), address_key(mailing_address)
    if not nk:
        raise ValueError("an owner needs a name")
    row = db.one(conn, "SELECT id, mail_key FROM owners WHERE name_key = ? AND (mail_key = ? OR mail_key = '')", nk, mk)
    state = (mail_state or "").strip().upper()[:2] or None
    out = int(bool(state) and state != "NV")
    if row:
        if mk:
            db.update(conn, "owners", row["id"], mailing_address=mailing_address, mail_key=mk,
                      mail_state=state, out_of_state=out)
        return row["id"]
    return db.insert(conn, "owners", name=str(name).strip(), name_key=nk, mailing_address=mailing_address, mail_key=mk,
                     mail_state=state, out_of_state=out, entity_type=entity_type(name))


def link_owner(conn, apn, owner_id, since=None):
    """The newest county record wins, so a sold house drops its old owner."""
    conn.execute("DELETE FROM ownership WHERE apn = ? AND owner_id != ?", (apn, owner_id))
    conn.execute("INSERT INTO ownership VALUES (?, ?, ?) ON CONFLICT(apn, owner_id) DO UPDATE SET "
                 "since = COALESCE(excluded.since, since)", (apn, owner_id, since))


def add_signal(conn, apn, kind, source, ref, event_date=None):
    """Returns True only the first time this exact event is seen."""
    from scorer import WEIGHTS
    if kind not in WEIGHTS:
        raise ValueError(f"unknown signal: {kind}")
    cur = conn.execute("INSERT OR IGNORE INTO signals (apn, type, event_date, source, source_ref) VALUES (?,?,?,?,?)",
                       (apn, kind, event_date, source, str(ref)))
    return cur.rowcount == 1


def current_owner(conn, apn):
    return db.one(conn, "SELECT o.* FROM ownership w JOIN owners o ON o.id = w.owner_id WHERE w.apn = ?", apn)


def placeholder(conn, label="Address not given yet"):
    """A house we have been told about but cannot name yet, such as from a voicemail."""
    apn = "TMP-" + hashlib.sha256(f"{label}{db.now().timestamp()}".encode()).hexdigest()[:12]
    db.insert(conn, "properties", apn=apn, address=label, updated_at=db.iso())
    return apn


def run(conn):
    """Move address-only houses onto their real parcel once a county file has named it."""
    with db.job(conn, "R12") as job:
        for r in db.all_rows(conn, "SELECT apn, address_key, zip FROM properties WHERE apn LIKE 'TMP-%' AND address_key != ''"):
            real = db.all_rows(conn, "SELECT apn FROM properties WHERE address_key = ? AND apn NOT LIKE 'TMP-%' "
                               "AND (zip IS NULL OR ? IS NULL OR zip = ?)", r["address_key"], r["zip"], r["zip"])
            if len(real) == 1:
                _rename(conn, r["apn"], real[0]["apn"])
                job["rows"] += 1
    return job
