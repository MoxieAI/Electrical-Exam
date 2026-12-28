"""Doors for the phone company and the AI phone agent. Every request must prove who sent it."""
import hashlib
import hmac
import json

from fastapi import APIRouter, Depends, HTTPException, Request
from fastapi.responses import JSONResponse, Response
from twilio.request_validator import RequestValidator
from twilio.twiml.messaging_response import MessagingResponse
from twilio.twiml.voice_response import Gather, VoiceResponse

import config
from outreach import inbound
from web.app import connection

router = APIRouter(prefix="/hooks")


async def from_twilio(request: Request):
    """The signature covers the public URL, so PUBLIC_BASE_URL must match what Twilio calls."""
    form = dict(await request.form())
    url = config.base_url() + request.url.path + (f"?{request.url.query}" if request.url.query else "")
    token = config.env("TWILIO_AUTH_TOKEN")
    if not token or not RequestValidator(token).validate(url, form, request.headers.get("x-twilio-signature", "")):
        raise HTTPException(403)
    return form


def xml(reply):
    return Response(str(reply), media_type="application/xml")


@router.post("/twilio/voice")
def answer(form=Depends(from_twilio)):
    reply = VoiceResponse()
    ask = Gather(num_digits=1, action="/hooks/twilio/voice/choice", timeout=8)
    ask.say(f"Thanks for calling {config.brand()['company']}. We're with someone right now. I'd like to record your message so we get the details "
            "right. If that's okay, press 1. To skip recording and just get a call back, press 2.")
    reply.append(ask)
    reply.redirect("/hooks/twilio/voice/choice")
    return xml(reply)


@router.post("/twilio/voice/choice")
def choice(form=Depends(from_twilio), conn=Depends(connection, scope="function")):
    reply = VoiceResponse()
    if form.get("Digits") == "1":
        reply.say("Thank you. After the tone, tell us your name, the property address, and what's going on with the house.")
        reply.record(max_length=180, timeout=6, play_beep=True, transcribe=True, transcribe_callback="/hooks/twilio/transcript",
                     action="/hooks/twilio/voice/done")
    else:                                            # pressing nothing is not consent
        inbound.call_in(conn, form.get("From"), recording_ok=False)
        reply.say("No problem. This call is not recorded. We'll call you back at the number you're calling from. Goodbye.")
    return xml(reply)


@router.post("/twilio/voice/done")
def done(form=Depends(from_twilio)):
    reply = VoiceResponse()
    reply.say("Got it. We'll call you back soon. Goodbye.")
    return xml(reply)


@router.post("/twilio/transcript")
def transcript(form=Depends(from_twilio), conn=Depends(connection, scope="function")):
    inbound.call_in(conn, form.get("From") or form.get("Caller"), recording_ok=True, transcript=form.get("TranscriptionText"))
    return Response(status_code=204)


@router.post("/twilio/sms")
def text(form=Depends(from_twilio), conn=Depends(connection, scope="function")):
    inbound.text_in(conn, form.get("From"), form.get("Body"))
    return xml(MessagingResponse())


@router.post("/voice-agent")
async def voice_agent(request: Request, conn=Depends(connection, scope="function")):
    """Signed with VOICE_AGENT_SECRET: hex HMAC-SHA256 of the body in the X-Signature header."""
    body, secret = await request.body(), config.env("VOICE_AGENT_SECRET")
    if not secret or not hmac.compare_digest(hmac.new(secret.encode(), body, hashlib.sha256).hexdigest(),
                                             request.headers.get("x-signature", "")):
        raise HTTPException(403)
    try:
        lead = inbound.voice_agent(conn, json.loads(body))
    except ValueError as problem:
        raise HTTPException(422, str(problem)) from None
    return JSONResponse({"ok": True, "lead": lead})
