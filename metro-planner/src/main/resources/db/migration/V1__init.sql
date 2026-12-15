-- V1__init.sql — Planned Metro Journey Planner schema (v1)
-- Source of truth: ER diagram drawn on Day 2.
-- Conventions: BIGSERIAL PKs, snake_case, FK indexes, timestamps in UTC.

CREATE TABLE city (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(120) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_city_name UNIQUE (name)
);

CREATE TABLE plan_version (
    id              BIGSERIAL PRIMARY KEY,
    city_id         BIGINT NOT NULL REFERENCES city(id) ON DELETE CASCADE,
    label           VARCHAR(120) NOT NULL,
    status          VARCHAR(20)  NOT NULL CHECK (status IN ('DRAFT','PUBLISHED')),
    origin          VARCHAR(20)  NOT NULL CHECK (origin IN ('OFFICIAL','REPORTED','SCENARIO')),
    source_url      VARCHAR(500),
    captured_on     DATE,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    row_version     BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_plan_version_city_label UNIQUE (city_id, label)
);

CREATE TABLE station (
    id                BIGSERIAL PRIMARY KEY,
    city_id           BIGINT NOT NULL REFERENCES city(id) ON DELETE CASCADE,
    canonical_name    VARCHAR(200) NOT NULL,
    normalized_name   VARCHAR(200) NOT NULL,
    latitude          DOUBLE PRECISION,
    longitude         DOUBLE PRECISION,
    CONSTRAINT uq_station_city_norm UNIQUE (city_id, normalized_name)
);

CREATE TABLE station_alias (
    id           BIGSERIAL PRIMARY KEY,
    station_id   BIGINT NOT NULL REFERENCES station(id) ON DELETE CASCADE,
    alias_name   VARCHAR(200) NOT NULL,
    CONSTRAINT uq_station_alias UNIQUE (station_id, alias_name)
);

CREATE TABLE line (
    id           BIGSERIAL PRIMARY KEY,
    version_id   BIGINT NOT NULL REFERENCES plan_version(id) ON DELETE CASCADE,
    code         VARCHAR(20)  NOT NULL,
    name         VARCHAR(200) NOT NULL,
    length_km    NUMERIC(8,2),
    CONSTRAINT uq_line_version_code UNIQUE (version_id, code)
);

CREATE TABLE line_station (
    id                          BIGSERIAL PRIMARY KEY,
    line_id                     BIGINT NOT NULL REFERENCES line(id) ON DELETE CASCADE,
    station_id                  BIGINT NOT NULL REFERENCES station(id) ON DELETE RESTRICT,
    sequence_no                 INTEGER NOT NULL,
    distance_from_previous_km   NUMERIC(8,2),
    distance_basis              VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN'
                                CHECK (distance_basis IN ('OFFICIAL','ESTIMATED','UNKNOWN')),
    confidence                  VARCHAR(10) NOT NULL DEFAULT 'MEDIUM'
                                CHECK (confidence IN ('HIGH','MEDIUM','LOW')),
    CONSTRAINT uq_line_station_line_seq   UNIQUE (line_id, sequence_no),
    CONSTRAINT uq_line_station_line_station UNIQUE (line_id, station_id)
);

CREATE INDEX idx_line_station_station ON line_station(station_id);
CREATE INDEX idx_line_station_line    ON line_station(line_id);
CREATE INDEX idx_line_version         ON line(version_id);
CREATE INDEX idx_station_city         ON station(city_id);
CREATE INDEX idx_plan_version_city    ON plan_version(city_id);

CREATE TABLE app_user (
    id             BIGSERIAL PRIMARY KEY,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN','PASSENGER')),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_app_user_email UNIQUE (email)
);

CREATE TABLE audit_log (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT REFERENCES app_user(id) ON DELETE SET NULL,
    action       VARCHAR(60)  NOT NULL,
    entity_type  VARCHAR(60)  NOT NULL,
    entity_id    BIGINT,
    version_id   BIGINT REFERENCES plan_version(id) ON DELETE SET NULL,
    details      TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_user    ON audit_log(user_id);
CREATE INDEX idx_audit_version ON audit_log(version_id);
CREATE INDEX idx_audit_created ON audit_log(created_at);

-- Assumption tables (fares / travel time), editable by admin on drafts
CREATE TABLE fare_rule (
    id          BIGSERIAL PRIMARY KEY,
    version_id  BIGINT NOT NULL REFERENCES plan_version(id) ON DELETE CASCADE,
    min_stops   INTEGER NOT NULL,
    max_stops   INTEGER NOT NULL,
    amount      NUMERIC(8,2) NOT NULL,
    currency    VARCHAR(3) NOT NULL DEFAULT 'INR',
    source      VARCHAR(20) NOT NULL DEFAULT 'ASSUMED',
    notes       TEXT,
    CONSTRAINT chk_fare_stops CHECK (max_stops >= min_stops)
);

CREATE TABLE travel_time_setting (
    id                     BIGSERIAL PRIMARY KEY,
    version_id             BIGINT NOT NULL REFERENCES plan_version(id) ON DELETE CASCADE,
    minutes_per_stop       INTEGER NOT NULL,
    minutes_per_transfer   INTEGER NOT NULL,
    source                 VARCHAR(20) NOT NULL DEFAULT 'ASSUMED',
    CONSTRAINT uq_tts_version UNIQUE (version_id)
);

CREATE TABLE saved_journey (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    version_id      BIGINT NOT NULL REFERENCES plan_version(id) ON DELETE CASCADE,
    from_station_id BIGINT NOT NULL REFERENCES station(id) ON DELETE CASCADE,
    to_station_id   BIGINT NOT NULL REFERENCES station(id) ON DELETE CASCADE,
    mode            VARCHAR(30) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_saved_journey_user ON saved_journey(user_id);