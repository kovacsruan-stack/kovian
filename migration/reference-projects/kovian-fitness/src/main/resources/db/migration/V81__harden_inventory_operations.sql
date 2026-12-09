-- Inventory transaction invariants.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM inventory_products WHERE quantity<0 OR minimum_quantity<0 OR unit_price<0) THEN RAISE EXCEPTION 'Invalid inventory product'; END IF;
 IF EXISTS(SELECT 1 FROM inventory_movements WHERE quantity=0) THEN RAISE EXCEPTION 'Zero inventory movement'; END IF;
 IF EXISTS(SELECT 1 FROM inventory_movements WHERE movement_type NOT IN ('IN','OUT','ADJUSTMENT')) THEN RAISE EXCEPTION 'Invalid inventory movement type'; END IF;
END $$;

ALTER TABLE inventory_movements ADD CONSTRAINT ck_inventory_movement_type
 CHECK (movement_type IN ('IN','OUT','ADJUSTMENT')) NOT VALID;
ALTER TABLE inventory_movements VALIDATE CONSTRAINT ck_inventory_movement_type;

CREATE INDEX IF NOT EXISTS idx_inventory_movements_product_type_date
 ON inventory_movements(product_id,movement_type,created_date DESC);
