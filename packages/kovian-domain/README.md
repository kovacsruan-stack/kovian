# @kovian/domain

Shared, dependency-free domain logic for KOVIAN products. This package deliberately contains no database, network client, authentication secret, or framework dependency.

## Use

```js
import { createContact, createAppointment, summarizeLedger } from "@kovian/domain";
```

The functions validate input and return normalized values; persistence, authorization, and tenant isolation remain responsibilities of each product's trusted backend. Monetary values are represented as integer minor units (centavos/cents), never floating-point currency.

## Local validation

From this directory, run `npm test` with Node.js 20 or newer.

## Audit events

Audit events are immutable snapshots. Their payload must be a plain JSON object containing only finite numbers, strings, booleans, nulls, arrays, and plain objects. Circular references, dates, maps, sets, functions, undefined, and non-finite numbers are rejected. Keep payloads minimized and exclude credentials, payment details, and unnecessary personal data.

## Before production

Follow [the release checklist](./RELEASE_CHECKLIST.md). Unit-level domain validation does not replace server-side authentication, authorization, database constraints, tenant isolation, transactions, or product-specific integration tests.

## Numeric and idempotency input contracts

Numeric helpers accept finite numbers or non-empty numeric strings and reject null, booleans, and blank strings. `canonicalize` accepts JSON-safe values, sorts object keys, preserves array order, and rejects values that JSON serialization could silently drop or alter, as well as circular references. Its output is for stable comparison only; it is not a cryptographic digest, and it does not provide idempotency storage or concurrency guarantees.

Package subpaths are explicitly exported (for example, `@kovian/domain/money`, `@kovian/domain/tenant`, and `@kovian/domain/fitness`).
