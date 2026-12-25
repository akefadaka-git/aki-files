# AKI FILES — World-Class Product Specification (A1)

**Document ID:** AKI-PRODUCT-A1-WORLD-CLASS  
**Version:** 2.0.0-proposed  
**Owner:** Aki Tech PLC / Product Owner  
**Platform:** Native Android  
**Status:** Proposed binding baseline — owner ratification and merge required  
**Prepared:** 2026-12-23  
**Applies to:** All product, architecture, implementation, QA, security, release and future pull requests in this repository.

---

## 0. Authority, scope and change control

This document is the proposed consolidated A1 product specification for AKI FILES. It is intended to become the controlling product and acceptance baseline after owner approval and merge into the repository's protected default branch. Until then, it is a draft proposal on an isolated documentation branch and must not be represented as already merged, ratified or binding in GitHub.

On ratification, this specification governs future implementation and pull-request review. Existing accepted decisions ADR-001, ADR-002 and ADR-003 remain applicable where consistent. If a conflict exists, this specification governs product outcomes; the relevant ADR must then be amended through a dated decision record. Existing source code, UI screens, PR descriptions and passing CI runs do not override a requirement.

### 0.1 Normative language

- **MUST / MUST NOT:** release-blocking requirement.
- **SHOULD / SHOULD NOT:** expected requirement; any deviation needs a documented rationale and owner acceptance.
- **MAY:** optional capability.
- **P0:** safety, correctness, stability or foundational release blocker.
- **P1–P6:** sequenced capability and product-quality increments.

A feature is not complete because a screen exists, code compiles, a unit test passes, or a PR description says it is implemented. Completion requires the evidence specified in this document.

### 0.2 Product identity

**Name:** AKI FILES  
**Owner:** Aki Tech PLC  
**Tagline:** Your Files. Your Privacy. Your Intelligence.  
**Positioning:** A complete, privacy-first, offline-capable Android file-management platform for discovering, browsing, organizing, previewing, protecting, processing and transferring files across accessible local and connected storage locations.

### 0.3 Product outcomes

AKI FILES MUST:
1. Work as a useful local file manager without an account, network, AI service or cloud provider.
2. Present one coherent view of all storage locations Android exposes and the user has authorized.
3. Perform file operations accurately, recoverably where possible, and transparently where not.
4. protect private vault content with reviewed cryptography and independent authorization.
5. Make common file discovery and management simple for first-time users while retaining advanced workflows for power users.
6. Be accessible, internationalizable, performant and maintainable.
7. Integrate with IROKA only through a governed, optional, least-privilege interface.
8. Never misrepresent access, scan completeness, recovery, encryption, deletion or AI capabilities.

### 0.4 Non-goals and hard boundaries

- No root-only access, scoped-storage bypass, exploit or deceptive permission flow.
- No promise to access Android protected, app-private or otherwise inaccessible directories.
- No silent delete, move, overwrite, share, upload, sync or cloud processing.
- No automatic AI mutation of user files.
- No mandatory account or network for core local file management.
- No vault indexing, thumbnailing, cloud backup, sharing or AI processing by default.
- No claim of forensic secure erasure from ordinary filesystem deletion.
- No production deployment, release or main-branch merge implied by this document or a successful CI run.
- No fixed subscription, pricing, edition entitlement, backend, cloud, AI or analytics vendor until separately approved.

---

## 1. Product benchmark and competitive positioning

The purpose of competitor analysis is to adopt proven interaction patterns and capability classes, not to copy branding, proprietary implementation, artwork or protected assets. Competitor capabilities below are a planning benchmark; they are not a claim that AKI has independently tested every competitor release.

| Product benchmark | Strengths to learn from | AKI FILES requirement / differentiation |
|---|---|---|
| Files by Google | Simple discovery, categories, storage cleanup recommendations, offline sharing, accessible everyday UX | Preserve simplicity; add transparent whole-location coverage, advanced operations and user-controlled recommendations |
| Solid Explorer | Dual-pane workflows, network/cloud storage, batch rename, archives, indexed search, encryption | Deliver dual-pane, provider abstraction, robust transfers, archive safety and a stronger privacy-first local core |
| MiXplorer | Broad format and storage handling, tabs, customization, power-user controls | Deliver extensible viewers, tabs, configurable layouts and tested format support |
| Total Commander | Efficient two-panel productivity, batch workflows, plugin/extensibility patterns | Deliver deterministic bulk operations, keyboard/mouse support and extension seams without compromising safety |
| X-plore | Tree navigation, broad storage visibility and technical utilities | Deliver clear volume hierarchy, connected-location status and honest access boundaries |
| Windows File Explorer (workflow benchmark) | Familiar hierarchy, breadcrumbs, details, sorting, properties, context actions | Deliver predictable directory navigation and detailed file operations adapted to Android touch and provider semantics |

### 1.1 Competitive parity matrix

Legend: **Core** = required for competitive core; **Advanced** = planned after core acceptance; **Differentiator** = AKI-specific opportunity; **Optional** = only after cost, privacy and security review.

