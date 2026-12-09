# KOVI Commercial Project Delivery

## What KOVI delivers

A commercial project is delivered as a versioned software package plus its validation evidence.

### Delivery bundle
- source commit/version
- architecture/specification
- validation profile
- validation report
- security findings
- CI result
- review packet
- deployment target
- rollback procedure
- environment requirements
- known limitations
- maintenance state

## Release statuses

- IMPLEMENTATION_IN_PROGRESS
- VALIDATING
- REPAIRING
- HUMAN_REVIEW_REQUIRED
- READY_FOR_RELEASE
- RELEASED
- DEPLOYED
- MONITORING
- MAINTENANCE

A project cannot jump directly from implementation to released.

## Automatic validation

New project templates must include a validation profile and a CI workflow. KOVI may customize the profile based on stack and client requirements.

## Evidence-first delivery

Every claim in the delivery report should reference an artifact, check result, commit, CI run, deployment record or human approval.
