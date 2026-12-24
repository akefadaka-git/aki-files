# AKI FILES — A0 Universal App Experience & Product Enhancement Specification

**Document ID:** AKI-FILES-A0-UX-ARCH  
**Version:** 1.0  
**Status:** APPROVED — A0 baseline frozen  
**Owner:** Aki Tech PLC  
**Platform:** Native Android  
**Target repository:** https://github.com/akefadaka-git/aki-files  
**Target branch:** `main`  
**Source reconciliation snapshot:** `71789921b09533660890cdcf42ca614b9b4fbb1d`  
**Destination main before this document:** `bd8f94de128639ffe025856e6df22a1d33548f5e`  
**Change class:** Documentation only; no application code or workflow changes.

> This document records the approved A0 product and architecture direction and the source-file dispositions observed at the stated reconciliation snapshot. The source snapshot and the destination `main` commit are different revisions. The file-level implementation plan is therefore a planning baseline, not a claim that the destination `main` branch already contains the reconciled application source. Reconcile the plan against the exact implementation branch/SHA again before implementation.

---

## 1. A0 purpose and authority

A0 freezes the intended product experience, architectural boundaries, feature scope, implementation priorities, dependencies, and acceptance gates for the next AKI FILES evolution.

AKI FILES is a privacy-first, intelligent native Android file-management environment. It must provide a coherent, high-quality application shell around file discovery, organization, readers/media, storage intelligence, and a protected private vault.

The product should feel like one integrated application rather than a collection of disconnected screens. Its visual system, navigation, state model, search, dialogs, settings, profile, localization, and security boundaries must be consistent across features.

**A0 is a specification freeze, not implementation authorization.** This commit saves the approved specification. It does not authorize feature implementation, CI workflow changes/runs, PR merging, release, or deployment.

### Product principles

1. **Local-first:** core browsing, organization, and vault access must work without network connectivity.
2. **Privacy by default:** no unconsented upload, indexing, sharing, analytics, or AI processing.
3. **User authority:** no silent delete, move, overwrite, share, export, or upload.
4. **Security boundaries:** application access credentials and Vault encryption/unlock are separate systems.
5. **One coherent shell:** global navigation, search, profile, settings, and reusable components behave consistently.
6. **Accessible and adaptive:** support screen sizes, orientation, keyboard, touch, font scaling, screen readers, and light/dark themes.
7. **Modular delivery:** introduce real feature boundaries and reusable components without creating empty modules for appearance alone.
8. **Evidence-based completion:** every implementation gate is tied to an exact commit SHA, relevant tests, build evidence, and known limitations.

## 2. Product experience map

The application shell must expose the following primary destinations, subject to the user's access and available platform capabilities:

| Destination | Responsibility | A0 disposition |
|---|---|---|
| Home / Dashboard | At-a-glance storage, recent items, shortcuts, activity and actionable insights | Retain and refine |
| Files | Browse locations, folders, categories, files, sorting, filtering and safe operations | Core |
| Search | Global file search with filters, scopes and result navigation | P0 |
| Media | Images, gallery, audio and video experiences | Existing foundation; refine |
| Documents | PDF/text and supported document readers/tools | Existing foundation; refine |
| Analysis / Storage Intelligence | Storage usage, categories, large files, scan coverage and recommendations | Retain; improve |
| Vault | Private encrypted file space, separate authentication/session | P0 security boundary |
| Profile | Local user profile and app identity/preferences | P0 |
| Settings | Central settings centre for app behavior and preferences | P0 |
| Help & Tutorials | First-run tutorial, contextual help and replayable walkthroughs | P0 |
| About / Legal | App identity, version, licenses, privacy and support information | Retain/refine |

The AppShell provides persistent access to core destinations. On compact devices use a bottom navigation or navigation drawer pattern appropriate to the number of primary destinations; on expanded layouts use a navigation rail/sidebar with a content pane. Do not show inaccessible or placeholder destinations as if they were functional.

## 3. AppShell and navigation architecture

### Requirements

- Establish one application composition root and one AppShell responsible for top-level navigation, global search entry, profile access, settings entry, window insets, global dialogs/overlays, and app-wide visual state.
- Use typed destinations and typed navigation arguments. Avoid stringly typed route construction.
- Navigation must restore after configuration changes and process recreation where the destination and arguments remain valid.
- Preserve scroll position and feature state when returning from a child destination where appropriate.
- Define explicit back behavior for nested screens, dialogs, drawers, selection modes, readers, and Vault.
- Prevent duplicate navigation events and invalid destinations.
- Support deep links only through explicit allow-listed contracts; never expose Vault destinations through external deep links.
- Implement edge-to-edge deliberately, with explicit status/navigation bar treatment and WindowInsets handling. Avoid double padding and content under system bars.
- Keep feature UI independent from the concrete navigation implementation through stable navigation contracts/events.
- Use lifecycle-aware collection and cancellation; do not retain Activity, View, or Composition references in long-lived state holders.