| Capability | Files by Google | Solid Explorer | MiXplorer | Total Commander | AKI target |
|---|---|---|---|---|---|
| Storage Home / categories | Core | Core | Core | Core | Core |
| Internal / SD / USB browsing | Core | Core | Core | Core | Core, subject to Android exposure/grants |
| SAF / provider locations | Core | Core | Core | Extensions | Core |
| Dual-pane | Limited | Core | Core | Core | Advanced |
| Tabs / bookmarks | Limited | Core | Core | Core | Advanced |
| List / grid / details | Core | Core | Core | Core | Core |
| Search and filters | Core | Core | Core | Core | Core |
| Large/recent/duplicate candidates | Core | Core | Advanced | Extensions | Core + advanced intelligence |
| Verified copy/move | Core | Core | Core | Core | Core; integrity verification |
| Batch rename/operations | Limited | Core | Core | Core | Advanced |
| Archives | Basic | Core | Core | Extensions | Core ZIP, then approved formats |
| Built-in image/PDF/text/media viewers | Core subset | Core | Core | Plugins | Core for declared formats |
| SMB / SFTP / FTP / WebDAV | Limited | Core | Core | Plugins | Advanced |
| Cloud-provider integrations | Backup/share | Core | Core | Plugins | Optional, consent-gated |
| Secure vault | Secure Folder | Encryption | Extensions | Plugins | Core vault with independent security gate |
| Storage analyzer | Core | Core | Advanced | Extensions | Core |
| AI-assisted file intelligence | Recommendations | Limited | Limited | No native baseline | Differentiator, opt-in and advisory |
| Offline local operation | Core | Core | Core | Core | Mandatory |
| Privacy-by-default AI boundary | Limited AI scope | Provider dependent | Provider dependent | Provider dependent | Differentiator and hard requirement |
| Amharic-first localization | Not primary | Not primary | Not primary | Not primary | Differentiator |

### 1.2 Competitive success standard

AKI is not declared world-class by feature count. It must meet the measurable acceptance criteria in Section 9, pass the device and security matrices, and demonstrate that common tasks are understandable and reliable. Competitive parity is a direction, not a release claim.

---

## 2. Personas and primary journeys

### 2.1 Everyday user
Finds downloads, photos, documents and media; creates folders; shares files; checks free storage; uses the app without needing technical knowledge.

### 2.2 Power user
Works across multiple volumes, uses tabs and dual-pane workflows, selects many files, performs batch operations, searches deeply, handles archives and connects network storage.

### 2.3 Privacy-sensitive user
Uses the encrypted vault, understands key-loss consequences, expects automatic locking and wants private data excluded from general search, backup, sharing and AI.

### 2.4 Offline-first user
Uses browsing, organization, viewers, vault and local operations without signing in or connecting to the internet.

### 2.5 Business user (future scope)
Manages explicitly shared organizational libraries and policy-controlled collaboration. Business administration MUST NOT expose a user's personal vault or personal file contents.

### 2.6 Required journeys

1. Fresh install → concise permission explanation → Storage Home → browse internal shared storage.
2. Storage Home → connect/select SD or USB/OTG when exposed → browse → copy/move with verification → disconnect safely.
3. Add SAF provider/tree → persist grant → browse → restart app → grant still works or clear reconnect/regrant state appears.
4. Search current folder or all accessible locations → scope and partial coverage shown → open result.
5. Multi-select → review operation → choose destination → observe progress → verify completion → recover/report failure.
6. Import to vault → authenticate → encrypt and verify → commit → confirm source handling → vault item remains excluded from ordinary surfaces.
7. Search with IROKA → disclose data scope → receive assessment → review suggestion → approve exact command if consequential → AKI rechecks local guards → execute locally.
8. Offline launch → browse and use local capabilities → no blocking account/network prompt.

---

## 3. Functional requirements

### 3.1 Storage Home and location registry — CORE

**FR-STO-001** The default post-onboarding landing screen MUST be Storage Home, not a single-folder picker.

**FR-STO-002** Storage Home MUST enumerate all locations discoverable through supported Android APIs and available permissions: internal shared storage, removable SD, USB/OTG and other exposed mounted shared volumes.

**FR-STO-003** User-granted SAF trees and document providers MUST appear as separate named locations/shortcuts. They MUST NOT be mislabelled as physical volumes or replace the volume list.

**FR-STO-004** Each location MUST show type, label, availability/mount state, permission state and capacity/free/used values only when the source provides reliable values.

**FR-STO-005** Provider or volume identity MUST remain stable enough to preserve user bookmarks and operation history across refresh/restart where the platform permits. Revoked or disconnected locations MUST show an explicit unavailable/reconnect state.

**FR-STO-006** The app MUST distinguish filesystem capacity from scanned/browsable file totals. It MUST NOT infer system/reserved space by subtraction.

**FR-STO-007** Every location MUST open at its accessible root, with mixed files/folders, breadcrumbs, back/up, sorting, filtering and contextual actions.

**FR-STO-008** Storage Home MUST disclose inaccessible, protected, unmounted, permission-required and partial states; it MUST NOT present them as empty directories.

### 3.2 Navigation and workspace — CORE / ADVANCED

**FR-UX-001** Provide list, grid/tiles and details modes with accessible density settings.

**FR-UX-002** Provide sort by name, type, size and modified time, with ascending/descending; folder grouping MUST be deterministic.

**FR-UX-003** Provide breadcrumbs, back/up, recent locations, favorites/bookmarks and navigation history.

**FR-UX-004** Tabs and dual-pane workspace are P1 advanced capabilities. Each pane MUST maintain independent location, selection and navigation state.

**FR-UX-005** Back behavior MUST be deterministic and tested: dismiss topmost overlay; clear selection; exit search/insight mode; navigate up; return to Storage Home; then exit app.

**FR-UX-006** Compact/adaptive controls MUST not hide essential actions, scroll state, location identity or accessibility alternatives.

### 3.3 Discovery, indexing and search — CORE

**FR-SRC-001** Provide current-folder search and explicitly labelled all-accessible-locations search.

