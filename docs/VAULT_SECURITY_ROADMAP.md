# AKI FILES — Vault Security and Intelligence Roadmap

## Product objective

Build a private, local-first Vault that behaves like a secure document and media workspace, not a renamed folder. Security properties take priority over convenience. No AI feature, thumbnail, global search, public media queue, backup, or share operation may see Vault content unless the user explicitly authorizes a narrowly scoped action.

## Verified implementation baseline

The current source implements:

- App-private noBackupFilesDir/aki-vault storage.
- Per-item AES-GCM authenticated encryption with the opaque item identifier supplied as authenticated additional data.
- Versioned Android Keystore keys; the current key requires user authentication and is non-exportable.
- Existing-key checks that fail closed rather than silently replacing a missing key when current encrypted items exist.
- Authenticated, resumable AKV1-to-AKV2 migration with a journal, staged encrypted backup, replacement authentication and recovery checks.
- Opaque item identifiers and encrypted sizes in the Vault listing; original filenames are not exposed by the list model.
- Explicit authentication before export and deletion.
- Session-only media privacy contracts: Vault sources are excluded from public indexing and persistent queues by default.

The current branch adds:
- Immediate Vault session lock when the application leaves the foreground.
- A configurable 5 / 15 / 30-second foreground auto-lock window, persisted locally and bounded by the Android Keystore authentication window.
- Android secure-window protection while the Vault destination is active, preventing screenshots and recent-app task previews.
- Explicit Lock now action and lock action from the Vault browser.

These are defense-in-depth controls. The Keystore remains the cryptographic authorization boundary; the Compose session flag is presentation state only.

## Security invariants

1. Fail closed: missing, invalidated, or unauthorized keys never cause automatic key replacement or plaintext fallback.
2. Authenticated data: every stored item must pass GCM authentication before it is treated as valid.
3. No public leakage: Vault names, thumbnails, metadata, search results, recent history, queues, playlists, analytics and AI prompts remain excluded by default.
4. Explicit export: export is a user-initiated boundary crossing with clear destination and confirmation; no implicit sharing.
5. Least privilege: use SAF grants and app-private storage; do not request broader device access for Vault operations.
6. Lock on risk: backgrounding, screen lock, timeout, process recreation, authentication cancellation and permission loss close the visible session.
7. Auditable state: report success only after the underlying operation and integrity verification succeed.
8. No false secure-delete promise: deleting a file on flash storage does not guarantee physical erasure.

## Smart Vault capability roadmap

### V1 — Session and privacy hardening
- Foreground/background lock and short configurable timeout.
- Screenshot and task-preview protection.
- Explicit lock action.
- Keep Vault content out of public media and search pipelines.
- Test process recreation, activity pause/stop, authentication cancellation and timeout boundaries.

### V2 — Encrypted metadata and organization
- Add an authenticated encrypted manifest for original filename, MIME type, size, import time, tags, folder membership and optional notes.
- Keep manifest and item payload bound to the same Vault identity with authenticated integrity.
- Build local-only folders, smart collections, favorites, tags, filters and duplicate review.
- Never derive a public thumbnail or index entry from Vault media.
- Preserve opaque identifiers in diagnostics and logs.

### V3 — Transactional import and recovery
- Folder and multi-file import with per-item result reporting.
- Temporary encrypted staging, atomic promotion, restart recovery and idempotent retries.
- Detect source deletion failure and preserve both copies with a clear reconciliation record.
- Add crash-injection tests around every import/migration commit boundary.
- Add a Vault health screen for damaged items, incomplete operations, orphan staging files and key availability.
- Design a user-controlled recovery mechanism before shipping any recovery promise. Keystore keys must not be silently backed up or regenerated.

### V4 — Secure media and document workspace
- In-Vault image, GIF, audio, video and document viewing through short-lived authorized streams.
- Explicit session-only handoff to the media core; no persistent queue, resume history, thumbnails or background playback by default.
- Temporary decrypted buffers must have bounded lifetime and be cleared when the session ends.
- Export remains a separate, visible action.

### V5 — Controlled sharing and collaboration
- Explicitly selected items, recipient, expiry and one-time access.
- End-to-end encrypted package design with authenticated metadata and replay protection.
- No server-side plaintext, public links, or IROKA processing without a separate approved architecture and explicit consent.

### V6 — Advanced protection and observability
- Per-item data-encryption keys wrapped by the Keystore master key, enabling cryptographic erasure by destroying the wrapped key.
- Tamper-evident operation journal with privacy-safe event details.
- Optional device-integrity and root-risk signals as advisory context, never as a substitute for encryption.
- Configurable lock behavior and clear device/authenticator status.
- Independent security review and documented threat model before release.

## Known security work before production

- Export staging review: current export decrypts to a temporary plaintext file inside the app-private no-backup Vault directory so authentication can complete before bytes are copied to the user-selected destination. The temporary file is deleted in a finally block, but a process crash can interrupt cleanup. Replace or formally mitigate this design and add crash-recovery tests before production.
- Key-loss recovery: current encrypted items depend on the device Keystore key. There is no user recovery-key workflow. Document the irreversible-loss risk and design a reviewed recovery model before claiming recoverability.
- Secure deletion: current file deletion is not guaranteed physical erasure on flash storage. Per-item wrapped keys are the planned cryptographic-erasure path.
- Metadata: the current list intentionally exposes only opaque IDs, encrypted sizes and modification times. Rich organization requires an encrypted manifest, not plaintext filenames in preferences or databases.
- Folder import and bulk operations: not implemented yet.
- Authentication: validate lock behavior across API 28/29/35 and physical Android 17, including biometric fallback, device credential, cancellation and Keystore invalidation.

## Settings integration

The Vault settings surface must clearly separate:
- Auto-lock timeout (foreground presentation policy).
- Lock immediately when app leaves foreground (always enabled).
- Screenshot / recents protection (always enabled while Vault is active).
- Authentication method and device security status.
- Storage health, integrity and migration status.
- Export confirmation and destination.
- Recovery status and warning.
- Private media and metadata isolation.

Media settings remain capability-aware: show only controls supported by the active decoder, renderer and host. User preferences may never enable a capability that the runtime cannot provide.

## Release gates

- Unit tests for key lifecycle, metadata authentication, lock policy, import/export atomicity and crash recovery.
- Instrumentation tests for biometric/device credential flows, lifecycle locking, screenshots/recents protection and process recreation.
- API matrix verification and physical Android 17 acceptance.
- Independent security review of cryptography, key lifecycle, temporary plaintext handling and recovery.
- Draft PR remains unmerged until the user explicitly authorizes the next release boundary.
