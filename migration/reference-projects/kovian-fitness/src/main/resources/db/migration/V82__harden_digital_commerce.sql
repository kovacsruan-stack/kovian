-- Digital commerce workflow invariants.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM digital_products WHERE price<0) THEN RAISE EXCEPTION 'Invalid digital product price'; END IF;
 IF EXISTS(SELECT 1 FROM product_purchases WHERE status NOT IN ('PENDING','PAID','CANCELLED','REFUNDED')) THEN RAISE EXCEPTION 'Invalid purchase status'; END IF;
END $$;

ALTER TABLE product_purchases ADD CONSTRAINT ck_product_purchase_status
 CHECK (status IN ('PENDING','PAID','CANCELLED','REFUNDED')) NOT VALID;
ALTER TABLE product_purchases VALIDATE CONSTRAINT ck_product_purchase_status;

CREATE INDEX IF NOT EXISTS idx_digital_products_active_date
 ON digital_products(active,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_product_purchases_product_status
 ON product_purchases(product_id,status,created_date DESC);
