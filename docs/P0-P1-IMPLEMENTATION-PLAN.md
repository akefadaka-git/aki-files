# AKI FILES — P0/P1 Implementation Plan

**Target:** PR #16, `feat/universal-media-centre`  
**Baseline:** `6b762969d3a3546582c7037c3eec9f58a7b1ca19`  
**Policy:** Draft PR only; no merge, release, or deployment. Preserve existing file-open routes and `ImageViewerRegressionTest`. Implement one phase at a time; stop on the first failed focused check and repair only that failure.

## Delivery order

1. P0-A — Vault export hardening.
2. P0-B — Integrate the host-neutral media contracts with the existing MediaSessionService/MediaController playback path; do not create a second player for the same playback session.
3. P1-A — Unified Media Centre workspace and adaptive action model.
4. P1-B — Actual animated GIF rendering and animation controls.
5. P1-C — Settings integration and Smart Vault V2/V3 foundations.

---

## P0-A — Vault export hardening

### Files
- Modify `app/src/main/java/com/akitech/akifiles/vault/VaultStorage.kt`.
- Inspect/modify `app/src/main/java/com/akitech/akifiles/vault/VaultFileCipher.kt` only if the stream-validation implementation requires it.
- Extend `app/src/androidTest/java/com/akitech/akifiles/vault/VaultStorageTest.kt`.
- Extend `app/src/androidTest/java/com/akitech/akifiles/vault/VaultSecurityBoundaryTest.kt` for lifecycle/privacy behavior where appropriate.
- Update `docs/VAULT_SECURITY_ROADMAP.md` with the chosen export model and residual risks.

### Change
Remove plaintext temporary-file staging from export. Authenticate the complete encrypted item before writing any plaintext to the caller-owned destination, then stream the verified item without creating a plaintext file. Keep authorization, opaque IDs, GCM AAD, output-stream ownership, and failure semantics intact. Serialize conflicting operations or otherwise prove the encrypted source cannot change between authentication and output. Do not claim physical secure deletion or recovery-key support.

### Dependencies
- Existing AES-GCM format and Keystore provider remain authoritative.
- The export operation must not weaken GCM tag verification or expose unauthenticated plaintext.
- SAF destination creation and URI grants remain owned by the UI/host.

### Acceptance criteria
- No plaintext export staging file is created at any point.
- Tampered ciphertext, invalid tag, wrong item ID, missing key, and cancelled authorization fail without emitting plaintext.
- Successful export reproduces byte-identical content for small and large payloads.
- Caller-owned output streams are not closed.
- Concurrent delete/export cannot produce a successful partial export.
- Crash/process-stop leaves no plaintext staging artifact because none exists.
- Vault content remains excluded from public media indexes, persistent queues, thumbnails, recents and AI paths.

### Focused tests
- Existing `VaultStorageTest` round-trip, tamper, wrong-ID and output ownership tests.
- Add an assertion that no `.export-*.tmp` or plaintext artifact is created on success or failure.
- Add a large-payload test and an export/delete concurrency test if the storage API can exercise the race deterministically.
- Run only the Vault storage/security instrumentation target first; then only its necessary dependent build/lint checks.

---

## P0-B — Media core integration

### Files
- Modify `app/src/main/java/com/akitech/akifiles/media/Media3PlaybackEngine.kt`.
- Modify `app/src/main/java/com/akitech/akifiles/media/MusicPlaybackService.kt` only as required to expose the existing service-owned playback session safely.
- Modify `app/src/main/java/com/akitech/akifiles/ui/MediaPlayerDialog.kt` to consume the shared source/capability/session contracts without creating a parallel ExoPlayer.
- Modify `app/src/main/java/com/akitech/akifiles/ui/AkiFilesApp.kt` at the existing file-open boundary to build a `MediaSource` with the correct SAF URI, MIME type, display name and scope.
- Modify `app/src/main/java/com/akitech/akifiles/media/MediaCoreContracts.kt` only if required to express controller ownership, session lifecycle or host handoff.
- Extend `app/src/test/java/com/akitech/akifiles/media/Media3PlaybackSessionTest.kt` and `Media3CapabilityPolicyTest.kt`.
- Add focused Android integration coverage under `app/src/androidTest/java/com/akitech/akifiles/media/`.

