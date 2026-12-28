"""Every outbound message passes through may_contact(). No exceptions, no overrides.

Stricter than the playbook's version in four ways:
  1. An unknown channel is blocked. The original let anything it did not recognise through.
  2. Quiet hours follow the state. Nevada is 9 a.m. to 8 p.m. (NRS 598.0918), not the federal 8 to 9.
  3. Ringless voicemail needs written consent, like AI calls and texts.
  4. Every phone channel needs a known time zone.
"""
from datetime import datetime, timedelta
from zoneinfo import ZoneInfo

CHANNELS = {"manual_call", "ai_call", "sms", "ringless_voicemail", "mail", "email"}
PHONE = {"manual_call", "ai_call", "sms", "ringless_voicemail"}
NEEDS_CONSENT = {"ai_call", "sms", "ringless_voicemail"}

# (first allowed hour, first blocked hour), local time. Federal floor is 8 to 21.
FEDERAL_HOURS = (8, 21)
STATE_HOURS = {"NV": (9, 20), "TX": (9, 21), "PA": (9, 19), "FL": (8, 20), "OK": (8, 20)}
SUNDAY_HOURS = {"TX": (12, 21), "PA": None}          # None = no calls at all on Sunday
# Cold calling these states needs a registration the owner does not hold.
REGISTRATION_STATES = {"PA": "Pennsylvania telemarketer registration"}
INQUIRY_WINDOW = timedelta(days=90)


def calling_hours(state, local):
    """Hours for this state and day. An unknown state gets the Nevada window."""
    if local.weekday() == 6 and state in SUNDAY_HOURS:
        return SUNDAY_HOURS[state]
    return STATE_HOURS.get(state, FEDERAL_HOURS if state else STATE_HOURS["NV"])


def may_contact(c, now=None):
    """c: dict for one contact attempt. Returns (allowed, reasons_blocked)."""
    now = now or datetime.now(ZoneInfo("UTC"))
    no, ch = [], c.get("channel")
    if ch not in CHANNELS:
        return False, [f"unknown channel: {ch!r}"]
    if c.get("opted_out"):
        no.append("opted out")
    if not c.get("approved_by"):
        no.append("no human approval")
    if ch in PHONE:
        no += _phone_reasons(c, ch, now)
    if ch in NEEDS_CONSENT and not c.get("written_consent"):
        no.append(f"{ch} needs prior express written consent")
    if c.get("in_foreclosure") and not c.get("nrs645f_reviewed"):
        no.append("foreclosure lead: NRS 645F package not attorney-reviewed")
    if ch == "email" and not c.get("has_unsubscribe_and_address"):
        no.append("CAN-SPAM footer missing")
    return (not no, no)


def _phone_reasons(c, ch, now):
    no, state = [], c.get("state")
    if not c.get("tz"):
        no.append("time zone unknown")
    else:
        local = now.astimezone(ZoneInfo(c["tz"]))
        hours = calling_hours(state, local)
        if hours is None or not hours[0] <= local.hour < hours[1]:
            no.append("quiet hours")
    if c.get("litigator"):
        no.append("known litigator")

    # Two narrow cases where a hand-dialed call is a reply, not a solicitation. Both are on the
    # attorney question list. Opt-outs, quiet hours and the litigator list still apply to them.
    asked_us = c.get("inquiry_at") and timedelta(0) <= now - c["inquiry_at"] <= INQUIRY_WINDOW
    listing_agent = c.get("published_business")
    if ch == "manual_call" and (asked_us or listing_agent):
        return no

    checked = c.get("scrubbed_at")
    if not checked or now - checked > timedelta(days=30):
        no.append("DNC/litigator scrub missing or older than 30 days")
    if not c.get("written_consent"):
        if c.get("national_dnc"):
            no.append("on National DNC list")
        if state in REGISTRATION_STATES:
            no.append(f"needs {REGISTRATION_STATES[state]}")
    return no
