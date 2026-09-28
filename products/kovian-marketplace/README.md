# KOVIAN Marketplace

A local-first MVP surface for organizing ecosystem partners and commercial opportunities. The Marketplace uses explicit contracts with products and Finance rather than direct database access.

## Current functionality
- Partner/opportunity records can be created, searched, deleted, and exported as CSV.
- Records persist in the current browser's localStorage.
- CSV export quotes cells and prefixes formula-like values to reduce spreadsheet formula injection risk.

## Important limits
This is a local prototype. Records are not sent to a server, shared with other users, or synchronized across devices. It does not publish public offers, process payments, create orders, or integrate with Finance yet. Do not enter sensitive or production data.

## Run locally
```sh
npm install
npm run dev
npm run build
```
