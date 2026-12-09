# KOVIAN import audit — 2026-12-09

## Import result

Four project archives were expanded into migration/reference-projects/.
The original ZIPs remain in the repository root. The import is a sanitized
working-tree snapshot; it does not import the source repositories' Git history.

- Project files imported: 2880
- Total snapshot bytes: 37183880
- Destination repository: kovacsruan-stack/kovian, branch main

## Security exclusions

- Local environment files and non-example environment variants are excluded.
- Private keys, certificates, database files, dumps, backups, and local runtime files are excluded.
- KOVI AI artifacts/ QA/typecheck logs and accumulated app/app hashed bundles are excluded.
- Production and local application profiles are excluded.
- .npmrc files are included only when they do not contain registry authentication directives.
- Sanitized .env.example files are retained.

## Important public-archive exposure

The public source ZIPs for KOVIAN Fitness and KOVIAN Finance contain production
configuration files with non-empty static database connection fields. Those
files were deliberately excluded from the extracted snapshots. Because the
ZIPs themselves remain in this public repository and Git history, treat the
associated database credentials as potentially disclosed and rotate them
with the relevant database/service providers. Removing the ZIPs from the
current branch would not purge already-published Git history.

## Static checks

The extracted source trees were reviewed for common API-token formats,
private-key blocks, credential file extensions, local database files,
and environment files. PEM header strings in KOVIAN Fitness are parser
literals only; no private-key body was found in the reviewed source files.
This working-tree scan is not a substitute for full-history Gitleaks/TruffleHog
scanning or credential rotation.

## Architecture

The four projects are stored as reference snapshots, not as separate app
shells under apps/. KOVIAN remains the canonical unified product. Fitness
and Finance modules require domain review before promotion; KOVI AI remains
an embedded, permission-aware intelligence layer. Google Studio remains
a reference implementation, not an automatic source of truth.
