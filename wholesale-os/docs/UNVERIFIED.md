# Not checked against the real thing

These were built from documentation or search results. Each stops with a clear message instead of guessing. Check them on first use.

| What | Why | How you'll know |
|---|---|---|
| City of Las Vegas code violation columns | The city's site was blocked where this was built | The Code violations breaker shows "waiting" and lists the real column names. Set `code_violations.fields` in settings |
| RentCast field names (`addressLine1`, `squareFootage`, `assessorID`) | Same | Leads from Stale listings with no address, size or parcel |
| Real county, Treasurer and skip trace files | None were available | The import page lists any column it did not use |
| Twilio calls and texts, and email | No account to test with | Call your own number first |
| Vendor prices in settings (skip trace $0.10, mail $0.75) | From the playbook | Compare with your first invoice |
| Legal rules in `src/compliance.py` | A reading, not legal advice | docs/ATTORNEY_QUESTIONS.md |
