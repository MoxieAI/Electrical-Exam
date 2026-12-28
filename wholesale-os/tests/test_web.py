"""The website: who gets in, what each page shows, and doors for the phone company."""
import hashlib
import hmac
import json
import re

import pytest
from fastapi.testclient import TestClient
from twilio.request_validator import RequestValidator

import db
import demo_data
from web import auth, pages, public
from web.app import Problem, create_app

SITE = "http://testserver"
SAME = {"origin": SITE}


@pytest.fixture
def web(conn, clock, monkeypatch):
    monkeypatch.setattr(TestClient, "__test__", False, raising=False)
    monkeypatch.setenv("PUBLIC_BASE_URL", SITE)
    auth._misses.clear()
    public._seen.clear()
    demo_data.load(conn)
    auth.set_password(conn, "correct horse")
    conn.commit()
    return TestClient(create_app(), headers=SAME, follow_redirects=False)


@pytest.fixture
def owner(web):
    assert web.post("/login", data={"password": "correct horse"}).status_code == 303
    return web


PAGES = ["/", "/leads", "/leads/1", "/leads/5/offer", "/calc", "/approvals", "/drive", "/buyers", "/buyers/1", "/deals", "/numbers", "/import", "/panel", "/setup", "/more"]


@pytest.mark.parametrize("path", PAGES + ["/deals/1", "/photos/x.jpg", "/mail/1"])
def test_nothing_private_opens_without_the_password(web, path):
    reply = web.get(path)
    assert (reply.status_code, reply.headers["location"]) == (303, "/login")


def test_no_button_works_without_the_password(web, conn):
    before = [tuple(r) for r in conn.execute("SELECT status, do_not_contact FROM leads")]
    for path in ("/leads/1/stop", "/export/scrub", "/panel/queue", "/setup/approval", "/offers/1/approve", "/deals/1/close"):
        assert web.post(path, data={}).headers.get("location") == "/login", path
    assert before == [tuple(r) for r in conn.execute("SELECT status, do_not_contact FROM leads")]


def test_every_route_but_the_public_ones_asks_for_the_owner():
    for route in pages.router.routes:
        names = {d.call.__name__ for d in route.dependant.dependencies}
        assert "owner" in names or route.path in ("/login", "/logout"), route.path


def test_every_page_loads(owner):
    for path in PAGES:
        reply = owner.get(path)
        assert reply.status_code == 200 and "didn't go through" not in reply.text, path
        assert not re.search(r"\sstyle=|\son\w+=|<script>", reply.text), f"{path} has something the security policy would block"


def test_five_wrong_passwords_lock_the_door(web):
    for _ in range(5):
        web.post("/login", data={"password": "wrong"})
    assert "location" not in web.post("/login", data={"password": "correct horse"}).headers


def test_the_cookie_is_locked_down_and_logout_kills_it(owner, conn):
    cookie = owner.post("/login", data={"password": "correct horse"}).headers["set-cookie"].lower()
    assert "httponly" in cookie and "samesite" in cookie
    token = owner.cookies[auth.COOKIE]
    assert not db.one(conn, "SELECT 1 FROM sessions WHERE token_hash = ?", token)            # only a hash is stored
    owner.post("/logout")
    owner.cookies.set(auth.COOKIE, token)
    assert owner.get("/").headers["location"] == "/login"


def test_other_websites_cannot_press_your_buttons(owner):
    assert owner.post("/leads/1/stop", headers={"origin": "https://evil.example"}).status_code == 403
    assert owner.post("/leads/1/stop", headers={"origin": "null"}).status_code == 403


def test_security_headers(web):
    headers = web.get("/sell").headers
    assert "frame-ancestors 'none'" in headers["content-security-policy"] and "unsafe" not in headers["content-security-policy"]
    assert headers["x-content-type-options"] == "nosniff" and headers["cache-control"] == "no-store"


def test_typed_html_shows_as_text(owner):
    owner.post("/leads/5/note", data={"note": "<script>alert(1)</script>"})
    text = owner.get("/leads/5").text
    assert "&lt;script&gt;alert(1)" in text and "<script>alert(1)" not in text


def test_photos_cannot_reach_other_files(owner, conn):
    for name in ("..%2Ftest.db", "%2e%2e%2ftest.db", "test.db"):
        reply = owner.get(f"/photos/{name}")
        assert reply.status_code in (400, 404) and b"SQLite" not in reply.content
    with pytest.raises(Problem):
        pages.photo("../test.db", conn)


def seller_form(web, **k):
    return web.post("/sell", data={"name": "Web Person", "phone": "702-555-0188", "address": "9 Fake Ln", "zip": "89110", **k})


def test_seller_page(web, conn):
    page = web.get("/sell").text
    box = re.search(r'<input type="checkbox" name="consent"[^>]*>', page)[0]
    assert "checked" not in box and "required" not in box                                    # consent is a real choice
    assert "not a licensed broker" in page and "may assign" in page
    assert seller_form(web).headers["location"] == "/sell?sent=1"
    assert db.scalar(conn, "SELECT COUNT(*) FROM leads WHERE channel = 'website'") == 1
    assert "10-digit" in seller_form(web, phone="123").text


def test_bots_and_floods_are_dropped(web, conn):
    seller_form(web, website="http://spam")
    assert db.scalar(conn, "SELECT COUNT(*) FROM leads WHERE channel = 'website'") == 0
    replies = [seller_form(web, phone=f"70255502{n:02}", address=f"{n} Flood St") for n in range(7)]
    assert "a lot of requests" in replies[-1].text and db.scalar(conn, "SELECT COUNT(*) FROM leads WHERE channel = 'website'") == 5