### Proposed navigation hierarchy

- AppShell
  - Home
  - Files
    - Location browser
    - Folder contents
    - Category contents
    - File details / preview
  - Search
    - Search results
    - Filters
  - Media
    - Gallery
    - Image viewer
    - Audio player
    - Video player
  - Documents
    - PDF reader
    - Text reader
  - Analysis
    - Storage overview
    - Device intelligence
    - Large files / category details
  - Vault
    - Vault lock/unlock
    - Vault contents
    - Vault item details
  - Profile
  - Settings
  - Help & Tutorials
  - About

## 4. Global search

Global search is distinct from current-folder filtering. The current-folder search remains available as a scoped refinement.

### Functional requirements

- Search across accessible, indexed file locations and metadata using the platform's granted permissions.
- Search name, extension/type, location/provider, size, modified/created dates when available, and supported extracted metadata.
- Provide filters for type/category, location, date range, size range, and sort order.
- Clearly display the active scope: all accessible locations, selected location, current folder, or category.
- Provide recent searches and clear-history controls with privacy-respecting local persistence.
- Debounce text input, cancel stale requests, paginate or stream large result sets, and expose progress/partial-result states.
- Display result count, source location, file type, size, and modified date where available.
- Handle inaccessible providers, revoked SAF grants, unreadable metadata, duplicate names, offline state, and empty results.
- Selecting a result opens it through the existing safe file-open routing contract.
- Search must never bypass Android scoped storage or SAF grants.
- Vault content is excluded from general search/indexes by default. Vault search, if introduced, is an isolated in-Vault capability after unlock.
- Do not index document contents or send search terms/file metadata to a remote provider without a separate explicit consent and privacy decision.

### Acceptance

Tests cover global-vs-folder scope, filters, sorting, cancellation, pagination, stale results, provider failures, revoked grants, empty states, process recreation, and Vault exclusion.

## 5. Profile, application login, and password

### Local profile

- Provide a local profile that works offline and does not require registration.
- Profile fields are minimal and user-controlled (for example display name and optional avatar); avoid collecting unnecessary personal information.
- The local profile is a presentation/preferences identity, not proof of a verified remote identity.
- Remote account identity and synchronization remain optional future integrations requiring a separate backend/provider decision.

### Application access

- Support an optional application lock/password experience for protecting access to the app on a shared device.
- Provide setup, confirmation, change-password, lock/unlock, retry throttling, timeout, and recovery/disable flows with clear consequences.
- Use platform-secure credential storage and a reviewed derivation/verification design. Never store plaintext passwords, reversible passwords, or secrets in ordinary preferences/logs.
- Where supported, offer device credential/biometric convenience as an authentication factor; biometric prompts are not a substitute for a documented credential/recovery design.
- Distinguish app lock from Android device lock and from Vault unlock.
- Do not imply that a local app password encrypts all user files. Explain exactly what the app lock protects.

### Separation rule — mandatory

1. **Application login/app lock** controls entry to the AKI FILES application experience.
2. **Vault authentication** controls access to the separate encrypted Vault session and its cryptographic key lifecycle.
3. A successful app unlock must never silently unlock the Vault.
4. A Vault timeout/lock must not be bypassed because the app remains unlocked.
5. Password reset/recovery for app access must not destroy, replace, or recover Vault keys.
6. Vault key loss/recovery consequences must be explained independently.

### A0 frozen product decision

The initial experience uses a local profile and offline-first local application access. No account registration is mandatory. Optional app lock/password is separate from Vault authentication. Any remote account/sync identity is deferred to a separate decision.

## 6. Vault

The Vault remains a security-sensitive isolated feature, not a normal folder or category.

### Required behavior

- Explicit Vault entry and locked/unlocked states.
- Dedicated Vault authentication/session and lock timeout.
- Import/export through explicit user-selected flows with clear source/destination confirmation.
- No default exposure to general search, global recents, thumbnails, media gallery, media sessions, external intents, sharing, backup, cloud sync, or IROKA AI.
- Fail closed on authentication, key, ciphertext, integrity, or storage errors.
- Clear session invalidation on lock, timeout, process death, and relevant lifecycle/security events.
- No plaintext secrets or Vault contents in logs, analytics, crash reports, notifications, or ordinary app preferences.

