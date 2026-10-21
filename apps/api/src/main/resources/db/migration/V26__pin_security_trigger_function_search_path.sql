-- Pin search_path for security-sensitive trigger functions to prevent object-shadowing attacks.
DO $migration$
DECLARE
    item record;
BEGIN
    FOR item IN
        SELECT p.oid::regprocedure AS signature
        FROM pg_proc p
        JOIN pg_namespace n ON n.oid = p.pronamespace
        WHERE n.nspname = 'public'
          AND p.proname IN (
              'reject_customer_makeup_credit_mutation',
              'validate_customer_makeup_credit_booking_event',
              'reject_customer_payment_event_mutation',
              'reject_platform_audit_event_mutation'
          )
    LOOP
        EXECUTE format('ALTER FUNCTION %s SET search_path = pg_catalog, public', item.signature);
    END LOOP;
END
$migration$;
