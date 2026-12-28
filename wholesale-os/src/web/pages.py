"""Every page behind the login."""
import json
from datetime import date, timedelta

from urllib.parse import urlencode

from fastapi import APIRouter, Depends, File, Form, Request, UploadFile
from fastapi.responses import FileResponse, PlainTextResponse, RedirectResponse, Response

import config
import db
import leads
import orchestrator
import people
import thinkers
from analysis import call_queue, comps as comping, repairs as fixing, score_leads, zip_calibrator
from analysis.underwrite import underwrite
from dispo import buyers as buying, contracts, deals as closing
from ingest import buyer_deeds, county, driving, matcher, tables
from outreach import lists, mail_batch, send
from reports import kpi, upkeep
from web import auth, workers
from web.app import LoginNeeded, Problem, connection, page
from web.public import visitor

router = APIRouter()
OWNER = "owner"


def owner(request: Request, conn=Depends(connection, scope="function")):
    if not auth.valid(conn, request.cookies.get(auth.COOKIE)):
        raise LoginNeeded
    return conn


def go(path):
    return RedirectResponse(path, 303)


def number(text, name, minimum=0):
    """'$45,000' and '45000' both work. Blank means not given."""
    text = str(text or "").strip()
    if not text:
        return None
    value = tables.money(text)
    if value is None or text.lstrip("$ ").startswith("-") or value < minimum:
        raise Problem(f"{name} needs to be a number, {minimum} or more.")
    return value


def real_day(text, name):
    try:
        return date.fromisoformat(text).isoformat()
    except ValueError:
        raise Problem(f"{name} needs a date.") from None


def tell(result, back):
    """Turn a worker's 'waiting' answer into a message instead of a silent nothing."""
    if result.get("status") == "waiting":
        raise Problem(result["note"])
    return go(back)


def get_lead(conn, lead_id):
    row = db.one(conn, "SELECT l.*, p.address, p.city, p.state, p.zip, p.sqft, p.beds, p.baths, p.year_built, p.stories, p.pool, p.photo, p.lat, p.lng, "
                 "o.name AS owner, o.mailing_address, o.out_of_state, s.points, s.grade, s.reasons FROM leads l JOIN properties p ON p.apn = l.apn "
                 "LEFT JOIN owners o ON o.id = l.owner_id LEFT JOIN scores s ON s.apn = l.apn WHERE l.id = ?", lead_id)
    if not row:
        raise Problem("That lead does not exist.")
    return row


# ---- login ----
@router.get("/login")
def login_page(request: Request, conn=Depends(connection, scope="function")):
    return page(request, "login.html", error=None, ready=bool(db.get_fact(conn, "password")))


@router.post("/login")
def login(request: Request, conn=Depends(connection, scope="function"), password: str = Form("")):
    who = visitor(request)
    token = auth.login(conn, password, who)
    if not token:
        text = "Too many tries. Wait 15 minutes." if auth.locked_out(who) else "That password is not right."
        return page(request, "login.html", error=text, ready=bool(db.get_fact(conn, "password")))
    reply = go("/")
    reply.set_cookie(auth.COOKIE, token, max_age=int(auth.LIFE.total_seconds()), httponly=True, samesite="lax",
                     secure=config.base_url().startswith("https://"))
    return reply


@router.post("/logout")
def logout(request: Request, conn=Depends(owner)):
    auth.logout(conn, request.cookies.get(auth.COOKIE))
    return go("/login")


# ---- today ----
@router.get("/")
def today(request: Request, conn=Depends(owner)):
    queue = db.all_rows(conn, "SELECT q.*, l.channel, l.sensitive, p.address, p.zip, c.name, c.kind, s.points FROM call_queue q JOIN leads l ON l.id = q.lead_id "
                        "JOIN properties p ON p.apn = l.apn LEFT JOIN contacts c ON c.id = q.contact_id LEFT JOIN scores s ON s.apn = l.apn "
                        "WHERE q.day = ? AND l.do_not_contact = 0 ORDER BY q.done_at IS NOT NULL, q.rank", db.local_day())
    return page(request, "today.html", queue=queue, waiting=[q for q in queue if not q["done_at"]], day=kpi.today(conn), goals=config.settings()["goals"],
                today=date.fromisoformat(db.local_day()),
                drafts=db.scalar(conn, "SELECT (SELECT COUNT(*) FROM messages WHERE status='draft') + (SELECT COUNT(*) FROM offers WHERE approved_at IS NULL "
                                 "AND result IS NULL) + (SELECT COUNT(*) FROM mail_batches WHERE status='draft')"),
                alerts=db.all_rows(conn, "SELECT * FROM alerts WHERE seen_at IS NULL ORDER BY id DESC LIMIT 6"),
                due=db.all_rows(conn, "SELECT x.*, p.address FROM deadlines x JOIN deals d ON d.id = x.deal_id JOIN leads l ON l.id = d.lead_id JOIN properties p "
                                "ON p.apn = l.apn WHERE x.done_at IS NULL AND d.status = 'open' ORDER BY x.due LIMIT 4"),
                held=db.one(conn, "SELECT error FROM job_runs WHERE worker = 'R16' ORDER BY id DESC"), problems=upkeep.quality(conn))


@router.post("/queue")
def rebuild_queue(conn=Depends(owner)):
    call_queue.run(conn)
    return go("/")


@router.post("/alerts/seen")
def alerts_seen(conn=Depends(owner)):
    conn.execute("UPDATE alerts SET seen_at = ? WHERE seen_at IS NULL", (db.iso(),))
    return go("/")