### Cryptographic constraints

- Preserve the existing Android Keystore-backed key architecture as the baseline pending security review.
- Use vetted platform cryptography; do not invent cryptographic primitives.
- AES-GCM nonce uniqueness and authenticated metadata are mandatory where AES-GCM is used.
- Document key hierarchy, key invalidation, migration/versioning, recovery, and loss scenarios before changes to key lifecycle.
- Hardware-backed key protection must be detected and reported accurately, not assumed.
- Security review and tests are mandatory before Vault release.

## 7. First-run onboarding and replayable tutorials

- On first launch, present a concise welcome and guided setup explaining the product, storage access, privacy boundaries, and optional Vault/app-lock features.
- Request permissions only when the user reaches the relevant feature or when the need is clearly explained.
- Do not request broad permissions merely to complete onboarding.
- Provide a skippable, resumable tutorial sequence.
- Persist onboarding completion and tutorial progress locally.
- Provide a Help & Tutorials destination where every supported walkthrough can be replayed.
- Include contextual help entry points from Files, Search, Vault, Analysis, Media, Documents, Settings, and permission-denied states.
- Tutorials must describe current behavior and not promise unimplemented capabilities.
- Support English and Amharic content from the first localization release.
- Respect accessibility settings, reduced motion, text scaling, and navigation/back behavior.

### Minimum walkthroughs

1. Welcome and product orientation.
2. Granting storage access safely.
3. Browsing locations and folders.
4. Global search vs current-folder search.
5. File operations and confirmations.
6. App profile and optional app lock.
7. Vault setup, lock/unlock, and recovery warning.
8. Settings and language switching.
9. Media and document readers.
10. Storage Intelligence and safe recommendations.

## 8. Settings Centre

Build a centralized, searchable or clearly grouped settings destination. Settings must use typed preference models and durable local persistence.

### Required groups

- **Appearance:** light/dark/system theme, density where supported, icon pack, display preferences.
- **Language:** system/default, English, Amharic; apply changes consistently and persist selection.
- **Navigation & Home:** dashboard preferences, default landing destination, navigation presentation where supported.
- **Search:** default scope, recent-search retention, metadata filters and history clearing.
- **Files & Storage:** default view/list/grid, sort order, hidden files toggle, thumbnail behavior, scan/index preferences, storage permissions status.
- **Security:** app lock, timeout, biometric convenience where available, security status, Vault entry/settings kept distinct.
- **Notifications:** categories and user-controlled notification preferences; do not introduce promotional notifications by default.
- **Tutorials & Help:** replay onboarding and individual walkthroughs.
- **Privacy & Data:** local data controls, diagnostics/export disclosure, remote processing consent status if future remote features exist.
- **About & Legal:** version/build, licenses, privacy policy, terms, support.

Settings changes must have clear immediate or restart-required behavior. Destructive actions require confirmation and explain their scope.

## 9. Localization and language switching

- Initial supported languages: **English and Amharic**.
- All user-visible strings, accessibility labels, content descriptions, errors, empty states, dialogs, notifications, and tutorial text must be resource-backed; avoid hardcoded UI strings.
- Provide an in-app language selector and persist the explicit choice.
- Support following the system language when the user selects System/Default.
- Apply language changes consistently across the full application, including dialogs and navigation labels.
- Handle process/activity recreation where required by the chosen Android locale strategy.
- Use locale-appropriate date, number, size, and plural formatting.
- Validate Amharic glyph rendering, line height, font fallback, truncation, and mixed-script file names.
- Do not translate user file names, provider names, or file content.
- Future languages must be additive through resource packs; do not build a language architecture tied to only two hard-coded branches.

## 10. Icon packs and visual identity

- Create a centralized icon registry with semantic icon identifiers mapped to vector/drawable assets.
- Provide the default AKI icon pack and a controlled extensibility mechanism for additional bundled packs.
- Icon selection must not rely on arbitrary string names or scattered hardcoded glyphs.
- Icon pack switching is a Settings preference and must update navigation, actions, categories, empty states, and supported illustrations consistently.
- Keep icons visually coherent in stroke weight, optical size, baseline, contrast, and light/dark themes.
- Do not load arbitrary third-party icon APKs or execute external pack code in the initial release.
- Missing icon mappings must fall back safely to the default pack.
- Preserve semantic accessibility labels independently of the visual asset.

