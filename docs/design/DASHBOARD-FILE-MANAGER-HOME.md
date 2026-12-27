# AKI FILES — Dashboard Redesign Specification

**Scope:** Visual and information-architecture redesign of the home Dashboard  
**Target:** Android phones, including SM-A165F / Android 17  
**Branch:** `feat/modular-vault-and-complete-i18n`  
**PR:** #21 (draft; do not merge)

## Product direction

The Dashboard is a file-manager launchpad, not an analytics/reporting page. Follow the owner's wireframe and the information density of a polished professional file manager: strong visual hierarchy, compact actionable cards, minimal copy, no redundant explanatory paragraphs, and fast access to storage and file categories.

## Page composition

### 1. Compact 3D header
- A clean app bar with AKI FILES brand mark, restrained 3D logo/illustration, and a small profile/settings or overflow action.
- Keep title and controls aligned to safe areas and status/navigation bars.
- Avoid oversized hero text or a tall welcome paragraph.
- Illustration should be lightweight, locally bundled/vector or Compose-drawn; no remote image dependency and no large raster asset on every recomposition.

### 2. Storage devices section
- Section title: **Storage devices** (localized in Amharic and English).
- A compact horizontal row/carousel of device cards, each with a distinct 3D abstract storage illustration or lightweight vector icon.
- Cards represent only discovered/real storage locations: Internal storage, SD card when present, USB/removable storage when discovered, and other supported mounted locations.
- Each card shows a short localized name, used/free or total capacity only when accurately available, and a clear mounted/permission state.
- Tap opens the exact storage location through existing DashboardStorageNavigationPolicy and permission flow. Never fabricate capacity or imply unavailable devices are mounted.
- Support horizontal scrolling on narrow phones; no clipped cards.

### 3. File category grid
Use a responsive 4-column grid on the target phone where width permits; adapt to 3/2 columns at larger font scales or narrower windows. Compact square/near-square cards, clear category icon/illustration, concise localized label, and optional small count only when the count is reliable and already available without a costly full scan.

Rows and order:
- Row 1: Downloads, Analysis, Images, Audio
- Row 2: Videos, Documents, Apps / APKs, New files
- Row 3: Cloud, Remote, Network, Recycle bin

Behavior:
- Downloads opens the Downloads location/folder.
- Analysis opens the existing Analysis workspace, not the old dense statistics page.
- Images, Audio, Videos and Documents open their corresponding filtered file lists.
- Apps / APKs opens the app/package file category (do not imply installed-app management unless supported).
- New files opens a recency-sorted list.
- Cloud, Remote and Network are explicitly marked unavailable/not configured until actual provider/connection support exists. They must not launch fake empty pages or imply successful connectivity.
- Recycle bin opens a real recoverable-deletion area only if implemented. Until then, label as unavailable/coming later and do not claim deleted files can be restored.
- Use the existing navigation destinations/actions or introduce tested category routes. Avoid parallel duplicate navigation logic.

### 4. Footer/status
- Keep the existing compact navigation/footer treatment.
- Show only useful state (e.g. storage permission needed, scan updating, or no external storage); no repeated marketing copy or long descriptions.
- Ensure bottom content scrolls above system navigation and app chrome.

## Visual language

- Professional, premium file-manager style; dark-first AKI visual identity consistent with current app shell.
- Restrained depth, gradients, shadows and layered 3D-style illustrations; avoid excessive neon, glass panels, thick borders and oversized cards.
- Distinct category pictograms and storage-device illustrations with consistent perspective/material language.
- Card labels readable at normal and enlarged font scales; Amharic labels must fit without clipping.
- Support light/dark theme if already provided by the app design system.
- Respect reduced motion and low-power devices; animations are subtle and optional.

## Data and performance rules

- Reuse discovered `StorageLocation` and current storage statistics; do not introduce duplicate storage scanners.
- Avoid a full recursive scan on every dashboard recomposition. Use existing refresh lifecycle and cache the last completed scan.
- Counts and capacity values must be real, clearly scoped and freshness-aware. Omit a count rather than show a misleading zero.
- Use stable keys and lazy layouts for category/device cards.
- No blocking main-thread filesystem operations.
- Keep existing open-file routing, thumbnail behavior, and image-viewer regression protections unchanged.

## Localization

Every Dashboard-owned title, category label, state, accessibility description, permission hint and error must resolve from the centralized English/Amharic catalog. Amharic must be a first-class complete experience; no mixed-language dashboard.

## Acceptance tests

1. Unit tests for category-to-route mapping and unsupported category state.
2. UI tests for storage cards, category cards, click navigation and permission-required state.
3. Screenshot tests or deterministic UI assertions for Amharic and English, including large font scale and narrow width.
4. Verify 4-column layout on target device width with no clipped card labels; verify adaptive layout at accessibility font scale.
5. Verify no fake counts/capacity and no misleading Cloud/Remote/Network/Recycle-bin actions.
6. Verify storage access permission flow still works and each real storage card opens the correct root.
7. Verify Dashboard refresh does not trigger repeated full scans during recomposition.
8. Physical acceptance on SM-A165F / Android 17 after exact-SHA CI.

## Explicit exclusions

- Do not add charts, device-memory panels, long descriptive paragraphs, recent-file lists or duplicated quick-access sections to the Dashboard.
- Detailed storage/device analysis remains in the Analysis workspace.
- Do not implement cloud/remote/network integrations or recycle-bin deletion semantics as visual placeholders.
- Do not change the accepted onboarding pages or existing navigation shell as part of this dashboard slice.
- Keep PR #21 draft and all release/merge actions blocked pending test and physical-device acceptance.