# ---- leads ----
@router.get("/leads")
def lead_list(request: Request, conn=Depends(owner), q: str = "", status: str = "open", channel: str = ""):
    where, args = ["1=1"], []
    if status == "open":
        where.append("l.status IN ('new','working','appointment','offer_out')")
    elif status:
        where.append("l.status = ?")
        args.append(status)
    if channel:
        where.append("l.channel = ?")
        args.append(channel)
    if q:
        where.append("(p.address LIKE ? OR o.name LIKE ? OR p.zip = ? OR p.apn LIKE ?)")
        args += [f"%{q}%", f"%{q}%", q, f"%{q}%"]
    rows = db.all_rows(conn, "SELECT l.*, p.address, p.zip, o.name AS owner, s.points, s.grade, s.reasons FROM leads l JOIN properties p ON p.apn = l.apn "
                       f"LEFT JOIN owners o ON o.id = l.owner_id LEFT JOIN scores s ON s.apn = l.apn WHERE {' AND '.join(where)} "
                       "ORDER BY COALESCE(s.points, 0) DESC, l.id DESC LIMIT 200", *args)
    return page(request, "leads.html", rows=rows, q=q, status=status, channel=channel)


@router.post("/leads")
def add_lead(conn=Depends(owner), address: str = Form(""), zip: str = Form(""), name: str = Form(""), phone: str = Form(""),
             channel: str = Form("fsbo"), asked_us: str = Form(""), agent: str = Form("")):
    if not matcher.address_key(address):
        raise Problem("Enter the property address.")
    apn = matcher.save_property(conn, address=address, zip=zip, city="Las Vegas")
    lead, _ = leads.open_lead(conn, apn, channel)
    if phone and not people.add_contact(conn, name=name, phone=phone, lead_id=lead, kind="agent" if agent else "seller", asked_us=bool(asked_us)):
        raise Problem("That phone number does not have 10 digits.")
    score_leads.score_one(conn, apn)
    return go(f"/leads/{lead}")


@router.get("/leads/{lead_id}")
def lead_page(request: Request, lead_id: int, conn=Depends(owner), saved: str = ""):
    lead = get_lead(conn, lead_id)
    contacts = []
    for c in db.all_rows(conn, "SELECT * FROM contacts WHERE lead_id = ? ORDER BY opted_out_at IS NOT NULL, bad_number, id", lead_id):
        contacts.append({"row": c, "consented": people.has_consent(conn, c["id"], "sms"), **{ch: send.check(conn, ch, contact_id=c["id"], lead_id=lead_id, approved_by=OWNER, log=False)
                                      for ch in ("manual_call", "sms", "email")}})
    return page(request, "lead.html", lead=lead, contacts=contacts, saved=saved, missing=leads.missing_pillars(lead), said=json.loads(lead["pillar_notes"] or "{}"),
                history=db.all_rows(conn, "SELECT * FROM conversations WHERE lead_id = ? ORDER BY id DESC LIMIT 40", lead_id),
                offers=db.all_rows(conn, "SELECT * FROM offers WHERE lead_id = ? ORDER BY id DESC", lead_id),
                signals=db.all_rows(conn, "SELECT * FROM signals WHERE apn = ? ORDER BY event_date DESC", lead["apn"]),
                listing=db.one(conn, "SELECT * FROM listings WHERE apn = ? ORDER BY seen_at DESC", lead["apn"]),
                thoughts=db.all_rows(conn, "SELECT * FROM thoughts WHERE lead_id = ? ORDER BY id DESC LIMIT 3", lead_id),
                deal=db.one(conn, "SELECT * FROM deals WHERE lead_id = ? ORDER BY id DESC", lead_id),
                foreclosure_ok=db.get_fact(conn, "nrs645f_attorney"), ai=thinkers.available())


@router.post("/leads/{lead_id}/call")
def call(request: Request, lead_id: int, conn=Depends(owner), contact_id: int = Form()):
    """The gate runs at the moment you tap. The number only appears if it says yes."""
    lead = get_lead(conn, lead_id)
    contact = db.one(conn, "SELECT * FROM contacts WHERE id = ? AND lead_id = ?", contact_id, lead_id)
    if not contact:
        raise Problem("That contact is not on this lead.")
    allowed, reasons = send.check(conn, "manual_call", contact_id=contact_id, lead_id=lead_id, approved_by=OWNER)
    return page(request, "call.html", lead=lead, contact=contact, allowed=allowed, reasons=reasons, outcomes=leads.OUTCOMES,
                said=json.loads(lead["pillar_notes"] or "{}"),
                last=db.one(conn, "SELECT * FROM conversations WHERE lead_id = ? AND summary != '' ORDER BY id DESC", lead_id))


@router.post("/leads/{lead_id}/log")
async def log(request: Request, lead_id: int, conn=Depends(owner)):
    form = await request.form()
    get_lead(conn, lead_id)
    if form.get("outcome") not in leads.OUTCOMES:
        raise Problem("Pick what happened on the call.")
    callback = real_day(form["callback"], "The call-back day") if form.get("callback") else None
    leads.log_call(conn, lead_id, form["outcome"], contact_id=int(form["contact_id"]) if form.get("contact_id") else None,
                   summary=str(form.get("summary", ""))[:2000], pillars={p: form.get(p, "") for p in leads.PILLARS},
                   notes={p: str(form.get(f"{p}_said", ""))[:300] for p in leads.PILLARS},
                   asking=number(form.get("asking"), "Asking price"), callback=callback)
    left = db.one(conn, "SELECT lead_id FROM call_queue WHERE day = ? AND done_at IS NULL", db.local_day())
    return go("/" if form.get("next") and left else f"/leads/{lead_id}?saved=call")


@router.post("/leads/{lead_id}/note")
def add_note(lead_id: int, conn=Depends(owner), note: str = Form("")):
    if note.strip():
        db.insert(conn, "conversations", lead_id=lead_id, direction="note", channel="note", summary=note.strip()[:4000], at=db.iso())
    return go(f"/leads/{lead_id}")


