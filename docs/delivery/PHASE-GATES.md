# AKI FILES — Delivery Plan and Evidence Gates

**Version:** 1.0 — A1 baseline freeze  
**Owner:** Aki Tech PLC

## Lifecycle

| Phase | Objective | Exit evidence |
|---|---|---|
| A1 — Specification and architecture freeze | Freeze product behavior, privacy/security boundaries, architecture and delivery gates | Approved PRD and architecture baseline; recorded open decisions |
| A2 — Foundation assessment | Inspect repository, tooling, branch/CI state, licenses and Android build feasibility | Repository inventory; toolchain recommendation; blocker register; A2 report |
| A3 — Foundation implementation | Establish reproducible native build, modules, design system, navigation, DI, persistence, CI and tests | Exact SHA; clean build; unit/UI/instrumentation evidence |
| A4 — Core file manager | Implement safe browsing, metadata, search and file operations | SAF/MediaStore permission tests; operation failure tests; exact SHA |
| A5 — Organization and storage intelligence | Tags, favorites, smart collections, timeline, storage insights | Domain/UI tests and dataset performance evidence |
| A6 — Private vault | Implement reviewed crypto, key lifecycle, biometric flow and recovery | Threat model review; crypto tests; device tests; independent security review |
| A7 — Processing and scanner | Archives, PDF, image/document processing, OCR and conversion | Per-format compatibility matrix, license review, fidelity/security tests |
| A8 — AI intelligence | Local-first intelligence and optional consent-gated cloud adapters | Privacy tests, policy enforcement tests, model/device performance evidence |
| A9 — Sharing and backup | Local transfer, provider integrations, backup/restore and conflicts | Consent, access-control, integrity, restore and failure tests |
| A10 — Business edition | Team libraries, roles, policy, audit, entitlements and backend | Tenant isolation, authorization, audit and admin-boundary tests |
| A11 — Release hardening | Compatibility, accessibility, performance, privacy, security and store compliance | Release candidate evidence, known-issue register, signed artifact and rollout plan |

## Required evidence for every implementation phase

- Repository and exact commit SHA.
- Workflow run IDs and actual job conclusions.
- Build variant, SDK/JDK/tool versions, and artifact identity.
- Unit, integration, UI, instrumentation, and security test results relevant to the phase.
- Device/emulator matrix and test environment.
- Changed-file summary and migration impact.
- Known failures, limitations, and residual risks.
- Readiness decision: GO / CONDITIONAL GO / NO-GO.
- Immediate next step.

A workflow being configured or a test being written is not evidence that it passed. A successful compile is not evidence that runtime behavior or security properties are correct.

## Branch and change policy

- Use existing main for the A1 documentation freeze and initial A2 read-only assessment.
- Do not create additional branches unless explicitly authorized.
- Prefer focused commits and reviewable changes. Do not force-push or rewrite history.
- Do not add paid CI requirements. GitHub Actions usage must remain within the available free allowance.
- Keep secrets out of repository files and workflow logs.
- Production release requires explicit release approval after implementation evidence and final independent review for security-sensitive features.

## Release gates

A release cannot proceed with unresolved critical/high security findings, unverified vault key lifecycle, broken storage permission flows, data-loss defects, missing privacy disclosures for remote processing, or untested database migrations. Any exception requires documented risk acceptance by the product owner.

## A1 frozen decisions

- Product name: AKI FILES; owner: Aki Tech PLC.
- Native Android, Kotlin, Jetpack Compose, Material 3.
- Premium dark and light themes.
- Hybrid AI with on-device-first behavior and optional cloud only with explicit consent.
- Freemium, Pro, and Business editions; exact commercial terms remain open.
- Privacy-first, offline-first core file management and vault.
- No automatic AI file mutations and no unconsented uploads.
- Proposed minimum API 28 is provisional pending A2 compatibility validation.
