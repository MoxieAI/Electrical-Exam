"""R18 Inbound Line. Calls, texts, the seller page and an outside AI phone agent all land here."""
import json
import re

import config
import db
import leads
import people
import vault
from analysis import call_queue
from ingest import matcher
from outreach import send

STOP = re.compile(r"^\W*(stop|stopall|unsubscribe|cancel|end|quit|optout|opt out|revoke)\W*$"
                  r"|\b(stop (texting|calling|contacting|messaging)|remove me|take me off|do ?n[o']?t (text|call|contact|message)|"
                  r"unsubscribe|leave me alone|wrong number)\b", re.I)
CONSENT_TEXT = ("I agree that {company} may text me and call me about my property at the number I gave, including with automated or "
                "AI-assisted messages. Consent is not a condition of any sale. Message and data rates may apply. Reply STOP to end.")


def consent_text():
    return CONSENT_TEXT.format(company=config.brand()["company"])


def lead_for(conn, phone, channel, name=None, address=None, zip=None):
    """Find who this is, or open a new lead. They reached out, so the inquiry is recorded."""
    fp = vault.fingerprint(vault.clean_phone(phone))
    known = db.one(conn, "SELECT * FROM contacts WHERE phone_fp = ? AND kind = 'seller' AND lead_id IS NOT NULL ORDER BY id DESC", fp) if fp else None
    if known:
        db.update(conn, "contacts", known["id"], inquiry_at=db.iso(), bad_number=0)
        conn.execute("UPDATE leads SET next_touch = ? WHERE id = ? AND do_not_contact = 0", (db.local_day(), known["lead_id"]))
        return known["lead_id"], known["id"]
    apn = matcher.save_property(conn, address=address, zip=zip) if matcher.address_key(address) else matcher.placeholder(conn)
    lead, _ = leads.open_lead(conn, apn, channel)
    conn.execute("UPDATE leads SET next_touch = ? WHERE id = ? AND do_not_contact = 0", (db.local_day(), lead))
    contact = people.add_contact(conn, name=name, phone=phone, lead_id=lead, asked_us=True, source=channel)
    return lead, contact


def _arrived(conn, lead, text):
    """They reached out, so they go to the top of tonight's calls and you hear about it now."""
    call_queue.build(conn)
    send.alert_owner(conn, text, f"/leads/{lead}")


def text_in(conn, phone, body):
    """Returns the reply to send back, or None. The phone company sends its own STOP confirmation."""
    with db.job(conn, "R18") as job:
        job["rows"] = 1
        if STOP.search(body or ""):
            n = people.opt_out(conn, phone=phone, reason=f"texted: {body[:80]}", actor="inbound")
            send.alert_owner(conn, "Someone asked to stop. They are off every list." if n else "A stop request came in and is saved.")
            return None
        lead, contact = lead_for(conn, phone, "inbound_text")
        if contact and not people.has_consent(conn, contact, "sms"):
            people.record_consent(conn, contact, "sms", f"Texted our number first on {db.iso()}")
        db.insert(conn, "conversations", lead_id=lead, contact_id=contact, direction="in", channel="sms",
                  transcript_enc=vault.lock(body), summary=(body or "")[:200], at=db.iso())
        _arrived(conn, lead, f"New text: {(body or '')[:80]}")
    return None


def call_in(conn, phone, recording_ok, transcript=None):
    with db.job(conn, "R18") as job:
        job["rows"] = 1
        lead, contact = lead_for(conn, phone, "inbound_call")
        db.insert(conn, "conversations", lead_id=lead, contact_id=contact, direction="in", channel="call", recording_notice=1,
                  transcript_enc=vault.lock(transcript) if recording_ok else None, at=db.iso(),
                  summary=(transcript or "Left a message.")[:200] if recording_ok else "Called and asked not to be recorded. Call them back.")
        _arrived(conn, lead, "A seller just called. Call them back.")
    return lead


def web_form(conn, *, name, phone, email, address, zip, situation, consented, ip, agent):
    if not vault.clean_phone(phone):
        raise ValueError("Please enter a 10-digit phone number.")
    if not matcher.address_key(address):
        raise ValueError("Please enter the property address.")
    with db.job(conn, "R18") as job:
        job["rows"] = 1
        lead, contact = lead_for(conn, phone, "website", name, address, zip)
        if email and vault.clean_email(email):
            db.update(conn, "contacts", contact, email_enc=vault.lock(vault.clean_email(email)), email_fp=vault.fingerprint(vault.clean_email(email)))
        if consented:
            proof = json.dumps({"text": consent_text(), "checked_by_visitor": True, "ip": ip, "browser": agent[:200], "at": db.iso()})
            people.record_consent(conn, contact, "sms", proof)
        db.insert(conn, "conversations", lead_id=lead, contact_id=contact, direction="in", channel="web",
                  summary=(situation or "Asked for an offer on the website.")[:500], at=db.iso())
        _arrived(conn, lead, f"New seller from the website: {address}")
    return lead


def voice_agent(conn, call):
    """A finished call from an outside AI phone agent (Retell, Vapi, ElevenLabs), inbound only.
    See templates/voice_agent.md for the script and the fields it should send."""
    if str(call.get("direction", "")).lower() != "inbound":
        raise ValueError("only inbound calls are accepted")
    if call.get("opt_out"):
        people.opt_out(conn, phone=call.get("phone"), reason="asked the phone agent", actor="inbound")
        conn.commit()
        return None
    agreed = call.get("recording_consent") is True
    with db.job(conn, "R18") as job:
        job["rows"] = 1
        lead, contact = lead_for(conn, call.get("phone"), "inbound_call", call.get("name"), call.get("address"), call.get("zip"))
        db.insert(conn, "conversations", lead_id=lead, contact_id=contact, direction="in", channel="call", recording_notice=1,
                  transcript_enc=vault.lock(str(call.get("transcript") or "")) if agreed else None, at=db.iso(),
                  summary=str(call.get("summary") or "Spoke with the phone assistant.")[:500])
        notes = {p: str(call[p])[:300] for p in leads.PILLARS if call.get(p)}
        if notes:
            row = db.one(conn, "SELECT pillar_notes FROM leads WHERE id = ?", lead)
            db.update(conn, "leads", lead, pillar_notes=json.dumps(json.loads(row["pillar_notes"] or "{}") | notes))
        _arrived(conn, lead, "A seller just spoke with the phone assistant. Call them back.")
    return lead
