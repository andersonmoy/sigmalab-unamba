CREATE SEQUENCE incident_code_seq;
CREATE TABLE incident (
 id UUID PRIMARY KEY, code VARCHAR(30) NOT NULL UNIQUE,
 equipment_id UUID NOT NULL REFERENCES equipment(id), lab_id UUID NOT NULL REFERENCES lab(id),
 reporter_id UUID NOT NULL REFERENCES app_user(id), assigned_id UUID REFERENCES app_user(id),
 title VARCHAR(120) NOT NULL, description VARCHAR(2000) NOT NULL,
 priority VARCHAR(12) NOT NULL DEFAULT 'MEDIA' CHECK(priority IN ('BAJA','MEDIA','ALTA','CRITICA')),
 status VARCHAR(20) NOT NULL DEFAULT 'NUEVA' CHECK(status IN ('NUEVA','ASIGNADA','EN_ATENCION','EN_ESPERA','RESUELTA','CERRADA','CANCELADA')),
 diagnosis VARCHAR(2000) NOT NULL DEFAULT '', resolution VARCHAR(2000) NOT NULL DEFAULT '',
 version INTEGER NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX incident_lab_state ON incident(lab_id,status,created_at DESC);
CREATE INDEX incident_equipment ON incident(equipment_id,created_at DESC);
CREATE TABLE incident_event (
 id BIGSERIAL PRIMARY KEY, incident_id UUID NOT NULL REFERENCES incident(id),
 actor VARCHAR(50) NOT NULL, action VARCHAR(30) NOT NULL, note VARCHAR(2000) NOT NULL,
 old_status VARCHAR(20), new_status VARCHAR(20) NOT NULL, at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TRIGGER incident_event_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON incident_event
FOR EACH STATEMENT EXECUTE FUNCTION forbid_audit_mutation();
CREATE SEQUENCE maintenance_code_seq;
CREATE TABLE maintenance_order (
 id UUID PRIMARY KEY, code VARCHAR(30) NOT NULL UNIQUE,
 equipment_id UUID NOT NULL REFERENCES equipment(id), lab_id UUID NOT NULL REFERENCES lab(id),
 incident_id UUID REFERENCES incident(id), assigned_id UUID REFERENCES app_user(id),
 kind VARCHAR(12) NOT NULL CHECK(kind IN ('PREVENTIVA','CORRECTIVA')),
 status VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADA' CHECK(status IN ('PROGRAMADA','EN_EJECUCION','FINALIZADA','VERIFICADA','CANCELADA')),
 scheduled_for DATE NOT NULL, checklist VARCHAR(2000) NOT NULL DEFAULT '',
 work_done VARCHAR(2000) NOT NULL DEFAULT '', result VARCHAR(2000) NOT NULL DEFAULT '',
 version INTEGER NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 CHECK((kind='PREVENTIVA' AND incident_id IS NULL) OR kind='CORRECTIVA')
);
CREATE INDEX maintenance_lab_state ON maintenance_order(lab_id,status,scheduled_for);
CREATE INDEX maintenance_equipment ON maintenance_order(equipment_id,created_at DESC);
CREATE TABLE maintenance_cost (
 id BIGSERIAL PRIMARY KEY, order_id UUID NOT NULL REFERENCES maintenance_order(id),
 actor VARCHAR(50) NOT NULL, kind VARCHAR(15) NOT NULL CHECK(kind IN ('REPUESTO','MANO_OBRA','OTRO')),
 concept VARCHAR(160) NOT NULL, quantity NUMERIC(12,2) NOT NULL CHECK(quantity>0),
 unit_price NUMERIC(12,2) NOT NULL CHECK(unit_price>=0),
 total NUMERIC(18,2) GENERATED ALWAYS AS (quantity*unit_price) STORED,
 at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TRIGGER maintenance_cost_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON maintenance_cost
FOR EACH STATEMENT EXECUTE FUNCTION forbid_audit_mutation();
CREATE TABLE maintenance_event (
 id BIGSERIAL PRIMARY KEY, order_id UUID NOT NULL REFERENCES maintenance_order(id),
 actor VARCHAR(50) NOT NULL, action VARCHAR(30) NOT NULL, note VARCHAR(2000) NOT NULL,
 old_status VARCHAR(20), new_status VARCHAR(20) NOT NULL, at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TRIGGER maintenance_event_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON maintenance_event
FOR EACH STATEMENT EXECUTE FUNCTION forbid_audit_mutation();
