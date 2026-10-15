# KOVIAN UI visual and functional audit - 2026-10-14

## Scope
Static audit of the demo workspace, authenticated workspace, public booking screen, navigation, form actions, dialog controls, and responsive CSS. This was not a real-browser visual inspection: Playwright/Puppeteer is not installed in this checkout, so no viewport screenshots or browser E2E were claimed.

## Changes applied
- Removed the demo-only Reports navigation entry because it rendered the same overview dashboard rather than a distinct report screen.
- Removed page-level create buttons from demo Clients, Agenda, Finance and Contracts screens where the same create action already existed inside the screen. Kept the top-level create action for Services, which had no equivalent in its catalog panel.
- Replaced the demo workspace switcher button with a non-interactive workspace identity card because it did not switch workspaces.
- Removed the demo notification bell (no notification feed existed), the help button that only repeated the demo disclaimer, and the next-steps button that only displayed a notice.
- Kept a single authenticated workspace refresh action instead of two adjacent refresh controls.
- Put timezone, weekly hours and date exceptions behind a native disclosure to reduce the initial Agenda screen height without removing functionality.
- Collapsed resource assignment and professional/resource catalog panels in Agenda. They remain available on demand.
- Removed duplicate text close buttons from edit dialogs; the Cancel action remains in the dialog footer.
- Added regression coverage for duplicate-action cleanup and collapsible settings.

## Screen-by-screen review
- Demo overview: retained KPI cards, financial summary and today's agenda; removed duplicate Reports destination.
- Demo customers, Agenda, Finance and Contracts: retained contextual create actions inside their panels, removed repeated page-header create actions.
- Demo services: retained one create-service action and CSV export.
- Demo settings: retained white-label preview controls and clear local-demo status.
- Authenticated overview: one navigation for overview, customers, Agenda, services, plans, finance and role-restricted management; no standalone Kovi AI menu.
- Authenticated Agenda: availability search and booking flows remain visible; schedule configuration and resource administration are collapsed by default.
- Authenticated Customers/CRM, Services, Plans, Finance and Management: existing module filtering, role gating, server-backed forms and exports preserved.
- Public booking: existing standalone service/date/slot/hold/confirmation/cancellation flow preserved.
- OIDC setup/login: no changes to authentication behavior.

## Validation
- Frontend production build: passed.
- Node tests: 58/58 passed.
- Production dependency audit: 0 vulnerabilities.
- Platform contract validator: passed (5 contracts, 28 registered modules).
- Python platform tests: 3/3 passed.
- git diff check: passed.

## Remaining review gate
A browser-based visual pass at desktop and mobile widths is still recommended before release, including keyboard focus, disclosure behavior, modal scrolling, long labels, empty/loading/error states and real authenticated API responses. No deploy, commit or push was performed.


### Follow-up: real-browser smoke coverage

Added a Playwright smoke test against the built Vite production preview. It opens `/book/e2e-smoke` in Chromium, checks the booking heading, verifies that missing API configuration produces a clear fail-closed message, checks horizontal overflow at desktop and 390px mobile widths, and asserts no uncaught browser runtime errors. The test passed locally in installed Google Chrome and is now part of the application CI workflow. This is a production-bundle browser smoke test, not a replacement for authenticated desktop/mobile E2E, real tenant booking, or visual screenshot review.