@router.post("/leads/{lead_id}/facts")
def lead_facts(lead_id: int, conn=Depends(owner), owner_name: str = Form(""), mailing_address: str = Form(""), mail_state: str = Form(""), apn: str = Form(""),
               sqft: str = Form(""), year_built: str = Form(""), stories: str = Form(""), beds: str = Form(""), baths: str = Form(""), address: str = Form(""), zip: str = Form("")):
    lead = get_lead(conn, lead_id)
    if apn and not matcher.clean_apn(apn):
        raise Problem("A Clark County parcel number has 11 digits.")
    current = lead["apn"]
    if not lead["address"] or lead["address"].startswith("Address not given"):
        if address:
            db.update(conn, "properties", current, key="apn", address=address, address_key=matcher.address_key(address))
    if apn and matcher.clean_apn(apn) != current:
        current = matcher.save_property(conn, apn, address or lead["address"], zip or lead["zip"])
    facts = {k: v for k, v in dict(sqft=number(sqft, "Square feet"), year_built=number(year_built, "Year built"), stories=number(stories, "Stories"),
                                   beds=number(beds, "Bedrooms"), baths=number(baths, "Bathrooms"), zip=zip or None).items() if v}
    if facts:
        db.update(conn, "properties", current, key="apn", **facts)
    if owner_name:
        who = matcher.save_owner(conn, owner_name, mailing_address, mail_state)
        matcher.link_owner(conn, current, who)
        db.update(conn, "leads", lead_id, owner_id=who)
    score_leads.score_one(conn, current)
    return go(f"/leads/{lead_id}?saved=facts")


@router.post("/leads/{lead_id}/contact")
def add_contact(lead_id: int, conn=Depends(owner), name: str = Form(""), phone: str = Form(""), email: str = Form(""), state: str = Form("NV"),
                kind: str = Form("seller"), asked_us: str = Form("")):
    lead = get_lead(conn, lead_id)
    if kind not in ("seller", "agent"):
        raise Problem("Pick owner or agent.")
    if state.upper() not in people.ZONES:
        raise Problem("Use a two-letter state, such as NV.")
    if not people.add_contact(conn, name=name, phone=phone, email=email, kind=kind, state=state, lead_id=lead_id,
                              owner_id=lead["owner_id"] if kind == "seller" else None, asked_us=bool(asked_us)):
        raise Problem("Enter a 10-digit phone number or a full email address.")
    return go(f"/leads/{lead_id}?saved=contact")


@router.post("/leads/{lead_id}/stop")
def stop_lead(lead_id: int, conn=Depends(owner)):
    for c in db.all_rows(conn, "SELECT * FROM contacts WHERE lead_id = ? AND kind = 'seller'", lead_id):
        people.opt_out(conn, fingerprint=c["phone_fp"] or c["email_fp"], reason="owner marked stop", actor=OWNER)
    people.stop_lead(conn, lead_id)
    return go(f"/leads/{lead_id}?saved=stop")


@router.post("/leads/{lead_id}/foreclosure")
def foreclosure_reviewed(lead_id: int, conn=Depends(owner)):
    if not db.get_fact(conn, "nrs645f_attorney"):
        raise Problem("Record your attorney's approval of the NRS 645F package under Setup first.")
    db.update(conn, "leads", lead_id, nrs645f_reviewed=1)
    db.audit(conn, OWNER, "nrs645f_reviewed", f"lead {lead_id}")
    return go(f"/leads/{lead_id}")


@router.post("/leads/{lead_id}/draft")
def write_draft(lead_id: int, conn=Depends(owner), contact_id: int = Form(), channel: str = Form("sms"), body: str = Form(""), subject: str = Form("")):
    if not body.strip() or channel not in ("sms", "email"):
        raise Problem("Write the message first.")
    if not db.one(conn, "SELECT 1 FROM contacts WHERE id = ? AND lead_id = ?", contact_id, lead_id):
        raise Problem("That contact is not on this lead.")
    send.draft(conn, channel, contact_id, body.strip(), subject=subject, lead_id=lead_id)
    return go("/approvals")


@router.post("/leads/{lead_id}/think")
def think(lead_id: int, conn=Depends(owner), agent: str = Form()):
    if agent not in thinkers.AGENTS:
        raise Problem("There is no agent with that name.")
    record = thinkers.lead_record(conn, lead_id)
    if agent in ("comp-analyst", "exit-strategist", "repair-scoper"):
        run = db.one(conn, "SELECT * FROM underwritings WHERE lead_id = ? ORDER BY id DESC", lead_id)
        if run:
            record |= {"inputs": json.loads(run["inputs"]), "numbers": json.loads(run["result"])}
        record["comps"] = [dict(r) for r in db.all_rows(conn, "SELECT * FROM comps WHERE lead_id = ?", lead_id)]
        record["repairs"] = [dict(r) for r in db.all_rows(conn, "SELECT item, amount, note FROM repairs WHERE lead_id = ?", lead_id)]
    try:
        thinkers.think(conn, agent, record, lead_id)
    except (db.NotReady, RuntimeError) as gap:
        raise Problem(str(gap)) from None
    return go(f"/leads/{lead_id}?saved=think#thoughts")


# ---- numbers for one house ----
def subject(lead):
    return {k: lead[k] for k in ("sqft", "year_built", "stories")}


@router.get("/leads/{lead_id}/offer")
def offer_page(request: Request, lead_id: int, conn=Depends(owner)):
    lead = get_lead(conn, lead_id)
    found = [dict(r) for r in db.all_rows(conn, "SELECT * FROM comps WHERE lead_id = ? ORDER BY sold_date DESC", lead_id)]
    run = db.one(conn, "SELECT * FROM underwritings WHERE lead_id = ? ORDER BY id DESC", lead_id)
    lines = db.all_rows(conn, "SELECT * FROM repairs WHERE lead_id = ?", lead_id)
    work = round(sum(r["amount"] for r in lines) * (1 + config.settings()["repair_contingency"]))
    today = date.fromisoformat(db.local_day())
    return page(request, "offer.html", lead=lead, comps=found, arv=comping.value(subject(lead), found, True, today), as_is=comping.value(subject(lead), found, False, today),
                lines=lines, work=work, catalog=fixing.CATALOG, levels=fixing.LEVELS, inputs=json.loads(run["inputs"]) if run else {},
                result=json.loads(run["result"]) if run else None, zip_pct=zip_calibrator.zip_pct(conn, lead["zip"]), ai=thinkers.available(),
                contingency=config.settings()["repair_contingency"], exits=closing.EXITS, deal=db.one(conn, "SELECT 1 FROM deals WHERE lead_id = ? AND status = 'open'", lead_id))


