# KOVI AI Integration

KOVIAN Fitness remains the source of truth for fitness-domain state.

## Allowed KOVI capabilities
- governed student context
- read-only fitness intelligence
- domain events
- automation signals
- analytics events

## Automation boundary
Fitness publishes domain events through its professional event outbox. KOVI AI may interpret those events and, when authorized, invoke external integrations through the KOVI integration runtime and n8n.

Fitness must not give n8n direct database access.

## Representative events
- CHECKIN_RECORDED
- ATTENDANCE_DROP
- MEMBERSHIP_ACTIVATED
- MEMBERSHIP_EXPIRING
- PAYMENT_PAID
- PAYMENT_OVERDUE
- WORKOUT_COMPLETED
- GOAL_AT_RISK

## Security
- workspace/owner isolation remains domain-owned
- signed federation is required for KOVI tool calls
- external automation is governed by KOVI AI
- mutations remain inside Fitness APIs and domain services
