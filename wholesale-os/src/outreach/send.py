"""The only door out. Everything that reaches a person goes through check(), which calls may_contact().

Nothing in this file can place an AI call. That is deliberate: it is not built.
"""
import json
import smtplib
from email.message import EmailMessage

import config
import db
import people
import vault
from compliance import may_contact


def check(conn, channel, *, contact_id=None, lead_id=None, owner_id=None, approved_by=None, now=None, log=True):
    """Ask the gate about one attempt and write the answer to the audit log."""
    contact = db.one(conn, "SELECT * FROM contacts WHERE id = ?", contact_id) if contact_id else None
    lead_id = lead_id or (contact["lead_id"] if contact else None)
    lead = db.one(conn, "SELECT l.*, p.state AS house_state FROM leads l JOIN properties p ON p.apn = l.apn WHERE l.id = ?",
                  lead_id) if lead_id else None
    owner_id = owner_id or (lead["owner_id"] if lead else None)
    owner = db.one(conn, "SELECT * FROM owners WHERE id = ?", owner_id) if owner_id else None
    reasons = []
    seller = not contact or contact["kind"] == "seller"
    attempt = {"channel": channel, "approved_by": approved_by,
               "has_unsubscribe_and_address": bool(config.brand()["mailing_address"])}
    if lead:
        attempt |= {"in_foreclosure": bool(lead["in_foreclosure"]),
                    "nrs645f_reviewed": bool(lead["nrs645f_reviewed"]) and bool(db.get_fact(conn, "nrs645f_attorney"))}
        if lead["do_not_contact"] and seller:
            attempt["opted_out"] = True
        if (lead["house_state"] or "NV") not in config.settings()["open_states"]:
            reasons.append(f"{lead['house_state']} is not an open state")
    if channel == "mail":
        if not owner or not owner["mailing_address"]:
            reasons.append("no mailing address")
        elif owner["mail_opted_out_at"]:
            attempt["opted_out"] = True
        elif owner["mail_returned_at"]:
            reasons.append("mail came back from this address")
        if not config.brand()["mailing_address"]:
            reasons.append("your return address is not set in settings.yaml")
        places = [(None, None)]
    elif not contact:
        reasons.append("no contact on file")
        places = [(None, None)]
    else:
        attempt |= {"national_dnc": bool(contact["national_dnc"]),
                    "litigator": bool(contact["litigator"]), "scrubbed_at": db.parse(contact["scrubbed_at"]),
                    "inquiry_at": db.parse(contact["inquiry_at"]), "published_business": contact["kind"] == "agent",
                    "written_consent": people.has_consent(conn, contact_id, channel)}
        if contact["opted_out_at"] or _is_suppressed(conn, contact):
            attempt["opted_out"] = True
        if channel == "email" and not contact["email_enc"]:
            reasons.append("no email on file")
        if channel in ("manual_call", "sms") and not contact["phone_enc"]:
            reasons.append("no phone on file")
        if channel in ("manual_call", "sms") and contact["bad_number"]:
            reasons.append("wrong number")
        places = people.places(contact)
    for state, zone in places:                        # it has to pass everywhere they might be
        _, blocked = may_contact(attempt | {"state": state, "tz": zone}, now)
        reasons += [r for r in blocked if r not in reasons]
    allowed = not reasons
    if log:
        db.audit(conn, approved_by or "system", f"gate:{channel}", f"lead {lead_id} contact {contact_id} owner {owner_id}",
                 allowed, reasons)
    return allowed, reasons


def _is_suppressed(conn, contact):
    return bool(db.one(conn, "SELECT 1 FROM suppressions WHERE fingerprint IN (?, ?)", contact["phone_fp"], contact["email_fp"]))


def draft(conn, channel, contact_id, body, *, subject=None, lead_id=None, why="", drafted_by="owner"):
    """Everything starts as a draft. It cannot leave until the owner approves it."""
    if channel not in ("sms", "email"):
        raise ValueError(f"cannot draft a {channel}")
    return db.insert(conn, "messages", lead_id=lead_id, contact_id=contact_id, channel=channel, subject=subject,
                     body_enc=vault.lock(body), why=why, drafted_by=drafted_by, status="draft", created_at=db.iso())