@router.post("/leads/{lead_id}/comps")
def add_comp(lead_id: int, conn=Depends(owner), address: str = Form(""), sold_price: str = Form(""), sold_date: str = Form(""), sqft: str = Form(""),
             distance_mi: str = Form(""), year_built: str = Form(""), stories: str = Form(""), adjustment: str = Form(""), renovated: str = Form("")):
    price = number(sold_price, "Sold price", 1)
    if not address or not price:
        raise Problem("A comp needs an address and a sold price.")
    less = str(adjustment).strip().startswith("-")
    extra = number(str(adjustment).strip().lstrip("-"), "Adjustment") or 0
    db.insert(conn, "comps", lead_id=lead_id, address=address, sold_price=price, sold_date=real_day(sold_date, "Sold date"), sqft=number(sqft, "Square feet"),
              distance_mi=number(distance_mi, "Distance"), year_built=number(year_built, "Year built"), stories=number(stories, "Stories"),
              adjustment=-extra if less else extra, renovated=int(renovated == "yes"), source="owner")
    return go(f"/leads/{lead_id}/offer#comps")


@router.post("/comps/{comp_id}/remove")
def remove_comp(comp_id: int, conn=Depends(owner)):
    lead = db.scalar(conn, "SELECT lead_id FROM comps WHERE id = ?", comp_id)
    conn.execute("DELETE FROM comps WHERE id = ?", (comp_id,))
    return go(f"/leads/{lead}/offer#comps")


@router.post("/leads/{lead_id}/repairs")
async def save_repairs(request: Request, lead_id: int, conn=Depends(owner)):
    form = await request.form()
    counts = {item: number(form.get(item), fixing.CATALOG[item][0]) for item in fixing.CATALOG}
    custom = [(str(form.get("custom_label") or "").strip(), number(form.get("custom_cost"), "Your own item"))]
    result = fixing.line_items(counts, [(label, cost) for label, cost in custom if label and cost])
    kept = db.all_rows(conn, "SELECT * FROM repairs WHERE lead_id = ? AND item LIKE 'custom:%'", lead_id)
    conn.execute("DELETE FROM repairs WHERE lead_id = ?", (lead_id,))
    for line in [*result["lines"], *({"item": r["item"], "label": r["note"], "qty": 1, "cost": r["amount"]} for r in kept)]:
        conn.execute("INSERT OR REPLACE INTO repairs (lead_id, item, amount, note) VALUES (?,?,?,?)",
                     (lead_id, line["item"], line["cost"], line["label"] if line["qty"] == 1 else f"{line['label']} x {line['qty']:g}"))
    return go(f"/leads/{lead_id}/offer#repairs")


@router.post("/repairs/{repair_id}/remove")
def remove_repair(repair_id: int, conn=Depends(owner)):
    lead = db.scalar(conn, "SELECT lead_id FROM repairs WHERE id = ?", repair_id)
    conn.execute("DELETE FROM repairs WHERE id = ?", (repair_id,))
    return go(f"/leads/{lead}/offer#repairs")


def read_inputs(form):
    arv = number(form.get("arv"), "After-repair value", 1)
    work = number(form.get("repairs"), "Repairs")
    if not arv or work is None:
        raise Problem("Enter the after-repair value and the repairs. Both are needed.")
    rate = number(form.get("loan_rate"), "Loan rate")
    return dict(arv=arv, repairs=work, fee=number(form.get("fee"), "Your fee"), inherited=number(form.get("inherited"), "SID or solar cost") or 0,
                asking=number(form.get("asking"), "Asking price"), as_is=number(form.get("as_is"), "As-is value"),
                make_ready=number(form.get("make_ready"), "Clean-up cost") or 0, rent=number(form.get("rent"), "Rent"),
                taxes_insurance=number(form.get("taxes_insurance"), "Taxes and insurance") or 0, payment=number(form.get("payment"), "Loan payment"),
                loan_rate=rate / 100 if rate else None, hoa=number(form.get("hoa"), "HOA") or 0, assignable=form.get("assignable", "yes") == "yes")


@router.post("/leads/{lead_id}/offer")
async def run_numbers(request: Request, lead_id: int, conn=Depends(owner)):
    form, lead = await request.form(), get_lead(conn, lead_id)
    inputs = read_inputs(form)
    found = [dict(r) for r in db.all_rows(conn, "SELECT * FROM comps WHERE lead_id = ?", lead_id)]
    sure = comping.value(subject(lead), found, True, date.fromisoformat(db.local_day()))["confidence"]
    result = underwrite(**inputs, confidence=sure, zip_pct=zip_calibrator.zip_pct(conn, lead["zip"]), in_foreclosure=bool(lead["in_foreclosure"]),
                        sensitive=bool(lead["sensitive"]))
    inputs["confidence"] = sure
    db.insert(conn, "underwritings", lead_id=lead_id, inputs=json.dumps(inputs), result=json.dumps(result), at=db.iso())
    db.update(conn, "leads", lead_id, projected_fee=result["spread"], **({"asking": inputs["asking"]} if inputs["asking"] else {}))
    score_leads.score_one(conn, lead["apn"])
    return go(f"/leads/{lead_id}/offer#result")


