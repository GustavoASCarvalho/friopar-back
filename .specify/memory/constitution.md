<!--
Sync Impact Report
- Version change: TEMPLATE → 1.0.0 (initial ratification)
- Modified principles: n/a (first draft, all principles newly authored)
- Added sections: Core Principles (I–VI), Tech Stack & Constraints, Development Workflow, Governance
- Removed sections: none
- Templates requiring updates: .specify/templates/plan-template.md (⚠ pending manual review),
  .specify/templates/spec-template.md (⚠ pending manual review),
  .specify/templates/tasks-template.md (⚠ pending manual review)
- Deferred TODOs: RATIFICATION_DATE set to today (first adoption, no earlier date exists)
-->

# Vindrise Constitution

This constitution governs both repositories of the Vindrise e-commerce product —
`friopar-back` (Spring Boot API) and `friopar-front` (Angular storefront + admin) — and is
kept identical in both repos' `.specify/memory/constitution.md`.

## Core Principles

### I. Stack Discipline
Each repo has one blessed stack, used exactly as pinned — no swapping core libraries or
patterns on a whim:
- `friopar-back`: Spring Boot 4.1, Hibernate 7.4.1, Java 21, PostgreSQL (via Docker locally),
  Flyway for all schema changes. DTOs are `record`s. Dependencies are constructor-injected
  (no field injection). HTTP errors use `ResponseStatusException` with a clear Portuguese
  message, not custom exception hierarchies, unless a case genuinely needs one.
- `friopar-front`: Angular 21, signals-only state (`signal`/`computed`/`effect`/`resource()`),
  standalone components, `ChangeDetectionStrategy.OnPush`, native control flow (`@if`/`@for`),
  no `ngClass`/`ngStyle`. Full rules live in `friopar-front/.claude/CLAUDE.md` and apply as
  part of this constitution by reference.
- Flyway migrations are append-only: once a migration has run anywhere (including a
  teammate's machine), it is never edited — a new versioned migration is added instead.

### II. Simplicity & No Premature Abstraction
Build what the task asks for, not what it might need someday. A bug fix does not need a
refactor riding along; a one-off script does not need a reusable framework. Prefer three
similar lines over an early abstraction. Don't add config flags, feature toggles, or
extensibility hooks for requirements nobody has asked for yet (YAGNI). This applies equally
to backend services and frontend components.

### III. Verify Live, Not Just Compiled
A clean build or passing type-check is not evidence a feature works. Before any UI/frontend
change is called done, it MUST be exercised in a real running browser (golden path + the
realistic edge cases — empty states, error states, logged-out states) — not just inferred
from reading the diff. Before any third-party integration is assumed broken or fixed, isolate
it with a direct, minimal reproduction (e.g. `curl` straight against the external API) rather
than guessing from application-level symptoms. When a third-party SDK's behavior is ambiguous
from docs, inspect the actual compiled classes/source in use rather than trusting
documentation that may be stale or mismatched to the pinned version.

### IV. Identity Is Verified, Not Trusted
Any endpoint that returns personal data, order history, or anything else scoped to "the
current user" MUST establish that identity from a server-side–verified credential (a validated
signed JWT, not a client-supplied email/id parameter). Trusting a client-supplied identifier
for data that belongs to a specific person is not acceptable, even if it matches an existing
weaker pattern elsewhere in the codebase — fix forward, don't copy the weaker pattern.
Endpoints that are intentionally public (e.g. a receipt lookup by unguessable order ID) are
fine to leave unauthenticated, but that must be a deliberate choice, stated as such.

### V. Plan Before Building
Any change that is a new feature, touches more than ~2-3 files, or involves a real
architectural choice (which library, which auth pattern, which data model) gets a short
written plan — context, approach, files touched, verification steps — presented for approval
before implementation starts. Simple, unambiguous fixes and tweaks don't need this ceremony.
When a plan surfaces a real trade-off (security vs. speed, cost vs. correctness), the user
decides; don't silently pick the weaker option to save time.

### VI. Root-Cause Over Workaround
When something fails, find out why before changing behavior to route around it. Reproduce the
failure in isolation, read the actual error/response body (not just the status code), and fix
the real cause. Silencing an error, broadening a try/catch, or retrying blindly is not an
acceptable substitute for understanding why it happened.

## Tech Stack & Constraints

- Backend: Spring Boot 4.1 · Hibernate 7.4.1 · Java 21 · PostgreSQL (Docker Compose locally) ·
  Flyway · Envers (audit trail) for admin-managed entities.
- Frontend: Angular 21 · Tailwind CSS 4 · signals-only state, no NgRx/RxJS-as-state-store.
- Auth: Google Identity Services login issuing a backend-signed JWT (`io.jsonwebtoken`); admin
  area gated by a servlet filter on `/api/admin/*`; any new "current user" endpoint follows the
  same verified-JWT-filter pattern (see Principle IV).
- Payments: Mercado Pago **Orders API** (not the legacy Payments API — this account/application
  only accepts Orders API requests, confirmed by direct testing).
- Local dev servers are started/stopped individually; Docker (Postgres) is left running across
  sessions unless explicitly told to stop it.

## Development Workflow

- New non-trivial feature → `/speckit-specify` → `/speckit-plan` → `/speckit-tasks` →
  `/speckit-implement`, or the equivalent plan-then-build flow when working directly with an
  agent outside the Spec Kit commands.
- Every change that touches the frontend is checked live in a browser before being reported
  done (Principle III). Every change that touches a paid/external integration is verified with
  a real (sandbox/test) transaction when feasible.
- Commits and PRs are only created when explicitly requested — don't commit proactively.

## Governance

This constitution supersedes ad-hoc convention and prior undocumented habits. Amendments are
made via the `/speckit-constitution` workflow (or by directly editing both repos'
`.specify/memory/constitution.md` identically), must bump the version per semantic versioning
(MAJOR: incompatible principle removal/redefinition; MINOR: new principle or materially
expanded guidance; PATCH: wording/clarity fixes), and must update the Sync Impact Report at
the top of the file. Specs and plans must be consistent with this constitution; where a
complexity or exception is genuinely needed, state it explicitly and justify it rather than
silently deviating.

**Version**: 1.0.0 | **Ratified**: 2026-10-29 | **Last Amended**: 2026-10-29
