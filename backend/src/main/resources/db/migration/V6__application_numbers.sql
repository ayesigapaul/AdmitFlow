-- V6: the last application number given out, per institution (final tie-break, D-012; format D-023).
-- Submitting updates this row, so submissions of one institution run one after another: numbers follow the order of
-- submission, and the duplicate check can't be passed by two requests at once.
ALTER TABLE institution ADD COLUMN last_application_number bigint NOT NULL DEFAULT 0;