## 11. Reusable UI and design system

Build a reusable design system rather than duplicating feature-specific controls.

### Foundation

- Color, typography, spacing, shape, elevation, motion, and icon tokens.
- Light and dark themes with contrast/accessibility checks.
- Responsive breakpoints and adaptive navigation patterns.
- Standard screen scaffold, app bars, navigation surfaces, content containers, and safe insets.
- Standard loading, empty, error, offline, permission-required, and partial-result states.

### Reusable components

- Search field and filter chips.
- File/folder row and grid cards.
- File type/category icon and metadata line.
- Selection toolbar and batch-action menu.
- Storage summary/statistic cards and charts.
- Progress indicators and cancellable operation rows.
- Buttons, icon buttons, switches, checkboxes, radio controls, dropdowns, text fields.
- Toast/snackbar/inline message patterns.
- Confirmation, alert, input, permission rationale, and error dialogs.
- Bottom sheets and contextual menus.
- Profile/avatar header.
- Tutorial step and coach-mark components.
- Reader/media controls and standard action bars.

### Engineering rules

- Components expose stable typed parameters and callbacks.
- Keep business rules out of composables.
- Use previews for meaningful component states.
- Components must support keyboard, screen reader, touch target, font scaling, and theme requirements.
- Avoid over-generalized components with many unrelated Boolean flags.
- Feature modules consume shared components through stable design-system APIs.

## 12. Modal, dialog, and overlay system

Create a consistent overlay system with clear ownership and back behavior.

Supported patterns:
- Alert/confirmation dialog.
- Text/input dialog.
- Permission rationale dialog.
- Destructive-action confirmation.
- Error/retry dialog.
- Bottom sheet for contextual actions and filters.
- Full-screen modal for workflows that require focused interaction.
- Tooltip/coach-mark for onboarding and contextual education.

Requirements:
- One overlay at a time unless an explicitly designed nested flow is required.
- Typed modal state and explicit dismiss/confirm actions.
- Back and outside-tap behavior defined per modal; destructive confirmations must not accidentally commit on dismissal.
- Restore-safe state where a workflow needs restoration.
- Avoid duplicated ad hoc dialog state across screens.
- Never put sensitive Vault content in general-purpose overlay previews or logs.
- Dialog text must state the action, affected items/location, reversibility, and any data movement.

## 13. File management and storage experience

- Preserve SAF/MediaStore and opaque content-URI boundaries.
- Support browsing accessible locations, folder/category drill-down, list/grid, sorting, filtering, metadata, and safe file operations.
- Global search is a dedicated capability; folder search remains scoped.
- Support hidden files/folders as a user-controlled visibility preference where the provider exposes them.
- Add favorites/tags and saved collections only with durable metadata and migration design.
- Batch actions require clear selection count and review of destructive/irreversible operations.
- Large-file and storage recommendations are advisory until the user confirms each operation.
- Do not claim atomic move, undo, recycle-bin, or secure deletion guarantees that the provider/filesystem cannot provide.
- Maintain progress, cancellation, partial-failure reporting, and integrity verification for long-running operations.
- Avoid unbounded file reads and main-thread I/O.

## 14. Media and document workspace

Retain and evolve the existing built-in readers and media foundation:
- Image viewer and gallery.
- PDF reader.
- Text reader.
- Audio/video playback.
- Universal file-open routing.

Enhancements:
- Consistent reader/player chrome and controls.
- Lifecycle-aware playback/rendering and resource release.
- Safe MIME/provider routing; extension is a fallback hint only.
- Streaming and bounded decoding for large files.
- Clear unsupported, malformed, too-large, permission-revoked, and provider-failure states.
- Accessibility and dark/light parity.
- Keep viewer actions read-only by default; editing/export is a separate confirmed workflow.
- Vault files never enter general gallery, recents, external intents, or media sessions.

Format and codec support must be stated only where tested. New processing libraries require API compatibility, license, security, memory, and maintenance review.

## 15. IROKA AI boundary

IROKA AI is a future assistant integration behind explicit provider-neutral contracts. It must not be embedded directly into every screen or allowed to mutate files autonomously.

- Local/on-device first where technically feasible.
- Remote processing is optional, explicit, purpose-specific, revocable, and transparent about data sent and provider.
- Vault data is denied by default at the policy layer.
- Search/indexing/summary requests must use minimized, purpose-specific inputs.
- AI suggestions remain advisory.
- No autonomous delete, move, rename, share, export, or upload.
- Model/provider selection, cost, retention, data residency, and network behavior require separate decisions.
- Offline and unavailable-model states must degrade gracefully.

