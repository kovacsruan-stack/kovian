# KOVI Next Execution Control Plane

## Implemented foundation

KOVI now persists the commercial execution control plane for sandbox policies, sandbox sessions, release gates, deployment records, evidence and project cost ledger entries.

## Runtime contract

The runtime adapter MUST:

1. resolve the project workspace and immutable base commit;
2. load the effective sandbox policy;
3. create an ephemeral isolated execution environment;
4. enforce CPU, memory, disk, process, timeout and output limits;
5. deny network by default and permit only explicit allowlisted hosts;
6. execute without shell interpolation;
7. capture exit code, stdout/stderr summary, resource usage and checksums;
8. persist evidence before reporting success;
9. mark production delivery only after all required release gates are passed;
10. support rollback to a previously known-good release.

A persisted execution row is not evidence of code execution. Until a runtime adapter is wired, the execution lifecycle remains fail-closed and must not report success.

## Release gates

Production deployment requires evidence for BUILD, VERIFY, SECURITY, PREVIEW and STAGING gates plus an explicit production approval. Gate waivers are exceptional and must remain auditable.

## Cost intelligence

Every model, sandbox, build, hosting, database, storage, integration and human-delivery cost can be associated with a project. Pricing estimates can therefore be calibrated against actual delivery outcomes without exposing provider credentials or raw secrets.

## Commercial delivery target

The control plane supports the intended product-builder lifecycle:

briefing → discovery → specification → architecture → planning → approval → isolated build → verification → security → preview → staging → release → production → rollback → maintenance → delivery evidence.
