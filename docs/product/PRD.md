# AKI FILES — Product Requirements Document

**Version:** 1.1 — A1 baseline amended for built-in file readers  
**Owner:** Aki Tech PLC  
**Platform:** Native Android  
**Status:** A1 baseline amended by docs/product/decisions/ADR-001-built-in-file-viewers.md; remaining changes require a recorded decision.

## 1. Product definition

AKI FILES is a privacy-first, intelligent Android file-management platform. It gives individuals and organizations one place to discover, organize, protect, process, understand, back up, and share files while retaining user control over access and data movement.

**Tagline:** Your Files. Your Privacy. Your Intelligence.

### Product principles
1. Local-first: core file management and the private vault operate without an account or network connection.
2. Privacy by default: cloud processing and backup are opt-in, purpose-specific, visible, and revocable.
3. User authority: the app never silently deletes, moves, shares, uploads, or overwrites user files.
4. Android-native: use platform storage and permission models; no web wrapper or deceptive storage access.
5. Explainability: show what an operation changes, where data goes, and how to undo it where technically possible.
6. Modular delivery: ship a reliable core before advanced conversion, AI, cloud, and business capabilities.

## 2. Audiences and editions

- **Free / individual:** dependable everyday file browsing, organization, and essential utilities.
- **Pro / individual:** advanced processing, vault capabilities, intelligent search, and optional backup.
- **Business:** managed shared libraries, policy controls, auditability, and administration.

A personal vault is private to its owner and must not be readable by business administrators. Edition entitlements use a replaceable boundary; core local file access must not be disabled because a subscription check is unavailable.

Pricing, regional availability, quotas, trial terms, and cloud allowances are not frozen. They require cost, legal, and market validation before commercialization.

## 3. Functional scope

### 3.1 File manager — core
- Browse accessible shared storage and user-selected locations.
- List, grid, sort, filter, search, preview, rename, copy, move, create folder, and share supported files.
- Use MediaStore for indexed shared media and Storage Access Framework (SAF) for user-granted documents and directories.
- Display file name, type, size, timestamps, location/provider, and available metadata.
- Handle permission revocation, unavailable providers, duplicate names, partial failures, and low storage.
- Support multi-select and batch operations with review/confirmation for destructive or irreversible actions.

### 3.2 Organization
- Categories based on file type and available metadata.
- User-defined folders, tags, favorites, and saved searches.
- Smart collections and chronological Smart Timeline.
- Rules may recommend organization; they must not move files without explicit user confirmation.
- Aki File DNA is a local metadata profile, not a content fingerprint sent to a server.

### 3.3 Private Vault
- Encrypted app-managed vault using AES-256-GCM.
- Keys protected by Android Keystore; biometric unlock via BiometricPrompt with secure credential fallback.
- Auto-lock, retry throttling, session invalidation, explicit import/export, and recovery design.
- Unique nonce/IV per encryption operation; authenticated metadata; versioned key and ciphertext formats.
- Vault files excluded from general indexing, thumbnails, sharing, cloud sync, and AI processing by default.
- Never describe a file as securely erased unless the storage medium and operation justify that claim.
- Key loss without valid recovery material may make vault data permanently unrecoverable; disclose this before vault activation.

### 3.4 Conversion and document tools
- Image, document, audio, video, and PDF processing through format-specific adapters.
- PDF merge/split/reorder/compress where supported; document scanning, crop, OCR, and export.
- Validate codecs, licenses, Android compatibility, input limits, and output fidelity before enabling each format.
- Preserve originals by default. Write to a new destination and verify output before offering replacement.
- Amharic OCR is an evaluation target, not a guaranteed launch capability.

### 3.5 AI and intelligence
- Hybrid AI abstraction: on-device inference first where feasible; optional cloud provider behind explicit consent.
- Natural-language file search, metadata classification, document summaries, OCR assistance, duplicate/similarity detection, intelligent rename suggestions, and file-health insights.
- Cloud AI requires clear disclosure of exact data sent, destination/provider, purpose, retention terms where known, and affirmative action.
- Vault content is excluded unless the user deliberately selects an explicit one-time operation after an additional warning.
- AI output is advisory. No autonomous delete, move, share, upload, or overwrite actions.
- AI features degrade gracefully when models, network, or provider services are unavailable.

