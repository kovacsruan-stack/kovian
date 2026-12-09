# KOVI DEV

KOVI DEV is the development capability of the KOVI central brain.

## Current capabilities

- Inspect an allowlisted GitHub repository.
- Read repository files and branch trees.
- Search source code.
- Create development branches.
- Create or update files using GitHub's contents API.
- Open draft pull requests.

## Safety model

Read operations require `development.read` and the `dev:read` API scope.

Repository writes require:
- `development.write`
- `dev:write`
- explicit KOVI tool confirmation

KOVI never receives the GitHub credential itself. The credential stays in the server environment and is used only by the GitHub integration.

Repository access is restricted by `KOVI_GITHUB_ALLOWED_REPOSITORIES`. An empty allowlist means no repository restriction at the integration layer; production deployments should use an explicit allowlist.

## Intended workflow

1. Inspect repository and current branch.
2. Read architecture and relevant files.
3. Search for related implementations.
4. Create an isolated development branch.
5. Implement changes.
6. Run the future sandboxed verification layer.
7. Inspect the diff.
8. Open a draft PR.
9. Human reviews and approves merge/deploy.

## Configuration

- `KOVI_GITHUB_TOKEN`
- `KOVI_GITHUB_API_URL`
- `KOVI_GITHUB_ALLOWED_REPOSITORIES`

For repository writes, GitHub's current REST API supports fine-grained tokens with repository Contents write permission, while pull-request creation requires Pull requests write permission. Workflow-file writes require the corresponding Workflows permission. See the official GitHub API documentation for the exact current permission requirements.


## Project Builder operating model

KOVI DEV is now subordinate to the Project model for commercial work.

A typical build is:

1. Create or resolve the Project.
2. Capture requirements.
3. Produce specification/architecture artifacts.
4. Create Project-bound development tasks.
5. Execute changes through allowlisted repositories and protected-path controls.
6. Persist verification/security evidence.
7. Prepare preview/staging.
8. Create a versioned release.
9. Require the appropriate approval before production operations.
10. Deliver and maintain the project.

The Project API and project.* tools are governed by the same workspace permissions and API scopes as KOVI DEV. No Project operation grants unrestricted GitHub access.
