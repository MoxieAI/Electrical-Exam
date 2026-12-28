"""R19 Offer Engine and R20 Exit Calculator. Every formula, every exit, side by side."""
import math

import config
from offer_engine import boothe, buyer_max, double_close_cost, ginn_scale, ladder, novation_spread, seventy, subto_monthly


def landlord_max(arv, repairs, rent, taxes_insurance, model=None):
    """Most a buy-and-hold investor can pay and still refinance out."""
    m = model or config.settings()["landlord_model"]
    monthly = m["rate"] / 12
    per_dollar = monthly / (1 - (1 + monthly) ** -360)
    loan = max(0, min(arv * m["ltv"], (rent / m["dscr"] - taxes_insurance) / per_dollar))
    return round(loan - m["refi_costs"] - repairs)


def ceiling_pct(arv):
    for cap, pct in config.settings()["buyer_ceiling_tiers"]:
        if arv < (cap or math.inf):
            return pct


def underwrite(*, arv, repairs, fee=None, inherited=0, zip_pct=None, confidence="good", asking=None, as_is=None,
               seller_net=None, make_ready=0, rent=None, taxes_insurance=0, payment=None, loan_balance=None, loan_rate=None, hoa=0,
               assignable=True, in_foreclosure=False, sensitive=False):
    """inherited = costs the buyer takes on with the house, such as a SID balance or a solar buyout."""
    s = config.settings()
    fee = s["fees"]["target"] if fee is None else fee
    if arv <= 0 or repairs < 0 or fee < 0 or inherited < 0:
        raise ValueError("ARV must be above zero, and repairs, fee and inherited costs cannot be negative")
    work = repairs + inherited
    steps = ladder(arv, work, fee, zip_pct)
    methods = {
        "Classic 70%": seventy(arv, work) - fee,
        "Buyer model": buyer_max(arv, work) - fee,
        "Boothe": boothe(arv, work, arv * s["buyer_model"]["profit"]) - fee,
        f"Blueprint tier ({ceiling_pct(arv):.0%})": round(arv * ceiling_pct(arv)) - work - fee,
        "Ginn scale": ginn_scale(arv, work) - fee,
    }
    if zip_pct:
        methods["Your zip data"] = round(arv * zip_pct - work) - fee
    best = steps["target"]
    price = min(asking, best) if asking else best        # what you would actually sign at
    works = best > 0 and (asking is None or asking <= best)
    # What the end buyer pays if you sign at `price`: your ceiling is their ceiling.
    resale = best + fee
    spread = resale - price
    warnings, exits = [], []

    dc = s["double_close"]
    if price > 0:
        close_cost = double_close_cost(price, resale, dc["funding_pct"], dc["title_each"]) + 2 * dc["recording_each"]
        exits.append(_exit("Assignment", spread, works and assignable, "" if assignable else "The contract does not allow it"))
        exits.append(_exit("Double close", spread - close_cost, works, f"Costs about ${close_cost:,.0f}. Hides your fee; use it "
                           "when the contract bars assignment or the buyer needs you on title"))
    if as_is:
        net = seller_net or asking or best
        kept = novation_spread(as_is, net, other=make_ready)
        exits.append(_exit("Novation", kept, kept >= s["fees"]["minimum"],
                           "Attorney-drafted agreement and a licensed listing broker required", attorney=True))
    if rent and payment:
        flow = subto_monthly(rent, payment, hoa)
        exits.append(_exit("Subject-to", flow, flow > 0 and (loan_rate is None or loan_rate < 0.05),
                           "Per month, not a fee. The loan stays in the seller's name and can be called due", monthly=True, attorney=True))
    landlord = landlord_max(arv, work, rent, taxes_insurance) if rent else None

    if best <= 0:
        warnings.append("The numbers do not leave room for an offer. Recheck ARV and repairs.")
    if confidence in ("low", "none"):
        warnings.append("Low-confidence ARV: fewer than three good comps. Look at this one yourself before offering.")
    if fee < s["fees"]["minimum"]:
        warnings.append(f"Fee is under your ${s['fees']['minimum']:,} minimum.")
    if not steps["calibrated"]:
        warnings.append("No local sales data for this zip yet, so this uses the general buyer model.")
    if in_foreclosure:
        warnings.append("Home in foreclosure. NRS 645F applies: attorney-approved package first.")
    if sensitive:
        warnings.append("Probate lead. Confirm who has court authority to sign, and give the family time.")
    if repairs == 0:
        warnings.append("Repairs are zero. That is almost never true.")
    if hoa or inherited:
        warnings.append("Get the HOA demand, SID payoff and solar documents in writing before you sign.")

    listing_net = round(as_is * 0.93) if as_is else None
    pick, why = _recommend(works, asking, best, exits, listing_net, assignable)
    return {"open": steps["open"], "target": best, "never_above": steps["never_above"], "stretch": steps["hot_market_reference"],
            "calibrated": steps["calibrated"], "methods": methods, "buyer_price": resale, "spread": spread if best > 0 else 0,
            "gap": max(0, (asking or 0) - best), "exits": exits, "landlord_max": landlord, "listing_net": listing_net,
            "pick": pick, "why": why, "warnings": warnings, "fee": fee}


def _exit(name, amount, ok, note, monthly=False, attorney=False):
    return {"name": name, "amount": round(amount), "ok": bool(ok), "note": note, "monthly": monthly, "attorney": attorney}


def _recommend(works, asking, best, exits, listing_net, assignable):
    by = {e["name"]: e for e in exits}
    if works:
        if assignable:
            return "Assignment", "Cash numbers work and it keeps the most money after costs."
        return "Double close", "Cash numbers work, but the contract cannot be assigned."
    if by.get("Novation", {}).get("ok"):
        return "Novation", "They want more than an investor can pay, and a retail buyer would cover it. Attorney first."
    if by.get("Subject-to", {}).get("ok"):
        return "Subject-to", "Cash does not work, but the existing loan carries itself. Attorney first."
    if listing_net and best > 0 and listing_net > best * 1.1:
        return "Tell them to list", f"Listing as-is nets them around ${listing_net:,.0f}. If they can wait, say so and refer it."
    if best <= 0:
        return "No offer", "There is no price that works for a buyer."
    return "Keep following up", f"They want ${asking - best:,.0f} more than the numbers support." if asking else "Get their number first."