**FR-SRC-002** Provide categories/collections for documents, images, video, audio, downloads, archives, APKs and other supported types.

**FR-SRC-003** Provide recent and large-file views; duplicate candidates and old/unused candidates are recommendations, not deletion decisions.

**FR-SRC-004** Indexing MUST be incremental, cancellable, bounded, restart-safe and on-device by default.

**FR-SRC-005** Every global result MUST carry its location identity and the scan coverage state. The UI MUST disclose inaccessible folders, depth/entry limits, stale indexes and truncated scans.

**FR-SRC-006** Content indexing/OCR MUST be a separately controlled capability. Metadata-only search is the default until the user enables content indexing and understands its local resource/privacy implications.

**FR-SRC-007** Vault files, plaintext vault metadata and app-private data MUST be excluded from ordinary indexes and search.

**FR-SRC-008** Duplicate classification MUST use a staged method: metadata prefilter, then content hash verification for candidates. Similar images are a distinct similarity feature and MUST NOT be called exact duplicates without proof.

### 3.4 File operations and integrity — CORE

**FR-OPS-001** Support open/preview, properties, create folder, supported file creation, copy, move, rename, share and delete for accessible items.

**FR-OPS-002** Support multi-select and batch actions with explicit selection count and clear operation summary.

**FR-OPS-003** File I/O MUST be streamed with bounded memory; full file contents MUST NOT be loaded into RAM for ordinary copy/move.

**FR-OPS-004** Copy success MUST be reported only after destination completion and verification. Verification MUST include byte count and SHA-256 read-back for file copies where readable streams are available.

**FR-OPS-005** Move MUST be copy → verify → delete source. If source deletion fails, preserve the source, clean up the destination best-effort, and report the exact partial outcome.

**FR-OPS-006** Cross-provider operations MUST respect provider capabilities and URI semantics. Never assume a content URI has a filesystem path.

**FR-OPS-007** Conflict handling MUST cover existing names, overwrite choice, skip, rename, provider refusal, unsupported operation, low storage, disconnection, cancellation and partial failure. No silent overwrite.

**FR-OPS-008** Destructive actions MUST require explicit confirmation describing target and consequence. Reversible app-managed trash is preferred where supported.

**FR-OPS-009** Recycle Bin/restore MUST make provider and retention limitations clear. Do not promise restoration of arbitrary permanent deletes.

**FR-OPS-010** Long operations MUST show progress, current item/phase, cancellation, result summary and retry/recovery guidance where feasible.

**FR-OPS-011** Interrupted operations MUST leave recoverable state and MUST NOT report success for incomplete work.

### 3.5 Built-in viewers and media — CORE / P1

**FR-VIEW-001** Universal open routing MUST prioritize MIME/provider metadata; extension is a fallback only.

**FR-VIEW-002** Built-in image, text and PDF viewers MUST be provided for explicitly tested format sets. Unsupported types MUST offer an honest external-app fallback.

**FR-VIEW-003** Audio/video playback MUST use supported platform/media libraries, handle audio focus, lifecycle, background policy, notifications/media controls where supported, and release resources correctly.

**FR-VIEW-004** Large and malformed files MUST be handled with bounded memory and recoverable errors.

**FR-VIEW-005** Viewers MUST be read-only unless the user explicitly invokes a separately specified edit/export operation.

**FR-VIEW-006** Never execute scripts, macros, embedded launch actions or active content during preview.

**FR-VIEW-007** Publish a tested format/codec compatibility matrix. Do not promise every file extension or codec.

**FR-VIEW-008** Vault content MUST NOT appear in Gallery, recent items, media sessions, thumbnails, external intents or viewer history unless explicitly exported by the owner.

### 3.6 Storage intelligence — CORE / P2

**FR-INT-001** Show live volume capacity/free/used values from Android APIs, with measurement source and timestamp.

**FR-INT-002** Show scanned file counts and bytes by category; percentages MUST use scanned-file bytes as denominator, not device capacity.

**FR-INT-003** Show scan completeness, inaccessible folder count, truncation and last scan time.

**FR-INT-004** Provide largest files/folders, recent files, extension breakdown, empty folders and per-folder drill-down.

**FR-INT-005** Provide duplicate candidates with content verification before exact-duplicate label.

**FR-INT-006** Provide configurable old/unused candidate thresholds; never auto-delete.

**FR-INT-007** Provide local storage growth history only after user enables it; explain the start date and data retention.

**FR-INT-008** Cleanup recommendations MUST show selected items, source locations, estimated effect and recovery limitations; require explicit confirmation.

**FR-INT-009** Allow export of a storage report in documented formats, including scan time and coverage limitations.

### 3.7 Secure Vault — CORE, SECURITY-CRITICAL

**FR-VLT-001** Vault payloads MUST be encrypted using reviewed, platform-supported cryptography; the current design baseline is AES-256-GCM with unique nonce per encryption and authenticated/versioned metadata.

**FR-VLT-002** Key-encryption material MUST be protected by Android Keystore. Hardware-backed protection MUST be detected/reported accurately, never assumed.

**FR-VLT-003** Biometric/device-credential authorization MUST be enforced by the cryptographic operation/key policy, not only a Compose boolean or UI timer.

**FR-VLT-004** Authentication cancellation, failure, timeout, backgrounding, lock, key invalidation and credential/biometric enrollment changes MUST fail closed.

**FR-VLT-005** Vault import MUST verify encrypted output before committing. Move-to-vault MUST preserve the source until encryption and verification succeed and source deletion is explicitly authorized.

