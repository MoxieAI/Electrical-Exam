"""The 42 workers that run the business, for the breaker panel. The 8 builders only exist inside Claude Code."""
import db

# id: (name, when it runs, what it does, job it can be started with, page where it is used)
ROBOTS = {
    "R1": ("Orchestrator", "5 a.m. daily", "Runs the morning jobs in order and stops if one fails", "morning", None),
    "R2": ("Assessor loader", "When you import", "Owners, mailing addresses, sale history", None, "/import"),
    "R3": ("Code violations", "Daily", "City open data, with a warning when it is stale", "morning", None),
    "R4": ("Tax delinquent", "When you import", "Reads parcel numbers out of the Treasurer's PDF", None, "/import"),
    "R5": ("Foreclosures", "When you import", "Locks each lead until your attorney clears it", None, "/import"),
    "R6": ("Probate", "When you import", "Marks each lead as sensitive", None, "/import"),
    "R7": ("HOA liens", "When you import", "Adds recorded liens to the stack", None, "/import"),
    "R8": ("Evictions", "When you import", "Flags tired landlords", None, "/import"),
    "R9": ("Driving", "Instant", "Address, photo and note from your phone", None, "/drive"),
    "R10": ("Stale listings", "Daily", "Listed 45 days or more, through RentCast", "morning", None),
    "R11": ("Buyer finder", "Monthly", "Companies with two or more recent purchases", "buyers", None),
    "R12": ("Owner matcher", "Daily", "One record per house, one per owner", "morning", None),
    "R13": ("Stack scorer", "Daily", "Adds up the distress signals and grades the lead", "morning", None),
    "R14": ("Skip trace", "When you export", "Best leads only, inside a daily cap", None, "/import"),
    "R15": ("Compliance gate", "Every contact", "Allows or blocks, and writes down why", None, "/setup"),
    "R16": ("Call queue", "4 p.m. daily", "Tonight's 20 calls, follow-ups first", "queue", None),
    "R17": ("Mail batch", "Sunday", "Builds the letters and waits for your OK", "mail", None),
    "R18": ("Inbound line", "Always on", "Calls, texts and the seller page become leads", None, "/setup"),
    "R19": ("Offer engine", "On demand", "Every formula, side by side", None, "/calc"),
    "R20": ("Exit calculator", "On demand", "Assignment, double close, novation, subject-to", None, "/calc"),
    "R21": ("Contract filler", "On demand", "Fills attorney-approved contracts only", None, "/setup"),
    "R22": ("Deadlines", "Hourly", "Deposit, inspection and closing countdowns", "deadlines", None),
    "R23": ("Buyer matcher", "On demand", "Ranks buyers by fit and track record", None, "/buyers"),
    "R24": ("Numbers", "6 p.m. daily", "Conversations, offers, contracts, cost per contract", "numbers", None),
    "R25": ("Zip calibrator", "Monthly", "What local flippers really pay, by zip", "zip-numbers", None),
    "R26": ("Backup", "Daily", "Health check and an encrypted copy, 14 days kept", "morning", None),
    "R27": ("Cost meter", "11 p.m. daily", "AI spend against the daily cap", "costs", None),
}
THINKERS = {
    "T1": ("Intake summarizer", "Sorts your call notes into the four pillars"), "T2": ("Call coach", "Scores a call, one thing to fix"),
    "T3": ("Follow-up writer", "Drafts messages for your OK"), "T4": ("Agent relations", "Drafts notes to listing agents"),
    "T5": ("Comp analyst", "Argues with your ARV"), "T6": ("Repair scoper", "Lists repairs and what nobody saw"),
    "T7": ("Exit strategist", "Argues for one exit"), "T8": ("Title reader", "Title problems in plain English"),
    "T9": ("Deal packager", "Writes the buyer sheet"), "T10": ("Buyer interviewer", "Call notes into a buy box"),
    "T11": ("Mail writer", "Letter versions to test"), "T12": ("Records requester", "Public records requests"),
    "T13": ("Playbook scout", "Studies one free interview a week"), "T14": ("Weekly strategist", "Picks one change"),
    "T15": ("Practice seller", "Plays a tough seller"),
}
IN_CLAUDE_CODE = {"T6", "T8", "T9", "T10", "T11", "T12", "T13", "T15"}
ALWAYS = {"R15", "R18", "R19", "R20", "R21", "R23", "R9"}


def panel(conn):
    last = {r["worker"]: r for r in db.all_rows(conn, "SELECT * FROM job_runs WHERE id IN (SELECT MAX(id) FROM job_runs GROUP BY worker)")}
    rows = []
    for number, (key, (name, when, what, job, page)) in enumerate(ROBOTS.items(), 1):
        run = last.get(key)
        state = "on" if run and run["status"] in ("ok", "running") else "tripped" if run and run["status"] == "failed" else \
                "waiting" if run else "on" if key in ALWAYS else "idle"
        rows.append({"n": number, "id": key, "name": name, "when": when, "what": what, "job": job, "page": page, "state": state,
                     "note": run["error"] if run else None, "at": run["started_at"] if run else None, "rows": run["rows"] if run else None})
    return rows