## 16. File-by-file source reconciliation

**Reconciliation reference:** repository tree at exact SHA `71789921b09533660890cdcf42ca614b9b4fbb1d`. The following dispositions describe the inspected snapshot, not a claim about the older destination `main` source tree.

| Existing source path | Observed responsibility | A0 disposition / planned change |
|---|---|---|
| `app/src/main/java/com/akitech/akifiles/MainActivity.kt` | Activity entry and window setup | P0: keep thin; delegate to composition root; explicit edge-to-edge and insets |
| `app/src/main/java/com/akitech/akifiles/ui/AkiFilesApp.kt` | App composition and app-level state | P0: reduce orchestration concentration; wire typed navigation, global state, settings/profile/onboarding |
| `app/src/main/java/com/akitech/akifiles/ui/AppShell.kt` | Existing shell/navigation surface | P0: evolve to adaptive AppShell with global search, profile/settings entry, typed destination handling |
| `app/src/main/java/com/akitech/akifiles/ui/BackNavigationPolicy.kt` | Back behavior policy | P0: extend/test for typed routes, modal precedence, selection and Vault boundaries |
| `app/src/main/java/com/akitech/akifiles/ui/DashboardDesignSystem.kt` | Existing reusable dashboard UI foundation | P0/P1: evolve into shared tokens/components; avoid feature-only duplication |
| `app/src/main/java/com/akitech/akifiles/ui/theme/Theme.kt` | Theme composition | P0: add robust theme preference and locale-aware resource integration |
| `app/src/main/java/com/akitech/akifiles/ui/theme/Color.kt` | Color definitions | P0: centralize semantic tokens and contrast-tested light/dark palettes |
| `app/src/main/java/com/akitech/akifiles/ui/AnalysisWorkspacePage.kt` | Analysis workspace UI | Retain; integrate common shell/state and preserve accepted scroll repair |
| `app/src/main/java/com/akitech/akifiles/ui/DeviceIntelligencePage.kt` | Device/storage intelligence UI | Retain; use reusable cards/states and bounded/cancellable work |
| `app/src/main/java/com/akitech/akifiles/ui/StorageCategoryFilesPanel.kt` | Category file list | P0/P1: unify with reusable file row/grid, sorting, metadata and scoped navigation |
| `app/src/main/java/com/akitech/akifiles/ui/storage/StorageScreenState.kt` | Storage UI state | P0: review state ownership and restoration; separate transient and persisted preferences |
| `app/src/main/java/com/akitech/akifiles/ui/FileThumbnail.kt` | File thumbnail rendering | P1: standardize fallback, memory/cache policy, Vault exclusion and icon registry |
| `app/src/main/java/com/akitech/akifiles/ui/DestinationBrowserDialog.kt` | Destination picker dialog | P1: migrate to typed reusable modal contract and common UI components |
| `app/src/main/java/com/akitech/akifiles/ui/ImageViewerDialog.kt` | Image viewer | Retain; unify reader shell and lifecycle/accessibility behavior |
| `app/src/main/java/com/akitech/akifiles/ui/MediaPlayerDialog.kt` | Media player UI | Retain; align controls with media session/lifecycle contracts |
| `app/src/main/java/com/akitech/akifiles/ui/PdfReaderDialog.kt` | PDF reader UI | Retain; unify reader shell, state restoration and large-document behavior |
| `app/src/main/java/com/akitech/akifiles/ui/TextReaderDialog.kt` | Text reader UI | Retain; unify reader shell and streaming/large-file behavior |
| `app/src/main/java/com/akitech/akifiles/storage/GlobalFileDiscovery.kt` | File discovery foundation | P0: assess and extend into global search use case/index contract; preserve provider permissions |
| `app/src/main/java/com/akitech/akifiles/storage/StorageLocationRegistry.kt` | Storage location/provider registry | Retain; expose stable permission-aware search/browse contracts |
| `app/src/main/java/com/akitech/akifiles/storage/StorageTreeTraversal.kt` | SAF/provider tree traversal | Retain; test cancellation, permission revocation, unreadable nodes and bounded traversal |
| `app/src/main/java/com/akitech/akifiles/storage/DocumentOperations.kt` | File operations | Retain; ensure staged operations, confirmations, cancellation and partial-failure semantics |
| `app/src/main/java/com/akitech/akifiles/storage/FileOpenRouter.kt` | Universal file opening | Retain; typed destination contract and Vault-deny policy at routing boundary |
| `app/src/main/java/com/akitech/akifiles/analysis/DeviceIntelligenceRepository.kt` | Device intelligence data | Retain; isolate platform queries and test errors/permission states |
| `app/src/main/java/com/akitech/akifiles/media/Media3PlaybackEngine.kt` | Media playback engine | Retain; verify lifecycle, session, focus and supported-format matrix |
| `app/src/main/java/com/akitech/akifiles/media/MediaCapability.kt` | Media capability model | Retain; central tested capability matrix |
| `app/src/main/java/com/akitech/akifiles/media/MediaCoreContracts.kt` | Media contracts | Retain; keep provider-neutral typed boundaries |
| `app/src/main/java/com/akitech/akifiles/media/MusicPlaybackService.kt` | Background music service | Retain; validate Android foreground-service and notification rules |
| `app/src/main/java/com/akitech/akifiles/vault/VaultFileCipher.kt` | Vault cryptography | Security-sensitive; preserve pending threat-model/security review |
| `app/src/main/java/com/akitech/akifiles/vault/VaultKeyProvider.kt` | Vault key abstraction | Security-sensitive; preserve stable contract and key lifecycle tests |
| `app/src/main/java/com/akitech/akifiles/vault/VaultKeyStore.kt` | Keystore-backed key management | Security-sensitive; no redesign without key migration/recovery plan |
| `app/src/main/java/com/akitech/akifiles/vault/VaultStorage.kt` | Encrypted Vault storage | Security-sensitive; enforce isolation and tamper/error handling |
| `app/src/main/java/com/akitech/akifiles/vault/VaultSession.kt` | Vault session state | P0 security boundary; separate from app lock and restore-safe lock semantics |
| `app/src/main/java/com/akitech/akifiles/vault/VaultSecurityPolicy.kt` | Vault security policy | P0 security boundary; centralize default deny rules for search/AI/share/media |
| `app/src/main/java/com/akitech/akifiles/vault/VaultBiometricAuthenticator.kt` | Vault biometric authentication | Retain; explicit credential fallback and key invalidation tests |
| `app/src/main/java/com/akitech/akifiles/intelligence/iroka/IrokaContracts.kt` | IROKA contracts | Retain as provider-neutral boundary; add consent/data classification policy before adapters |
| `app/src/main/AndroidManifest.xml` | Permissions/components/app declaration | P0: least-privilege audit; no speculative permissions or exported components |
| `app/build.gradle.kts` | Android module dependencies/build config | P0: dependency/license inventory; avoid adding libraries without decision |
| `gradle/libs.versions.toml` | Version catalog | Retain; centralize pinned versions and license/security review metadata where appropriate |
| `app/src/androidTest/java/com/akitech/akifiles/ui/AnalysisWorkspaceScrollRegressionTest.kt` | Accepted Analytics/Analysis scroll regression | Preserve; do not reopen accepted crash repair |
| `app/src/androidTest/java/com/akitech/akifiles/vault/VaultSecurityBoundaryTest.kt` | Vault boundary instrumentation tests | Extend for app-lock/Vault independence and excluded surfaces |
| `app/src/androidTest/java/com/akitech/akifiles/vault/VaultStorageTest.kt` | Vault storage instrumentation tests | Extend for process death, tamper, migration and failure states |
| `app/src/test/java/com/akitech/akifiles/ui/BackNavigationPolicyTest.kt` | Back policy unit tests | Extend for nested routes, modal precedence and state restoration |
| `app/src/test/java/com/akitech/akifiles/storage/FileOpenRouterTest.kt` | File-open routing tests | Extend for unknown/mismatched types and Vault-deny behavior |
| `app/src/test/java/com/akitech/akifiles/media/MediaCoreContractsTest.kt` | Media contract tests | Preserve and extend as media features evolve |
| `app/src/test/java/com/akitech/akifiles/media/MediaCapabilityResolverTest.kt` | Media capability resolution tests | Preserve; use tested format/capability matrix |
| `app/src/test/java/com/akitech/akifiles/media/Media3CapabilityPolicyTest.kt` | Media3 capability policy tests | Preserve and extend for device/API compatibility |
| `app/src/test/java/com/akitech/akifiles/vault/VaultSecurityPolicyTest.kt` | Vault policy unit tests | Extend to verify every global surface denies Vault by default |
| `app/src/test/java/com/akitech/akifiles/intelligence/iroka/IrokaContractsTest.kt` | IROKA contract tests | Extend for consent and data-classification policy |
| `app/src/test/java/com/akitech/akifiles/analysis/DeviceIntelligenceRepositoryTest.kt` | Device intelligence tests | Preserve and extend failure/permission behavior |

