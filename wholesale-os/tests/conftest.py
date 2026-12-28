from datetime import datetime
from zoneinfo import ZoneInfo

import pytest
from cryptography.fernet import Fernet

import config
import db
import leads
import people
from ingest import matcher

LA = ZoneInfo("America/Los_Angeles")
KEYS = [k for group in config.CONNECTIONS.values() for k in group]


@pytest.fixture(autouse=True)
def sandbox(tmp_path, monkeypatch):
    """A private database, no real keys, dry run on, and nothing that can reach the internet."""
    monkeypatch.setattr(config, "load_env", lambda path=None: None)
    for key in KEYS + ["PUBLIC_BASE_URL", "TRUST_PROXY"]:
        monkeypatch.delenv(key, raising=False)
    monkeypatch.setenv("ENCRYPTION_KEY", Fernet.generate_key().decode())
    monkeypatch.setenv("DATABASE_PATH", str(tmp_path / "test.db"))
    config.settings.cache_clear()
    monkeypatch.setattr("socket.socket.connect", lambda *a: (_ for _ in ()).throw(AssertionError("a test tried to use the network")))
    yield
    config.settings.cache_clear()


@pytest.fixture
def conn():
    c = db.connect()
    yield c
    c.close()


@pytest.fixture
def clock(monkeypatch):
    """clock(2026, 12, 28, 17) sets the time in Las Vegas."""
    def set_to(*parts):
        moment = datetime(*parts, tzinfo=LA)
        monkeypatch.setattr(db, "now", lambda: moment)
        return moment
    set_to(2026, 12, 28, 17)
    return set_to


@pytest.fixture
def live(monkeypatch):
    monkeypatch.setitem(config.settings(), "dry_run", False)
    monkeypatch.setitem(config.brand(), "mailing_address", "PO Box 1, Las Vegas, NV 89101")
    monkeypatch.setitem(config.brand(), "phone", "(702) 555-0100")


@pytest.fixture
def seller(conn, clock):
    """A lead with one scrubbed, callable seller. Returns a maker."""
    def make(n=1, *, phone=None, scrubbed=True, state="NV", kind="seller", channel="driving", mail_state="NV", signal=None, **extra):
        apn = matcher.save_property(conn, f"161-22-110-{n:03}", f"{100 + n} Test St", "89122", city="Las Vegas", sqft=1500)
        owner = matcher.save_owner(conn, f"OWNER NUMBER {n}", f"{n} Mail Rd", mail_state)
        matcher.link_owner(conn, apn, owner)
        if signal:
            matcher.add_signal(conn, apn, signal, "test", n)
        lead, _ = leads.open_lead(conn, apn, channel)
        contact = people.add_contact(conn, name=f"Pat Seller{n}", phone=phone or f"70255501{n:02}", state=state, lead_id=lead, owner_id=owner, kind=kind, **extra)
        if scrubbed:
            db.update(conn, "contacts", contact, scrubbed_at=db.iso(), national_dnc=0, litigator=0)
        conn.commit()
        return lead, contact
    return make
