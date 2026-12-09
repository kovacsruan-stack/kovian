-- Strengthen digital content ownership and publication invariants.
DO $$
BEGIN
 IF EXISTS (
  SELECT 1 FROM courses c JOIN digital_products p ON p.id=c.product_id
  WHERE c.trainer_id<>p.trainer_id
 ) THEN RAISE EXCEPTION 'Course product trainer mismatch'; END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_digital_products_trainer_active ON digital_products(trainer_id,active,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_courses_trainer_published ON courses(trainer_id,published,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_product_purchases_product_status ON product_purchases(product_id,status,created_date DESC);