@router.post("/leads/{lead_id}/offers")
def create_offer(lead_id: int, conn=Depends(owner), amount: str = Form(""), exit: str = Form("Assignment")):
    run = db.one(conn, "SELECT * FROM underwritings WHERE lead_id = ? ORDER BY id DESC", lead_id)
    price = number(amount, "Offer", 1)
    if not run or not price:
        raise Problem("Run the numbers and enter an offer first.")
    inputs, result = json.loads(run["inputs"]), json.loads(run["result"])
    if exit in ("Assignment", "Double close") and price > result["never_above"]:
        raise Problem(f"${price:,.0f} is over your ceiling of ${result['never_above']:,.0f}. A buyer would not cover it with your fee. "
                      "Change the numbers if you have better information.")
    db.insert(conn, "offers", lead_id=lead_id, arv=inputs["arv"], arv_confidence=inputs["confidence"], repairs=inputs["repairs"], fee=result["fee"], method="ladder",
              amount=price, exit=exit, detail=run["result"], created_at=db.iso())
    return go("/approvals")


@router.post("/offers/{offer_id}/{step}")
def move_offer(offer_id: int, step: str, conn=Depends(owner)):
    offer = db.one(conn, "SELECT * FROM offers WHERE id = ?", offer_id)
    if not offer:
        raise Problem("That offer does not exist.")
    if step == "approve":
        db.update(conn, "offers", offer_id, approved_by=OWNER, approved_at=db.iso())
    elif step == "presented" and offer["approved_at"]:
        db.update(conn, "offers", offer_id, sent_at=db.iso())
        conn.execute("UPDATE leads SET status = 'offer_out' WHERE id = ? AND status IN ('new','working','appointment')", (offer["lead_id"],))
    elif step in ("accepted", "declined", "withdrawn"):
        db.update(conn, "offers", offer_id, result=step)
    else:
        raise Problem("Approve the offer before you present it.")
    db.audit(conn, OWNER, f"offer_{step}", f"offer {offer_id}")
    return go(f"/leads/{offer['lead_id']}#offers" if step != "approve" else "/approvals")


@router.get("/calc")
def calc_page(request: Request, conn=Depends(owner)):
    return page(request, "calc.html", inputs={}, result=None)


@router.post("/calc")
async def calc(request: Request, conn=Depends(owner)):
    inputs = read_inputs(await request.form())
    return page(request, "calc.html", inputs=inputs, result=underwrite(**inputs))


# ---- approvals ----
@router.get("/approvals")
def approvals(request: Request, conn=Depends(owner), done: str = "", why: str = ""):
    drafts = [{"row": m, "gate": send.check(conn, m["channel"], contact_id=m["contact_id"], lead_id=m["lead_id"], approved_by=OWNER, log=False)}
              for m in db.all_rows(conn, "SELECT m.*, c.name, p.address FROM messages m JOIN contacts c ON c.id = m.contact_id LEFT JOIN leads l ON l.id = m.lead_id "
                                   "LEFT JOIN properties p ON p.apn = l.apn WHERE m.status = 'draft' ORDER BY m.id")]
    return page(request, "approvals.html", drafts=drafts, done=done, why=why, letters=mail_batch.letters(),
                offers=db.all_rows(conn, "SELECT f.*, p.address, l.asking FROM offers f JOIN leads l ON l.id = f.lead_id JOIN properties p ON p.apn = l.apn "
                                   "WHERE f.result IS NULL AND f.sent_at IS NULL ORDER BY f.id"),
                batches=db.all_rows(conn, "SELECT * FROM mail_batches WHERE status != 'cancelled' ORDER BY id DESC LIMIT 5"),
                recent=db.all_rows(conn, "SELECT m.*, c.name FROM messages m JOIN contacts c ON c.id = m.contact_id WHERE m.status != 'draft' ORDER BY m.id DESC LIMIT 8"))


@router.post("/messages/{message_id}/approve")
def approve_message(message_id: int, conn=Depends(owner), body: str = Form("")):
    status, reasons = send.approve_and_send(conn, message_id, OWNER, body.strip() or None)

    return go("/approvals?" + urlencode({"done": status, "why": "; ".join(reasons)}))


@router.post("/messages/{message_id}/discard")
def discard_message(message_id: int, conn=Depends(owner)):
    conn.execute("UPDATE messages SET status = 'cancelled' WHERE id = ? AND status = 'draft'", (message_id,))
    return go("/approvals")


@router.post("/mail")
def build_mail(conn=Depends(owner), letter: str = Form("plain")):
    return tell(mail_batch.build(conn, letter), "/approvals#mail")


@router.get("/mail/{batch_id}")
def mail_page(request: Request, batch_id: int, conn=Depends(owner)):
    batch = db.one(conn, "SELECT * FROM mail_batches WHERE id = ?", batch_id)
    if not batch:
        raise Problem("That batch does not exist.")
    pieces = db.all_rows(conn, "SELECT m.*, o.name, o.mailing_address, p.address FROM mail_pieces m JOIN owners o ON o.id = m.owner_id JOIN leads l ON l.id = m.lead_id "
                         "JOIN properties p ON p.apn = l.apn WHERE m.batch_id = ?", batch_id)
    try:
        sample = mail_batch.render(batch["letter"], pieces[0]["name"], pieces[0]["address"], pieces[0]["code"]) if pieces else ""
    except db.NotReady as gap:
        sample = str(gap)
    return page(request, "mail.html", batch=batch, pieces=pieces, sample=sample)


@router.post("/mail/{batch_id}/{step}")
def move_mail(batch_id: int, step: str, conn=Depends(owner)):
    if step == "approve":
        mail_batch.approve(conn, batch_id, OWNER)
    elif step == "cancel":
        conn.execute("UPDATE mail_batches SET status = 'cancelled' WHERE id = ? AND status = 'draft'", (batch_id,))
    elif step == "file":
        try:
            return download(mail_batch.export(conn, batch_id), f"mail-{batch_id}.csv")
        except db.NotReady as gap:
            raise Problem(str(gap)) from None
    return go(f"/mail/{batch_id}")


@router.post("/returned")
def mail_returned(conn=Depends(owner), code: str = Form("")):
    if not mail_batch.returned(conn, code):
        raise Problem("No letter has that code.")
    return go("/approvals#mail")


# ---- driving ----
@router.get("/drive")
def drive_page(request: Request, conn=Depends(owner), saved: int = 0):
    week = db.scalar(conn, "SELECT COUNT(*) FROM leads WHERE channel = 'driving' AND created_at >= ?", db.iso(db.now() - timedelta(days=7)))
    return page(request, "drive.html", saved=saved, week=week)


