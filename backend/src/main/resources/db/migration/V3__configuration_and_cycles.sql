-- V3: admission cycles, branches, intake, categories and document rules (DB design §4.1).
-- No seed data: branch, category and document lists come from the client and are not all confirmed yet.

CREATE TABLE admission_cycle (
    admission_cycle_id   uuid        NOT NULL DEFAULT gen_random_uuid(),
    institution_id       uuid        NOT NULL,
    cycle_label          varchar(60) NOT NULL,
    academic_year        varchar(20),
    application_open_at  timestamptz,
    application_close_at timestamptz,
    cycle_status         varchar(20) NOT NULL DEFAULT 'DRAFT',
    is_test_cycle        boolean     NOT NULL DEFAULT false,   -- true for the 2026 historical load; never a live round
    seat_pool_order      varchar(20) NOT NULL DEFAULT 'OPEN_FIRST',   -- open assumption A-1, single setting (D-017)
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_admission_cycle PRIMARY KEY (admission_cycle_id),
    CONSTRAINT uq_admission_cycle_tenant_id UNIQUE (institution_id, admission_cycle_id),
    CONSTRAINT uq_admission_cycle_label UNIQUE (institution_id, cycle_label),
    CONSTRAINT fk_admission_cycle_institution FOREIGN KEY (institution_id)
        REFERENCES institution (institution_id) ON DELETE RESTRICT,
    CONSTRAINT ck_admission_cycle_status CHECK (cycle_status IN ('DRAFT', 'OPEN', 'CLOSED', 'ARCHIVED')),
    CONSTRAINT ck_admission_cycle_seat_pool_order CHECK (seat_pool_order IN ('OPEN_FIRST', 'CATEGORY_FIRST')),
    CONSTRAINT ck_admission_cycle_dates CHECK (
        application_open_at IS NULL OR application_close_at IS NULL OR application_close_at >= application_open_at)
);

CREATE TABLE branch (
    branch_id      uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_id uuid         NOT NULL,
    branch_code    varchar(20)  NOT NULL,
    branch_name    varchar(150) NOT NULL,
    active_status  boolean      NOT NULL DEFAULT true,
    created_at     timestamptz  NOT NULL DEFAULT now(),
    updated_at     timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_branch PRIMARY KEY (branch_id),
    CONSTRAINT uq_branch_tenant_id UNIQUE (institution_id, branch_id),
    CONSTRAINT uq_branch_code UNIQUE (institution_id, branch_code),
    CONSTRAINT fk_branch_institution FOREIGN KEY (institution_id)
        REFERENCES institution (institution_id) ON DELETE RESTRICT
);

-- A branch taking part in one cycle, with that year's intake (BRD R1).
CREATE TABLE cycle_branch (
    cycle_branch_id    uuid        NOT NULL DEFAULT gen_random_uuid(),
    institution_id     uuid        NOT NULL,
    admission_cycle_id uuid        NOT NULL,
    branch_id          uuid        NOT NULL,
    approved_intake    integer     NOT NULL,
    active_status      boolean     NOT NULL DEFAULT true,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_cycle_branch PRIMARY KEY (cycle_branch_id),
    CONSTRAINT uq_cycle_branch_tenant_id UNIQUE (institution_id, cycle_branch_id),
    -- lets preferences check "same institution AND same cycle" in one foreign key
    CONSTRAINT uq_cycle_branch_tenant_cycle_id UNIQUE (institution_id, admission_cycle_id, cycle_branch_id),
    CONSTRAINT uq_cycle_branch_branch UNIQUE (institution_id, admission_cycle_id, branch_id),
    CONSTRAINT fk_cycle_branch_cycle FOREIGN KEY (institution_id, admission_cycle_id)
        REFERENCES admission_cycle (institution_id, admission_cycle_id) ON DELETE RESTRICT,
    CONSTRAINT fk_cycle_branch_branch FOREIGN KEY (institution_id, branch_id)
        REFERENCES branch (institution_id, branch_id) ON DELETE RESTRICT,
    CONSTRAINT ck_cycle_branch_intake CHECK (approved_intake >= 0)
);

