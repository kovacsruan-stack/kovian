# @kovian/domain

Shared, dependency-free domain logic for KOVIAN products. This package deliberately contains no database, network client, authentication secret, or framework dependency.

## Use

```js
import { createContact, createAppointment, summarizeLedger } from "@kovian/domain";
```

The functions validate input and return normalized values; persistence, authorization, and tenant isolation remain responsibilities of each product's trusted backend. Monetary values are represented as integer minor units (centavos/cents), never floating-point currency.

## Local validation

From this directory, run `npm test` with Node.js 20 or newer.
