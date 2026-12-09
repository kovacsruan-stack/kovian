-- Digital purchase ownership and duplicate paid purchase protection.
DO $$
BEGIN
 IF EXISTS (
   SELECT 1 FROM product_purchases pp
   JOIN digital_products dp ON dp.id=pp.product_id
   WHERE pp.status='PAID'
   GROUP BY pp.buyer_user_id,pp.product_id HAVING COUNT(*)>1
 ) THEN RAISE EXCEPTION 'Duplicate paid digital purchases'; END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_product_purchase_paid_buyer_product
 ON product_purchases(buyer_user_id,product_id)
 WHERE status='PAID';

CREATE INDEX IF NOT EXISTS idx_courses_product_published
 ON courses(product_id,published);

CREATE INDEX IF NOT EXISTS idx_course_lessons_course_published_position
 ON course_lessons(course_id,published,position);
