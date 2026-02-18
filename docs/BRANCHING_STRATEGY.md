# Branching Strategy

## Branches

- **main** – Production-ready code; protected; deploys to production after approval.
- **develop** – Integration branch for features; deploys to dev/staging.
- **feature/<name>** – New features; branch from `develop`; merge back via PR.
- **release/<version>** – Release preparation; branch from `develop`; hotfixes here or to main.
- **hotfix/<name>** – Urgent production fixes; branch from `main`; merge to main and develop.

## Workflow

1. Create a feature branch from `develop`: `git checkout -b feature/order-state-machine develop`
2. Commit and push; open a **Pull Request** into `develop`.
3. CI runs on every push (build, test, container build).
4. After review and approval, merge to `develop`. No direct pushes to `main` or `develop` without PR.
5. For release: create `release/1.0.0` from `develop`; after QA, merge to `main` and tag (e.g. `v1.0.0`); merge back to `develop`.

## Pull Requests

- PR required for `main` and `develop`.
- At least one approval before merge.
- CI must pass (build, unit tests, integration tests).
- Squash or merge commits per team preference; keep history clear.

## Tags

- Production releases tagged as `v<major>.<minor>.<patch>` (e.g. `v1.0.0`).
- Tags trigger CD pipeline for production deployment (with approval gate).
