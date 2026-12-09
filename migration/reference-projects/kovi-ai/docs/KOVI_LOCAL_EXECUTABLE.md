# KOVI Local Executable

The KOVIAN local launcher is the single operator entry point for bringing the ecosystem online and validating it on the user's PC.

## Commands

### Windows
`scripts\kovi-local.bat up`
`scripts\kovi-local.bat validate`
`scripts\kovi-local.bat repair`
`scripts\kovi-local.bat down`

### PowerShell
`powershell -ExecutionPolicy Bypass -File scripts\kovi-local.ps1 validate`

### macOS/Linux
`node scripts/kovi-local.mjs validate`

## Automatic error delivery

When validation fails, the launcher writes:

- `artifacts/local-validation/latest.json`
- `artifacts/local-validation/ERROR_REPORT.md`
- timestamped validation reports

Set `KOVI_AUTO_PUSH_ERRORS=true` to have the launcher commit and push the error report to the current Git repository using the operator's existing Git credentials.

The error document is intentionally designed as machine-readable input for KOVI DEV. It contains failed checks and the repair contract. KOVI must reproduce the failure in its governed sandbox, repair within bounded cycles, and request validation again.

## Security

The launcher never writes API keys to the report. Do not put secrets in command output. Production deployment is never performed by this launcher.

## Recommended operator flow

1. Run `up`.
2. Run `validate`.
3. If failed, inspect `ERROR_REPORT.md` or enable automatic push.
4. KOVI DEV consumes the reported failure and performs a governed repair.
5. Run `repair`/validation again.
6. Only release after the release gates and evidence requirements are satisfied.
