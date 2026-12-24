# AKI FILES — Architecture Baseline

**Version:** 1.1 — A1 architecture amended for built-in file readers  
**Owner:** Aki Tech PLC  
**Status:** Baseline for A2 validation; dependency versions and module boundaries are verified during A2.

## 1. Architecture decisions

| Area | Decision |
|---|---|
| Application | Native Android; no WebView-based product shell |
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 + AKI design tokens |
| Pattern | Clean Architecture with feature-oriented MVVM |
| Async | Kotlin coroutines and Flow |
| Dependency injection | Hilt |
| Local persistence | Room / SQLite for app metadata and indexes |
| Preferences | DataStore |
| Background work | WorkManager for deferrable, observable work |
| Storage access | MediaStore + Storage Access Framework; app-private storage |
| Cryptography | Android Keystore + AES-256-GCM |
| Biometrics | BiometricPrompt with credential fallback |
| Networking | Retrofit + OkHttp + Kotlin Serialization, only for opt-in remote features |
| Testing | JUnit, coroutine tests, Compose UI tests, Android instrumentation tests |
| Build | Gradle Kotlin DSL, Gradle wrapper, version catalog |
| AI | Provider-neutral interface; on-device first, optional consent-gated cloud |
| Design | Premium light/dark theme, Material 3 components and centralized tokens |

A2 must pin compatible stable versions based on the available build environment and current Android tooling. Do not scatter dependency versions across modules.

## 2. Layering and dependency direction

- **Presentation:** Compose screens, navigation, ViewModels, UI state and event models.
- **Domain:** use cases, entities, repository interfaces, validation and policy rules. No Android UI or database dependencies.
- **Data:** repository implementations, Room DAOs, MediaStore/SAF adapters, network adapters, serializers, and mappers.
- **Platform/security:** Keystore, BiometricPrompt, file/provider access, cryptographic primitives, and permission handling.
- **Processing:** isolated adapters for PDF, images, archives, audio/video, OCR, and conversion.
- **AI:** local model runtime adapters, inference contracts, prompt/data minimization, and optional remote provider adapters.
- **Application composition:** DI bindings, navigation graph, app lifecycle, and feature wiring.

Dependencies point inward: presentation -> domain; data/platform implement domain contracts. Domain must not depend on Android framework, Compose, Room, or cloud SDKs.

## 3. Proposed Gradle module map

Start with a buildable modular baseline and split only where independent ownership, dependency isolation, or build performance justifies it.

- app — application entry point, composition root, top-level navigation.
- core:common — result/error types, dispatchers, shared primitives.
- core:designsystem — theme, tokens, reusable components.
- core:navigation — navigation contracts and destinations.
- core:database — Room database, migrations, DAOs.
- core:datastore — preferences.
- core:storage — SAF/MediaStore abstractions and adapters.
- core:security — Keystore, crypto, biometric and vault primitives.
- core:testing — test fixtures and reusable test rules.
- domain — entities, repository interfaces, use cases.
- data — repository implementations and data mappings.
- Feature modules, introduced with implementation: home, files, search, organization, vault, converter, scanner, storage, sharing, and settings.
- Processing modules, introduced with selected libraries: PDF, image, archive, media, and OCR.
- AI modules, introduced with runtime selection: API contracts, local inference, and optional cloud adapter.
- Business backend and admin tooling are separate deployables, not part of the Android app module graph.

Do not create empty modules merely to match this list. A2 decides the minimum initial module set; later modules are introduced with the feature that needs them.

## 4. Storage and file-operation model

- Use MediaStore for indexed shared media and SAF document/tree grants for user-selected content.
- Store only app-owned metadata/indexes in Room; source files remain in their provider/location unless the user explicitly imports them.
- Persist SAF URI grants only after successful user selection and handle revoked grants.
- Treat content URIs as opaque provider references; never assume a filesystem path.
- Use streaming I/O and bounded buffers for large files. Avoid loading entire files into memory.
- Operations use a staged workflow: validate source/destination -> obtain required grants -> prepare temporary output -> verify -> commit/rename where provider supports it -> update index -> report result.
- Preserve originals by default. Handle cross-provider moves as copy-verify-then-delete only after explicit confirmation; explain that provider behavior may limit atomicity.
- Use WorkManager only for deferrable tasks; user-visible long-running operations need clear progress/cancellation and platform-compliant foreground behavior.
- Never claim undo or recycle-bin guarantees where the provider cannot support them.

## 5. Vault security architecture

### Threat model
Protect vault content at rest against casual access to shared storage and unauthorized app-level access. This does not claim protection against a compromised/rooted device, malicious accessibility services, forensic acquisition of a live unlocked device, or an attacker who obtains the device and valid unlock/recovery credentials.