-- NT-B, NT-C, NT-D and VJ are separate rows, each with its own seats (D-005). No alias rows until approved.
CREATE TABLE admission_category (
    category_id    uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_id uuid         NOT NULL,
    category_code  varchar(30)  NOT NULL,
    display_name   varchar(100) NOT NULL,
    category_class varchar(20)  NOT NULL,
    active_status  boolean      NOT NULL DEFAULT true,
    created_at     timestamptz  NOT NULL DEFAULT now(),
    updated_at     timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_admission_category PRIMARY KEY (category_id),
    CONSTRAINT uq_admission_category_tenant_id UNIQUE (institution_id, category_id),
    CONSTRAINT uq_admission_category_code UNIQUE (institution_id, category_code),
    CONSTRAINT fk_admission_category_institution FOREIGN KEY (institution_id)
        REFERENCES institution (institution_id) ON DELETE RESTRICT,
    CONSTRAINT ck_admission_category_class CHECK (category_class IN ('OPEN', 'RESERVED', 'OTHER'))
);

CREATE TABLE document_type (
    document_type_id uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_id   uuid         NOT NULL,
    document_code    varchar(40)  NOT NULL,
    document_name    varchar(150) NOT NULL,
    active_status    boolean      NOT NULL DEFAULT true,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_document_type PRIMARY KEY (document_type_id),
    CONSTRAINT uq_document_type_tenant_id UNIQUE (institution_id, document_type_id),
    CONSTRAINT uq_document_type_code UNIQUE (institution_id, document_code),
    CONSTRAINT fk_document_type_institution FOREIGN KEY (institution_id)
        REFERENCES institution (institution_id) ON DELETE RESTRICT
);

-- Which documents an application needs (Rule 4). category_id NULL = every applicant in the cycle.
CREATE TABLE document_requirement_rule (
    rule_id            uuid        NOT NULL DEFAULT gen_random_uuid(),
    institution_id     uuid        NOT NULL,
    admission_cycle_id uuid        NOT NULL,
    category_id        uuid,
    document_type_id   uuid        NOT NULL,
    required_flag      boolean     NOT NULL DEFAULT true,
    rule_note          text,
    effective_status   varchar(20) NOT NULL DEFAULT 'ACTIVE',
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_document_requirement_rule PRIMARY KEY (rule_id),
    CONSTRAINT uq_document_requirement_rule_tenant_id UNIQUE (institution_id, rule_id),
    CONSTRAINT fk_document_requirement_rule_cycle FOREIGN KEY (institution_id, admission_cycle_id)
        REFERENCES admission_cycle (institution_id, admission_cycle_id) ON DELETE RESTRICT,
    CONSTRAINT fk_document_requirement_rule_category FOREIGN KEY (institution_id, category_id)
        REFERENCES admission_category (institution_id, category_id) ON DELETE RESTRICT,
    CONSTRAINT fk_document_requirement_rule_document_type FOREIGN KEY (institution_id, document_type_id)
        REFERENCES document_type (institution_id, document_type_id) ON DELETE RESTRICT,
    CONSTRAINT ck_document_requirement_rule_status CHECK (effective_status IN ('ACTIVE', 'INACTIVE'))
);

-- One active rule per document: NULL never equals NULL, so universal and category rules need separate indexes.
CREATE UNIQUE INDEX uq_document_requirement_rule_universal
    ON document_requirement_rule (institution_id, admission_cycle_id, document_type_id)
    WHERE category_id IS NULL AND effective_status = 'ACTIVE';

CREATE UNIQUE INDEX uq_document_requirement_rule_category
    ON document_requirement_rule (institution_id, admission_cycle_id, category_id, document_type_id)
    WHERE category_id IS NOT NULL AND effective_status = 'ACTIVE';