@router.post("/drive")
async def drive(conn=Depends(owner), address: str = Form(""), zip: str = Form(""), note: str = Form(""), lat: str = Form(""), lng: str = Form(""),
                vacant: str = Form(""), worst: str = Form(""), photo: UploadFile | None = File(None)):
    try:
        if not matcher.address_key(address):
            raise ValueError("Enter the address, even if it is only the number and street.")
        lead, _ = driving.save(conn, address, zip, note, await photo.read() if photo and photo.filename else None,
                               float(lat) if lat else None, float(lng) if lng else None, bool(vacant), bool(worst))
    except ValueError as problem:
        raise Problem(str(problem)) from None
    return go(f"/drive?saved={lead}")


@router.get("/photos/{name}")
def photo(name: str, conn=Depends(owner)):
    folder = (config.db_path().parent / "photos").resolve()
    file = (folder / name).resolve()
    if file.parent != folder or not file.is_file():
        raise Problem("That photo is gone.")
    return FileResponse(file)


# ---- buyers ----
@router.get("/buyers")
def buyer_list(request: Request, conn=Depends(owner)):
    buying.regrade(conn)
    return page(request, "buyers.html", rows=db.all_rows(conn, "SELECT * FROM buyers ORDER BY grade, purchases_12mo DESC, id"))


async def buyer_form(request, conn, buyer_id=None):
    form = await request.form()
    entity = str(form.get("entity") or "").strip()
    if not entity and not str(form.get("person") or "").strip():
        raise Problem("Enter a company or a person.")
    pct = number(form.get("max_arv_pct"), "Most they pay")
    values = dict(entity=entity, person=str(form.get("person") or "").strip(), zips=json.dumps(sorted(set(z for z in str(form.get("zips") or "").replace(",", " ").split() if z.isdigit()))),
                  price_min=number(form.get("price_min"), "Lowest price"), price_max=number(form.get("price_max"), "Highest price"), max_rehab=number(form.get("max_rehab"), "Most rehab"),
                  max_arv_pct=pct / 100 if pct and pct > 1 else pct, target_profit=number(form.get("target_profit"), "Target profit"), pays=form.get("pays") or None,
                  close_days=number(form.get("close_days"), "Days to close"), purchases_12mo=number(form.get("purchases_12mo"), "Bought this year") or 0,
                  last_paid=form.get("last_paid"), notes=form.get("notes"))
    old = db.one(conn, "SELECT * FROM buyers WHERE id = ?", buyer_id) if buyer_id else None
    values["funds_verified_at"] = (old["funds_verified_at"] if old and old["funds_verified_at"] else db.iso()) if form.get("funds") else None
    values["agreed_to_deals_at"] = (old["agreed_to_deals_at"] if old and old["agreed_to_deals_at"] else db.iso()) if form.get("agreed") else None
    values["interviewed_at"] = old["interviewed_at"] if old and old["interviewed_at"] else db.iso() if form.get("interviewed") else None
    if buyer_id:
        db.update(conn, "buyers", buyer_id, **values)
    else:
        buyer_id = db.insert(conn, "buyers", **values, closed_with_us=0, fell_through=0)
    if form.get("phone") or form.get("email"):
        if not people.add_contact(conn, name=values["person"] or entity, phone=form.get("phone"), email=form.get("email"), kind="buyer", buyer_id=buyer_id):
            raise Problem("Enter a 10-digit phone number or a full email address.")
    buying.regrade(conn)
    return buyer_id


@router.post("/buyers")
async def add_buyer(request: Request, conn=Depends(owner)):
    return go(f"/buyers/{await buyer_form(request, conn)}")


@router.get("/buyers/{buyer_id}")
def buyer_page(request: Request, buyer_id: int, conn=Depends(owner)):
    row = db.one(conn, "SELECT * FROM buyers WHERE id = ?", buyer_id)
    if not row:
        raise Problem("That buyer does not exist.")
    return page(request, "buyer.html", b=row, contacts=db.all_rows(conn, "SELECT * FROM contacts WHERE buyer_id = ?", buyer_id),
                seen=db.all_rows(conn, "SELECT r.*, p.address FROM releases r JOIN deals d ON d.id = r.deal_id JOIN leads l ON l.id = d.lead_id JOIN properties p ON p.apn = l.apn "
                                 "WHERE r.buyer_id = ? ORDER BY r.id DESC", buyer_id))


@router.post("/buyers/{buyer_id}")
async def save_buyer(request: Request, buyer_id: int, conn=Depends(owner)):
    await buyer_form(request, conn, buyer_id)
    return go(f"/buyers/{buyer_id}")


# ---- deals ----
@router.get("/deals")
def deal_list(request: Request, conn=Depends(owner)):
    return page(request, "deals.html", rows=db.all_rows(conn, "SELECT d.*, p.address, (SELECT MIN(due) FROM deadlines x WHERE x.deal_id = d.id AND x.done_at IS NULL) AS next_due, "
                "(SELECT COUNT(*) FROM deal_checks k WHERE k.deal_id = d.id AND k.status = 'open') AS open_checks FROM deals d JOIN leads l ON l.id = d.lead_id "
                "JOIN properties p ON p.apn = l.apn ORDER BY d.status != 'open', d.closes DESC"))


@router.post("/leads/{lead_id}/deal")
def sign_deal(lead_id: int, conn=Depends(owner), price: str = Form(""), fee: str = Form(""), exit: str = Form("Assignment"), closes: str = Form(""), inspection_ends: str = Form("")):
    try:
        deal = closing.sign(conn, lead_id, number(price, "Contract price", 1) or 0, number(fee, "Your fee") or 0, exit, real_day(closes, "Closing"),
                            real_day(inspection_ends, "Inspection end") if inspection_ends else None)
    except (ValueError, db.NotReady) as gap:
        raise Problem(str(gap)) from None
    return go(f"/deals/{deal}")


