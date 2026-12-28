"""Offer math. Plain code on purpose: an LLM never does this arithmetic."""
import math

GINN = [(125_000, .70), (220_000, .80), (300_000, .83), (math.inf, .85)]

def buyer_max(arv, repairs, profit=.12, sell=.08, hold=.03):
    """Most a flipper can pay after selling costs, holding costs and profit."""
    return round(arv * (1 - profit - sell - hold) - repairs)

def seventy(arv, repairs, pct=.70):
    return round(arv * pct - repairs)

def boothe(arv, repairs, flipper_profit):
    return round(arv * .92 - repairs - flipper_profit)

def ginn_scale(arv, repairs):
    pct = next(p for cap, p in GINN if arv < cap)
    return round((arv - repairs) * pct)

def transfer_tax(price, per_500=2.55):
    """Clark County: $2.55 per $500 of value or fraction."""
    return round(math.ceil(price / 500) * per_500, 2)

def ladder(arv, repairs, fee, zip_pct=None):
    """Prices to offer the SELLER, fee already removed.
    zip_pct = median (flipper purchase + repairs) / resale from your own deed data."""
    floor, model = seventy(arv, repairs) - fee, buyer_max(arv, repairs) - fee
    stretch = ginn_scale(arv, repairs) - fee
    local = round(arv * zip_pct - repairs) - fee if zip_pct else None
    target = min(model, local) if local is not None else model
    return {"open": min(floor, target), "target": target, "never_above": target,
            "hot_market_reference": stretch, "calibrated": local is not None}

def novation_spread(as_is_retail, seller_net, commission=.05, concessions=.02, other=0):
    costs = as_is_retail * (commission + concessions) + transfer_tax(as_is_retail) + other
    return round(as_is_retail - costs - seller_net)

def subto_monthly(rent, piti, hoa=0, vacancy=.08, repairs=.08, mgmt=.08):
    return round(rent * (1 - vacancy - repairs - mgmt) - piti - hoa)

def double_close_cost(buy, sell, funding_pct=.015, title_each=1500):
    """Planning number: assumes you pay transfer tax on both deeds. Get real quotes."""
    return round(transfer_tax(buy) + transfer_tax(sell) + buy * funding_pct + 2 * title_each)
