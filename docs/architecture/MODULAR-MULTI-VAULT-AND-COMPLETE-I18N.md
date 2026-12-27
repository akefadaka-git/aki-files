# AKI FILES — Complete Localization and Modular Multi-Vault Specification

**Status:** Authorized implementation scope; design and source audit in progress  
**Repository:** `akefadaka-git/aki-files`  
**Base:** PR #20 head `4a4c6640dbfd1fa197229d9a3e7ff7420e207bd3`  
**Implementation branch:** `feat/modular-vault-and-complete-i18n`  
**Device acceptance target:** Samsung SM-A165F, Android 17 / API 37  
**Release state:** No merge, release or deployment authorized

## 1. Owner direction

The owner has identified that Amharic currently appears primarily in onboarding and navigation, while feature pages remain English. The owner requests a complete English/Amharic localization audit and correction before continuing final acceptance, and an enhanced Vault (Amharic name: **ካዝና**) with a real 3D interface, digital access-code experience, multiple independently managed vaults and modular pages.

This scope is additive to the existing AKI FILES workspace. Preserve accepted onboarding behavior, current navigation, file opening, thumbnail lifecycle and all existing encrypted data.

## 2. Localization: application-wide audit and correction

### Required coverage
Audit and localize every user-visible string and accessibility label in:
- Welcome/tutorial and language selector
- App shell, dashboard, navigation drawer, navigation rail/bottom bar, footer, breadcrumbs and notifications
- Storage home, locations, categories, file/folder lists, sort/group/filter menus, search, selection/action bars, file operations and properties
- Analysis workspace, device intelligence, RAM/system metrics, storage intelligence, scopes, charts, drill-downs, reports and permission/coverage states
- Vault welcome, dashboard, vault collection, vault details, authentication, digital keypad, contents, file/folder actions, security and confirmation dialogs
- File Share, recipient/target selection, permission prompts, progress and result states
- Settings, Help, About, media viewer/player, document viewers and all dialogs, menus, toasts, errors, empty/loading/unsupported states

### Engineering contract
- Amharic is the default first-class language; English remains fully supported and selectable.
- Persist language selection and apply it immediately to all active feature screens.
- Use centralized typed string resources/catalogs with named formatting arguments and plural handling. Avoid page-local hard-coded strings and scattered language ternaries.
- Use locale-aware number/date/size formatting; do not translate filenames, paths, MIME types, user-entered names or code values.
- Provide Amharic font fallback and verify glyph coverage, wrapping, dynamic type, right-to-left-safe layout behavior, talkback labels and narrow-screen layouts.
- Add automated catalog completeness checks so a new user-visible string cannot silently ship in only one language.
- Test both languages on every major route, including dialogs, errors, empty states and accessibility descriptions.

### Acceptance
A full Amharic pass and a full English pass must show no accidental mixed-language UI, missing keys, placeholder keys, clipped labels or untranslated app-owned copy. User content and technical identifiers may remain unchanged.

## 3. Modular Vault information architecture

The Vault must be a complete feature workspace, not a single dashboard card. All user-facing Vault copy must be available in Amharic and English.

### Pages / modules
1. **Welcome** — Vault identity, security model, short explanation, language entry and continue/login action.
2. **Dashboard** — vault count, locked/unlocked status, recent vault activity without exposing private filenames, security notices and create-vault action.
3. **Vault collection/list** — list/grid layouts, search, sort, filters, visible/hidden grouping and create action.
4. **Create vault** — name, optional description/icon/accent, security setup, confirmation and safe creation result.
5. **Vault details** — name, state, item/folder counts, encrypted storage usage, last-opened metadata and available actions.
6. **Vault open/authentication** — 3D vault door, illuminated digital keypad/access-code presentation, lock animation, biometric/device-credential prompt and explicit failure/locked states.
7. **Vault contents** — private file/folder browser, breadcrumbs, list/grid modes, create folder, import, export, rename, move, delete, item details and empty/loading/error states.
8. **Vault settings** — auto-lock, lock-now, language inheritance, visibility, security status and vault-specific preferences.
9. **Login / unlock** — authentication entry and rate-limited failure feedback; no plaintext credential persistence.
10. **Change security** — re-authenticate before changing the optional access policy; invalidate sessions and re-wrap/re-key only through a verified atomic process.
11. **Rename / edit** — update metadata without re-encrypting file content unless the cryptographic format requires it.
12. **Hide / show** — hide a vault from ordinary collection views and provide a deliberate hidden-vault reveal flow. Hiding is discoverability/UI behavior, not encryption or access control.
13. **Delete vault** — explicit identity confirmation, re-authentication, clear irreversible-data warning and safe deletion/recovery semantics. Never silently delete a vault or its key.
14. **Security/activity page** — lock state, authentication status, key availability and privacy-safe local activity; never log file names or plaintext secrets.

## 4. 3D and digital access interface

