"""One owner, one password. Sessions are random tokens, stored only as hashes."""
import hashlib
import hmac
import secrets
import time
from collections import defaultdict
from datetime import timedelta

import db

COOKIE, LIFE = "moxie_session", timedelta(days=30)
_misses = defaultdict(list)


def _hash(password, salt):
    return hashlib.scrypt(password.encode(), salt=salt, n=2 ** 15, r=8, p=1, maxmem=2 ** 26).hex()


def set_password(conn, password):
    if len(password) < 10:
        raise SystemExit("Use at least 10 characters.")
    salt = secrets.token_bytes(16)
    db.set_fact(conn, "password", f"{salt.hex()}:{_hash(password, salt)}")
    conn.execute("DELETE FROM sessions")


def locked_out(who):
    """Five wrong tries in 15 minutes."""
    _misses[who] = [t for t in _misses[who] if time.time() - t < 900]
    return len(_misses[who]) >= 5


def login(conn, password, who):
    """Returns a session token, or None."""
    saved = db.get_fact(conn, "password")
    if not saved or locked_out(who):
        return None
    salt, digest = saved.split(":")
    if not hmac.compare_digest(_hash(password, bytes.fromhex(salt)), digest):
        _misses[who].append(time.time())
        return None
    _misses.pop(who, None)
    token = secrets.token_urlsafe(32)
    db.insert(conn, "sessions", token_hash=_token(token), created_at=db.iso(), expires_at=db.iso(db.now() + LIFE))
    return token


def _token(token):
    return hashlib.sha256(token.encode()).hexdigest()


def valid(conn, token):
    return bool(token) and bool(db.one(conn, "SELECT 1 FROM sessions WHERE token_hash = ? AND expires_at > ?", _token(token), db.iso()))


def logout(conn, token):
    conn.execute("DELETE FROM sessions WHERE token_hash = ?", (_token(token or ""),))