The source tree also contains the Android build, Gradle wrapper/version catalog, manifest/resources, and additional storage/media/UI test fixtures. They remain in place unless a later exact-SHA reconciliation demonstrates a necessary change.

### Source-level gaps confirmed at the reconciliation snapshot

- Search was primarily current-folder filtering; global discovery existed but was not yet a complete integrated global-search experience.
- Existing welcome state was not a complete first-run tutorial system with replayable walkthroughs.
- Vault authentication/session/key components existed; a full app profile/login/set-password experience was not verified.
- Settings were limited and did not constitute the requested complete Settings Centre.
- AppShell existed but required adaptive layout, global search, profile/settings entry, typed/restorable navigation and explicit inset handling.
- A complete English/Amharic localization and in-app language switching system was not verified.
- A centralized icon-pack registry/selector was not verified.
- Multiple dialogs existed, but a unified typed modal/dialog/bottom-sheet system was not verified.
- The Analytics scroll crash repair is accepted and remains closed; APK update/signing behavior is a separate issue and must not be conflated with that repair.

## 17. Proposed modular architecture

Begin with a buildable modular boundary and extract modules when there is a real dependency or ownership benefit. Do not create empty modules.

| Boundary | Responsibility |
|---|---|
| `:app` | Activity, composition root, AppShell wiring, app lifecycle |
| `:core:common` | Result/error primitives, dispatchers, shared types |
| `:core:designsystem` | Tokens, theme, icon registry, reusable UI, modal framework |
| `:core:navigation` | Typed destinations, route contracts, navigation state |
| `:core:datastore` | Durable preferences, language/theme/onboarding/profile settings |
| `:core:database` | Room entities, DAOs, migrations for indexes/metadata |
| `:core:storage` | SAF/MediaStore/provider contracts and adapters |
| `:core:security` | App lock primitives and shared security utilities; Vault key boundary remains isolated |
| `:domain` | Use cases, entities, repository interfaces and policy rules |
| `:data` | Repository implementations, persistence mappings, provider adapters |
| Feature boundaries | Home, files, search, profile, settings, onboarding/help, Vault, analysis, media, documents |