def test_stop_link_needs_a_press_not_just_a_visit(web, conn):
    mark = db.scalar(conn, "SELECT phone_fp FROM contacts LIMIT 1")
    web.get(f"/stop/{mark}")                                                                # mail scanners open links
    assert db.scalar(conn, "SELECT COUNT(*) FROM suppressions") == 0
    web.post(f"/stop/{mark}")
    assert db.scalar(conn, "SELECT COUNT(*) FROM suppressions") == 1


def twilio(web, path, token="tok", **form):
    form = {"From": "+17025550190", **form}
    return web.post(path, data=form, headers={"X-Twilio-Signature": RequestValidator(token).compute_signature(SITE + path, form)})


def test_twilio_must_prove_itself(web, conn, monkeypatch):
    assert twilio(web, "/hooks/twilio/sms", Body="hi").status_code == 403                     # no key set: closed
    monkeypatch.setenv("TWILIO_AUTH_TOKEN", "tok")
    assert twilio(web, "/hooks/twilio/sms", token="other", Body="hi").status_code == 403
    assert twilio(web, "/hooks/twilio/sms", Body="I want to sell").status_code == 200
    assert db.scalar(conn, "SELECT COUNT(*) FROM leads WHERE channel = 'inbound_text'") == 1
    twilio(web, "/hooks/twilio/sms", Body="STOP")
    assert db.scalar(conn, "SELECT do_not_contact FROM leads WHERE channel = 'inbound_text'") == 1


def test_a_caller_is_asked_before_recording(web, conn, monkeypatch):
    monkeypatch.setenv("TWILIO_AUTH_TOKEN", "tok")
    first = twilio(web, "/hooks/twilio/voice").text
    assert "<Record" not in first and "press 1" in first
    assert "<Record" not in twilio(web, "/hooks/twilio/voice/choice").text                    # silence is a no
    assert "<Record" in twilio(web, "/hooks/twilio/voice/choice", Digits="1").text


def test_the_phone_agent_door(web, conn, monkeypatch):
    def ring(secret="s", **call):
        body = json.dumps({"direction": "inbound", "phone": "7025550191", "address": "4 Fake Ln", "summary": "Wants out", "motivation": "Inherited", **call}).encode()
        return web.post("/hooks/voice-agent", content=body, headers={"X-Signature": hmac.new(secret.encode(), body, hashlib.sha256).hexdigest()})
    assert ring().status_code == 403
    monkeypatch.setenv("VOICE_AGENT_SECRET", "s")
    assert ring("wrong").status_code == 403
    assert ring(direction="outbound").status_code == 422
    assert ring(transcript="private words").status_code == 200
    assert db.scalar(conn, "SELECT transcript_enc FROM conversations ORDER BY id DESC") is None      # no recording consent, no transcript


def test_the_foreclosure_lock_shows_on_the_page_and_hides_the_number(owner, conn):
    lead = db.scalar(conn, "SELECT id FROM leads WHERE in_foreclosure = 1")
    contact = db.scalar(conn, "SELECT id FROM contacts WHERE lead_id = ?", lead)
    assert "NRS 645F" in owner.get(f"/leads/{lead}").text
    reply = owner.post(f"/leads/{lead}/call", data={"contact_id": contact}).text
    assert "Don't call" in reply and "tel:" not in reply


def test_a_deal_from_offer_to_buyer_sheet(owner, conn):
    owner.post("/leads/5/offers", data={"arv": "359000", "repairs": "50000", "fee": "20000", "amount": "180000", "exit": "Assignment"})
    offer = db.one(conn, "SELECT * FROM offers")
    if offer is None:                                                                      # the offer is saved from the last run of the numbers
        owner.post("/leads/5/offer", data={"arv": "359000", "repairs": "50000", "fee": "20000"})
        owner.post("/leads/5/offers", data={"amount": "180000", "exit": "Assignment"})
        offer = db.one(conn, "SELECT * FROM offers")
    assert owner.post(f"/offers/{offer['id']}/presented").status_code == 400                  # refused: not approved yet
    for step in ("approve", "presented", "accepted"):
        assert owner.post(f"/offers/{offer['id']}/{step}").status_code == 303, step
    reply = owner.post("/leads/5/deal", data={"price": "$180,000", "fee": "20,000", "exit": "Assignment", "closes": "2027-01-29"})
    page = owner.get(reply.headers["location"]).text
    assert "Not verified. Send no money yet" in page and "a buyer can pay up to" in page
    sheet = owner.get("/d/" + db.scalar(conn, "SELECT share_token FROM deals")).text
    assert "selling its interest in that contract" in sheet and "do not own the property" in sheet and "Rivera" not in sheet and "180,000" not in sheet
    assert owner.get("/d/guess").status_code == 404


def test_bad_input_gets_plain_words(owner):
    assert "needs to be a number" in owner.post("/calc", data={"arv": "lots", "repairs": "1"}).text
    assert "does not exist" in owner.get("/leads/999").text
    assert "None of the column names" in owner.post("/import", data={"kind": "assessor"}, files={"file": ("a.csv", b"x,y\n1,2")}).text


def test_import_names_the_columns_it_ignored(owner):
    file = ("a.csv", b"APN,Owner Name,Zoning\n161-22-110-099,DOE JANE,R1\n")
    where = owner.post("/import", data={"kind": "assessor"}, files={"file": file}).headers["location"]
    assert "Columns not used: Zoning" in owner.get(where).text
