"""Contacts, consent and opt-outs. An opt-out here stops every channel, for good."""
import phonenumbers
from phonenumbers import geocoder, timezone

import db
import vault

SCRUB_FIELDS = {"national_dnc", "litigator", "scrubbed_at"}


def add_contact(conn, *, name=None, phone=None, email=None, kind="seller", state=None, tz=None, source="manual",
                lead_id=None, owner_id=None, buyer_id=None, agent_id=None, asked_us=False):
    """Returns a contact id, or None if there is no usable phone or email."""
    phone, email = vault.clean_phone(phone), vault.clean_email(email)
    if not phone and not email:
        return None
    pf, ef = vault.fingerprint(phone), vault.fingerprint(email)
    row = db.one(conn, "SELECT * FROM contacts WHERE kind = ? AND (phone_fp = ? OR (phone_fp IS NULL AND email_fp = ?)) "
                 "AND lead_id IS ? AND buyer_id IS ? AND agent_id IS ?", kind, pf, ef, lead_id, buyer_id, agent_id)
    state = (state or "NV").upper()[:2]
    if row:
        fresh = {k: v for k, v in dict(name=name, email_enc=vault.lock(email), email_fp=ef).items() if v}
        if asked_us:
            fresh["inquiry_at"] = db.iso()
        if fresh:
            db.update(conn, "contacts", row["id"], **fresh)
        return row["id"]
    twin = db.one(conn, "SELECT national_dnc, litigator, scrubbed_at FROM contacts WHERE phone_fp = ? "
                  "AND scrubbed_at IS NOT NULL ORDER BY scrubbed_at DESC", pf)
    gone = suppressed(conn, phone) or suppressed(conn, email)
    return db.insert(conn, "contacts", name=name, kind=kind, phone_enc=vault.lock(phone), phone_fp=pf,
                     email_enc=vault.lock(email), email_fp=ef, state=state, tz=tz or ZONES.get(state), source=source,
                     lead_id=lead_id, owner_id=owner_id, buyer_id=buyer_id, agent_id=agent_id,
                     national_dnc=twin["national_dnc"] if twin else 0, litigator=twin["litigator"] if twin else 0,
                     scrubbed_at=twin["scrubbed_at"] if twin else None,
                     inquiry_at=db.iso() if asked_us else None, opted_out_at=db.iso() if gone else None)


def suppressed(conn, value):
    return bool(value) and bool(db.one(conn, "SELECT 1 FROM suppressions WHERE fingerprint = ?", vault.fingerprint(value)))


def record_consent(conn, contact_id, channel, evidence):
    """evidence: exactly what they saw or said, when, and from where."""
    db.insert(conn, "consents", contact_id=contact_id, channel=channel, evidence=evidence, given_at=db.iso())


def has_consent(conn, contact_id, channel):
    return bool(db.one(conn, "SELECT 1 FROM consents WHERE contact_id = ? AND channel = ? AND revoked_at IS NULL",
                       contact_id, channel))


def opt_out(conn, *, phone=None, email=None, fingerprint=None, reason, actor):
    """Stop everything to this person: calls, texts, email, mail, drafts and follow-ups."""
    prints = {fingerprint, vault.fingerprint(vault.clean_phone(phone)), vault.fingerprint(vault.clean_email(email))} - {None}
    if not prints:
        return 0
    marks = ",".join("?" * len(prints))
    rows = conn.execute(f"SELECT * FROM contacts WHERE phone_fp IN ({marks}) OR email_fp IN ({marks})",
                        (*prints, *prints)).fetchall()
    for r in rows:
        prints |= {r["phone_fp"], r["email_fp"]} - {None}
    for p in prints:
        conn.execute("INSERT OR IGNORE INTO suppressions (fingerprint, reason, at) VALUES (?, ?, ?)", (p, reason, db.iso()))
    marks = ",".join("?" * len(prints))
    rows = conn.execute(f"SELECT * FROM contacts WHERE phone_fp IN ({marks}) OR email_fp IN ({marks})",
                        (*prints, *prints)).fetchall()
    for r in rows:
        conn.execute("UPDATE contacts SET opted_out_at = COALESCE(opted_out_at, ?) WHERE id = ?", (db.iso(), r["id"]))
        conn.execute("UPDATE consents SET revoked_at = ? WHERE contact_id = ? AND revoked_at IS NULL", (db.iso(), r["id"]))
        conn.execute("UPDATE messages SET status = 'cancelled', reasons = 'opted out' WHERE contact_id = ? "
                     "AND status IN ('draft', 'approved')", (r["id"],))
        if r["kind"] == "seller":
            stop_lead(conn, r["lead_id"], r["owner_id"])
    db.audit(conn, actor, "opt_out", f"{len(rows)} contact(s)", True, [reason])
    return len(rows)


