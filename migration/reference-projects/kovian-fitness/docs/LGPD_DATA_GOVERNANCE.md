# KOVIAN Fitness — LGPD Data Governance

## Source-of-truth boundaries
Fitness owns domain data and must enforce authorization before exposing it to KOVI or frontend clients.

## Sensitive areas
- Student profiles and assessments.
- Training and progression history.
- Images/files.
- Consent records.
- Communication history.
- Payment/membership metadata.
- AI safety and recommendation records.

## Required controls
- Purpose limitation and explicit consent where required.
- Server-side owner/workspace authorization.
- Retention schedules by data class.
- Deletion/anonymization workflows.
- Export/access workflow.
- Audit trail for privileged access.
- Storage lifecycle and object deletion.
- Final LGPD/privacy-policy/legal review.

This document records engineering requirements; it is not legal advice.
