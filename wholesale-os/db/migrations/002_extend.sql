-- Everything the playbook's schema needed to run for real. schema.sql itself is left as written.
ALTER TABLE properties ADD COLUMN address_key TEXT;
ALTER TABLE properties ADD COLUMN city TEXT;
ALTER TABLE properties ADD COLUMN state TEXT DEFAULT 'NV';
ALTER TABLE properties ADD COLUMN lat REAL;
ALTER TABLE properties ADD COLUMN lng REAL;
ALTER TABLE properties ADD COLUMN photo TEXT;
ALTER TABLE properties ADD COLUMN last_sale_date TEXT;
ALTER TABLE properties ADD COLUMN last_sale_price REAL;
ALTER TABLE owners ADD COLUMN name_key TEXT;
ALTER TABLE owners ADD COLUMN mail_state TEXT;
ALTER TABLE owners ADD COLUMN mail_key TEXT;
ALTER TABLE owners ADD COLUMN mail_returned_at TEXT;
ALTER TABLE owners ADD COLUMN mail_opted_out_at TEXT;
ALTER TABLE contacts ADD COLUMN name TEXT;
ALTER TABLE contacts ADD COLUMN kind TEXT DEFAULT 'seller';      -- seller | agent | buyer
ALTER TABLE contacts ADD COLUMN state TEXT;
ALTER TABLE contacts ADD COLUMN phone_fp TEXT;
ALTER TABLE contacts ADD COLUMN email_fp TEXT;
ALTER TABLE contacts ADD COLUMN lead_id INT REFERENCES leads;
ALTER TABLE contacts ADD COLUMN buyer_id INT REFERENCES buyers;
ALTER TABLE contacts ADD COLUMN agent_id INT REFERENCES agents;
ALTER TABLE contacts ADD COLUMN inquiry_at TEXT;
ALTER TABLE contacts ADD COLUMN bad_number INT DEFAULT 0;
ALTER TABLE leads ADD COLUMN owner_id INT REFERENCES owners;
ALTER TABLE leads ADD COLUMN pillar_notes TEXT;
ALTER TABLE leads ADD COLUMN touches INT DEFAULT 0;
ALTER TABLE leads ADD COLUMN last_touch TEXT;
ALTER TABLE leads ADD COLUMN first_attempt_at TEXT;
ALTER TABLE leads ADD COLUMN do_not_contact INT DEFAULT 0;
ALTER TABLE leads ADD COLUMN dead_reason TEXT;
ALTER TABLE leads ADD COLUMN flags TEXT;
ALTER TABLE leads ADD COLUMN projected_fee REAL;
ALTER TABLE conversations ADD COLUMN contact_id INT REFERENCES contacts;
ALTER TABLE conversations ADD COLUMN outcome TEXT;
ALTER TABLE offers ADD COLUMN exit TEXT;
ALTER TABLE offers ADD COLUMN detail TEXT;
ALTER TABLE offers ADD COLUMN created_at TEXT;
ALTER TABLE buyers ADD COLUMN target_profit REAL;
ALTER TABLE buyers ADD COLUMN pays TEXT;
ALTER TABLE buyers ADD COLUMN close_days INT;
ALTER TABLE buyers ADD COLUMN interviewed_at TEXT;
ALTER TABLE buyers ADD COLUMN agreed_to_deals_at TEXT;
ALTER TABLE buyers ADD COLUMN last_paid TEXT;
ALTER TABLE buyers ADD COLUMN notes TEXT;
ALTER TABLE deals ADD COLUMN signed_at TEXT;
ALTER TABLE deals ADD COLUMN closed_at TEXT;
ALTER TABLE deals ADD COLUMN fell_through_reason TEXT;
ALTER TABLE deals ADD COLUMN share_token TEXT;
ALTER TABLE deals ADD COLUMN access_notes TEXT;
ALTER TABLE deals ADD COLUMN title_company TEXT;
ALTER TABLE deals ADD COLUMN title_phone TEXT;
ALTER TABLE deals ADD COLUMN title_phone_source TEXT;
ALTER TABLE deals ADD COLUMN wire_verified_at TEXT;
ALTER TABLE deals ADD COLUMN wire_frozen_reason TEXT;
ALTER TABLE spend ADD COLUMN ref TEXT;

CREATE TABLE messages (id INTEGER PRIMARY KEY, lead_id INT REFERENCES leads, contact_id INT REFERENCES contacts,
  channel TEXT NOT NULL, subject TEXT, body_enc TEXT, why TEXT, drafted_by TEXT, status TEXT NOT NULL DEFAULT 'draft',
  approved_by TEXT, approved_at TEXT, sent_at TEXT, provider_ref TEXT, reasons TEXT, created_at TEXT);