- Create a genuine Compose 3D-style vault door using layered surfaces, perspective/rotation, depth, lighting, metallic materials, bolt ring and a tactile digital keypad. Use a custom rendering surface only if it provides a measurable visual/interaction benefit.
- Respect reduced-motion and low-power settings; animation must not block access or expose sensitive data.
- The digital code UI is an interaction layer, not a substitute for cryptographic authentication.
- The existing Android BiometricPrompt/device-credential and Android Keystore authorization boundary remains mandatory for key use. Any optional vault-specific PIN/passcode is a secondary application gate and must be stored only as a salted, memory-hard verifier with rate limiting; it must never be stored plaintext or used to bypass Keystore authentication.
- Never imply that a decorative keypad or client-side state alone protects encrypted data.

## 5. Multi-vault data and security architecture

The current implementation has one app-private `aki-vault` directory and one Android Keystore master-key alias. Multi-vault must not be implemented by merely adding multiple names over the same unscoped store.

Required target model:
- Stable random vault UUIDs; user names are mutable metadata, never cryptographic identifiers.
- Per-vault storage namespace and cryptographic isolation. Prefer unique non-exportable per-vault Keystore key aliases or independently generated per-vault data-encryption keys wrapped by a hardware-backed/authentication-bound Keystore key. Select only after checking Android Keystore alias constraints, device compatibility and recovery behavior.
- Authenticated encryption binds vault UUID, item UUID and format/version as associated data. Version the envelope and preserve compatibility with existing item format.
- Encrypt private metadata (including names/descriptions where feasible); do not expose vault names or contents in public file indexes, recents, thumbnails, search, notifications, share sheets, logs or AI prompts.
- Vault session is scoped to a vault; lock on background/stop, timeout, explicit lock, account/security changes and key/authentication errors. Do not let unlocking one vault implicitly unlock another unless an explicitly reviewed policy permits it.
- Atomic writes and journaled migration/deletion. Interrupted create/import/rename/delete/re-key operations must recover without losing the only valid encrypted copy.
- Hide/show changes only collection visibility and must not change ciphertext, keys or authentication requirements.
- Rename/edit must be atomic and preserve data. Delete must not remove a key before verified ciphertext disposition and confirmed user intent.
- Existing single-vault data must remain readable. Provide an explicit, resumable migration into a default vault (e.g. “Personal”) and verify every migrated item before removing any legacy representation or key. Never auto-delete the legacy source after an incomplete migration.
- No network/cloud sync is implied. Keep local-first/offline behavior.

## 6. Migration and compatibility gates

1. Inventory existing vault format, key aliases, authentication validity, file cipher/AAD, migration journal, session lifecycle and all callers/tests.
2. Write threat model and format/key-version proposal before changing crypto or persistent storage.
3. Add isolated domain/repository contracts and fake-backed tests before wiring Compose pages.
4. Implement multi-vault storage as a new versioned layer while retaining a tested legacy reader.
5. Test interrupted writes, process death, key invalidation, device credential changes, biometric enrollment changes, authentication cancellation, corrupt ciphertext, missing key, low storage, duplicate names/IDs and concurrent operations.
6. Verify that a failure never creates a replacement key over existing encrypted data.
7. Run leakage tests proving locked/hidden vault content does not appear in screenshots, recents, logs, thumbnails, indexing, sharing or analysis.
8. Physical-device test on SM-A165F / Android 17 before accepting the Vault.

## 7. Delivery slices

| Slice | Deliverable | Exit gate |
|---|---|---|
| I18N-A | Exhaustive UI string inventory and catalog coverage test | Every route/string source classified |
| I18N-B | Central resource migration for shell, dashboard and storage | English/Amharic automated and device checks |
| I18N-C | Analysis, share, settings, help, about, dialogs/errors | No accidental mixed-language UI |
| VAULT-A | Existing vault security/data-flow audit and threat model | Security design approved internally; no crypto edits yet |
| VAULT-B | Multi-vault domain/repository and isolated persistence | Unit/instrumentation tests; legacy data preserved |
| VAULT-C | Collection, create, details, rename/edit, hide/show/delete | State/action tests and recovery semantics |
| VAULT-D | 3D door, digital keypad and authenticated open/login | Real Keystore/biometric/device credential verification |
| VAULT-E | Contents browser, folders/files and vault settings | Import/export/CRUD/lock/leakage tests |
| DEVICE | Integrated APK and physical acceptance | Exact-SHA CI plus SM-A165F evidence |

Each slice remains independently reviewable. Do not claim full localization, multi-vault functionality or security completion until its acceptance gates pass.

## 8. Non-negotiable boundaries

- Do not merge PR #18, #19, #20 or this branch as part of this task.
- Do not release or deploy.
- Do not remove or overwrite existing vault data or keys.
- Do not weaken Android Keystore, BiometricPrompt, FLAG_SECURE, session locking or encryption verification.
- Do not use paid CI/services; use free GitHub-native workflows.
- Preserve the accepted four-page onboarding and current navigation behavior.
- Report exact commit SHA, run ID, tests, APK artifact/checksum, blockers and physical acceptance separately.
