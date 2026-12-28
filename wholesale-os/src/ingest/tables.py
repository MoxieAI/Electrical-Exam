"""Reads any reasonable CSV by recognising its column names."""
import csv
import io
import re
from datetime import datetime

ALIASES = {
    "apn": "apn parcel parcelnumber parcelno parcelid assessorparcelnumber apnnumber pcl",
    "address": "address propertyaddress situsaddress situs siteaddress locationaddress streetaddress location fulladdress",
    "zip": "zip zipcode propertyzip situszip sitezip postalcode",
    "city": "city propertycity situscity",
    "owner": "owner ownername owner1 ownerfullname assessedowner name decedent landlord plaintiff grantorname",
    "mail_address": "mailingaddress mailaddress owneraddress owneraddress1 mailingstreet mailstreet",
    "mail_city": "mailingcity mailcity ownercity",
    "mail_state": "mailingstate mailstate ownerstate",
    "mail_zip": "mailingzip mailzip ownerzip",
    "sqft": "sqft squarefeet squarefootage sqfeet buildingsqft bldgsqft buildingsquarefeet livingarea livingsqft totallivingarea grosslivingarea buildingarea bldgarea",
    "beds": "beds bedrooms", "baths": "baths bathrooms", "year_built": "yearbuilt constructionyear effyear",
    "stories": "stories floors", "pool": "pool haspool", "property_type": "propertytype landuse usecode",
    "sale_date": "saledate lastsaledate recordingdate recordeddate recordedat deeddate",
    "sale_price": "saleprice lastsaleprice price amount consideration salesprice",
    "seller": "seller grantor", "buyer": "buyer grantee",
    "date": "date filedate filingdate eventdate casefiled recorded opened",
    "ref": "ref docnumber documentnumber instrument instrumentnumber casenumber caseno case doc id",
    "doc_type": "doctype documenttype type noticetype",
    "phone": "phone phone1 phonenumber mobile cell wireless", "phone2": "phone2", "phone3": "phone3",
    "email": "email email1 emailaddress",
    "national_dnc": "dnc nationaldnc donotcall ondnc federaldnc dncstatus",
    "litigator": "litigator islitigator tcpalitigator litigatorstatus",
    "lead_id": "leadid lead", "state": "state phonestate",
}
LOOKUP = {alias: field for field, names in ALIASES.items() for alias in names.split()}


class Rows(list):
    """The rows, plus which columns were understood and which were not, so nothing is dropped silently."""
    fields, ignored = frozenset(), ()

    def note(self):
        return f"Columns not used: {', '.join(self.ignored[:12])}" if self.ignored else None


def read(data):
    """bytes or str to a list of dicts with our field names. Unknown columns are ignored."""
    text = data.decode("utf-8-sig", errors="replace") if isinstance(data, bytes) else data
    lines = csv.reader(io.StringIO(text))
    header = next(lines, None)
    if not header:
        raise ValueError("The file is empty.")
    fields = [LOOKUP.get(re.sub(r"[^a-z0-9]", "", h.lower())) for h in header]
    if not any(fields):
        raise ValueError(f"None of the column names were recognised: {', '.join(header[:8])}")
    rows = Rows()
    rows.fields = {f for f in fields if f}
    rows.ignored = [h.strip() for h, f in zip(header, fields) if not f and h.strip()]
    for line in lines:
        row = {}
        for field, cell in zip(fields, line):
            if field and cell.strip() and field not in row:
                row[field] = cell.strip()
        if row:
            rows.append(row)
    return rows


def need(rows, *fields):
    """Stop early, in plain words, if a required column is missing."""
    have = set().union(*rows) if rows else set()
    missing = [f for f in fields if not have & set(f.split("|"))]
    if missing:
        raise ValueError("This file needs a column for: " + ", ".join(m.replace("|", " or ") for m in missing))


def day(text):
    for style in ("%Y-%m-%d", "%m/%d/%Y", "%m/%d/%y", "%Y%m%d", "%m-%d-%Y", "%Y/%m/%d"):
        try:
            return datetime.strptime(str(text).strip().split(" ")[0].split("T")[0], style).date().isoformat()
        except ValueError:
            continue
    return None


def money(text):
    digits = re.sub(r"[^0-9.]", "", str(text or ""))
    return float(digits) if digits and digits != "." else None


def answer(text):
    """True for listed, False for clean, None for blank or anything unclear. Never guess on a do-not-call check."""
    text = str(text or "").strip().lower()
    if text in {"n", "no", "false", "0", "clean", "clear", "not listed", "not on list"}:
        return False
    return True if yes(text) else None


def yes(text):
    return str(text or "").strip().lower() in {"y", "yes", "true", "1", "x", "dnc", "litigator", "on list", "listed"}


def whole(text):
    value = money(text)
    return int(value) if value is not None else None
