# KOVIAN — Product vision: configurable service businesses

**Status:** product specification / implementation target  
**Date:** 2026-10-16  
**Scope:** one multi-tenant SaaS product with configurable workflows, not separate applications per industry.

## Product direction

KOVIAN should serve service businesses through a shared operational core and industry-specific configuration. A personal trainer must be able to manage clients, recurring lessons, attendance, make-up credits, contracts, invoices and payments. A salon, clinic or other appointment-based business should reuse the same core with terminology, service rules, staff roles, forms and policies configured for its segment.

A tenant is one business/workspace. Each tenant owns its clients, staff, services, appointments, plans, contracts, attendance records, credits, invoices, payments and branding. Tenant isolation is mandatory at the API and database layers.

## 1. First launch experience

During onboarding, the business owner selects a business profile, such as:
- Personal trainer / functional training / studio
- Beauty salon / barber
- Clinic / therapist / wellness
- Other appointment-based service

The selection should load a configuration preset, not a separate codebase. The owner can change terminology and settings later. Presets may define:
- Display labels (e.g. “aula”, “sessão”, “consulta”, “serviço”)
- Appointment duration, buffer and recurring schedule options
- Attendance and cancellation policies
- Whether credits/make-up sessions are enabled
- Contract and billing defaults
- Required client intake fields and consent forms
- Staff roles and client portal navigation

The shared data model remains consistent even when labels differ.

## 2. Business owner and staff workspace

### Client management
- Create and edit client profiles with contact details, status, notes and consent records.
- Search, filter, archive and review a client's history.
- Invite a client to a secure client account; never expose another client's records.
- Support country selection and international phone/address formats.

### Scheduling
- Create one-off and recurring appointments.
- Assign a professional, service, date/time, duration and location or online meeting details.
- Detect scheduling conflicts before saving.
- Show calendar views and a client timeline.
- Support rescheduling, cancellation, no-show and completion states with an audit trail.
- Keep time zone explicit and store timestamps consistently.

### Attendance and monthly session ledger
- Record each appointment as scheduled, completed, client-cancelled, business-cancelled, absent/no-show or rescheduled.
- Produce a monthly ledger by client and professional: scheduled, completed, cancelled, absent, credited and made-up sessions.
- Do not count a lesson as completed merely because its time passed.
- Preserve the original event and audit history when a record is corrected.

### Plans, contracts and policies
A plan can define price, billing cadence, included appointments/credits, allowed frequency, contract term, cancellation deadline, make-up eligibility, credit expiry in days, rollover limits and whether unused credits expire. Policies must be configurable per plan and tenant.

For a training plan, the owner could configure “a client who cancels at least X hours before class receives one make-up credit, usable within Y days.” The system must distinguish an advance cancellation from a late cancellation, a no-show and a cancellation by the business. Credits must be created, consumed, expired or reversed through a traceable ledger, preventing duplicate grants or use.

For clinics and salons, credits are optional and should be disabled unless the business chooses to use them. The same policy engine may instead apply cancellation fees, deposits or other configured rules where supported.

### Contracts
- Create contracts from versioned templates tied to a plan/service.
- Track draft, sent, accepted/signed, active, expired, cancelled and terminated states.
- Store acceptance/signature evidence, timestamps and the exact contract version.
- Make contract status and downloadable copy visible to the client.
- Do not represent a typed checkbox as a legally qualified electronic signature unless an appropriate signature provider and evidence flow are implemented.

### Billing and payments
- Create charges/invoices associated with a client, plan/contract and billing period.
- Support manual payment registration with method, amount, date, reference and status.
- Support payment provider checkout so clients can pay before the due date.
- Show open, paid, overdue, cancelled, refunded and partially paid states as applicable.
- Generate receipts and payment history.
- Prevent duplicate payment processing with provider event idempotency and reconciliation.
- Do not mark an invoice paid based only on a browser redirect; verify the payment provider's signed server event.
- Keep manual entries distinguishable from provider-confirmed payments.

## 3. Secure client portal

Every client account should provide a responsive, mobile-first portal with:
- Upcoming appointments and appointment history.
- Appointment details, professional, service, location and status.
- A clear “I can't attend” action that records the cancellation request and applies the configured policy.
- Current available make-up credits, expiration date and usage history.
- Contract status, accepted version and downloadable copy.
- Invoices, due dates, payment statuses, receipts and payment history.
- A secure “Pay now” action for eligible open invoices, even before the due date.
- Profile and contact preferences.