**FR-VLT-006** Vault listing MUST use opaque identifiers and encrypted/protected metadata. Original names, thumbnails and plaintext metadata MUST not leak into general app storage/logs.

**FR-VLT-007** Vault data MUST be excluded from backup, ordinary search, gallery, recents, sharing, cloud sync and AI by default.

**FR-VLT-008** Key loss/invalidation MUST NOT trigger silent key regeneration when ciphertext exists. Explain recovery limits and require a separate explicit destructive reset.

**FR-VLT-009** Migration MUST be journalled, idempotent and preserve old key/ciphertext/backups until all items are verified and user confirms completion.

**FR-VLT-010** Ordinary deletion MUST NOT be described as forensic secure erase. Cryptographic erasure claims require a separately reviewed per-item key design.

**FR-VLT-011** Vault release requires threat model, independent security review, physical-device authentication matrix and backup/migration/tamper testing.

**FR-VLT-012** Export from the vault MUST be an explicit, authenticated user action with a user-selected destination and a clear warning that exported content leaves the vault's protection boundary. Export MUST verify the destination bytes where readable and MUST report partial/cancelled outcomes without claiming success.

**FR-VLT-013** Vault deletion MUST require authenticated confirmation identifying the selected item(s) and scope. The app MUST remove the vault entry and encrypted payload according to its documented storage semantics, report any residual/failed cleanup, and MUST NOT claim forensic secure erasure. Bulk deletion MUST show the item count and require an explicit confirmation.

### 3.8 Archives, conversion and document tools — P3

**FR-ARC-001** ZIP create/extract is the initial archive baseline. Additional formats (7z, TAR, RAR and others) require license, compatibility and security review before being enabled.

**FR-ARC-002** Extraction MUST defend against path traversal, absolute paths, symlink abuse, decompression bombs, oversized entries, duplicate names and malformed archives.

**FR-ARC-003** Conversion/scanning/OCR MUST preserve originals by default, write to a new destination and verify output before offering replacement.

**FR-ARC-004** Publish per-format input/output limits and supported-format matrix. Amharic OCR is an evaluation target until measured quality supports a product claim.

### 3.9 Network and cloud storage — P4

**FR-NET-001** Add SMB and SFTP first; FTP/WebDAV and cloud providers require separate security, credential-storage and compatibility decisions.

**FR-NET-002** Network credentials MUST be stored in platform-protected secret storage, never logs or plain preferences.

**FR-NET-003** Network transfers MUST support cancellation, retry, integrity verification where feasible, interrupted-transfer reporting and explicit conflict behavior.

**FR-NET-004** Cloud backup and sync are separate products with separate consent, retention, conflict and deletion semantics.

**FR-NET-005** No file content or metadata is uploaded until the user sees the exact scope, destination/provider, purpose and applicable retention information and affirmatively authorizes the operation.

**FR-NET-006** Core local file management and vault MUST remain functional with no network.

### 3.10 IROKA and AI — P5, OPTIONAL

**FR-AI-001** AI integration MUST be provider-neutral and optional. The app MUST remain fully useful when no IROKA endpoint, credentials, model or network is configured.

**FR-AI-002** On-device inference is preferred where feasible. Remote inference requires explicit, purpose-specific, revocable consent.

**FR-AI-003** Before remote processing, disclose exact data categories/content, destination/provider, purpose and known retention/processing terms.

**FR-AI-004** Vault content is denied by default. A one-time, separately authorized operation is required even when the vault is unlocked.

**FR-AI-005** AI output is advisory. No autonomous delete, move, rename, share, upload, overwrite or permission grant.

**FR-AI-006** Consequential commands MUST be allow-listed, signed/verified, bound to exact command ID and payload digest, checked against local policy and approved by the user for that exact command.

**FR-AI-007** DENY and ESCALATE decisions MUST NOT be overridden by UI approval.

**FR-AI-008** AKI FILES independently checks Android permissions, vault authorization, user consent and destination validity; IROKA cannot grant permissions, unlock the vault or execute filesystem APIs.

**FR-AI-009** The app MUST explain why an AI request is unavailable or denied and provide local/manual alternatives.

### 3.11 Sharing, backup and business — P6 / optional

**FR-SHR-001** Use Android Sharesheet and temporary URI grants for local sharing.

**FR-SHR-002** Local Wi-Fi/device-to-device transfer requires pairing, authentication, encryption, expiry and threat-model review.

**FR-SHR-003** Backup/restore MUST verify integrity and clearly distinguish backup from synchronization.

**FR-BIZ-001** Business libraries, roles, policy, audit and quotas are separate from personal storage and require a separately approved backend architecture.

**FR-BIZ-002** Organization administrators MUST NOT access personal vault keys or contents.

**FR-BIZ-003** Pricing, editions, trials and quotas remain undecided until legal, cost and market validation is complete.

---

## 4. Non-functional requirements

### 4.1 Reliability and data integrity
- No silent data loss, partial-success misreporting or unverified move.
- All provider failures must map to a typed, user-actionable outcome.
- Operation state must survive process death where the operation is designed to resume.
- Destructive workflows require deterministic confirmation and auditable local result state.

### 4.2 Performance targets

Targets are measured on a documented reference device and controlled fixture dataset; they are targets, not current achievements.

