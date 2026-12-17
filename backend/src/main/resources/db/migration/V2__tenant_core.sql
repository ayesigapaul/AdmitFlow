-- V2: tenant registry and staff sign-in (DB design §4.1).
-- Flyway runs migrations with search_path = admitflow, so unqualified names land in that schema.
--
-- Tenant rule used in every migration (BRD A.2, AC-1): each tenant table carries institution_id and exposes
-- UNIQUE (institution_id, <id>). Children reference that pair, so a row can never point into another institution.

CREATE TABLE institution (
    institution_id   uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_code varchar(40)  NOT NULL,
    legal_name       varchar(200) NOT NULL,
    display_name     varchar(200) NOT NULL,
    status           varchar(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at       timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_institution PRIMARY KEY (institution_id),
    CONSTRAINT uq_institution_code UNIQUE (institution_code),
    CONSTRAINT ck_institution_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE staff_account (
    staff_account_id            uuid         NOT NULL DEFAULT gen_random_uuid(),
    institution_id              uuid         NOT NULL,
    full_name                   varchar(150) NOT NULL,
    login_identifier            varchar(254) NOT NULL,
    login_identifier_normalized varchar(254) NOT NULL,
    password_hash               text         NOT NULL,   -- one-way hash only (BCrypt), never the password
    account_status              varchar(20)  NOT NULL DEFAULT 'ACTIVE',
    last_login_at               timestamptz,
    created_at                  timestamptz  NOT NULL DEFAULT now(),
    updated_at                  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_staff_account PRIMARY KEY (staff_account_id),
    CONSTRAINT uq_staff_account_tenant_id UNIQUE (institution_id, staff_account_id),
    CONSTRAINT uq_staff_account_login UNIQUE (institution_id, login_identifier_normalized),
    CONSTRAINT fk_staff_account_institution FOREIGN KEY (institution_id)
        REFERENCES institution (institution_id) ON DELETE RESTRICT,
    CONSTRAINT ck_staff_account_status CHECK (account_status IN ('ACTIVE', 'LOCKED', 'DISABLED'))
);

-- Roles are rows, not a column, so granting and revoking keeps its history.
CREATE TABLE staff_role_assignment (
    role_assignment_id           uuid        NOT NULL DEFAULT gen_random_uuid(),
    institution_id               uuid        NOT NULL,
    staff_account_id             uuid        NOT NULL,
    role_code                    varchar(30) NOT NULL,
    active                       boolean     NOT NULL DEFAULT true,
    assigned_by_staff_account_id uuid,
    assigned_at                  timestamptz NOT NULL DEFAULT now(),
    revoked_at                   timestamptz,
    CONSTRAINT pk_staff_role_assignment PRIMARY KEY (role_assignment_id),
    CONSTRAINT uq_staff_role_assignment_tenant_id UNIQUE (institution_id, role_assignment_id),
    CONSTRAINT fk_staff_role_assignment_staff FOREIGN KEY (institution_id, staff_account_id)
        REFERENCES staff_account (institution_id, staff_account_id) ON DELETE RESTRICT,
    CONSTRAINT fk_staff_role_assignment_assigned_by FOREIGN KEY (institution_id, assigned_by_staff_account_id)
        REFERENCES staff_account (institution_id, staff_account_id) ON DELETE RESTRICT,
    CONSTRAINT ck_staff_role_assignment_role CHECK (role_code IN ('ADMINISTRATOR', 'VERIFIER', 'ACCOUNTS', 'PRINCIPAL')),
    CONSTRAINT ck_staff_role_assignment_revoked CHECK (active = (revoked_at IS NULL))
);

-- At most one active assignment of a role per staff member; revoked ones stay as history.
CREATE UNIQUE INDEX uq_staff_role_assignment_active
    ON staff_role_assignment (institution_id, staff_account_id, role_code) WHERE active;
