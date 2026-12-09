-- Management authorization and operational integrity.
CREATE OR REPLACE FUNCTION team_permissions_are_boolean(p_permissions jsonb)
RETURNS boolean
LANGUAGE sql
IMMUTABLE
AS $$
  SELECT COALESCE(bool_and(jsonb_typeof(value) = 'boolean'), true)
  FROM jsonb_each(COALESCE(p_permissions, '{}'::jsonb));
$$;

DO $$
BEGIN
 IF EXISTS (
   SELECT 1 FROM team_roles_permissions
   WHERE NOT team_permissions_are_boolean(permissions)
 ) THEN RAISE EXCEPTION 'Team permissions must contain boolean values'; END IF;
 IF EXISTS (
   SELECT 1 FROM business_expenses
   WHERE amount<=0 OR status NOT IN ('PENDING','PAID')
 ) THEN RAISE EXCEPTION 'Invalid business expense state'; END IF;
 IF EXISTS (
   SELECT 1 FROM inventory_products
   WHERE quantity<0 OR minimum_quantity<0 OR unit_price<0
 ) THEN RAISE EXCEPTION 'Invalid inventory product state'; END IF;
END $$;

ALTER TABLE team_roles_permissions
 ADD CONSTRAINT ck_team_permissions_boolean_values_v100
 CHECK (team_permissions_are_boolean(permissions)) NOT VALID;
ALTER TABLE team_roles_permissions
 VALIDATE CONSTRAINT ck_team_permissions_boolean_values_v100;

ALTER TABLE business_expenses
 ADD CONSTRAINT ck_business_expense_status_v100 CHECK (status IN ('PENDING','PAID')) NOT VALID;

ALTER TABLE inventory_products
 ADD CONSTRAINT ck_inventory_active_name_v100 CHECK (btrim(name) <> '') NOT VALID;

CREATE INDEX IF NOT EXISTS idx_business_expenses_unit_status_due
 ON business_expenses(business_unit_id,status,due_date,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_inventory_products_unit_name
 ON inventory_products(business_unit_id,active,name,id);

CREATE INDEX IF NOT EXISTS idx_team_members_unit_user_active
 ON team_members(business_unit_id,user_id,active);
