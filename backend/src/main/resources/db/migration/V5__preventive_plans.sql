CREATE TABLE preventive_plan (
 id UUID PRIMARY KEY,
 equipment_id UUID NOT NULL REFERENCES equipment(id),
 lab_id UUID NOT NULL REFERENCES lab(id),
 assigned_id UUID NOT NULL REFERENCES app_user(id),
 interval_days INTEGER NOT NULL CHECK (interval_days BETWEEN 7 AND 365),
 next_due DATE NOT NULL,
 checklist VARCHAR(2000) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE,
 version INTEGER NOT NULL DEFAULT 0,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX preventive_plan_due ON preventive_plan(next_due) WHERE active;
ALTER TABLE maintenance_order ADD COLUMN plan_id UUID REFERENCES preventive_plan(id);
ALTER TABLE maintenance_order ADD COLUMN plan_due DATE;
CREATE UNIQUE INDEX maintenance_plan_occurrence ON maintenance_order(plan_id,plan_due) WHERE plan_id IS NOT NULL;
ALTER TABLE maintenance_order ADD CONSTRAINT maintenance_plan_preventive CHECK (plan_id IS NULL OR (kind='PREVENTIVA' AND incident_id IS NULL AND plan_due IS NOT NULL));
