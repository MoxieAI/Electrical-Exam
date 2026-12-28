"""Pages anyone can open: the seller page, the buyer deal sheet, privacy, and the stop link."""
import time
from collections import defaultdict

from fastapi import APIRouter, Depends, Form, HTTPException, Request
from fastapi.responses import RedirectResponse

import config
import db
import people
from outreach import inbound
from web.app import connection, page

router = APIRouter()
_seen = defaultdict(list)


def visitor(request):
    """Trust the proxy's address header only when told a proxy is in front."""
    if config.env("TRUST_PROXY") == "1" and request.headers.get("x-forwarded-for"):
        return request.headers["x-forwarded-for"].split(",")[-1].strip()
    return request.client.host if request.client else "unknown"


def too_many(who, limit=5, seconds=3600):
    now = time.time()
    _seen[who] = [t for t in _seen[who] if now - t < seconds] + [now]
    return len(_seen[who]) > limit


@router.get("/sell")
def sell(request: Request, sent: int = 0):
    return page(request, "sell.html", consent=inbound.consent_text(), sent=sent, error=None, form={})


@router.post("/sell")
def sell_send(request: Request, conn=Depends(connection, scope="function"), name: str = Form(""), phone: str = Form(""), email: str = Form(""),
              address: str = Form(""), zip: str = Form(""), situation: str = Form(""), consent: str = Form(""), website: str = Form("")):
    if website:                                      # a field people cannot see; only bots fill it in
        return RedirectResponse("/sell?sent=1", 303)
    form = dict(name=name[:120], phone=phone[:40], email=email[:200], address=address[:200], zip=zip[:10], situation=situation[:1000])
    try:
        if too_many("sell:" + visitor(request)):
            raise ValueError("That is a lot of requests from one place. Please call us instead.")
        inbound.web_form(conn, **form, consented=consent == "yes", ip=visitor(request), agent=request.headers.get("user-agent", ""))
    except ValueError as problem:
        return page(request, "sell.html", consent=inbound.consent_text(), sent=0, error=str(problem), form=form)
    return RedirectResponse("/sell?sent=1", 303)


@router.get("/privacy")
def privacy(request: Request):
    return page(request, "privacy.html")


@router.get("/terms")
def terms(request: Request):
    return page(request, "terms.html", consent=inbound.consent_text())


@router.get("/stop/{fingerprint}")
def stop_page(request: Request, fingerprint: str, done: int = 0):
    return page(request, "stop.html", done=done)


@router.post("/stop/{fingerprint}")
def stop(request: Request, fingerprint: str, conn=Depends(connection, scope="function")):
    if db.one(conn, "SELECT 1 FROM contacts WHERE phone_fp = ? OR email_fp = ?", fingerprint, fingerprint):
        people.opt_out(conn, fingerprint=fingerprint, reason="used the stop link", actor="public")
    return RedirectResponse(f"/stop/{fingerprint}?done=1", 303)


@router.get("/d/{token}")
def deal_sheet(request: Request, token: str, conn=Depends(connection, scope="function")):
    deal = db.one(conn, "SELECT d.*, p.address, p.city, p.zip, p.sqft, p.beds, p.baths, p.year_built, p.pool, l.id AS lead_id FROM deals d "
                  "JOIN leads l ON l.id = d.lead_id JOIN properties p ON p.apn = l.apn WHERE d.share_token = ? AND d.status = 'open'", token)
    if not deal:
        raise HTTPException(404)
    return page(request, "deal_sheet.html", deal=deal,
                offer=db.one(conn, "SELECT * FROM offers WHERE lead_id = ? ORDER BY id DESC", deal["lead_id"]),
                comps=db.all_rows(conn, "SELECT * FROM comps WHERE lead_id = ? AND renovated = 1 ORDER BY sold_date DESC", deal["lead_id"]),
                repairs=db.all_rows(conn, "SELECT * FROM repairs WHERE lead_id = ?", deal["lead_id"]),
                checks=db.all_rows(conn, "SELECT * FROM deal_checks WHERE deal_id = ?", deal["id"]))