def stop_lead(conn, lead_id, owner_id=None):
    if lead_id:
        owner_id = owner_id or db.scalar(conn, "SELECT owner_id FROM leads WHERE id = ?", lead_id)
        conn.execute("UPDATE leads SET do_not_contact = 1, status = 'stopped', next_touch = NULL WHERE id = ?", (lead_id,))
        conn.execute("UPDATE messages SET status = 'cancelled', reasons = 'opted out' WHERE lead_id = ? "
                     "AND status IN ('draft', 'approved')", (lead_id,))
    if owner_id:
        conn.execute("UPDATE owners SET mail_opted_out_at = COALESCE(mail_opted_out_at, ?) WHERE id = ?", (db.iso(), owner_id))
        conn.execute("UPDATE leads SET do_not_contact = 1, status = 'stopped', next_touch = NULL WHERE owner_id = ? "
                     "AND status NOT IN ('contract', 'closed')", (owner_id,))


# States that span zones list every zone. The gate requires all of them to be inside calling hours.
ZONES = {"NV": "America/Los_Angeles", "CA": "America/Los_Angeles", "WA": "America/Los_Angeles",
         "OR": "America/Los_Angeles,America/Boise", "AZ": "America/Phoenix", "UT": "America/Denver",
         "CO": "America/Denver", "NM": "America/Denver", "WY": "America/Denver", "MT": "America/Denver",
         "ID": "America/Los_Angeles,America/Boise", "TX": "America/Chicago,America/Denver", "OK": "America/Chicago",
         "KS": "America/Chicago,America/Denver", "NE": "America/Chicago,America/Denver",
         "SD": "America/Chicago,America/Denver", "ND": "America/Chicago,America/Denver", "MN": "America/Chicago",
         "IA": "America/Chicago", "MO": "America/Chicago", "AR": "America/Chicago", "LA": "America/Chicago",
         "MS": "America/Chicago", "AL": "America/Chicago", "WI": "America/Chicago", "IL": "America/Chicago",
         "TN": "America/Chicago,America/New_York", "KY": "America/Chicago,America/New_York",
         "IN": "America/Chicago,America/New_York", "FL": "America/Chicago,America/New_York",
         "MI": "America/Chicago,America/New_York", "OH": "America/New_York", "GA": "America/New_York",
         "SC": "America/New_York", "NC": "America/New_York", "VA": "America/New_York", "WV": "America/New_York",
         "MD": "America/New_York", "DE": "America/New_York", "PA": "America/New_York", "NJ": "America/New_York",
         "NY": "America/New_York", "CT": "America/New_York", "RI": "America/New_York", "MA": "America/New_York",
         "VT": "America/New_York", "NH": "America/New_York", "ME": "America/New_York", "DC": "America/New_York",
         "HI": "Pacific/Honolulu", "AK": "America/Anchorage"}

STATE_NAMES = {"Alabama": "AL", "Alaska": "AK", "Arizona": "AZ", "Arkansas": "AR", "California": "CA", "Colorado": "CO", "Connecticut": "CT",
               "Delaware": "DE", "Florida": "FL", "Georgia": "GA", "Hawaii": "HI", "Idaho": "ID", "Illinois": "IL", "Indiana": "IN", "Iowa": "IA",
               "Kansas": "KS", "Kentucky": "KY", "Louisiana": "LA", "Maine": "ME", "Maryland": "MD", "Massachusetts": "MA", "Michigan": "MI",
               "Minnesota": "MN", "Mississippi": "MS", "Missouri": "MO", "Montana": "MT", "Nebraska": "NE", "Nevada": "NV", "New Hampshire": "NH",
               "New Jersey": "NJ", "New Mexico": "NM", "New York": "NY", "North Carolina": "NC", "North Dakota": "ND", "Ohio": "OH", "Oklahoma": "OK",
               "Oregon": "OR", "Pennsylvania": "PA", "Rhode Island": "RI", "South Carolina": "SC", "South Dakota": "SD", "Tennessee": "TN",
               "Texas": "TX", "Utah": "UT", "Vermont": "VT", "Virginia": "VA", "Washington": "WA", "West Virginia": "WV", "Wisconsin": "WI",
               "Wyoming": "WY", "District of Columbia": "DC", "Washington D.C.": "DC"}


def places(contact):
    """Every (state, time zone) this person might be in: where their mail goes and where their area code is from.

    The gate has to pass in all of them. A Dallas number on a Las Vegas owner follows both clocks and both states' rules.
    """
    found = [(contact["state"], zone) for zone in (contact["tz"] or "").split(",")]
    digits = vault.unlock(contact["phone_enc"])
    if digits:
        number = phonenumbers.parse("+1" + digits)
        place = geocoder.description_for_number(number, "en")
        state = STATE_NAMES.get(place) or (place[-2:] if place[-4:-2] == ", " else None)
        zones = ZONES[state].split(",") if state in ZONES else timezone.time_zones_for_number(number)
        if state or len(zones) < 5:                       # toll-free numbers list every zone and say nothing
            found += [(state, zone) for zone in zones]
    return list(dict.fromkeys(found))
