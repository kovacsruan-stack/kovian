-- Keep multi-unit scope populated on every future trainer-owned insert.
CREATE OR REPLACE FUNCTION set_business_unit_from_owner()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.business_unit_id IS NULL THEN
   IF TG_TABLE_NAME='team_members' AND NEW.owner_trainer_id IS NOT NULL THEN
     SELECT bu.id INTO NEW.business_unit_id
     FROM business_units bu JOIN trainer_profiles tp ON tp.user_id=bu.owner_user_id
     WHERE tp.id=NEW.owner_trainer_id AND bu.active=true
     ORDER BY bu.created_date,bu.id LIMIT 1;
   ELSIF TG_TABLE_NAME='payments' AND NEW.membership_id IS NOT NULL THEN
     SELECT business_unit_id INTO NEW.business_unit_id FROM memberships WHERE id=NEW.membership_id;
   ELSIF NEW.trainer_id IS NOT NULL THEN
     SELECT bu.id INTO NEW.business_unit_id
     FROM business_units bu JOIN trainer_profiles tp ON tp.user_id=bu.owner_user_id
     WHERE tp.id=NEW.trainer_id AND bu.active=true
     ORDER BY bu.created_date,bu.id LIMIT 1;
   END IF;
 END IF;
 RETURN NEW;
END $$;

DROP TRIGGER IF EXISTS trg_team_members_business_unit ON team_members;
CREATE TRIGGER trg_team_members_business_unit BEFORE INSERT ON team_members FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_memberships_business_unit ON memberships;
CREATE TRIGGER trg_memberships_business_unit BEFORE INSERT ON memberships FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_payments_business_unit ON payments;
CREATE TRIGGER trg_payments_business_unit BEFORE INSERT ON payments FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_training_sessions_business_unit ON training_sessions;
CREATE TRIGGER trg_training_sessions_business_unit BEFORE INSERT ON training_sessions FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_growth_leads_business_unit ON growth_leads;
CREATE TRIGGER trg_growth_leads_business_unit BEFORE INSERT ON growth_leads FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_digital_products_business_unit ON digital_products;
CREATE TRIGGER trg_digital_products_business_unit BEFORE INSERT ON digital_products FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_courses_business_unit ON courses;
CREATE TRIGGER trg_courses_business_unit BEFORE INSERT ON courses FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_business_expenses_business_unit ON business_expenses;
CREATE TRIGGER trg_business_expenses_business_unit BEFORE INSERT ON business_expenses FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_sales_funnel_stages_business_unit ON sales_funnel_stages;
CREATE TRIGGER trg_sales_funnel_stages_business_unit BEFORE INSERT ON sales_funnel_stages FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_retention_alerts_business_unit ON retention_alerts;
CREATE TRIGGER trg_retention_alerts_business_unit BEFORE INSERT ON retention_alerts FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();

DROP TRIGGER IF EXISTS trg_inventory_products_business_unit ON inventory_products;
CREATE TRIGGER trg_inventory_products_business_unit BEFORE INSERT ON inventory_products FOR EACH ROW EXECUTE FUNCTION set_business_unit_from_owner();
