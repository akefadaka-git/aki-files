# AKI FILES — Universal Workspace Expansion

**Status:** Authorized implementation program  
**Owner:** Aki Tech PLC  
**Repository:** `akefadaka-git/aki-files`  
**Platform:** Native Android / Kotlin / Jetpack Compose  
**Language baseline:** Amharic-first, English selectable  
**Implementation branch:** `feat/universal-workspace-expansion`  
**Predecessor candidate:** `d7338b7d43829821883137c92aa468d36992c3cc`

## 1. Authorization and delivery rule

This document converts the user's 2026-12-26 instruction into an implementation program. It expands the earlier dashboard-only scope. Work is delivered as small, independently reviewable vertical slices. Each slice must compile, have relevant automated coverage, preserve the accepted behavior of existing features, and be physically checked on the Samsung Galaxy A16 (SM-A165F) before it is called device-accepted.

No merge, production release, or deployment is included in this authorization. Do not weaken existing permissions, SAF URI-grant boundaries, local-first behavior, Vault isolation, encryption, biometric/session rules, or cancellation-safe storage/thumbnail lifecycle.

## 2. Product outcome

Deliver one coherent, futuristic, abstract-but-usable AKI FILES workspace. The experience must be dynamic in behavior, state, content, permissions, and capability—not merely animated. Every visible action must be functional or explicitly shown as unavailable; no decorative controls that pretend to work.

### Global shell and design system
- Modular responsive header, adaptive sidebar/navigation rail/bottom navigation, contextual footer/action region, modal/dialog host, global search, profile/settings entry, breadcrumbs, notifications and selection/action states.
- One tokenized light/dark visual system with motion, typography, spacing, elevation, iconography, accessible contrast, reduced-motion support and scalable layouts.
- Reusable cards, metric panels, charts, empty/loading/error/permission states, menus, sheets, toolbars, file rows/grids, progress and confirmation components.
- Layout and navigation adapt to compact/expanded windows, orientation, keyboard, font scale and accessibility services.

### Localization
- Amharic is the default and first-class language; English is selectable and persisted.
- Centralized resource-based strings and locale-aware formatting; no scattered language conditionals for page copy.
- Translate navigation, header/sidebar/footer, dialogs, onboarding, dashboard, storage, analysis, Vault, file share, settings, help, about, media and document workflows.
- Correct Amharic typography/font fallback, text direction/layout behavior, dates, numbers, sizes, pluralization and accessibility labels.
- User-requested terminology: use **ካዝና** for the Vault label.

### Feature workspaces
1. **Dashboard:** configurable widgets, storage and device KPIs, recent files, favorites, activity, shortcuts, alerts and actionable insights. Widgets can be rearranged/hidden/configured; metrics must identify source, freshness and coverage.
2. **Storage:** adaptive location browser; internal/removable/SAF/cloud/network locations only when genuinely supported; folders, categories, search, sort/group/filter, multi-select, safe copy/move/rename/delete, details, favorites, transfer progress and capability-aware actions.
3. **Analysis:** device intelligence, storage scans, category distribution, large/duplicate candidates, file age/type trends, folder/file drill-down, permission/coverage disclosure, refresh and exportable reports. No fabricated metrics or claims of full-device visibility when access is partial.
4. **Vault (ካዝና):** encrypted private storage, biometric/device-credential gate, explicit lock/session lifecycle, import/export/delete confirmation, migration and recovery states. Vault data remains excluded from public indexes, thumbnails, recents, share targets and AI processing by default.
5. **File Share:** explicit user-selected items and recipients/targets, clear permission and destination review, progress/cancel/result, safe handoff and no silent uploads.
6. **Settings:** persisted language/theme/layout, file handling, privacy, security, storage permissions, media/document defaults, accessibility, diagnostics and reset controls with confirmation.
7. **Help:** searchable, localized, contextual guides and replayable tutorials; guidance must match actual app capabilities.
8. **About:** product identity, version/build, developer attribution, privacy, open-source licenses and support links.
9. **Media workspace/player:** one shared local-first engine for images, GIF/animated images, video and audio; queues/playlists/background audio, MediaSession controls, subtitles/tracks, speed, seek, zoom/pan, slideshow and settings only where decoder/device capability is verified. Integrated AKI FILES and future standalone packaging share one engine. Vault handoff is explicit and isolated.
10. **Document workspace:** capability-based readers/editors for PDF, plain text, RTF, Word, Excel and PowerPoint. Include navigation, search, selection, annotations/comments where supported, safe editing, save-as/export and original-preservation/backup semantics. Publisher and Access are separate compatibility tracks: initially identify/preview metadata and use Android Open With or a verified conversion route; do not claim native full-fidelity editing without a licensed/technically suitable engine. Unknown or unsupported formats use a safe Open With fallback.

