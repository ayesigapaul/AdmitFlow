-- V4: applicants, applications, preferences and the document evidence trail (DB design §4.2).
-- Not here yet, on purpose:
--   * unique mobile / email / CET roll: their scope is still open with the client (DB-13/14, Q21); checked in code for now
--   * applicant sign-in credentials: added with applicant sign-in (P4)
--   * TFWS (scheme_eligibility): should-have with no confirmed rules

-- The person. Cycle-specific facts (scores, category, preferences) live on application.
CREATE TABLE applicant (
    applicant_id      uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_id    uuid         NOT NULL,
    full_name         varchar(180) NOT NULL,
    date_of_birth     date,                 -- tie-break step 4; NULL only for historical rows that lack it
    mobile_number     varchar(40)  NOT NULL,
    mobile_normalized varchar(40),
    email_address     varchar(254),
    email_normalized  varchar(254),
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_applicant PRIMARY KEY (applicant_id),
    CONSTRAINT uq_applicant_tenant_id UNIQUE (institution_id, applicant_id),
    CONSTRAINT fk_applicant_institution FOREIGN KEY (institution_id)
        REFERENCES institution (institution_id) ON DELETE RESTRICT
);

-- One applicant's entry for one cycle.
CREATE TABLE application (
    application_id         uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_id         uuid         NOT NULL,
    admission_cycle_id     uuid         NOT NULL,
    applicant_id           uuid         NOT NULL,
    application_number     varchar(40)  NOT NULL,   -- tie-break step 5 (D-012); format decided with P5
    cet_roll_number        varchar(50),
    category_id            uuid         NOT NULL,
    admission_route        varchar(30),             -- kept as given; Mgmt is out of scope (D-015)
    cet_percentile         numeric(6,3),            -- exact decimals, never float
    mathematics_percentile numeric(6,3),            -- NULL = not known (e.g. historical file); never invented
    physics_percentile     numeric(6,3),
    application_status     varchar(25)  NOT NULL DEFAULT 'DRAFT',
    data_origin            varchar(25)  NOT NULL DEFAULT 'LIVE',
    submitted_at           timestamptz,
    cancelled_at           timestamptz,
    cancellation_reason    text,
    created_at             timestamptz  NOT NULL DEFAULT now(),
    updated_at             timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_application PRIMARY KEY (application_id),
    CONSTRAINT uq_application_tenant_id UNIQUE (institution_id, application_id),
    CONSTRAINT uq_application_tenant_cycle_id UNIQUE (institution_id, admission_cycle_id, application_id),
    CONSTRAINT uq_application_number UNIQUE (institution_id, application_number),
    CONSTRAINT uq_application_one_per_cycle UNIQUE (institution_id, admission_cycle_id, applicant_id),   -- R8
    CONSTRAINT fk_application_cycle FOREIGN KEY (institution_id, admission_cycle_id)
        REFERENCES admission_cycle (institution_id, admission_cycle_id) ON DELETE RESTRICT,
    CONSTRAINT fk_application_applicant FOREIGN KEY (institution_id, applicant_id)
        REFERENCES applicant (institution_id, applicant_id) ON DELETE RESTRICT,
    CONSTRAINT fk_application_category FOREIGN KEY (institution_id, category_id)
        REFERENCES admission_category (institution_id, category_id) ON DELETE RESTRICT,
    CONSTRAINT ck_application_cet_percentile CHECK (cet_percentile BETWEEN 0 AND 100),
    CONSTRAINT ck_application_mathematics_percentile CHECK (mathematics_percentile BETWEEN 0 AND 100),
    CONSTRAINT ck_application_physics_percentile CHECK (physics_percentile BETWEEN 0 AND 100),
    CONSTRAINT ck_application_status CHECK (
        application_status IN ('DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'VERIFIED', 'CANCELLED')),
    CONSTRAINT ck_application_data_origin CHECK (data_origin IN ('LIVE', 'HISTORICAL_TEST_IMPORT')),
    -- Rule 6: nothing is deleted; a cancellation keeps when and why
    CONSTRAINT ck_application_cancellation CHECK (
        application_status <> 'CANCELLED'
        OR (cancelled_at IS NOT NULL AND length(trim(coalesce(cancellation_reason, ''))) > 0))
);

-- Up to five branches in order (R4). Both foreign keys include the cycle, so a preference can only name a
-- branch offered in the application's own cycle and institution.
CREATE TABLE branch_preference (
    branch_preference_id uuid        NOT NULL DEFAULT gen_random_uuid(),
    institution_id       uuid        NOT NULL,
    admission_cycle_id   uuid        NOT NULL,
    application_id       uuid        NOT NULL,
    cycle_branch_id      uuid        NOT NULL,
    preference_order     smallint    NOT NULL,
    created_at           timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_branch_preference PRIMARY KEY (branch_preference_id),
    CONSTRAINT uq_branch_preference_tenant_id UNIQUE (institution_id, branch_preference_id),
    CONSTRAINT uq_branch_preference_order UNIQUE (application_id, preference_order),
    CONSTRAINT uq_branch_preference_branch UNIQUE (application_id, cycle_branch_id),
    CONSTRAINT fk_branch_preference_application FOREIGN KEY (institution_id, admission_cycle_id, application_id)
        REFERENCES application (institution_id, admission_cycle_id, application_id) ON DELETE RESTRICT,
    CONSTRAINT fk_branch_preference_cycle_branch FOREIGN KEY (institution_id, admission_cycle_id, cycle_branch_id)
        REFERENCES cycle_branch (institution_id, admission_cycle_id, cycle_branch_id) ON DELETE RESTRICT,
    CONSTRAINT ck_branch_preference_order CHECK (preference_order BETWEEN 1 AND 5)
);

-- One required (or optional) document slot on an application. The slot stays; uploads and reviews pile up under it.
CREATE TABLE application_document (
    application_document_id uuid        NOT NULL DEFAULT gen_random_uuid(),
    institution_id          uuid        NOT NULL,
    application_id          uuid        NOT NULL,
    document_type_id        uuid        NOT NULL,
    source_rule_id          uuid,
    required_flag           boolean     NOT NULL DEFAULT true,
    current_status          varchar(20) NOT NULL DEFAULT 'MISSING',
    created_at              timestamptz NOT NULL DEFAULT now(),
    updated_at              timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_application_document PRIMARY KEY (application_document_id),
    CONSTRAINT uq_application_document_tenant_id UNIQUE (institution_id, application_document_id),
    CONSTRAINT uq_application_document_type UNIQUE (institution_id, application_id, document_type_id),
    CONSTRAINT fk_application_document_application FOREIGN KEY (institution_id, application_id)
        REFERENCES application (institution_id, application_id) ON DELETE RESTRICT,
    CONSTRAINT fk_application_document_type FOREIGN KEY (institution_id, document_type_id)
        REFERENCES document_type (institution_id, document_type_id) ON DELETE RESTRICT,
    CONSTRAINT fk_application_document_rule FOREIGN KEY (institution_id, source_rule_id)
        REFERENCES document_requirement_rule (institution_id, rule_id) ON DELETE RESTRICT,
    CONSTRAINT ck_application_document_status CHECK (current_status IN ('MISSING', 'PENDING', 'VERIFIED', 'REJECTED'))
);

-- One uploaded file version. File bytes live in private storage; only metadata is here (BRD §10, design T3/T4).
CREATE TABLE document_submission (
    document_submission_id       uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_id               uuid         NOT NULL,
    application_document_id      uuid         NOT NULL,
    version_number               integer      NOT NULL,
    file_reference               text         NOT NULL,   -- opaque storage key, never a public URL
    media_type                   varchar(100) NOT NULL,
    size_bytes                   bigint       NOT NULL,
    sha256_checksum              char(64)     NOT NULL,
    uploaded_by_applicant_id     uuid,
    uploaded_by_staff_account_id uuid,
    uploaded_at                  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_document_submission PRIMARY KEY (document_submission_id),
    CONSTRAINT uq_document_submission_tenant_id UNIQUE (institution_id, document_submission_id),
    CONSTRAINT uq_document_submission_version UNIQUE (application_document_id, version_number),
    CONSTRAINT fk_document_submission_slot FOREIGN KEY (institution_id, application_document_id)
        REFERENCES application_document (institution_id, application_document_id) ON DELETE RESTRICT,
    CONSTRAINT fk_document_submission_applicant FOREIGN KEY (institution_id, uploaded_by_applicant_id)
        REFERENCES applicant (institution_id, applicant_id) ON DELETE RESTRICT,
    CONSTRAINT fk_document_submission_staff FOREIGN KEY (institution_id, uploaded_by_staff_account_id)
        REFERENCES staff_account (institution_id, staff_account_id) ON DELETE RESTRICT,
    CONSTRAINT ck_document_submission_version CHECK (version_number > 0),
    CONSTRAINT ck_document_submission_size CHECK (size_bytes > 0 AND size_bytes <= 2097152),   -- 2 MB; the API checks first
    CONSTRAINT ck_document_submission_media_type CHECK (media_type IN ('application/pdf', 'image/jpeg', 'image/png')),
    CONSTRAINT ck_document_submission_sha256 CHECK (sha256_checksum ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_document_submission_uploader CHECK (
        num_nonnulls(uploaded_by_applicant_id, uploaded_by_staff_account_id) = 1)
);

-- One verifier decision on one exact upload (R6).
CREATE TABLE document_review (
    document_review_id        uuid        NOT NULL DEFAULT gen_random_uuid(),
    institution_id            uuid        NOT NULL,
    document_submission_id    uuid        NOT NULL,
    reviewer_staff_account_id uuid        NOT NULL,
    decision                  varchar(20) NOT NULL,
    rejection_reason          text,                    -- shown to the applicant
    reviewed_at               timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_document_review PRIMARY KEY (document_review_id),
    CONSTRAINT uq_document_review_tenant_id UNIQUE (institution_id, document_review_id),
    CONSTRAINT fk_document_review_submission FOREIGN KEY (institution_id, document_submission_id)
        REFERENCES document_submission (institution_id, document_submission_id) ON DELETE RESTRICT,
    CONSTRAINT fk_document_review_reviewer FOREIGN KEY (institution_id, reviewer_staff_account_id)
        REFERENCES staff_account (institution_id, staff_account_id) ON DELETE RESTRICT,
    CONSTRAINT ck_document_review_decision CHECK (decision IN ('VERIFIED', 'REJECTED')),
    CONSTRAINT ck_document_review_rejection_reason CHECK (
        decision <> 'REJECTED' OR length(trim(coalesce(rejection_reason, ''))) > 0)
);

-- Uploads and reviews are history: once written they are never changed or deleted (CLAUDE.md §7, Rule 6).
-- A re-upload is a new document_submission; a new decision is a new document_review.
CREATE FUNCTION reject_change_to_history() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% rows are append-only; % is not allowed', TG_TABLE_NAME, TG_OP
        USING ERRCODE = 'restrict_violation';
END;
$$;

CREATE TRIGGER trg_document_submission_append_only
    BEFORE UPDATE OR DELETE ON document_submission
    FOR EACH ROW EXECUTE FUNCTION reject_change_to_history();

CREATE TRIGGER trg_document_review_append_only
    BEFORE UPDATE OR DELETE ON document_review
    FOR EACH ROW EXECUTE FUNCTION reject_change_to_history();
