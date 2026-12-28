"""Encrypts phone numbers, emails and transcripts. Hashes let us look them up without decrypting."""
import base64
import hashlib
import hmac
import re

from cryptography.fernet import Fernet

from config import env


def _key():
    key = env("ENCRYPTION_KEY")
    if not key:
        raise RuntimeError("ENCRYPTION_KEY is missing. Run: python src/cli.py init")
    return key.encode()


def new_key():
    return Fernet.generate_key().decode()


def lock(text):
    return Fernet(_key()).encrypt(str(text).encode()).decode() if text not in (None, "") else None


def unlock(token):
    return Fernet(_key()).decrypt(token.encode()).decode() if token else None


def lock_bytes(data):
    return Fernet(_key()).encrypt(data)


def unlock_bytes(data):
    return Fernet(_key()).decrypt(data)


def clean_phone(raw):
    """Ten-digit US number, or None."""
    digits = re.sub(r"\D", "", str(raw or ""))
    if len(digits) == 11 and digits[0] == "1":
        digits = digits[1:]
    return digits if len(digits) == 10 and digits[0] in "23456789" else None


def clean_email(raw):
    raw = str(raw or "").strip().lower()
    return raw if re.fullmatch(r"[^@\s,;]+@[^@\s,;]+\.[^@\s,;]+", raw) else None


def fingerprint(value):
    if not value:
        return None
    key = hashlib.sha256(b"lookup" + base64.urlsafe_b64decode(_key())).digest()
    return hmac.new(key, str(value).encode(), hashlib.sha256).hexdigest()


def pretty_phone(digits):
    return f"({digits[:3]}) {digits[3:6]}-{digits[6:]}" if digits else ""
