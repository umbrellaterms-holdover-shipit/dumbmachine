-- Gate D2/H: durable TRAIN corpus scope on each learning session so source-only, conversation-only
-- and legacy English learning select the right material and never conflate domains. Defaults to ALL
-- for existing/historical sessions (additive; no existing column or row is rewritten).
ALTER TABLE improvement_sessions ADD COLUMN scope TEXT NOT NULL DEFAULT 'ALL';