### 3.6 Storage intelligence and archives
- Storage overview, large-file discovery, duplicate candidates, and cleanup recommendations.
- ZIP support first; additional archive formats only after compatibility and security review.
- Archive extraction defends against path traversal, decompression bombs, oversized entries, and unsafe names.
- Cleanup is recommendation-only until the user reviews and confirms each operation.

### 3.7 Sharing and backup
- Android Sharesheet for local/app-mediated sharing.
- Optional local Wi-Fi transfer and QR-assisted pairing after threat-model review.
- Optional cloud links with access controls, expiry, and password protection only when supported by the provider.
- Optional Drive/OneDrive/Dropbox adapters; backup and sync are separate concepts with explicit conflict behavior.
- No cloud backup or upload without clear opt-in. Show provider, scope, status, and last successful operation.
- Recycle bin applies only to app-managed operations and locations where recoverability is supported; never promise recovery of arbitrary permanently deleted files.

### 3.8 Security Center and Business
- Permission and access overview, vault status, security events, and backup state.
- Business edition: managed shared libraries, roles, policy controls, audit events, and quotas.
- Organization administrators cannot inspect personal vault contents or personal file content.
- Business management may require a backend; core file manager and vault remain usable offline.

## 4. Non-functional requirements

- **Security:** least privilege, secure defaults, encrypted transport, Keystore-backed secrets, no secrets in logs, dependency review, and documented threat model.
- **Privacy:** data inventory, purpose limitation, consent and revocation, retention/deletion rules for backend data, and no hidden telemetry.
- **Reliability:** transactional app-managed metadata changes where possible; recoverable work queues; clear partial-failure reporting.
- **Performance targets (not achieved claims):** cold start under 2.5 seconds on a defined mid-range reference device; common navigation generally under 300 ms; indexed local search under 1 second on a documented representative dataset.
- **Quality target:** at least 99.5% crash-free sessions after a statistically meaningful production sample; not a pre-release claim.
- **Accessibility:** scalable text, TalkBack semantics, adequate contrast, touch targets, keyboard/navigation support where applicable.
- **Localization:** externalized strings; English baseline, Amharic localization planned. Locale-specific sorting, dates, and text rendering must be tested.
- **Compatibility:** minimum API 28 is a planning baseline subject to A2 dependency/device validation. Target SDK must meet the current Google Play requirement at each release.

## 5. UX and design system

- Premium dark and light themes with user-selectable/system-following mode.
- Jetpack Compose and Material 3 foundations with an AKI design token layer.
- Home dashboard, category navigation, global search, file list/grid, file details, operation review, vault, converter, scanner, storage insights, settings, and edition surfaces.
- Every risky action states source, destination, effect, and recovery limits before confirmation.
- No deceptive hiding: vault protection is explicit encryption and app-private storage, not merely renaming or changing an extension.
- Empty, loading, error, permission-denied, offline, and partial-result states are first-class UX states.

## 6. Release scope and sequencing

1. **Foundation:** buildable native shell, design tokens, navigation, dependency injection, persistence, logging policy, CI, test scaffolding.
2. **Core file manager:** permission-safe browsing, search, metadata, previews, and safe file operations.
3. **Organization:** favorites, tags, smart collections, timeline, and storage insights.
4. **Vault:** cryptographic design review, implementation, migration/recovery tests, and security testing.
5. **Processing:** archive and PDF/image/document processing; codec matrix and license review.
6. **AI:** local-first search/classification and optional consent-gated cloud adapter.
7. **Sharing and backup:** local transfer, cloud adapters, backup/restore, conflict handling.
8. **Business:** backend, identity, shared libraries, roles, policies, audit, billing/entitlements.
9. **Release hardening:** compatibility, accessibility, privacy, security, performance, store compliance, staged rollout.

## 7. Product acceptance gates

