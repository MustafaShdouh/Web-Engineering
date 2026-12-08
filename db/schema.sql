-- =====================================================================
-- LabRes : SE432 Laboratory & Resource Reservation System
-- db/schema.sql  (shared contract v1.0 - DO NOT change without the team)
-- Target: PostgreSQL 16+.  Run:  psql -d labres -f db/schema.sql
-- =====================================================================
DROP SCHEMA IF EXISTS public CASCADE;
CREATE SCHEMA public;
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- ---------- Organisation (owner: S1) ----------------------------------
CREATE TABLE faculty (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE department (
    id          SERIAL PRIMARY KEY,
    faculty_id  INT          NOT NULL REFERENCES faculty(id) ON DELETE RESTRICT,
    name        VARCHAR(120) NOT NULL,
    UNIQUE (faculty_id, name)
);
CREATE INDEX ix_department_faculty ON department(faculty_id);

-- ---------- Users (owner: S1) -----------------------------------------
CREATE TABLE app_user (
    id                     BIGSERIAL PRIMARY KEY,
    full_name              VARCHAR(120) NOT NULL,
    email                  VARCHAR(160) NOT NULL,
    password_hash          VARCHAR(100) NOT NULL,
    university_id          VARCHAR(20)  NOT NULL UNIQUE,
    faculty_id             INT          NOT NULL REFERENCES faculty(id)    ON DELETE RESTRICT,
    department_id          INT          NOT NULL REFERENCES department(id) ON DELETE RESTRICT,
    role                   VARCHAR(16)  NOT NULL
                           CHECK (role IN ('STUDENT','FACULTY','LAB_ADMIN','SYS_ADMIN')),
    status                 VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE'
                           CHECK (status IN ('ACTIVE','BLOCKED')),
    managed_department_id  INT          NULL REFERENCES department(id) ON DELETE RESTRICT,
    created_at             TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at             TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_labadmin_dept CHECK ((role = 'LAB_ADMIN') = (managed_department_id IS NOT NULL))
);
CREATE UNIQUE INDEX ux_user_email ON app_user (lower(email));
CREATE INDEX ix_user_role_status  ON app_user (role, status);

-- ---------- System settings, single row (owner: S1) -------------------
CREATE TABLE system_settings (
    id                       INT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    max_reservation_minutes  INT  NOT NULL DEFAULT 240 CHECK (max_reservation_minutes BETWEEN 15 AND 1440),
    max_days_ahead           INT  NOT NULL DEFAULT 30  CHECK (max_days_ahead BETWEEN 1 AND 365),
    default_open_time        TIME NOT NULL DEFAULT '08:00',
    default_close_time       TIME NOT NULL DEFAULT '20:00',
    updated_at               TIMESTAMP NOT NULL DEFAULT now(),
    updated_by               BIGINT NULL REFERENCES app_user(id) ON DELETE SET NULL,
    CHECK (default_open_time < default_close_time)
);

-- ---------- Resources (owner: S2) -------------------------------------
CREATE TABLE resource_category (
    id             SERIAL PRIMARY KEY,
    resource_type  VARCHAR(32) NOT NULL
                   CHECK (resource_type IN ('LABORATORY','COMPUTER_WORKSTATION','SCIENTIFIC_EQUIPMENT','MEETING_ROOM')),
    name           VARCHAR(80) NOT NULL,
    UNIQUE (resource_type, name)
);

CREATE TABLE resource (
    id             BIGSERIAL PRIMARY KEY,
    type           VARCHAR(32)  NOT NULL
                   CHECK (type IN ('LABORATORY','COMPUTER_WORKSTATION','SCIENTIFIC_EQUIPMENT','MEETING_ROOM')),
    category_id    INT          NULL REFERENCES resource_category(id) ON DELETE SET NULL,
    name           VARCHAR(120) NOT NULL,
    description    TEXT         NOT NULL DEFAULT '',
    faculty_id     INT          NOT NULL REFERENCES faculty(id)    ON DELETE RESTRICT,
    department_id  INT          NOT NULL REFERENCES department(id) ON DELETE RESTRICT,
    location       VARCHAR(160) NOT NULL,
    capacity       INT          NULL CHECK (capacity IS NULL OR capacity > 0),
    status         VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE'
                   CHECK (status IN ('AVAILABLE','UNAVAILABLE','UNDER_MAINTENANCE','INACTIVE')),
    open_time      TIME         NULL,
    close_time     TIME         NULL,
    open_to_all    BOOLEAN      NOT NULL DEFAULT FALSE,
    image_path     VARCHAR(255) NULL,
    created_by     BIGINT       NULL REFERENCES app_user(id) ON DELETE SET NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at     TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_resource_hours CHECK (
        (open_time IS NULL AND close_time IS NULL) OR
        (open_time IS NOT NULL AND close_time IS NOT NULL AND open_time < close_time))
);
CREATE INDEX ix_resource_department ON resource(department_id);
CREATE INDEX ix_resource_faculty    ON resource(faculty_id);
CREATE INDEX ix_resource_type       ON resource(type);
CREATE INDEX ix_resource_status     ON resource(status);
CREATE INDEX ix_resource_name_lower ON resource(lower(name));

CREATE TABLE laboratory (
    resource_id             BIGINT PRIMARY KEY REFERENCES resource(id) ON DELETE CASCADE,
    lab_number              VARCHAR(20)  NOT NULL,
    supervisor              VARCHAR(120) NOT NULL,
    available_workstations  INT          NOT NULL CHECK (available_workstations >= 0),
    supported_activities    TEXT         NOT NULL
);

CREATE TABLE computer_workstation (
    resource_id         BIGINT PRIMARY KEY REFERENCES resource(id) ON DELETE CASCADE,
    specifications      TEXT        NOT NULL,
    installed_software  TEXT        NOT NULL,
    operating_system    VARCHAR(60) NOT NULL
);

CREATE TABLE scientific_equipment (
    resource_id         BIGINT PRIMARY KEY REFERENCES resource(id) ON DELETE CASCADE,
    model               VARCHAR(80) NOT NULL,
    serial_number       VARCHAR(80) NOT NULL UNIQUE,
    usage_instructions  TEXT        NOT NULL,
    requires_training   BOOLEAN     NOT NULL DEFAULT FALSE,
    training_notes      TEXT        NULL
);

CREATE TABLE meeting_room (
    resource_id       BIGINT PRIMARY KEY REFERENCES resource(id) ON DELETE CASCADE,
    room_number       VARCHAR(20) NOT NULL,
    seating_capacity  INT         NOT NULL CHECK (seating_capacity > 0),
    facilities        TEXT        NOT NULL
);

CREATE TABLE training_authorization (
    user_id      BIGINT    NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    resource_id  BIGINT    NOT NULL REFERENCES resource(id) ON DELETE CASCADE,
    granted_by   BIGINT    NULL REFERENCES app_user(id) ON DELETE SET NULL,
    granted_at   TIMESTAMP NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, resource_id)
);

