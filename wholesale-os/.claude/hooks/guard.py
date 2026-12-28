#!/usr/bin/env python3
"""Claude Code PreToolUse hook. Exit 2 blocks the tool call and tells Claude why."""
import json, re, sys
RULES = [
    (r"zillow\.com|propwire\.com", "Scraping Zillow/Propwire breaks their terms. Use licensed data."),
    (r"api\.twilio\.com|api\.lob\.com|api\.vapi\.ai|api\.retellai\.com|api\.bland\.ai",
     "Live outreach API. Only src/outreach/send.py may call it, after may_contact()."),
    (r"\.env\b(?!\.example)", "Secrets file. Read config through src/config.py."),
]
event = json.load(sys.stdin)
if event.get("tool_name") in {"Bash", "WebFetch", "Read"}:
    text = json.dumps(event.get("tool_input", {}))
    for pattern, why in RULES:
        if re.search(pattern, text, re.I):
            print(f"BLOCKED: {why}", file=sys.stderr)
            sys.exit(2)
sys.exit(0)