## 3. Architecture direction

- Preserve native Kotlin + Compose + Material 3; feature-oriented MVVM/UDF, domain contracts, repositories and explicit platform adapters.
- Extract real reusable boundaries incrementally: app shell/navigation, design system, localization, storage, security/Vault, analysis, sharing, media, documents and settings. Do not create empty modules just to satisfy a diagram; introduce a module when a working feature and its tests can move together.
- Keep file access behind MediaStore/Storage Access Framework/content-URI contracts. Never assume filesystem paths.
- Stream large files; bound memory, parsing, thumbnailing and rendering. Long work exposes progress and cancellation.
- Document engines are isolated behind format/capability adapters. Menus are generated from detected format + actual engine/device capabilities.
- IROKA/AI is optional, consent-gated, provider-neutral and must not receive private/Vault content by default.
- Use typed navigation and lifecycle-aware state; prevent stale async results and duplicate actions.
- Keep targetSdk 36 and minSdk 28 unless a separately evidenced platform requirement is approved.

## 4. Security, privacy and integrity acceptance

- Least privilege; request permissions only at the point of need and explain scope.
- No silent file mutation, deletion, overwrite, export, upload or sharing. Preserve originals by default.
- Vault encryption and key handling remain separate from app sign-in/preferences; use Android Keystore and authenticated encryption; fail closed on authentication/key errors.
- Vault content is excluded from public indexes, caches, thumbnails, recents, notifications, external intents and background analysis unless a narrowly scoped, explicit authorized handoff is active.
- Validate MIME/content signatures where feasible; do not trust filename extensions alone. Bound file sizes, decompression ratios, parser depth and rendering dimensions. Handle malformed documents safely.
- No sensitive content in logs, analytics, crash metadata or AI prompts. Local-first functionality remains offline-capable.
- Every unsupported permission, provider, codec or format is represented honestly; no false success state.

## 5. Delivery phases and gates

| Phase | Scope | Exit evidence |
|---|---|---|
| P0 | Localization foundation, design tokens, reusable shell/header/sidebar/modal and typed navigation | Amharic/English UI tests, accessibility/layout checks, exact-SHA build |
| P1 | Dynamic dashboard widgets and storage workspace/components | State, persistence, safe-operation and navigation tests |
| P2 | Analysis and advanced device/storage intelligence | Coverage/freshness correctness, permission-denial and large-scan tests |
| P3 | Vault workspace/components and security hardening | Threat-model review, crypto/session/lock tests, leakage regression tests |
| P4 | File Share, Settings, Help and About | Consent, permission, persistence, localization and navigation tests |
| P5 | Advanced media player and shared media core | Format/capability matrix, lifecycle/background playback, device tests |
| P6 | Document reader/editor framework and supported format engines | Per-format read/write fixtures, corruption/large-file/security tests |
| P7 | Publisher/Access compatibility evaluation, performance/accessibility polish | Verified compatibility matrix; unsupported behavior clearly disclosed |

A phase is not complete merely because its screen exists. It must have working state and actions, localized copy, loading/empty/error/permission states, accessibility semantics, automated tests, exact-SHA CI evidence and physical-device acceptance for the changed workflows.

## 6. Device and repository constraints

- Physical acceptance device: Samsung Galaxy A16 4G, model SM-A165F, Android 17 / API 37.
- Preserve the accepted storage navigation and lifecycle protections from the current candidate chain.
- Existing PR #18 is the folder/thumbnail lifecycle protection candidate; PR #19 is the Amharic Vault terminology candidate. Both remain separate review items; this expansion is stacked after their source head and does not imply either is merged.
- Inspect active/queued workflow state before any CI trigger. Do not duplicate successful jobs or rerun full workflows; retry only a specifically failed job when required.
- Report exact source SHA, run/job IDs, test totals, artifacts and APK checksum. Do not claim physical acceptance without user/device evidence.
- No merge, release, production deployment, or production data operation.

## 7. Completion standard

“10/10” is treated as a quality target, not a factual score. Completion is measured against the acceptance gates above: functional correctness, security/privacy, accessibility, performance, visual consistency, localization completeness, capability honesty and device evidence. Any unresolved limitation is documented rather than hidden.
