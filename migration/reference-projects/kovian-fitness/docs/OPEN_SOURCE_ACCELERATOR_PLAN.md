# KOVIAN Fitness Open Source Accelerator Plan

## Safe reuse

The Fitness codebase owns client data, professional governance, workout prescriptions, memberships and AI safety.
Open-source accelerators are used through ports, imported data or isolated services.
## wger

wger is the main domain reference for exercise, routine and nutrition capabilities.
Because it is AGPL, direct source-code reuse is not enabled.
Our existing public exercise importer remains the safer data-ingestion route.
## OpenFGA

OpenFGA is an optional authorization engine candidate.
The application now has a provider seam: database remains the default.
When APP_AUTHORIZATION_PROVIDER=openfga, business-unit access can be delegated while the existing service authorization model remains the domain boundary.
