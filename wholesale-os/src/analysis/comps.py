"""Section 4 comping rules as code. ARV comes from renovated sales, as-is value from unrenovated ones."""
from datetime import date
from statistics import median

import config


def reject_reasons(subject, comp, today, max_days):
    """Why this sale cannot be used. Empty list means it can."""
    rules, no = config.settings()["comps"], []
    age = (today - date.fromisoformat(str(comp["sold_date"])[:10])).days
    if age < 0:
        no.append("sale date is in the future")
    if age > max_days:
        no.append(f"sold {age} days ago")
    if comp.get("distance_mi") is not None and comp["distance_mi"] > rules["radius_mi"]:
        no.append(f"{comp['distance_mi']} miles away")
    if subject.get("sqft") and comp.get("sqft"):
        gap = abs(comp["sqft"] - subject["sqft"]) / subject["sqft"]
        if gap > rules["sqft_tolerance"]:
            no.append(f"{gap:.0%} different in size")
    if subject.get("year_built") and comp.get("year_built") and \
            abs(comp["year_built"] - subject["year_built"]) > rules["year_tolerance"]:
        no.append("built more than 10 years apart")
    if subject.get("stories") and comp.get("stories") and comp["stories"] != subject["stories"]:
        no.append("different number of stories")
    return no


def _closeness(subject, comp, today):
    """Lower is better: near, recent, same size. Never looks at price, so it cannot cherry-pick high sales."""
    size = abs((comp.get("sqft") or subject.get("sqft") or 0) - (subject.get("sqft") or 0)) / (subject.get("sqft") or 1)
    age = (today - date.fromisoformat(str(comp["sold_date"])[:10])).days
    return (comp.get("distance_mi") or 0.25) * 2 + age / 90 + size * 4


def value(subject, comps, renovated=True, today=None):
    """Median of the best three. Returns value, confidence, the comps used, and why others were dropped."""
    rules, today = config.settings()["comps"], today or date.today()
    pool = [dict(c) for c in comps if bool(c["renovated"]) == renovated]
    for window in (rules["days"], rules["max_days"]):
        good = [c for c in pool if not reject_reasons(subject, c, today, window)]
        if len(good) >= rules["min_comps"]:
            break
    dropped = [(c["address"], reject_reasons(subject, c, today, rules["max_days"])) for c in pool]
    best = sorted(good, key=lambda c: _closeness(subject, c, today))[:3]
    if not best:
        return {"value": None, "confidence": "none", "used": [], "dropped": [d for d in dropped if d[1]]}
    confidence = "low" if len(best) < rules["min_comps"] else "good" if window == rules["days"] else "fair"
    return {"value": round(median(c["sold_price"] + (c.get("adjustment") or 0) for c in best)),
            "confidence": confidence, "used": best, "dropped": [d for d in dropped if d[1]]}
