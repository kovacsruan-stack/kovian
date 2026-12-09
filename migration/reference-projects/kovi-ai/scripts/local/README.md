# KOVIAN Local Validation

The local validation flow is designed to make the three projects easy to start and produce an automatic test report.

## Intended flow

1. Run `npm run local:up`.
2. The local stack starts KOVI AI, Fitness, Finance and supporting services.
3. Run `npm run local:validate`.
4. The validator checks health, HTTP availability, configured runtime providers, migrations and the project verification commands.
5. A timestamped report is written to `artifacts/local-validation/`.
6. Run `npm run local:down` when finished.

## Safety

- Local execution only.
- Production deployment is never implied.
- Docker Sandbox remains disabled unless explicitly enabled.
- Secrets are supplied through the local environment and never committed.
- Failed checks return a non-zero exit code.