### Change
Connect the existing MediaSessionService-owned player to the host-neutral contracts through the existing MediaController lifecycle. The service remains the single owner of the background player; the UI/controller adapter must not instantiate a second ExoPlayer. Use SAF content URIs and granted permissions, keep private Vault/session-only sources out of persistent queues, and derive UI actions from runtime capabilities. Keep the existing player controls and background notification/lock-screen transport behavior.

### Dependencies
- P0-A Vault isolation and export boundary.
- Existing Media3 dependency set, service manifest declaration, controller connection and URI grants.
- A clear ownership contract: service owns/releases player; UI owns/releases controller/session adapter only.

### Acceptance criteria
- One service-owned ExoPlayer per active playback service; no duplicate player/session for the same UI playback.
- Existing background audio, media notification, headset/noisy-route behavior and video PiP continue working.
- Session close releases only its controller/listener and never releases the service-owned player.
- Invalid/non-content URIs are rejected; granted SAF URIs work without filesystem-path assumptions.
- Capabilities are based on detected media type and verified runtime support.
- PRIVATE_VAULT and SESSION_ONLY sources are never persisted to public queue/history/index.
- Existing image/PDF/text/audio/video routing remains unchanged.

### Focused tests
- Extend Media3 session tests for controller lifecycle, ownership, state propagation, errors and listener cleanup.
- Add tests for scope filtering and URI grant/handoff behavior.
- Add instrumentation test opening a local audio/video content URI through the app and confirming the service-backed session is used.
- Re-run the preserved image viewer regression only as a dependent regression gate, not as a substitute for media integration tests.

---

## P1-A — Unified Media Centre workspace

### Files
- Add `app/src/main/java/com/akitech/akifiles/ui/MediaCentreScreen.kt`.
- Add `app/src/main/java/com/akitech/akifiles/ui/MediaWorkspaceState.kt` (or equivalent state holder).
- Add `app/src/main/java/com/akitech/akifiles/ui/MediaActionResolver.kt` for capability-driven menus.
- Modify `app/src/main/java/com/akitech/akifiles/ui/AppShell.kt` to add a Media Centre destination/navigation entry.
- Modify `app/src/main/java/com/akitech/akifiles/ui/AkiFilesApp.kt` to route supported media into the shared workspace while preserving external Open with fallback.
- Reuse and adapt `ImageViewerDialog.kt` and `MediaPlayerDialog.kt`; do not delete either until parity and regression tests pass.
- Extend media resolver, action resolver and Compose UI tests.

### Change
Create one adaptive media workspace for still images, animated images, audio, video and safely previewable documents. Shared shell includes title/metadata, previous/next navigation, details, share and Open with. Media-specific controls appear only when supported. Use local/offline operation, explicit unsupported states and Android Open with fallback.

### Dependencies
- P0-B shared media core and service-backed playback.
- Existing FileOpenRouter remains authoritative for initial file type classification.
- P1-B animation decoder integration for actual GIF playback.

### Acceptance criteria
- A single navigation/workspace entry handles all supported media types.
- Image, audio, video and document actions are correct for the active descriptor.
- Unsupported formats show a clear explanation and working Open with action.
- SAF URI access and current storage navigation are preserved.
- Vault content is not routed into public workspace or persistent history without an explicit session-only private handoff.
- Existing image viewer regression remains unchanged and passes.

### Focused tests
- Unit tests for action resolution for every MediaKind and capability combination.
- Compose tests for image/audio/video/document/unsupported states and navigation.
- Instrumentation test for the existing image-open flow and one audio/video content URI.

---

## P1-B — Real animated GIF playback

### Files
- Add `app/src/main/java/com/akitech/akifiles/media/AnimatedImageDecoder.kt` and a platform-backed implementation using supported Android APIs, or a separately reviewed decoder if platform support is insufficient.
- Add `app/src/main/java/com/akitech/akifiles/ui/AnimatedImageSurface.kt`.
- Modify `ImageViewerDialog.kt` to delegate still/animated rendering while retaining current gesture/navigation behavior.
- Modify `MediaCapability.kt` only where runtime decoder capability must be represented separately from file-format detection.
- Add unit and instrumentation tests under `app/src/test/java/com/akitech/akifiles/media/` and `app/src/androidTest/java/com/akitech/akifiles/ui/`.

