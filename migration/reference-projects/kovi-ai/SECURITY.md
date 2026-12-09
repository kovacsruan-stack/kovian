# Security Policy

## Supported versions

Security reports should target the latest code on the default branch. This project is under active development and does not currently publish a formal support window.

## Reporting a vulnerability

Please do not disclose exploitable vulnerabilities, credentials, personal data, or sensitive logs in public issues.

Use GitHub's private vulnerability reporting / Security Advisories feature for this repository when available. Include:
- affected component and commit;
- impact and prerequisites;
- minimal reproduction steps using synthetic data;
- suggested mitigation, if known.

Do not attach real user data, access tokens, API keys, or production database exports.

## Secret handling

- Keep provider keys, signing secrets, database passwords, and service tokens outside Git.
- Use environment variables or a dedicated secret manager for local/deployed environments.
- Treat every credential committed to Git as compromised: revoke or rotate it, even after removing the file.
- Keep only empty or clearly fake placeholders in `.env.example` files.

## AI tools and execution

Treat retrieved documents, prompts, model output, and external tool results as untrusted input. Enforce authorization and confirmation in application code; never rely on model instructions as an access-control boundary.
