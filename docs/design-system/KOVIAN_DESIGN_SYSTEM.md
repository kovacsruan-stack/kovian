# KOVIAN Design System

## Official identity

The official KOVIAN logo is the exact supplied artwork: a luminous teal/green and cyan/blue geometric K mark, inside a dark rounded-square inset and a white rounded outer frame, on a black background.

**Do not redraw, trace, approximate, recolor, crop, stretch, simplify, or replace this logo with a text letter or generic icon.** Use the original supplied asset unchanged. Keep its aspect ratio and clear space. Do not invent product-specific logo variants. The canonical SVG is stored at `products/design-system/kovian-logo.svg`. The same artwork is used in the Fitness, Finance and KOVI AI public assets, and is copied into Gestão's public assets. Keep the artwork byte-for-byte identical when syncing it.

## Ecosystem products

- KOVI AI — AI-specific violet may be used as a secondary product accent; shared shell and controls retain KOVIAN identity.
- KOVIAN Fitness
- KOVIAN Finance
- KOVIAN Gestão

Each product keeps its domain workflows, navigation, and permissions. Shared visual identity does not mean shared customer data or authorization.

## Shared design tokens

- Canonical tokens: `products/design-system/tokens.css`
- Product-local copies: `frontend/src/styles/kovian-tokens.css`; Gestão uses `products/kovian-gestao/src/styles/kovian-tokens.css`.
- Keep token copies synchronized with the canonical file.
- Use the same semantic colors, typography stack, spacing scale, radii, borders, shadows, focus states, and minimum 44px controls.
- Preserve each app's existing theme behavior while mapping shared semantic roles to the same values.
- Prefer local/system fonts and existing icon packages. Do not add paid dependencies or mandatory remote font services.

## Local development routes

| Product | Vite port | Local base path |
|---|---:|---|
| KOVI AI | 5176 | `/app/` |
| KOVIAN Fitness | 5175 | `/` |
| KOVIAN Finance | 5174 | `/app/` |
| KOVIAN Gestão | 5173 (default) | `./` |

These are development defaults, not production URLs. If a port or base path changes, update the relevant `.env.example` and local navigation fallback together.

## Ecosystem navigation

- KOVIAN Fitness, Finance and KOVI AI links use explicit `VITE_KOVIAN_FITNESS_URL`, `VITE_KOVIAN_FINANCE_URL` and `VITE_KOVI_AI_URL` configuration in deployed environments.
- Local development may use the documented Vite ports; never point production users to localhost or development ports.
- Hide a cross-product link when no production URL is configured. Open external products in a new tab with `rel="noopener noreferrer"`.
- Cross-product navigation does not grant access or share sessions; each product must enforce its own authentication and authorization.

## Free-first workflow

- GitHub branches and pull requests for version control and review.
- CSS custom properties for shared tokens; no runtime package required.
- Existing local npm/Vite scripts for builds and QA.
- Optional open-source design collaboration tools may be evaluated later, but are not release dependencies.

## Ecosystem parity check

From the KOVIAN workspace root, run the free PowerShell check:

```powershell
./scripts/verify-kovian-ecosystem.ps1
```

The script compares SHA-256 hashes for the official logo and shared token files across the four product frontends. A passing result verifies byte parity only; it does not replace app builds, tests, accessibility review, or browser QA.

## Release checklist

1. Confirm the official original logo asset is present and identical across products.
2. Compare each product's token file with the canonical token file.
3. Run existing lint/typecheck/build scripts for each app.
4. Browser QA: login/auth states, navigation, buttons, forms, tables, alerts, loading/empty/error states.
5. Check 320px, 390px, tablet, and desktop widths; keyboard focus and contrast.
6. Verify theme and language switching where supported.
7. Keep changes on feature branches; no deploy, database migration, or merge to `main` without explicit approval.