Keep domain rules independent of Compose, Android UI, Room, and vendor SDKs. Presentation consumes domain contracts; data/platform layers implement them. DI and module extraction should follow tested dependencies rather than speculative architecture.

## 18. Priorities and dependency sequence

### P0 — required product foundation

| ID | Scope | Depends on | Exit evidence |
|---|---|---|---|
| P0-A | App composition, AppShell, typed/restorable navigation, edge-to-edge/insets, design tokens | Current app foundation | Navigation/state restoration and inset UI tests; accessibility/theme checks |
| P0-B | Durable preferences/state: language, theme, onboarding, profile, search preferences | P0-A | DataStore/Room migration and process-recreation tests |
| P0-C | Local profile, optional app lock/password, separate Vault auth/session | P0-A, P0-B; security review | Credential lifecycle tests; app-lock/Vault isolation tests; failure/recovery states |
| P0-D | Global search and scoped search distinction | P0-A, storage/provider contracts | Search correctness, filters, cancellation, permission/revocation tests |
| P0-E | First-run onboarding, replayable tutorials, English/Amharic localization, Settings Centre | P0-A, P0-B | First-run/replay/process restore; locale switch and full-string audit |

P0 dependency order: **P0-A → P0-B → (P0-C and P0-D) → P0-E**, with Vault security review as a hard prerequisite for any Vault authentication/key lifecycle change. P0-C and P0-D may proceed independently only after their shared foundations are stable.

### P1 — quality and capability expansion

| ID | Scope | Depends on | Exit evidence |
|---|---|---|---|
| P1-A | Reusable UI library, modal/dialog/bottom-sheet system, icon registry/packs, adaptive layouts | P0-A and shared design tokens | Component previews/tests; modal/back tests; icon fallback/theme tests |
| P1-B | Favorites, tags, hidden files/folders, dual-pane where useful, batch rename, archive/duplicate discovery | P0-D and storage operation contracts | Provider, safety, migration and batch failure tests |
| P1-C | Media Centre/document workspace improvements | P0-A, existing reader/media contracts | Format/codec matrix; lifecycle, large-file, accessibility tests |
| P1-D | IROKA integrations, sharing and storage recommendations | Consent/security contracts, Vault exclusion | Policy tests, no autonomous mutations, consent and data-flow evidence |

