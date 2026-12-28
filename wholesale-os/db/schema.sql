CREATE TABLE properties (apn TEXT PRIMARY KEY, address TEXT, zip TEXT, sqft INT, beds REAL, baths REAL,
  year_built INT, stories INT, pool INT, property_type TEXT, updated_at TEXT);
CREATE TABLE owners (id INTEGER PRIMARY KEY, name TEXT, mailing_address TEXT, entity_type TEXT, out_of_state INT);
CREATE TABLE ownership (apn TEXT REFERENCES properties, owner_id INT REFERENCES owners, since TEXT, PRIMARY KEY (apn, owner_id));
CREATE TABLE signals (id INTEGER PRIMARY KEY, apn TEXT REFERENCES properties, type TEXT NOT NULL,
  event_date TEXT, source TEXT NOT NULL, source_ref TEXT, UNIQUE (apn, type, source_ref));
CREATE TABLE scores (apn TEXT REFERENCES properties, points INT, grade TEXT, reasons TEXT, scored_at TEXT);
CREATE TABLE contacts (id INTEGER PRIMARY KEY, owner_id INT REFERENCES owners, phone_enc TEXT, email_enc TEXT,
  tz TEXT, source TEXT, national_dnc INT, litigator INT, scrubbed_at TEXT, opted_out_at TEXT);
CREATE TABLE consents (id INTEGER PRIMARY KEY, contact_id INT REFERENCES contacts, channel TEXT,
  evidence TEXT NOT NULL, given_at TEXT, revoked_at TEXT);
CREATE TABLE leads (id INTEGER PRIMARY KEY, apn TEXT REFERENCES properties, channel TEXT, status TEXT,
  motivation INT, condition INT, timeline INT, price INT, asking REAL, sensitive INT DEFAULT 0,
  in_foreclosure INT DEFAULT 0, nrs645f_reviewed INT DEFAULT 0, next_touch TEXT, created_at TEXT);
CREATE TABLE conversations (id INTEGER PRIMARY KEY, lead_id INT REFERENCES leads, direction TEXT, channel TEXT,
  recording_notice INT, transcript_enc TEXT, summary TEXT, at TEXT);
CREATE TABLE comps (id INTEGER PRIMARY KEY, lead_id INT REFERENCES leads, address TEXT, sold_price REAL,
  sold_date TEXT, sqft INT, distance_mi REAL, renovated INT, source TEXT);
CREATE TABLE offers (id INTEGER PRIMARY KEY, lead_id INT REFERENCES leads, arv REAL, arv_confidence TEXT,
  repairs REAL, fee REAL, method TEXT, amount REAL, approved_by TEXT, approved_at TEXT, sent_at TEXT, result TEXT);
CREATE TABLE agents (id INTEGER PRIMARY KEY, name TEXT, brokerage TEXT, phone_enc TEXT, email_enc TEXT, last_touch TEXT, notes TEXT);
CREATE TABLE buyers (id INTEGER PRIMARY KEY, entity TEXT, person TEXT, zips TEXT, price_min REAL, price_max REAL,
  max_rehab REAL, max_arv_pct REAL, funds_verified_at TEXT, purchases_12mo INT, closed_with_us INT, fell_through INT, grade TEXT);
CREATE TABLE deals (id INTEGER PRIMARY KEY, lead_id INT REFERENCES leads, buyer_id INT REFERENCES buyers, exit TEXT,
  contract_price REAL, sale_price REAL, fee REAL, deposit_due TEXT, inspection_ends TEXT, closes TEXT, status TEXT);
CREATE TABLE local_flips (apn TEXT, zip TEXT, bought REAL, bought_at TEXT, sold REAL, sold_at TEXT, est_repairs REAL);
CREATE TABLE spend (id INTEGER PRIMARY KEY, channel TEXT, amount REAL, spent_at TEXT, note TEXT);
CREATE TABLE tactics (id INTEGER PRIMARY KEY, operator TEXT, idea TEXT, source_url TEXT, tested INT DEFAULT 0, result TEXT);
CREATE TABLE audit_log (id INTEGER PRIMARY KEY, at TEXT, actor TEXT, action TEXT, target TEXT, allowed INT, reasons TEXT);
CREATE TABLE job_runs (id INTEGER PRIMARY KEY, worker TEXT, started_at TEXT, ended_at TEXT, status TEXT, rows INT, cost_usd REAL, error TEXT);