| Metric | Acceptance target |
|---|---|
| Cold start to interactive Storage Home | ≤ 2.5 seconds on reference mid-range device, excluding first-run OS permission dialog |
| Common folder navigation | p95 ≤ 300 ms for cached metadata and ordinary directory size |
| Indexed metadata search | p95 ≤ 1 second on 50,000 indexed items |
| Large file copy memory | ≤ 32 MiB app-attributable working buffer for copy pipeline, excluding OS/provider buffers |
| UI responsiveness | No main-thread disk traversal; no ANR in the defined stress matrix |
| Scan cancellation | Cancellation acknowledged within 2 seconds at cooperative checkpoints |
| Indexing | Incremental; bounded by configurable entry/depth/time budgets; partial coverage disclosed |
| Crash-free sessions | ≥ 99.5% after a statistically meaningful production sample; not a pre-release claim |

### 4.3 Security and privacy
- Least privilege; no secrets or file contents in logs.
- No hidden telemetry; diagnostics are privacy-safe and consent-controlled where sensitive.
- Explicit data inventory, purpose limitation, retention and deletion for any backend.
- Dependency and license review for every new processing/network library.
- Threat model updated when storage, vault, sharing, AI or cloud boundaries change.

### 4.4 Accessibility and localization
- TalkBack labels and logical focus order for all primary controls.
- Scalable text without clipped essential actions.
- Contrast meets WCAG 2.2 AA where applicable; touch targets at least 48dp for primary controls.
- Externalized strings; English baseline and Amharic localization; locale-aware dates, numbers, sorting and text shaping.
- Keyboard, mouse and trackpad navigation for tablets/Chromebooks where applicable.

### 4.5 Compatibility
- Minimum API 28 remains a planning baseline until device/dependency validation formally confirms it.
- Target SDK MUST meet the current Google Play requirement at each release.
- Validate phones, tablets/foldables where supported, low-memory devices and relevant removable-storage hardware.

---

## 5. Architecture decisions

The following are binding architecture constraints unless superseded by an approved ADR.

### ADR-A1-001 — Native Android and layering
Kotlin, Jetpack Compose, Material 3, Clean Architecture and feature-oriented MVVM. Domain logic has no direct dependency on Android UI, Room, cloud SDKs or vendor AI SDKs. Use coroutines/Flow and Hilt (or an approved replacement decision).

### ADR-A1-002 — Storage abstraction
Use MediaStore for indexed shared media, SAF for user-selected documents/trees/providers, and supported volume APIs for discovery. Treat provider URIs as opaque. Do not assume direct filesystem paths. Keep app-private files separate from user shared storage.

### ADR-A1-003 — Location registry
A single storage-location registry owns identity, type, availability, permission/grant state and provider resolution. It must distinguish physical volumes from SAF/document providers. One selected tree never represents the entire device.

### ADR-A1-004 — File operation engine
File operations are domain/use-case driven, streaming and provider-aware. Staged operation: validate → obtain permission → prepare destination → stream → verify → commit → source delete for move → update index → report outcome. UI must not reimplement storage algorithms.

### ADR-A1-005 — Persistence
Room stores app-owned indexes, bookmarks, operation journals and preferences metadata only. DataStore stores non-secret settings. Schema changes require explicit migrations and rollback/recovery tests. Vault metadata remains encrypted/protected.

### ADR-A1-006 — Vault
Android Keystore protects key material; AES-GCM is used through platform cryptographic APIs. Unique nonce per encryption under a key, versioned envelope, authenticated metadata, fail-closed invalidation and explicit recovery policy. Independent security review is mandatory.

### ADR-A1-007 — Background work
WorkManager for deferrable/retryable indexing and maintenance. User-visible long-running transfers require foreground-service compliance where applicable, clear notification/progress and cancellation. Never use background work to bypass consent or OS restrictions.

### ADR-A1-008 — Viewers and processing
Format-specific adapters isolate PDF, image, archive, audio/video and OCR dependencies. All parsers/renderers are treated as untrusted-input boundaries. No active content execution. Preserve originals.

### ADR-A1-009 — IROKA boundary
A typed, provider-neutral gateway only. No direct filesystem access from IROKA. AKI revalidates command signature, allow-list, payload digest, exact approval, Android permission and consent before execution. No live transport is claimed until an authoritative API contract and credentials are approved.

### ADR-A1-010 — Cloud/business separation
Cloud, sync, backup and business services are optional adapters/deployables. Local core and vault do not depend on a backend. Personal vault is never exposed to organization administration.

### ADR-A1-011 — Modularization
Do not create empty modules for appearance. Split by cohesive domain, independent testing, dependency isolation or build performance. Keep the current source baseline stable while extracting state/operation coordinators in small tested increments.

---

## 6. Product UX and design system

1. Storage Home is the product home, with visible volume cards, storage health and category entry points.
2. Main navigation must prioritize Files, Categories, Search, Storage Insights and Vault; advanced destinations may be grouped without hiding core operations.
3. Explorer controls are contextual and compact; location identity and breadcrumbs remain clear.
4. Empty, loading, denied, disconnected, revoked, partial, offline and provider-error states are designed as first-class states.
5. Destructive confirmation states the item count, source, destination/effect and recovery limitation.
6. Light/dark themes, dynamic text sizing and adaptive layouts are required.
7. Amharic and English strings are externalized; no user-visible strings hard-coded in business logic.
8. Avoid deceptive “cleaner” language. Recommendations explain exactly what is proposed and never imply that a file is junk solely from age or extension.

---

## 7. P0–P6 implementation backlog

### P0 — Safety, correctness and storage foundation (release blocker)
- Reconcile the six open implementation PRs and stacked dependencies against the current default branch.
- Reproduce and root-cause the reported physical-device crash; capture sanitized stack trace and regression test.
- Verify Storage Home and every accessible volume/location on actual hardware.
- Verify multi-root SAF grants, revocation, reconnect and provider errors.
- Verify copy/move streaming, byte count, SHA-256 read-back, source preservation and partial-failure cleanup.
- Complete authenticated vault import/list/export/delete semantics and fail-closed key lifecycle.
- Reconcile manifest permissions with the current Google Play policy and actual product need.
- Establish a single acceptance matrix and exact-SHA CI evidence package.

