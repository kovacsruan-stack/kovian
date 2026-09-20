# KOVIAN Production Release Checklist

## Required evidence
- [ ] Current default branch has a successful CI run.
- [ ] Release matrix reports every registered repository as ready.
- [ ] Integration contracts match the registry.
- [ ] Finance remains read-only to KOVI.
- [ ] Fitness mutation ownership remains inside Fitness.
- [ ] GitHub repository allowlist is configured.
- [ ] Vercel Sandbox credentials and production configuration are verified.
- [ ] Supabase migrations are applied and RLS is enabled.
- [ ] Observability and alerting are configured.
- [ ] Backup and recovery procedures have been exercised.
- [ ] Security and privacy review is complete.

## KOVI execution
- [ ] Execution policies are bounded.
- [ ] Verification profiles are allowlisted.
- [ ] Sandbox networking is deny-all unless explicitly governed.
- [ ] Failed verification remains repairable.
- [ ] GitHub mutations use atomic commits and bounded payloads.
- [ ] Pull-request review evidence is captured.

## Release decision
A release is not considered production-ready when any required evidence above is missing. Absence of evidence is a blocked state, not a pass.
