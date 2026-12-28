"""The only place that reads .env and settings.yaml."""
import os
from functools import lru_cache
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent


def load_env(path=None):
    """Read KEY=value lines. Real environment variables win over the file."""
    path = Path(path or ROOT / ".env")
    if not path.exists():
        return
    for line in path.read_text().splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        os.environ.setdefault(key.strip(), value.strip().strip("'\""))


@lru_cache
def settings():
    load_env()
    return yaml.safe_load((ROOT / "config/settings.yaml").read_text())


def env(name, default=""):
    load_env()
    return os.environ.get(name) or default


def dry_run():
    """Only an explicit `dry_run: false` in settings.yaml turns this off."""
    return settings().get("dry_run") is not False


def brand():
    return settings()["brand"]


def db_path():
    path = Path(env("DATABASE_PATH", "data/wholesale.db"))
    return path if path.is_absolute() else ROOT / path


def base_url():
    return env("PUBLIC_BASE_URL", "http://127.0.0.1:8000").rstrip("/")


# What each outside connection needs before it can work.
CONNECTIONS = {
    "Encryption": ["ENCRYPTION_KEY"],
    "RentCast listings": ["RENTCAST_API_KEY"],
    "Phone line (Twilio)": ["TWILIO_ACCOUNT_SID", "TWILIO_AUTH_TOKEN", "TWILIO_NUMBER"],
    "Email": ["SMTP_HOST", "SMTP_FROM"],
    "Claude thinkers": ["ANTHROPIC_API_KEY"],
    "AI phone agent": ["VOICE_AGENT_SECRET"],
    "Phone alerts to you": ["OWNER_ALERT_PHONE"],
}


def connected(name):
    return all(env(k) for k in CONNECTIONS[name])
