-- The free baseline has a small team cap so cancelled or unsubscribed tenants do not bypass seat enforcement.
UPDATE saas_plans
   SET entitlements = jsonb_set(
       jsonb_set(
         jsonb_set(
           jsonb_set(entitlements, '{teamSeats}', '3'::jsonb, TRUE),
           '{units}', '1'::jsonb, TRUE),
         '{reports}', '"basic"'::jsonb, TRUE),
       '{automations}', '"none"'::jsonb, TRUE)
 WHERE code = 'FREE' AND version = 1;

-- KOVIAN commercial packaging proposal. Plans remain inactive until launch gates are approved.
-- Entitlement fields without implemented endpoint checks remain metadata until API enforcement is implemented and tested.
UPDATE saas_plans SET display_name='KOVIAN Starter', description='Para profissionais e pequenos negócios: agenda, clientes, serviços, agendamento público e relatórios básicos. Proposta comercial; limites sujeitos à validação.', price_amount=49.90, currency='BRL', billing_interval='MONTHLY', entitlements='{"core":true,"teamSeats":2,"units":1,"customerHistory":"basic","reports":"basic","publicBooking":true,"customBranding":"basic","automations":"none","aiMonthlyAllowance":0,"support":"standard","commercialStatus":"draft"}'::jsonb, active=FALSE WHERE code='STARTER' AND version=1;
UPDATE saas_plans SET display_name='KOVIAN Pro', description='Para negócios em crescimento: agenda por recurso, CRM completo, lista de espera, relatórios gerenciais, automações básicas e uso limitado do Kovi AI, quando disponíveis. Proposta comercial; limites sujeitos à validação.', price_amount=99.90, currency='BRL', billing_interval='MONTHLY', entitlements='{"core":true,"teamSeats":5,"units":2,"customerHistory":"full","reports":"managerial","publicBooking":true,"waitlist":true,"automations":"basic","permissions":"basic","aiMonthlyAllowance":100,"finance":"planned","support":"standard","commercialStatus":"draft"}'::jsonb, active=FALSE WHERE code='PRO' AND version=1;
UPDATE saas_plans SET display_name='KOVIAN Business', description='Para empresas com equipe e múltiplas unidades: gestão centralizada, relatórios avançados, automações, mais uso do Kovi AI, branding ampliado e suporte prioritário, conforme disponibilidade real. Proposta comercial; limites sujeitos à validação.', price_amount=199.90, currency='BRL', billing_interval='MONTHLY', entitlements='{"core":true,"teamSeats":15,"units":5,"customerHistory":"full","reports":"advanced","publicBooking":true,"waitlist":true,"automations":"advanced","permissions":"advanced","aiMonthlyAllowance":500,"finance":"planned","customBranding":"advanced","apiIntegrations":"planned","prioritySupport":true,"commercialStatus":"draft"}'::jsonb, active=FALSE WHERE code='BUSINESS' AND version=1;