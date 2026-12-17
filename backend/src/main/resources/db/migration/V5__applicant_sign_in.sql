-- V5: applicant sign-in with a password (proposal, design R6; Q20 is still open with the client, D-022).
-- NULL = this person has no sign-in account, e.g. a row from last year's file.
-- No unique index on mobile or email: their scope is still open (DB-13/14, Q21). Registration checks them in code.
ALTER TABLE applicant ADD COLUMN password_hash varchar(255);

CREATE INDEX ix_applicant_mobile ON applicant (institution_id, mobile_normalized);
CREATE INDEX ix_applicant_email ON applicant (institution_id, email_normalized);