**Exit:** all P0 criteria in Section 9 pass; no unresolved critical/high security issue; physical device matrix complete; release candidate remains blocked until owner release approval.

### P1 — Professional file workspace and universal viewing
- Tabs, bookmarks, history and independent dual-pane navigation.
- In-app destination browser for copy/move.
- Reliable batch operations and operation queue.
- Universal open router and tested image/text/PDF/media readers.
- Recycle/restore where provider semantics support it.
- Tablet, keyboard, mouse and trackpad usability.

**Exit:** task-based UX acceptance, viewer format matrix and operation regression matrix pass.

### P2 — Storage intelligence
- Incremental index and search.
- Storage analyzer and category drill-down.
- Large files/folders, recent items, duplicate candidates, empty folders and old-file candidates.
- Scan history, storage growth and exportable reports.
- Safe cleanup review flow.

**Exit:** controlled-fixture numerical accuracy, partial-scan transparency and performance targets pass.

### P3 — Archives and document processing
- ZIP create/extract and archive safety.
- Additional archive formats after license/security review.
- PDF processing, scanner, OCR evaluation and conversion adapters.
- Amharic OCR quality evaluation before any quality claim.

**Exit:** format/codec matrix, malicious-input tests, output integrity and licensing review pass.

### P4 — Network and optional cloud connectivity
- SMB and SFTP.
- FTP/WebDAV only after security review.
- Optional cloud-provider adapters.
- Local Wi-Fi/device transfer after pairing and threat model.
- Backup/restore and sync conflict semantics.

**Exit:** credential protection, transfer integrity, consent/revocation and offline-degradation tests pass.

### P5 — IROKA and local-first AI
- Natural-language metadata search.
- On-device classification/summarization where practical.
- Typed IROKA gateway and authenticated transport only against approved API contract.
- Signed command, payload digest, exact approval and local policy checks.
- Consent UI and data minimization for any remote AI.

**Exit:** AI threat model, privacy review, authorization adversarial tests and zero unauthorized mutation/disclosure.

### P6 — Global product excellence and optional business
- Amharic-first polish and additional locales.
- Accessibility and adaptive-device excellence.
- Performance, reliability and compatibility hardening.
- Privacy-safe diagnostics and support bundle.
- Optional business shared libraries, administration and audit after separate backend decision.
- Store compliance, release notes, staged rollout and support/maintenance policy.

**Exit:** release scorecard complete; current store policy and legal requirements satisfied; owner explicitly authorizes release.

---

## 8. Delivery, branch and pull-request policy

1. All implementation work MUST be on focused branches and submitted as draft PRs until the relevant gates pass.
2. No PR may silently change the product baseline, storage permission model, vault threat model, AI data boundary, backup behavior or edition entitlement.
3. Every PR MUST state requirement IDs, scope, non-goals, changed architecture boundaries, data/permission impact, migration impact, tests and known limitations.
4. Every CI claim MUST identify exact commit SHA, workflow URL/run ID, result, JUnit totals, skipped tests/reasons, lint result and artifact identifiers/checksums where applicable.
5. PR validation MUST test the exact head SHA. A successful run on another SHA is not evidence for the PR head.
6. Physical-device evidence MUST be separate from emulator CI and include device model, Android API/build, exact APK SHA, date, test case and result.
7. Stacked PRs MUST declare parent/base dependencies and be reconciled in dependency order. A PR being mergeable is not proof that its base is correct.
8. No main merge, release, deployment, production data operation or store submission is authorized by a passing test or by this specification.
9. No test may be skipped without an explicit reason, owner-approved exception and visible CI reporting. Critical security tests cannot be waived for release.
10. Generated artifacts, APKs, JUnit, logs and diagnostics must be retained long enough for review and must not include secrets or private file contents.

### 8.1 Required PR template

- A1 requirement IDs addressed:
- Phase / backlog item:
- Exact base SHA and head SHA:
- User-visible behavior:
- Architecture and data-flow changes:
- Permissions / privacy / network impact:
- Security and threat-model impact:
- Migration / recovery / rollback:
- Unit tests:
- Instrumentation / UI tests:
- Physical-device tests required and status:
- Exact-SHA CI run URL and run ID:
- JUnit totals (passed / failed / errors / skipped + reasons):
- Lint / static analysis:
- Artifacts and SHA-256:
- Known limitations:
- Acceptance decision requested:

### 8.2 Review decision categories

- **PASS:** every in-scope MUST requirement is evidenced; no unresolved blocker.
- **PASS WITH TRACKED NON-BLOCKING ITEMS:** only documented SHOULD-level items remain, with owner acceptance.
- **BLOCKED:** missing evidence, physical-device dependency, external contract, policy approval or unresolved defect.
- **REJECT:** violates a MUST requirement, weakens a security boundary, loses data, misrepresents capability or lacks a safe recovery path.

---

## 9. Measurable acceptance and release gates

### 9.1 Core storage acceptance matrix

