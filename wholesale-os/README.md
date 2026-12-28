# Moxie Family Capital deal system

Finds houses, tells you who to call, works out offers, tracks closings, and blocks anything that could get you fined.
Scripts do the math. Claude drafts words. You approve every contact, offer and dollar.

## Try it on a computer

```
python3 -m venv .venv && .venv/bin/pip install -r requirements-dev.txt
.venv/bin/python src/cli.py init        # makes .env and the database
.venv/bin/python src/cli.py password    # pick your password
.venv/bin/python src/cli.py demo        # made-up leads to look around with
.venv/bin/python src/cli.py serve       # open http://127.0.0.1:8000
```

Demo data goes in the same database. Before you start for real, stop the program and delete `data/wholesale.db*`, then run `password` again.

**Save a copy of `ENCRYPTION_KEY` from `.env` somewhere safe.** Without it, phone numbers and backups can't be read. Nobody can recover it for you.

## Put it online

You need a small Linux server with Docker and a web address pointed at it.

```
cp .env.example .env                    # then fill in ENCRYPTION_KEY (or copy the .env you made above)
DOMAIN=deals.example.com docker compose -f deploy/docker-compose.yml up -d --build
DOMAIN=deals.example.com docker compose -f deploy/docker-compose.yml exec app python src/cli.py password
```

Then open it on your phone and add it to your home screen. Backups are encrypted and kept 14 days on the same server, in the `data` volume. Copy them somewhere else too.

## Before you go live

It starts in **dry run**: nothing sends. Turn that off yourself, last, after all of these:

1. `config/settings.yaml`: your name, business phone and mailing address.
2. An attorney has answered `docs/ATTORNEY_QUESTIONS.md`, and their contracts are in `templates/contracts/`.
3. Every seller number has been through a DNC and litigator scrub (Lists, step 3).
4. Twilio points at the two addresses shown in Setup. Text messaging needs carrier registration (A2P 10DLC) first.
5. `dry_run: false` in `config/settings.yaml`, then restart.

Dry run covers texts, email and mail files. Calls are always dialed by your own hand, so the call button works either way, and the same rules apply.

## Your logo

Put the file in `src/web/static/brand/` and set `logo: /static/brand/your-file.svg` in `config/settings.yaml`. Colors are the first six values in `src/web/static/app.css`. The home-screen icon is `icon.svg` and `icon-192.png` in the same folder.

## A normal day

| When | What happens |
|---|---|
| 5 a.m. | Backup, city code violations, stale listings, owner matching, scoring, and a first call list |
| 3 p.m. | Follow-up drafts wait for your OK |
| 4 p.m. | Tonight's 20 calls are lined up again with the day's changes. Anyone who contacted you is first |
| 6 p.m. | Your numbers update |
| Sunday | A mail batch and one suggested change for the week |

## Check it

`.venv/bin/python -m pytest -q` runs the tests in a few seconds. They never touch the internet.

Restore a backup: `.venv/bin/python src/cli.py restore data/backups/2026-12-28.db.locked data/restored.db`
