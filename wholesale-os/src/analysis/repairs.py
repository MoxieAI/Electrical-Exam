"""Repair costs. Las Vegas line items from the blueprint; replace them with real contractor quotes."""
import config

# item: (label, investor low, investor high, unit)
CATALOG = {
    "kitchen": ("Kitchen", 15_000, 30_000, "each"),
    "bath": ("Bathroom", 10_000, 15_000, "each"),
    "flooring": ("LVP flooring", 8, 10, "sq ft"),
    "roof_underlayment": ("Tile roof underlayment", 9_000, 16_000, "each"),
    "roof_shingle": ("Shingle roof", 10_500, 16_000, "each"),
    "hvac": ("HVAC system", 5_400, 9_200, "each"),
    "repipe_1": ("Repipe, one story (Kitec)", 4_500, 8_000, "each"),
    "repipe_2": ("Repipe, two story (Kitec)", 9_000, 15_000, "each"),
    "panel": ("200A panel swap", 2_350, 2_700, "each"),
    "water_heater": ("Water heater", 2_500, 3_200, "each"),
    "main_line": ("Main water line", 5_100, 5_100, "each"),
    "pool": ("Pool resurfacing", 4_500, 7_500, "each"),
}
# $/sq ft: low from the playbook, high from the blueprint, middle is the working number.
LEVELS = {"cosmetic": (20, 30, 45), "medium": (40, 60, 90), "heavy": (65, 100, 150)}


def line_items(quantities, custom=(), contingency=None):
    """quantities: {item: count or sq ft}. custom: [(label, dollars)] such as your own rewire price."""
    contingency = config.settings()["repair_contingency"] if contingency is None else contingency
    lines = []
    for item, qty in quantities.items():
        if qty:
            label, low, high, _ = CATALOG[item]
            lines.append({"item": item, "label": label, "qty": qty, "cost": round((low + high) / 2 * qty)})
    lines += [{"item": f"custom:{label}", "label": label, "qty": 1, "cost": round(cost)} for label, cost in custom if cost]
    subtotal = sum(line["cost"] for line in lines)
    return {"lines": lines, "subtotal": subtotal, "contingency": round(subtotal * contingency),
            "total": round(subtotal * (1 + contingency))}


def by_level(level, sqft):
    low, mid, high = LEVELS[level]
    return {"low": low * sqft, "total": mid * sqft, "high": high * sqft}