-- One flat read model used by every SELECT that loads resources (S2 DAO, S3 search).
CREATE VIEW v_resource AS
SELECT r.id, r.type, r.category_id, rc.name AS category_name,
       r.name, r.description, r.faculty_id, f.name AS faculty_name,
       r.department_id, d.name AS department_name, r.location, r.capacity,
       r.status, r.open_time, r.close_time, r.open_to_all, r.image_path,
       r.created_by, r.created_at, r.updated_at,
       l.lab_number, l.supervisor, l.available_workstations, l.supported_activities,
       cw.specifications, cw.installed_software, cw.operating_system,
       se.model, se.serial_number, se.usage_instructions,
       COALESCE(se.requires_training, FALSE) AS requires_training, se.training_notes,
       mr.room_number, mr.seating_capacity, mr.facilities
FROM resource r
JOIN faculty f    ON f.id = r.faculty_id
JOIN department d ON d.id = r.department_id
LEFT JOIN resource_category    rc ON rc.id = r.category_id
LEFT JOIN laboratory           l  ON l.resource_id  = r.id
LEFT JOIN computer_workstation cw ON cw.resource_id = r.id
LEFT JOIN scientific_equipment se ON se.resource_id = r.id
LEFT JOIN meeting_room         mr ON mr.resource_id = r.id;

-- ---------- Maintenance (owner: S3) -----------------------------------
CREATE TABLE maintenance_window (
    id           BIGSERIAL PRIMARY KEY,
    resource_id  BIGINT       NOT NULL REFERENCES resource(id) ON DELETE CASCADE,
    start_at     TIMESTAMP    NOT NULL,
    end_at       TIMESTAMP    NOT NULL,
    reason       VARCHAR(255) NOT NULL,
    status       VARCHAR(16)  NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED','CANCELLED')),
    created_by   BIGINT       NULL REFERENCES app_user(id) ON DELETE SET NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT now(),
    CHECK (end_at > start_at),
    CONSTRAINT ex_maintenance_overlap EXCLUDE USING gist (
        resource_id WITH =, tsrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status = 'SCHEDULED')
);
CREATE INDEX ix_maintenance_resource_start ON maintenance_window(resource_id, start_at);

-- ---------- Reservations (owner: S4) ----------------------------------
CREATE TABLE reservation (
    id                BIGSERIAL PRIMARY KEY,
    resource_id       BIGINT       NOT NULL REFERENCES resource(id) ON DELETE CASCADE,
    user_id           BIGINT       NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    start_at          TIMESTAMP    NOT NULL,
    end_at            TIMESTAMP    NOT NULL,
    purpose_type      VARCHAR(16)  NOT NULL CHECK (purpose_type IN ('COURSEWORK','RESEARCH','TEACHING')),
    purpose           VARCHAR(255) NOT NULL,
    status            VARCHAR(16)  NOT NULL DEFAULT 'PENDING'
                      CHECK (status IN ('PENDING','APPROVED','REJECTED','CANCELLED','COMPLETED')),
    rejection_reason  VARCHAR(500) NULL,
    version           INT          NOT NULL DEFAULT 0,
    created_at        TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMP    NOT NULL DEFAULT now(),
    CHECK (end_at > start_at),
    CHECK (status <> 'REJECTED' OR rejection_reason IS NOT NULL),
    CONSTRAINT ex_reservation_overlap EXCLUDE USING gist (
        resource_id WITH =, tsrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status IN ('PENDING','APPROVED'))
);
CREATE INDEX ix_reservation_user_start     ON reservation(user_id, start_at DESC);
CREATE INDEX ix_reservation_resource_start ON reservation(resource_id, start_at);
CREATE INDEX ix_reservation_status         ON reservation(status);

CREATE TABLE reservation_history (
    id              BIGSERIAL PRIMARY KEY,
    reservation_id  BIGINT       NOT NULL REFERENCES reservation(id) ON DELETE CASCADE,
    from_status     VARCHAR(16)  NULL,
    to_status       VARCHAR(16)  NOT NULL,
    actor_id        BIGINT       NULL REFERENCES app_user(id) ON DELETE SET NULL,
    note            VARCHAR(500) NULL,
    changed_at      TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX ix_history_reservation ON reservation_history(reservation_id, changed_at);