@router.get("/deals/{deal_id}")
def deal_page(request: Request, deal_id: int, conn=Depends(owner)):
    deal = db.one(conn, "SELECT d.*, p.address, p.city, p.zip, l.sensitive, l.in_foreclosure FROM deals d JOIN leads l ON l.id = d.lead_id JOIN properties p ON p.apn = l.apn WHERE d.id = ?", deal_id)
    if not deal:
        raise Problem("That deal does not exist.")
    offer = db.one(conn, "SELECT * FROM offers WHERE lead_id = ? ORDER BY id DESC", deal["lead_id"])
    ceiling = underwrite(arv=offer["arv"], repairs=offer["repairs"] or 0, fee=0, zip_pct=zip_calibrator.zip_pct(conn, deal["zip"]))["buyer_price"] if offer and offer["arv"] else None
    return page(request, "deal.html", deal=deal, ceiling=ceiling, wire_ready=closing.wire_ready(deal), sources=closing.PHONE_SOURCES[:2], checks_info=closing.CHECKS,
                deadlines=db.all_rows(conn, "SELECT * FROM deadlines WHERE deal_id = ? ORDER BY due", deal_id), today=db.local_day(),
                checks=db.all_rows(conn, "SELECT * FROM deal_checks WHERE deal_id = ?", deal_id), split=closing.split_check(deal["fee"] or 0),
                matches=buying.rank(conn, deal["zip"], deal["sale_price"] or 0, offer["repairs"] if offer else 0, offer["arv"] if offer else 0)[:8],
                releases=db.all_rows(conn, "SELECT r.*, b.entity, b.person, b.grade FROM releases r JOIN buyers b ON b.id = r.buyer_id WHERE r.deal_id = ? ORDER BY r.opens_at, r.fit DESC", deal_id),
                buyer=db.one(conn, "SELECT * FROM buyers WHERE id = ?", deal["buyer_id"]) if deal["buyer_id"] else None, share=f"{config.base_url()}/d/{deal['share_token']}",
                papers=[(n, contracts.status(conn, n)) for n in contracts.files()])


@router.post("/deals/{deal_id}/deadline/{deadline_id}")
def finish_deadline(deal_id: int, deadline_id: int, conn=Depends(owner)):
    conn.execute("UPDATE deadlines SET done_at = CASE WHEN done_at IS NULL THEN ? END WHERE id = ? AND deal_id = ?", (db.iso(), deadline_id, deal_id))
    return go(f"/deals/{deal_id}#dates")


@router.post("/deals/{deal_id}/check/{item}")
def save_check(deal_id: int, item: str, conn=Depends(owner), status: str = Form("open"), amount: str = Form(""), note: str = Form("")):
    if item not in closing.CHECKS or status not in ("open", "clear", "problem"):
        raise Problem("Pick open, clear or problem.")
    conn.execute("UPDATE deal_checks SET status = ?, amount = ?, note = ?, checked_at = ? WHERE deal_id = ? AND item = ?",
                 (status, number(amount, "Amount"), note[:500], db.iso(), deal_id, item))
    return go(f"/deals/{deal_id}#checks")


@router.post("/deals/{deal_id}/{step}")
async def move_deal(request: Request, deal_id: int, step: str, conn=Depends(owner)):
    form = await request.form()
    deal = db.one(conn, "SELECT * FROM deals WHERE id = ?", deal_id)
    if not deal:
        raise Problem("That deal does not exist.")
    get = lambda name: str(form.get(name) or "").strip()          # noqa: E731
    try:
        if step == "title":
            closing.set_title(conn, deal_id, get("company"), get("phone"), get("source"))
        elif step == "wire":
            closing.verify_wire(conn, deal_id, bool(get("dialed")), bool(get("read_back")))
        elif step == "freeze":
            closing.freeze_wire(conn, deal_id, get("why"))
        elif step == "unfreeze":
            closing.clear_freeze(conn, deal_id)
        elif step == "release":
            return tell(buying.release(conn, deal_id), f"/deals/{deal_id}#buyers")
        elif step == "buyer":
            if not db.one(conn, "SELECT 1 FROM buyers WHERE id = ?", get("buyer_id")):
                raise ValueError("Pick a buyer.")
            db.update(conn, "deals", deal_id, buyer_id=int(get("buyer_id")))
        elif step == "access":
            db.update(conn, "deals", deal_id, access_notes=get("access_notes")[:500], sale_price=number(get("sale_price"), "Price to buyer") or deal["sale_price"])
        elif deal["status"] != "open":
            raise ValueError("This deal is already finished.")
        elif step == "close":
            closing.close(conn, deal_id, number(get("sale_price"), "Sale price") or 0, number(get("fee"), "Fee") or 0)
        elif step == "fall":
            closing.fall_through(conn, deal_id, get("why") or "No reason given", bool(get("buyers_fault")))
        else:
            raise ValueError("That button does nothing.")
    except (ValueError, db.NotReady) as gap:
        raise Problem(str(gap)) from None
    return go(f"/deals/{deal_id}")


@router.get("/deals/{deal_id}/paper/{name}")
def paper_page(request: Request, deal_id: int, name: str, conn=Depends(owner)):
    if name not in contracts.files():
        raise Problem("That contract is not in templates/contracts.")
    known = contracts.values_for(conn, deal_id)
    return page(request, "paper.html", deal_id=deal_id, name=name, status=contracts.status(conn, name), blanks=[(b, known.get(b, "")) for b in contracts.blanks(name)])


@router.post("/deals/{deal_id}/paper/{name}")
async def fill_paper(request: Request, deal_id: int, name: str, conn=Depends(owner)):
    job = contracts.fill(conn, name, dict(await request.form()))
    if job["status"] == "waiting":
        raise Problem(job["note"])
    return Response(job["text"], media_type="text/plain; charset=utf-8", headers={"Content-Disposition": f'attachment; filename="deal-{deal_id}-{name.rsplit(".", 1)[0]}.txt"'})