The portal must clearly explain whether cancelling creates a credit. It must not promise a credit before the server applies the plan's policy. Where owner approval is required, show “awaiting confirmation” rather than a confirmed credit. Clients can only view and act on their own records.

## 4. Shared domain model (target)

Core entities:
- Tenant / BusinessWorkspace
- TenantSettings / IndustryPreset / Terminology
- User / Membership / Role
- ClientProfile
- Professional
- Service
- Plan
- ContractTemplate / ClientContract / ContractVersion / AcceptanceEvidence
- Appointment / AppointmentStatus / AttendanceRecord
- CancellationPolicy
- CreditLedgerEntry
- Invoice / InvoiceLine
- Payment / PaymentAttempt / Refund
- Notification / AuditEvent

All tenant-owned records must include a tenant association and enforce it in queries, writes and authorization checks. Client-facing access should resolve the authenticated client identity to the relevant ClientProfile rather than trusting a client ID submitted by the browser.

## 5. Configurable terminology and presets

Examples of label maps:
- Personal training: client, lesson, training plan, make-up credit.
- Salon/barber: client, appointment, service, cancellation policy.
- Clinic: patient/client as configured, consultation/session, practitioner, intake form.

Terminology is presentation configuration only; it must not change domain semantics or create separate API schemas for each vertical. Avoid hard-coded industry checks scattered across the UI and backend. Prefer validated settings and capability flags.

## 6. Permissions

Minimum role boundaries:
- Owner: workspace configuration, billing settings, contracts, staff and all business records.
- Admin/manager: operational management within granted permissions.
- Professional: assigned appointments and permitted client records.
- Client: own profile, own appointments, own contracts, own invoices/payments and own credits only.

Enforce permissions on the server for every read and mutation. Hiding a button in the frontend is not authorization. Sensitive contract, payment and health/intake data require least-privilege access and audit trails.

## 7. Suggested delivery phases

### Phase A — foundational service operations
1. Validate tenant isolation, identity model and database migrations.
2. Establish client profiles, services, professionals and appointment lifecycle.
3. Add attendance states and monthly reporting.
4. Add plan-level cancellation rules and credit ledger with expiry.
5. Add server-enforced owner/staff/client authorization.

### Phase B — client portal
1. Client invitation and account-to-profile linking.
2. Upcoming appointments and history.
3. Cancellation request with a clear policy result.
4. Contract viewing and status.
5. Invoice/payment history and pre-due payment.

### Phase C — commercial operations
1. Contract templates and versioned acceptance evidence.
2. Invoice generation and manual payment registration.
3. Provider checkout, verified webhooks, refunds and reconciliation.
4. Reminders and notification preferences.

### Phase D — vertical presets
1. Personal trainer preset first, as the primary acceptance scenario.
2. Salon/barber preset using the same service and appointment core.
3. Clinic preset with configurable intake fields, privacy controls and optional consent workflow.
4. Add more segments from customer validation rather than branching the codebase.

## 8. Acceptance scenarios

1. A trainer creates a client, assigns a plan with two lessons per week and books recurring sessions.
2. After a session, the trainer marks it completed; the monthly ledger increments exactly once.
3. A client cancels before the configured deadline; the system creates one credit with the correct expiry.
4. A late cancellation or no-show follows the configured rule and does not accidentally grant a credit.
5. Staff reserves one valid credit against a confirmed make-up appointment; if that appointment is cancelled, an authorized staff member restores the credit once with a reason when the configured policy permits it. The ledger records both events and prevents reuse.
6. A client signs in and sees only their own upcoming appointments, contracts, invoices and credits.
7. A client pays an invoice before its due date; the invoice becomes paid only after server-side payment confirmation.
8. A salon changes labels to “service” and “appointment” and can use the shared core without trainer-specific wording.
9. A clinic can disable make-up credits and configure its own service, practitioner and intake settings.
10. Every write is tenant-scoped, permission-checked and auditable; repeated webhook or request delivery does not duplicate financial or credit records.

## 9. Out of scope until explicitly implemented

This specification does not claim that the above features already exist. It is the target behavior. Do not label any workflow production-ready until migrations, API authorization, UI, integration tests and end-to-end behavior have been verified. Do not activate live billing or deploy without explicit authorization.