def approve_and_send(conn, message_id, approver, body=None, now=None):
    """The owner's approval and the gate check happen together. Returns (status, reasons)."""
    msg = db.one(conn, "SELECT * FROM messages WHERE id = ?", message_id)
    if not msg or msg["status"] != "draft":
        return "skipped", ["this draft was already handled"]
    if body:
        db.update(conn, "messages", message_id, body_enc=vault.lock(body))
    text = body or vault.unlock(msg["body_enc"])
    allowed, reasons = check(conn, msg["channel"], contact_id=msg["contact_id"], lead_id=msg["lead_id"],
                             approved_by=approver, now=now)
    # Claim the row before sending so a double tap cannot send twice.
    claimed = conn.execute("UPDATE messages SET status = 'sending', approved_by = ?, approved_at = ? "
                           "WHERE id = ? AND status = 'draft'", (approver, db.iso(), message_id)).rowcount
    conn.commit()
    if not claimed:
        return "skipped", ["this draft was already handled"]
    status, ref = "blocked", None
    if allowed:
        contact = db.one(conn, "SELECT * FROM contacts WHERE id = ?", msg["contact_id"])
        if config.dry_run():
            status = "dry_run"
        else:
            try:
                ref = _transmit(msg["channel"], contact, msg["subject"], text)
                status = "sent"
            except Exception as problem:              # noqa: BLE001 - recorded, shown to the owner, never retried blindly
                status, reasons = "failed", [f"{type(problem).__name__}: {problem}"]
    db.update(conn, "messages", message_id, status=status, provider_ref=ref, reasons=json.dumps(reasons),
              sent_at=db.iso() if status in ("sent", "dry_run") else None)
    if msg["lead_id"] and status in ("sent", "dry_run"):
        db.insert(conn, "conversations", lead_id=msg["lead_id"], contact_id=msg["contact_id"], direction="out",
                  channel=msg["channel"], summary=text[:200], outcome=status, at=db.iso())
    conn.commit()
    return status, reasons


def _transmit(channel, contact, subject, text):
    if channel == "sms":
        return _twilio_text("+1" + vault.unlock(contact["phone_enc"]), f"{text}\nReply STOP to opt out.")
    return _smtp(vault.unlock(contact["email_enc"]), subject or f"From {config.brand()['company']}",
                 text + email_footer(contact["email_fp"]))


def email_footer(fingerprint):
    b = config.brand()
    return (f"\n\n--\n{b['company']}\n{b['mailing_address']}\n"
            f"Stop these emails: {config.base_url()}/stop/{fingerprint}")


def _twilio_text(to, body):
    from twilio.rest import Client
    if not config.connected("Phone line (Twilio)"):
        raise RuntimeError("Twilio is not connected")
    client = Client(config.env("TWILIO_ACCOUNT_SID"), config.env("TWILIO_AUTH_TOKEN"))
    return client.messages.create(to=to, from_=config.env("TWILIO_NUMBER"), body=body).sid


def _smtp(to, subject, body):
    if not config.connected("Email"):
        raise RuntimeError("Email is not connected")
    msg = EmailMessage()
    msg["From"], msg["To"], msg["Subject"] = config.env("SMTP_FROM"), to, subject.replace("\n", " ")
    msg.set_content(body)
    with smtplib.SMTP(config.env("SMTP_HOST"), int(config.env("SMTP_PORT", "587")), timeout=20) as server:
        server.starttls()
        if config.env("SMTP_USER"):
            server.login(config.env("SMTP_USER"), config.env("SMTP_PASSWORD"))
        server.send_message(msg)
    return "smtp"


def alert_owner(conn, text, link="/"):
    """Alerts go to you, not to a seller. They always show in the app; a text goes out only when live."""
    db.insert(conn, "alerts", text=text, link=link, at=db.iso())
    if config.dry_run() or not config.connected("Phone alerts to you") or not config.connected("Phone line (Twilio)"):
        return "app"
    try:
        _twilio_text(config.env("OWNER_ALERT_PHONE"), f"{text}\n{config.base_url()}{link}")
        return "text"
    except Exception as problem:                      # noqa: BLE001 - an alert must never break the job that raised it
        db.audit(conn, "system", "alert_text", "owner", False, [f"{type(problem).__name__}: {problem}"])
        return "app"