### Key and data handling
- Generate a random data-encryption key (DEK) using a cryptographically secure random source.
- Encrypt each object with AES-256-GCM and a unique 96-bit nonce per encryption under a given key; never reuse a nonce with the same key.
- Authenticate versioned metadata as associated data where appropriate.
- Protect the DEK with a Keystore-backed key-encryption key (KEK); hardware-backed protection is used when available and reported accurately.
- Keep plaintext and keys in memory for the shortest feasible time; do not log them or persist them in preferences.
- Use versioned envelopes and explicit key rotation/migration handling.
- BiometricPrompt is an authentication gate, not itself the encryption algorithm. Define invalidation and credential fallback behavior.
- Recovery requires a user-understood mechanism. Do not silently upload recovery keys. Explain that loss of all valid recovery material can make data unrecoverable.
- Exclude vault items from media indexing, previews, external sharing, cloud backup, AI indexing, and general search by default.
- Test tampering, truncated ciphertext, nonce handling, wrong key, lock timeout, process death, backup/restore, key invalidation, and migration.

Security review is mandatory before vault release. Do not implement custom cryptographic algorithms.

## 6. AI and remote data boundary

Define an AiProvider contract that accepts minimized, purpose-specific inputs and returns typed results. Implementations include local inference and optional remote providers. Feature modules must not depend directly on a vendor SDK.

Before any remote operation:
1. show the data categories and exact content/metadata to be sent;
2. identify provider and purpose;
3. obtain affirmative, revocable consent;
4. apply size/type filters and redact where feasible;
5. expose cancellation and deletion/retention information;
6. record a privacy-safe audit event without storing sensitive content.

Vault data is denied by default at the policy boundary, not merely hidden in UI. AI output remains advisory and cannot directly execute file mutations.

## 7. Backend boundary

Core file browsing, local organization, and vault do not require a backend. Optional services may support account sync, cloud backup metadata, business identity, team libraries, policy, entitlement, and audit.

- Backend APIs use authenticated, scoped access and explicit tenant isolation.
- Personal vault content and keys are never exposed to organization administrators or backend operators by product design.
- Business shared files are distinct from personal files and have explicit ownership and retention rules.
- Do not select backend, cloud storage, identity, billing, telemetry, or AI vendors until a separate decision records cost, security, residency, and exit strategy.

## 8. Observability and privacy

- Structured logs exclude file contents, sensitive file names, document text, tokens, secrets, vault metadata, and credentials.
- Diagnostics are opt-in where they can include user/device data; provide a review step before export.
- Crash reporting and analytics providers are not selected by this freeze.
- Network security uses TLS and platform trust validation; no permissive trust-all configuration.
- Maintain a data inventory and retention/deletion contract before introducing remote persistence.

## 9. Quality attributes

- Testable domain logic without Android runtime.
- Deterministic adapters behind interfaces.
- No unbounded file reads or blocking I/O on main thread.
- Explicit lifecycle cancellation and bounded concurrency.
- Database migrations tested from every released schema.
- Accessibility and dark/light theme parity.
- Dependency/license inventory and vulnerability review for processing libraries.

## 10. Architecture decision change control

This document freezes architectural direction, not unverified dependency versions. A2 records actual Android Gradle Plugin, Gradle, Kotlin, JDK, compile/target/min SDK, dependency, and module choices with evidence. Material deviations require a decision record before implementation.


## 11. Built-in viewer and media architecture amendment

Introduce a provider-neutral FileOpenRouter in the application/domain boundary. It resolves a document's declared MIME type and provider metadata, applies a supported-format registry, and returns a typed destination: built-in image, gallery, PDF, text, audio, video, or safe external-app chooser. File extensions are fallback hints only; never trust them as proof of content type. Unknown or mismatched content must fail closed to a safe chooser or unsupported-file state.

### Viewer/player boundaries
- **Image/Gallery:** image decode and thumbnail adapters are isolated from Compose UI; use bounded decoding, sampling, orientation metadata, cancellation, and memory-aware caching. Gallery queries use MediaStore where appropriate and SAF for user-selected trees.
- **PDF:** isolate PDF rendering behind a PdfDocumentRenderer contract. Select a stable, maintained Android-compatible implementation only after checking API 28+, license, memory use, accessibility/text extraction, and instrumentation coverage. Render pages incrementally rather than rasterizing an entire large document.
- **Text:** use a streaming reader with bounded buffers, encoding detection and explicit fallback behavior. Never load an unbounded text file into a single String. Binary detection and maximum preview limits prevent memory exhaustion.
- **Audio/Video:** isolate playback behind a MediaPlaybackEngine contract. Evaluate AndroidX Media3/ExoPlayer and supported platform decoders against API 28+, format/codec coverage, background playback, media-session behavior, licensing, and device compatibility before pinning dependencies. Use lifecycle-aware release, audio focus, foreground-service policy where required, and media notification controls.
- **Open routing:** use ContentResolver/provider metadata and content URIs; no raw-path assumptions. Preserve URI permission boundaries and use temporary grants for external intents.

The viewer layer is read-only by default. Editing, annotation, conversion, and export are separate commands with explicit destination and confirmation. The router must never send vault URIs to external apps or expose vault items to general media indexing, thumbnails, recents, or media sessions.

### Cross-cutting requirements
- All long-running decode/render/playback work runs off the main thread and is cancellable.
- Apply file-size, pixel-count, duration, page-count and decompression limits where relevant; report controlled unsupported/too-large states rather than crashing.
- Test malformed files, incorrect MIME/extension pairs, provider errors, revoked URI grants, process recreation, rotation, background/foreground transitions, and low-memory conditions.
- Maintain a versioned format/codec matrix. Support claims are limited to formats actually tested on the declared device/API matrix.