### Explicit exclusions from this freeze

- No mandatory account or remote identity provider.
- No backend, cloud-sync vendor, cloud storage provider, telemetry vendor, billing provider, or AI model vendor selection.
- No third-party icon APK loading.
- No automatic AI file mutations.
- No Vault recovery-key redesign or cryptographic migration without a separate security decision.
- No claim of universal codec/format support, OCR quality, PDF editing, or archive coverage without selected libraries and tests.
- No changes to production data, signing, release, or deployment behavior.

## 19. Acceptance criteria and exact-SHA gates

A feature is not complete because a screen exists or the project compiles. Each gate must record the exact tested commit SHA and evidence.

### Gate A — AppShell and navigation

- All defined destinations resolve to typed routes.
- Back behavior is deterministic for nested routes, modal overlays, selection mode, readers and Vault.
- State restoration works after configuration change and process recreation for supported destinations.
- Edge-to-edge layout respects status/navigation bars, display cutouts and IME insets without double padding.
- Compact and expanded layouts remain usable.
- Accessibility semantics, keyboard focus and touch targets are verified.

### Gate B — Preferences, profile and onboarding

- Language/theme/onboarding/profile preferences persist.
- First-run tutorial appears only when appropriate and can be skipped/resumed/replayed.
- Local profile and app experience work offline with no account registration.
- App lock is optional, correctly throttled, and does not claim to encrypt ordinary files.
- No password or secret is logged or stored in plaintext.

### Gate C — Vault isolation

- App unlock never implies Vault unlock.
- Vault lock/timeout/process death invalidates the Vault session.
- Global search, gallery, recents, thumbnails, sharing, media sessions, cloud and IROKA deny Vault content by default.
- Key invalidation, tampering, wrong key, truncated ciphertext, migration and recovery-loss states are tested.
- Independent security review is required before release.

### Gate D — Search and storage

- Global search and current-folder search are distinct and accurately labeled.
- Search respects SAF/MediaStore grants and handles revocation/provider failure.
- Filters, sort, cancellation, partial results and empty states work.
- Large files and large result sets do not cause unbounded memory or main-thread work.

### Gate E — Settings, localization and UI system

- Every visible string is resource-backed.
- English and Amharic can be selected in-app and apply across all screens/dialogs.
- Date/number/plural formatting and Amharic rendering are verified.
- Theme/icon-pack settings persist and safely fall back.
- Modal state, dismissal, confirmation and back behavior are tested.
- Components support accessibility and adaptive layouts.

### Evidence package required for each implementation gate

1. Repository, branch, exact commit SHA and changed-file list.
2. Direct workflow URL, run ID, exact SHA and final state for every workflow used.
3. Build variant and JDK/Gradle/Android SDK versions.
4. Unit, instrumentation, UI and security test results relevant to the gate.
5. Artifact identity/checksum where an artifact is produced.
6. Device/API matrix and manual acceptance notes where physical-device behavior is required.
7. Known limitations, migration impact, residual risks and readiness decision.
8. No duplicate workflow runs; run only required dependent gates and stop at the first failure.

## 20. A0 freeze record and change control

**A0 status: APPROVED AND FROZEN.**

Frozen decisions:
- AKI FILES remains a native Android, Kotlin/Compose application.
- A coherent adaptive AppShell is the organizing product structure.
- Global search is separate from current-folder search.
- Local profile and offline use do not require registration.
- Optional application lock/password is separate from Vault authentication and encryption.
- First-run onboarding and replayable tutorials are required.
- Settings Centre, in-app English/Amharic switching, icon registry/packs, reusable UI, and a unified modal/dialog system are in scope.
- Vault content remains excluded from general indexing, sharing, AI and media surfaces by default.
- IROKA AI remains behind explicit consent and provider-neutral security boundaries.
- P0/P1 sequencing and exact-SHA evidence gates in this document are the implementation planning baseline.

Changes affecting identity/security, app-lock/Vault separation, remote data flows, permissions, storage behavior, module boundaries, localization scope, or acceptance gates require a dated decision record and impact assessment before implementation.

**Immediate next phase:** prepare the implementation-ready file-by-file change plan against the exact active implementation branch/SHA, reconcile any drift from this A0 snapshot, and execute only after separate implementation authorization. This A0 approval authorizes saving this specification to `main`; it does not itself authorize implementation or workflow execution.
