# Studio RK workflow improvements inspired by public competitor research

Date: 2026-11-08

## Implemented in this work

- The authenticated daily dashboard now includes an accounts-receivable summary and the five nearest open receivables, ordered by due date.
- Outstanding and overdue balances are grouped by currency; values in different currencies are never summed together.
- Each receivable can prepare an individual WhatsApp message with the remaining balance, due date, and polite confirmation wording.
- When the customer has linked guardians, the message flow prefers the primary guardian phone, then another linked guardian phone. The message is opened for human review; it is never sent automatically and never marks a document as paid.
- The dashboard loads up to 200 finance documents for these summary cards.
- Added contract assertions for the new dashboard and guardian-aware collection flow.
- Aligned the desktop CSPRNG contract test with the Windows `RtlGenRandom` API already used by the native implementation and its cryptographic fallback.

## Existing capabilities reused rather than duplicated

The repository already includes authenticated tenant-scoped customer CRUD, guardian/dependent relationships, finance receivables with partial settlement, booking/agenda workflows, group session attendance, and a message-template panel. This work builds on those existing modules.

## Not enabled by this change

- Scheduled WhatsApp delivery. It requires a configured and approved provider integration, tenant-level consent/opt-out controls, delivery receipts, retry policy, and a monitored queue. This implementation only opens a prepared message for explicit review.
- Automatic payment settlement. Payment status must continue to come from a trusted payment webhook or an explicit authorized manual confirmation.
- Public release, database migration, production deployment, commit, or push.

## Verification

Run `npm run lint`, `node --test tests/daily-operations-contract.test.mjs tests/studio-rk-fitness-ux-contract.test.mjs`, `npm run build`, and `npm test` before shipping. Build output may still report the existing large JavaScript chunk warning; it is a performance optimization task, not a build failure.