| ID | Test | Required result |
|---|---|---|
| AC-STO-01 | Fresh install on supported device | Storage Home shown after onboarding; no single-folder-only experience |
| AC-STO-02 | Internal shared storage | Accessible root opens with mixed folders/files |
| AC-STO-03 | Nested navigation | At least 5 nested levels; back/up and breadcrumbs return correctly |
| AC-STO-04 | Removable SD | Listed and browsable when physically present and Android exposes it; otherwise explicit unsupported/unavailable state |
| AC-STO-05 | USB/OTG | Listed and browsable when physically present and Android exposes it; disconnect/reconnect handled |
| AC-STO-06 | Multiple SAF grants | Every persisted grant appears independently and survives process restart |
| AC-STO-07 | Revoked permission | Location becomes unavailable with regrant guidance; no crash or false empty state |
| AC-STO-08 | Global search | Results identify source location and scan scope; partial coverage is disclosed |
| AC-STO-09 | Permission boundaries | Protected/app-private paths are not falsely claimed accessible |
| AC-STO-10 | Volume statistics | Capacity values match platform API; scanned bytes remain a separate metric |

### 9.2 File-operation acceptance matrix

- 100% of controlled test copies must match source byte count and SHA-256 after read-back.
- Move MUST retain source whenever destination verification or source deletion fails.
- Test 0-byte, small, 512 KiB, 100 MiB and the largest practical fixture on reference hardware.
- Test duplicate names, Unicode/Amharic names, very long names, hidden files, provider refusal, read-only destination, low disk space, cancellation and disconnection.
- Folder copy must reject self/descendant destinations and handle nested failures without reporting success.
- No uncaught exception or silent data loss in the defined matrix.
- Every partial outcome must identify source, destination and recovery action.

### 9.3 Vault security acceptance matrix

- Valid round-trip preserves exact bytes.
- Ciphertext tampering, truncation, wrong key and invalid authentication tag fail closed.
- Nonce uniqueness is tested for generated objects under the same key.
- Authentication cancellation/failure/expiry never unlocks protected operations.
- Key invalidation never triggers silent key regeneration when ciphertext exists.
- Process death/background/lock clears presentation session and cryptographic authorization is enforced independently.
- Migration interruption is restart-safe and retains the only usable key/ciphertext.
- Authenticated export writes the exact original bytes to the user-selected destination; cancellation, destination failure and partial cleanup are reported accurately.
- Authenticated single-item and bulk deletion remove the expected vault records/payloads; interrupted cleanup is surfaced and never described as forensic secure erasure.
- Vault names/content do not appear in general search, thumbnails, logs, backups, media sessions or IROKA payloads.
- Physical tests: API 28, API 29 and at least one API 30+ device, with actual secure credential and biometric paths appropriate to the configured key policy.
- Independent security review has no unresolved critical/high findings before release.

### 9.4 Search and storage-intelligence acceptance

- Use controlled fixture sets of 1,000, 10,000 and 50,000 files.
- Category counts and byte totals exactly match the fixture for readable items.
- Category percentages use scanned bytes and sum to 100% within rounding tolerance.
- PDF and FDF classify separately.
- Duplicate candidates are not labelled exact duplicates until content hash verification.
- Scan cancellation is acknowledged within 2 seconds at cooperative checkpoints.
- Depth/entry limits, unreadable directories and revoked roots are visible.
- Repeated scans do not leak memory or crash.
- No vault content enters the index.

### 9.5 UX, accessibility and localization acceptance

- All primary journeys in Section 2 complete without dead ends.
- TalkBack can identify and operate all primary controls and file actions.
- Primary touch targets are at least 48dp.
- Text scales to 200% without clipping essential controls or losing access to actions.
- Contrast meets WCAG 2.2 AA where applicable.
- English and Amharic strings, dates, numerals, sorting and mixed-script filenames are tested.
- Back navigation tests cover every modal/selection/search/navigation state.

### 9.6 Performance and reliability acceptance

- Cold start ≤ 2.5 seconds on named reference mid-range device.
- Common cached navigation p95 ≤ 300 ms.
- Search p95 ≤ 1 second on 50,000 indexed items.
- File-copy working buffers remain bounded to ≤ 32 MiB, excluding OS/provider buffers.
- No disk traversal or large-file reads on main thread.
- No ANR or crash in the defined stress matrix.
- Battery, thermal and memory impact of indexing are measured and documented.
- Production crash-free session target ≥ 99.5% only after a statistically meaningful sample; do not claim it before release.

### 9.7 CI evidence acceptance

For every release-bound PR:
- Exact head SHA is recorded and checked out by CI.
- Debug/release build as appropriate passes.
- Unit, instrumentation and UI tests pass; JUnit totals are parsed and published.
- Zero unexplained skipped tests; critical tests cannot be skipped.
- Lint/static analysis has zero errors; warnings are tracked with rationale.
- Dependency/license/security scan is completed for new dependencies.
- APK/AAB and diagnostic artifacts are retained with SHA-256 checksums.
- Physical-device matrix is reported separately and cannot be inferred from emulator success.

### 9.8 Release decision

Release readiness requires all P0 and release-applicable P1–P6 gates, current Play policy compliance, privacy/security review, accessibility and compatibility acceptance, a verified release artifact, rollback/support plan and explicit owner authorization. No single green CI badge is sufficient.

---

## 10. Current repository baseline and known reconciliation items

This specification's implementation baseline was prepared from the repository audit on 2026-12-23. The six existing implementation PRs are inventoried below; the separate documentation-only A1 review PR is not an implementation PR.

### 10.1 Branch inventory observed

The exhaustive branch search returned eight branches:
- main
- a3.1/storage-reliability-security-foundation
- a3.2/secure-vault-foundation
- a3.3/biometric-vault-authorization
- a3.4/dynamic-ai-file-experience
- a3.4.3/storage-vault-stability-remediation
- consolidated/aki-files
- docs/a1-world-class-product-spec (A1 documentation/review branch)