# ---- numbers, lists, workers, setup ----
@router.get("/numbers")
def numbers(request: Request, conn=Depends(owner)):
    return page(request, "numbers.html", week=kpi.numbers(conn, 7), month=kpi.numbers(conn, 30), channels=kpi.by_channel(conn), goals=config.settings()["goals"],
                targets=config.settings()["kpi_targets"], change=json.loads(db.get_fact(conn, "weekly_change", "null")), today=db.local_day(),
                spend=db.all_rows(conn, "SELECT * FROM spend ORDER BY id DESC LIMIT 10"))


@router.post("/spend")
def add_spend(conn=Depends(owner), channel: str = Form(""), amount: str = Form(""), spent_at: str = Form(""), note: str = Form("")):
    value = number(amount, "Amount")
    if channel not in {*leads.CHANNELS, "software", "legal", "other"} or not value:
        raise Problem("Pick what the money was for and enter an amount.")
    db.insert(conn, "spend", channel=channel, amount=value, spent_at=real_day(spent_at or db.local_day(), "Date"), note=note[:200])
    return go("/numbers#spend")


IMPORTS = {"assessor": "Assessor owners", "tax": "Treasurer tax list (PDF)", "foreclosure": "Foreclosure notices", "probate": "Probate cases", "hoa_lien": "HOA liens",
           "eviction": "Evictions", "deeds": "Recorded deeds", "trace": "Skip trace results", "scrub": "DNC and litigator scrub"}


@router.get("/import")
def import_page(request: Request, conn=Depends(owner), done: str = "", rows: int = 0, note: str = ""):
    return page(request, "import.html", kinds=IMPORTS, done=IMPORTS.get(done), rows=rows, note=note, problems=upkeep.quality(conn),
                trace=len(lists.trace_batch(conn)), per_hit=config.settings()["caps"]["skip_trace_usd_per_hit"])


@router.post("/import")
def import_file(conn=Depends(owner), kind: str = Form(""), file: UploadFile = File()):
    data = file.file.read()
    if kind not in IMPORTS or not data:
        raise Problem("Pick what the file is, then choose the file.")
    try:
        if kind == "assessor":
            result = county.load_assessor(conn, data)
        elif kind == "tax":
            result = county.load_tax_list(conn, data, (file.filename or "tax list")[:80])
        elif kind == "deeds":
            result = county.load_deeds(conn, data)
            buyer_deeds.run(conn)
            zip_calibrator.run(conn)
        elif kind == "trace":
            result = lists.import_trace(conn, data)
        elif kind == "scrub":
            result = lists.import_scrub(conn, data)
        else:
            result = county.load_notices(conn, data, kind)
    except ValueError as problem:
        raise Problem(str(problem)) from None
    if kind not in ("trace", "scrub", "deeds"):
        matcher.run(conn)
        score_leads.run(conn)

    return go("/import?" + urlencode({"done": kind, "rows": result["rows"], "note": result["note"] or ""}))


def download(text, name):
    return PlainTextResponse(text, media_type="text/csv", headers={"Content-Disposition": f'attachment; filename="{name}"'})


@router.post("/export/trace")
def export_trace(conn=Depends(owner)):
    if not lists.trace_batch(conn):
        raise Problem("No leads need a phone number right now, or today's cap is used up.")
    return download(lists.export_trace(conn), f"skip-trace-{db.local_day()}.csv")


@router.post("/export/scrub")
def export_scrub(conn=Depends(owner)):
    db.audit(conn, OWNER, "export_scrub", "phone numbers")
    return download(lists.export_scrub(conn), f"dnc-scrub-{db.local_day()}.csv")


@router.get("/panel")
def panel(request: Request, conn=Depends(owner)):
    return page(request, "panel.html", circuits=workers.panel(conn), thinkers=workers.THINKERS, in_code=workers.IN_CLAUDE_CODE, ai=thinkers.available(),
                spent=upkeep.ai_spent_today(conn), cap=config.settings()["caps"]["ai_usd_per_day"])


@router.post("/panel/{job}")
def run_job(job: str, conn=Depends(owner)):
    jobs = {name.replace(" ", "-"): step for name, _, step in orchestrator.SCHEDULE}
    if job not in jobs:
        raise Problem("There is no job with that name.")
    try:
        jobs[job](conn)
    except Exception as problem:                     # noqa: BLE001 - already logged by the job; tell the owner plainly
        conn.commit()
        raise Problem(f"That run failed: {problem}") from None
    return go("/panel")


@router.get("/setup")
def setup(request: Request, conn=Depends(owner)):
    return page(request, "setup.html", links=[(n, config.connected(n), keys) for n, keys in config.CONNECTIONS.items()], base=config.base_url(),
                approvals={k: db.get_fact(conn, k) for k in ("nrs645f_attorney", "attorney:Novation", "attorney:Subject-to")},
                papers=[(n, contracts.status(conn, n)) for n in contracts.files()], today=db.local_day(),
                blocked=db.all_rows(conn, "SELECT * FROM audit_log WHERE action LIKE 'gate:%' ORDER BY id DESC LIMIT 12"),
                stops=db.scalar(conn, "SELECT COUNT(*) FROM suppressions"))


@router.post("/setup/approval")
def record_approval(conn=Depends(owner), what: str = Form(""), attorney: str = Form(""), approved_on: str = Form("")):
    day = real_day(approved_on, "Approval date")
    if not attorney.strip():
        raise Problem("Enter the attorney's name.")
    if what in ("nrs645f_attorney", "attorney:Novation", "attorney:Subject-to"):
        db.set_fact(conn, what, f"{attorney.strip()}, {day}")
        db.audit(conn, OWNER, "attorney_approval", what)
    elif what in contracts.files():
        contracts.approve(conn, what, attorney, day)
    else:
        raise Problem("Pick what was approved.")
    return go("/setup")


@router.get("/more")
def more(request: Request, conn=Depends(owner)):
    return page(request, "more.html")