A capability is not complete merely because its UI exists. Each feature requires:
- written behavior and permission contract;
- success, empty, denied, offline, cancellation, and failure states;
- unit tests for domain logic and instrumentation/UI tests where platform behavior is involved;
- security/privacy review proportional to risk;
- evidence from a specific commit SHA and successful build/test run;
- documented limitations and migration/rollback behavior where relevant.

## 8. Explicit exclusions and unresolved decisions

- No arbitrary recovery of files permanently deleted outside app-managed flows.
- No unrestricted filesystem access or bypass of Android scoped-storage protections.
- No automatic AI file mutations.
- No mandatory account for basic local file management.
- No final pricing, subscription quotas, backend vendor, cloud provider, analytics vendor, or AI model vendor frozen by this PRD.
- Detailed conversion format matrix, codec matrix, business legal terms, data residency, and cloud retention commitments remain validation items.

## 9. Change control

This v1.0 baseline is the A1 product freeze for beginning A2. Changes affecting data handling, security boundaries, core scope, platform support, or edition entitlements require a dated decision record, impact assessment, and updated version. Implementation must not silently reinterpret these requirements.


## 10.1 Built-in viewers and universal file opening — scope amendment

AKI FILES includes a native, in-app opening experience for common file types. These are product capabilities, not merely external-app intents.

### Built-in viewer and player capabilities
- **Image viewer:** common raster formats supported by Android and selected libraries; full-screen view, pinch zoom, pan, fit/fill, rotate, next/previous navigation, metadata, and safe sharing/export.
- **Gallery:** browse accessible images and videos from user-granted locations and MediaStore; album/folder views, grid and timeline, sorting/filtering, multi-select, favorites, and slideshow. Respect scoped storage and user grants.
- **PDF reader:** render and navigate pages, zoom, fit-width/fit-page, text search and selection when extractable text exists, bookmarks/recent position, and share/print through platform contracts where available. Annotation/editing requires separate specification and tests; scanned PDFs are not searchable without OCR.
- **Text reader:** stream large files with bounded memory; detect common encodings safely, support UTF-8 and UTF-16 at minimum, preserve line endings, search, selectable text, adjustable font size/spacing/theme, and explicit handling for binary or unsupported encodings. Markdown rendering may be added with safe, non-executable rendering.
- **Audio player:** common supported audio formats; play/pause, seek, duration, queue/playlist, background playback, notification/media controls, audio focus, headset/Bluetooth controls, and metadata/artwork when available.
- **Video player:** common supported video formats; play/pause, seek, fit/aspect controls, full-screen/orientation, subtitles/captions where supported, audio focus, and playback recovery.
- **Universal open router:** resolve MIME type and provider metadata first, use extension only as a fallback, route supported types to the built-in viewer/player, and offer an explicit compatible external-app choice when AKI FILES cannot safely render content.

### Format and safety policy
- Publish a tested format/codec compatibility matrix; do not promise every extension or codec.
- Use streaming and bounded decoding for large media/documents, cancellation, lifecycle-aware playback/rendering, and explicit handling of malformed or oversized files.
- Never execute active content, macros, scripts, or embedded launch actions as part of viewing.
- Treat provider URIs as opaque streams; do not assume filesystem paths or silently copy content into app storage.
- Preserve originals. Viewer actions are read-only unless the user explicitly chooses a separately confirmed edit/export operation.
- Respect Android media permissions, SAF grants, content URI read grants, and revocation.
- Vault content stays out of Gallery, global recents, thumbnails, indexing, media sessions, and external intents unless the owner explicitly exports it through a separately reviewed flow.

### Acceptance gate
Each viewer/player requires format-specific unit and instrumentation tests, large-file and malformed-input tests, lifecycle/process-death coverage where applicable, accessibility and dark/light theme checks, permission/revocation tests, and exact-SHA CI evidence. A visible screen or successful compilation alone is not completion.

### Delivery sequence amendment
- Core file manager includes universal open routing, image preview/viewer, text reader, and Gallery baseline.
- PDF reader and richer Gallery functions are delivered in the document/media processing phase.
- Audio and video players are delivered in the media-processing phase, with background playback and codec/license review.
- External-app fallback remains available for unsupported formats.
