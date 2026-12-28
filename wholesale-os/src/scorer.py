"""List stacking. Distress and property facts only, never who the owner is."""
WEIGHTS = {"trustee_sale": 35, "notice_default": 30, "probate": 25, "code_violation": 20,
           "tax_delinquent": 15, "hoa_lien": 15, "eviction": 15, "out_of_state": 15,
           "absentee": 10, "owned_15y": 10, "vacant": 10, "stale_listing": 10, "worst_on_street": 15}
BLOCKED = {"race", "ethnicity", "religion", "national_origin", "sex", "gender", "age",
           "disability", "familial_status", "marital_status", "surname_origin", "neighborhood_demographics"}

def score(signals):
    signals = set(signals)
    if signals & BLOCKED:
        raise ValueError(f"protected attribute in scoring: {sorted(signals & BLOCKED)}")
    unknown = signals - WEIGHTS.keys()
    if unknown:
        raise ValueError(f"unknown signal: {sorted(unknown)}")
    if "out_of_state" in signals:
        signals.discard("absentee")          # same fact, do not count twice
    return sum(WEIGHTS[s] for s in signals) + 5 * max(0, len(signals) - 1)

def grade(points, projected_fee):
    if projected_fee is None:
        return "RESEARCH" if points >= 25 else "SKIP"
    for name, p, f in (("FIRE", 70, 30_000), ("HOT", 55, 20_000), ("SOLID", 40, 15_000)):
        if points >= p and projected_fee >= f:
            return name
    return "WATCH" if points >= 25 else "SKIP"
