CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE TABLE lab_hours (
 lab_id UUID NOT NULL REFERENCES lab(id), weekday SMALLINT NOT NULL CHECK (weekday BETWEEN 1 AND 7),
 opens TIME NOT NULL, closes TIME NOT NULL, CHECK(opens<closes),
 PRIMARY KEY(lab_id,weekday)
);
CREATE SEQUENCE reservation_code_seq;
CREATE TABLE reservation (
 id UUID PRIMARY KEY, code VARCHAR(30) UNIQUE NOT NULL,
 lab_id UUID NOT NULL REFERENCES lab(id), requester_id UUID NOT NULL REFERENCES app_user(id),
 activity VARCHAR(160) NOT NULL, notes VARCHAR(1000) NOT NULL DEFAULT '',
 starts_at TIMESTAMPTZ NOT NULL, ends_at TIMESTAMPTZ NOT NULL,
 attendees INTEGER NOT NULL CHECK(attendees>0),
 status VARCHAR(15) NOT NULL CHECK(status IN ('SOLICITADA','APROBADA','RECHAZADA','CANCELADA')),
 decided_by UUID REFERENCES app_user(id), decision_reason VARCHAR(1000) NOT NULL DEFAULT '',
 version INTEGER NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), CHECK(starts_at<ends_at)
);
CREATE INDEX reservation_lab_time ON reservation(lab_id,starts_at DESC);
CREATE TABLE calendar_block (
 id UUID PRIMARY KEY, lab_id UUID NOT NULL REFERENCES lab(id),
 starts_at TIMESTAMPTZ NOT NULL, ends_at TIMESTAMPTZ NOT NULL,
 reason VARCHAR(1000) NOT NULL, actor VARCHAR(50) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE, version INTEGER NOT NULL DEFAULT 0,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), CHECK(starts_at<ends_at)
);
CREATE TABLE calendar_occupancy (
 id UUID PRIMARY KEY, lab_id UUID NOT NULL REFERENCES lab(id),
 reservation_id UUID UNIQUE REFERENCES reservation(id), block_id UUID UNIQUE REFERENCES calendar_block(id),
 starts_at TIMESTAMPTZ NOT NULL, ends_at TIMESTAMPTZ NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 CHECK ((reservation_id IS NULL) <> (block_id IS NULL)), CHECK(starts_at<ends_at),
 CONSTRAINT calendar_no_overlap EXCLUDE USING GIST
 (lab_id WITH =, tstzrange(starts_at,ends_at,'[)') WITH &&) WHERE (active)
);
CREATE INDEX occupancy_lab_start ON calendar_occupancy(lab_id,starts_at) WHERE active;
CREATE TABLE reservation_event (
 id BIGSERIAL PRIMARY KEY, reservation_id UUID NOT NULL REFERENCES reservation(id),
 actor VARCHAR(50) NOT NULL, old_status VARCHAR(15), new_status VARCHAR(15) NOT NULL,
 reason VARCHAR(1000) NOT NULL, at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TRIGGER reservation_event_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON reservation_event
FOR EACH STATEMENT EXECUTE FUNCTION forbid_audit_mutation();