The five feature branches and consolidated branch were compared with main. Each comparison reported main as the merge base and zero commits behind main. The A1 documentation branch is separate from that implementation comparison. This is a graph comparison, not proof that the branches are safe to merge or mutually compatible.

### 10.2 PR and CI inventory observed

| PR | Branch | Head SHA | Base | PR state | Exact-SHA CI observed |
|---|---|---|---|---|---|
| #1 | a3.1/storage-reliability-security-foundation | 92310ba8f92086a5636a47ec288a5ff643bbf694 | main | Open draft | Run 49214647929 success |
| #2 | a3.2/secure-vault-foundation | 80db5ad9d4c1d827293ff2346efb7930804c8876 | PR #1 branch | Open draft | Run 49214872058 success |
| #3 | a3.3/biometric-vault-authorization | 7786ca53081b79901c8cf4f28c79e092bd6c223f | PR #2 branch | Open draft | Run 49457608219 success |
| #4 | a3.4/dynamic-ai-file-experience | 92c86defd72c511b8a6d34c2678bbc4513a59e96 | PR #3 branch | Open draft | Run 49481850700 success |
| #5 | a3.4.3/storage-vault-stability-remediation | bca7e741a529310b185d53b386a23becc55047e6 | PR #4 branch | Open draft | Run 49493250310 success |
| #6 | consolidated/aki-files | b5cb1ea14d9283d5f9648a8df34c7f6cff99d8ef | main | Open draft | Run 50630325543 success |

All six PRs were observed as open and draft at inspection time. None of these six PRs was reported merged. The successful runs demonstrate build/test/lint workflow success for their exact recorded heads; they do not prove physical-device acceptance or release readiness. The separate A1 documentation review is tracked in PR #7 and is not included in this six-PR implementation stack.

### 10.3 Existing decisions and source reconciliation

- ADR-002 establishes Storage Home and whole-volume browsing as the primary experience.
- ADR-003 establishes transparent storage statistics, partial scan reporting and local-first intelligence.
- A3.5.1 establishes the IROKA boundary and explicitly says no live runtime endpoint is configured.
- A3.4.3 remediation notes a single-root SAF defect, missing Secure Folder browser operations in the earlier UI, and an unconfirmed device crash root cause.
- Current consolidated source includes a storage-location registry, bounded global discovery, document operations, vault primitives, built-in viewers/media and IROKA contracts.
- The current manifest requests MANAGE_EXTERNAL_STORAGE. Its continued use MUST be justified against actual core functionality, privacy-friendly alternatives and current Google Play policy; policy approval is not assumed.
- The current security validation document contains a stale statement that implementation/migration tests are still required. Reconcile documentation against the actual exact-SHA implementation and tests before security closure.
- README describes A1 as frozen v1.0 while PRD/architecture are v1.1 amendments. This proposed A1 v2.0 consolidates and clarifies the baseline; the repository's version history and links must be reconciled on ratification.

### 10.4 Immediate blockers before implementation sequencing is finalized

1. Reproduce and root-cause the physical-device crash; do not infer a fix from a green emulator run.
2. Reconcile PR #1–#6 dependency graph, changed files, overlapping UI/storage/vault changes and exact-SHA test evidence.
3. Confirm the consolidated branch is the intended integration candidate and that its 183-commit delta is understood; do not merge it wholesale without an explicit integration plan.
4. Complete real SD/USB/OTG and multi-root SAF physical acceptance.
5. Complete vault physical authentication, recovery, migration and independent security review.
6. Resolve permission declaration and Play policy evidence for broad storage access.
7. Correct stale security documentation and align README/PRD/architecture version authority.

---

## 11. Reference sources and policy constraints

The following official/product sources inform the platform and competitor benchmark. Revalidate them when implementing or preparing a store release:

- Google Play policy: All files access is a restricted/high-risk permission; eligible file managers may qualify, but must submit the declaration and receive approval. Use SAF/MediaStore where sufficient.
- Android Developers: MANAGE_EXTERNAL_STORAGE grants broad shared-storage access but still does not grant unrestricted access to protected Android/app-private paths.
- Android Developers: Storage Access Framework supports user-selected documents, directories and providers with user-controlled URI grants.
- Files by Google: storage overview, cleanup recommendations, search, offline sharing, secure files and backup.
- Solid Explorer: dual-pane, network/cloud protocols, indexed search, batch rename, archives, encryption and storage analyzer.

Official references:
- https://support.google.com/googleplay/android-developer/answer/10467955
- https://developer.android.com/training/data-storage/manage-all-files
- https://developer.android.com/training/data-storage/shared/documents-files
- https://play.google.com/store/apps/details?id=com.google.android.apps.nbu.files
- https://play.google.com/store/apps/details?id=pl.solidexplorer2

---

## 12. Ratification checklist

This A1 proposal becomes the repository's binding product baseline only after the product owner approves and the document is merged into the default branch.

- [ ] Product owner ratifies product scope, principles and hard boundaries.
- [ ] Product owner accepts the competitor benchmark and differentiation strategy.
- [ ] Product owner accepts P0–P6 sequencing and measurable acceptance targets.
- [ ] Product owner confirms unresolved business/pricing/cloud/backend decisions remain open.
- [ ] PRD, architecture, README and ADR links are reconciled to this authority.
- [ ] A draft PR is reviewed against exact head SHA and documentation checks.
- [ ] Owner explicitly authorizes merge.

**Until every required ratification step is complete, this document is a proposed A1 baseline, not an already-approved release authorization.**