CREATE TABLE suppressions (id INTEGER PRIMARY KEY, fingerprint TEXT NOT NULL UNIQUE, reason TEXT, at TEXT);
CREATE TABLE call_queue (day TEXT, rank INT, lead_id INT REFERENCES leads, contact_id INT REFERENCES contacts,
  why TEXT, done_at TEXT, PRIMARY KEY (day, lead_id));
CREATE TABLE listings (id TEXT PRIMARY KEY, apn TEXT REFERENCES properties, price REAL, original_price REAL,
  days_on_market INT, price_cuts INT, status TEXT, agent_id INT REFERENCES agents, listed_at TEXT, seen_at TEXT);
CREATE TABLE deeds (id INTEGER PRIMARY KEY, apn TEXT, zip TEXT, seller TEXT, buyer TEXT, buyer_key TEXT, price REAL,
  recorded_at TEXT, UNIQUE (apn, recorded_at, buyer_key));
CREATE TABLE repairs (id INTEGER PRIMARY KEY, lead_id INT REFERENCES leads, item TEXT, amount REAL, note TEXT,
  UNIQUE (lead_id, item));
CREATE TABLE underwritings (id INTEGER PRIMARY KEY, lead_id INT REFERENCES leads, inputs TEXT, result TEXT, at TEXT);
CREATE TABLE mail_batches (id INTEGER PRIMARY KEY, letter TEXT, pieces INT, est_cost REAL, status TEXT DEFAULT 'draft',
  created_at TEXT, approved_by TEXT, approved_at TEXT, exported_at TEXT);
CREATE TABLE mail_pieces (batch_id INT REFERENCES mail_batches, owner_id INT REFERENCES owners, lead_id INT REFERENCES leads,
  code TEXT UNIQUE, returned_at TEXT, PRIMARY KEY (batch_id, owner_id));
CREATE TABLE deadlines (id INTEGER PRIMARY KEY, deal_id INT REFERENCES deals, label TEXT, due TEXT, done_at TEXT,
  alerted_at TEXT, UNIQUE (deal_id, label));
CREATE TABLE deal_checks (deal_id INT REFERENCES deals, item TEXT, status TEXT DEFAULT 'open', amount REAL, note TEXT,
  checked_at TEXT, PRIMARY KEY (deal_id, item));
CREATE TABLE releases (id INTEGER PRIMARY KEY, deal_id INT REFERENCES deals, buyer_id INT REFERENCES buyers, tier TEXT,
  fit INT, opens_at TEXT, closes_at TEXT, response TEXT, UNIQUE (deal_id, buyer_id));
CREATE TABLE zip_calibration (zip TEXT PRIMARY KEY, buyer_pct REAL, flips INT, updated_at TEXT);
CREATE TABLE thoughts (id INTEGER PRIMARY KEY, agent TEXT, lead_id INT, output TEXT, cost_usd REAL, at TEXT);
CREATE TABLE contract_approvals (file TEXT PRIMARY KEY, sha256 TEXT, attorney TEXT, approved_on TEXT);
CREATE TABLE facts (key TEXT PRIMARY KEY, value TEXT, updated_at TEXT);
CREATE TABLE sessions (token_hash TEXT PRIMARY KEY, created_at TEXT, expires_at TEXT);

CREATE INDEX ix_prop_addr ON properties(address_key);
CREATE INDEX ix_signals_apn ON signals(apn);
CREATE INDEX ix_scores_apn ON scores(apn);
CREATE INDEX ix_contacts_phone ON contacts(phone_fp);
CREATE INDEX ix_contacts_lead ON contacts(lead_id);
CREATE INDEX ix_contacts_owner ON contacts(owner_id);
CREATE INDEX ix_leads_apn ON leads(apn);
CREATE INDEX ix_leads_next ON leads(status, next_touch);
CREATE INDEX ix_owners_key ON owners(name_key, mail_key);
CREATE INDEX ix_deeds_buyer ON deeds(buyer_key);
CREATE INDEX ix_conv_lead ON conversations(lead_id);
CREATE TABLE alerts (id INTEGER PRIMARY KEY, text TEXT, link TEXT, at TEXT, seen_at TEXT);
ALTER TABLE comps ADD COLUMN year_built INT;
ALTER TABLE comps ADD COLUMN stories INT;
ALTER TABLE comps ADD COLUMN adjustment REAL DEFAULT 0;
ALTER TABLE comps ADD COLUMN note TEXT;