### Change
Decode and render actual GIF frames, with play/pause, restart, loop and speed controls. Frame stepping and timing metadata are exposed only when reliably provided by the decoder. Keep bounded memory, cancellation and lifecycle cleanup. Do not silently decode an animated file as a still image while advertising animation controls.

### Dependencies
- P1-A workspace shell and capability-driven action model.
- Decoder API availability by supported Android API range.
- Codec/library license review before adding a third-party decoder.

### Acceptance criteria
- Multi-frame GIF visibly animates on supported APIs.
- Play/pause, restart, looping and speed controls behave correctly.
- Still images retain existing rendering/gestures and no unnecessary animation controls appear.
- Large/malformed GIFs fail safely with bounded memory and a clear error/fallback.
- Decoder resources are released on navigation, dialog dismissal and lifecycle stop.
- No GIF content is indexed or persisted from Vault/session-only sources.

### Focused tests
- Deterministic decoder tests for frame count, timing, loop and cancellation.
- Instrumentation tests using a known multi-frame GIF and malformed/oversized fixture.
- Preserve and run `ImageViewerRegressionTest.existingImageViewerDecodesAndDisplaysSelectedImage` unchanged.

---

## P1-C — Settings and Smart Vault foundations

### Files
- Add `app/src/main/java/com/akitech/akifiles/settings/AppSettings.kt` and a repository/data-store adapter.
- Add `app/src/main/java/com/akitech/akifiles/ui/SettingsScreen.kt` (or split settings sections by domain).
- Modify `AppShell.kt` / `AkiFilesApp.kt` to integrate settings navigation.
- Modify `VaultStorage.kt` and add an authenticated encrypted metadata-manifest implementation.
- Add `VaultMetadata.kt`, `VaultManifestStore.kt`, migration/version handling and tests.
- Add Vault folder/tag/collection UI and transactional bulk-import coordinator only after manifest design is reviewed.
- Extend `VAULT_SECURITY_ROADMAP.md` with schema/version and recovery decisions.

### Change
Build a centralized Settings centre for appearance, file browsing, media preferences, storage, permissions, privacy and Vault. Settings must never override runtime capability or disable mandatory Vault protections. Introduce encrypted Vault metadata before folders/tags/smart collections. Implement transactional bulk/folder import with restart recovery only after metadata atomicity is established.

### Dependencies
- P0-A export hardening.
- P0-B media capability/session integration for capability-aware settings.
- P1-A workspace actions for media preferences.
- Reviewed manifest encryption, migration and key-loss/recovery model before storing original names or metadata.

### Acceptance criteria
- Settings sections persist preferences safely and restore them after process restart.
- Unsupported controls are hidden/disabled with a reason; no preference fabricates runtime capability.
- Mandatory Vault background lock and screenshot protection cannot be disabled.
- Vault names, MIME, tags, folders and notes exist only in authenticated encrypted metadata.
- Metadata tampering is detected; old Vault items remain readable through an explicit migration path.
- Bulk import is atomic per item, resumable, idempotent and reports partial outcomes without losing source data.
- Recovery/key-loss limitations are disclosed accurately; no unreviewed recovery promise.

### Focused tests
- Settings repository defaults, persistence, migration and invalid-value normalization.
- Vault manifest encryption/authentication, wrong-ID binding, tamper, schema migration and crash recovery.
- Bulk import crash injection at each stage, duplicate IDs, source deletion failure and retry behavior.
- Compose tests for Settings navigation and mandatory Vault protection states.

---

## Cross-phase guardrails and release gates

- Keep PR #16 Draft and unmerged.
- No production deployment, release, or APK handoff without explicit authorization.
- Do not start a new workflow while another relevant run is queued/running. Inventory exact-SHA runs first.
- One action at a time. Stop at the first failing job/check; inspect exact-SHA logs and artifacts; fix only the demonstrated defect; rerun only that failed action and necessary dependents.
- Keep existing `ImageViewerRegressionTest.kt` unchanged.
- Do not add codec libraries before license and API compatibility review.
- Do not add IROKA network calls; no verified governed gateway is present in this repository baseline.
- Final acceptance requires exact-SHA unit/instrumentation results, lint, APK identity/checksum, and physical Android 17 device validation.
