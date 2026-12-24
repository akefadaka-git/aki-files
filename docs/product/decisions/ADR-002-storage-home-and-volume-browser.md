# ADR-002 — Storage Home and Whole-Volume File Browser

**Status:** Accepted for implementation on `consolidated/aki-files`  
**Date:** 2026-12-19  
**Decision owner:** Product owner  
**Scope:** Core file manager; supersedes any UI interpretation that makes one user-selected folder the app's primary or only browsing surface.

## Context

The current welcome experience asks the user to choose one folder. That is not an acceptable primary information architecture for AKI FILES. The product is a general-purpose Android file manager comparable in workflow to Windows File Explorer and Google Files: users must see available storage locations, navigate their directory trees, and manage files throughout accessible locations.

A single selected directory may remain a SAF-granted location or shortcut, but it must never be represented as the whole device or be the only route into file management.

## Decision

### 1. Storage Home is the default file-management landing screen

On launch, show a storage dashboard with every discoverable and usable storage volume/location, including as available on the device:

- Internal shared storage.
- Removable SD card(s).
- USB/OTG storage.
- Other mounted shared-storage volumes exposed by Android.
- User-granted SAF locations and network/cloud document providers as separate locations, not mislabelled as physical drives.

For each volume, show a human-readable name, volume type, availability/mount state, and capacity/used/free values when the platform/provider exposes reliable values. Do not fabricate capacity for SAF providers.

### 2. Volume browser

Opening a volume enters a root-level browser for that volume's accessible shared files. It must not begin at an arbitrary remembered subfolder. Provide:

- Mixed file-and-folder listing.
- Directory navigation, back/up, and clickable breadcrumb path.
- List, grid, and details layouts.
- Sort by name, type, size, modified date; ascending/descending.
- Filter by all, folders, files, images, video, audio, documents, archives.
- Search scoped to current folder, with a clearly labelled option for searching all accessible locations.
- Multi-select and contextual actions.
- Empty, loading, permission-required, disconnected, revoked, and provider-error states.

### 3. Whole-accessible-storage discovery

Provide global views for recent files, images, videos, audio, documents, downloads, large files, and search across all indexed/accessible locations. Use MediaStore for indexed shared media and SAF/document-provider traversal where user grants permit it. Indexing must be cancellable, incremental, bounded, and transparent; never claim a global search covers inaccessible/protected locations.

### 4. File-management operations

Core operations must work on items in any supported accessible volume/location, not only one selected folder:

- Open/preview and properties.
- Create folder and supported file creation.
- Copy, move, rename, share, and delete.
- Trash/recycle and restore where the source/provider supports a recoverable app-managed flow.
- Multi-select and batch operations.
- Conflict handling for duplicate names, unsupported operations, partial copies, low space, disconnects, and permission loss.

Copy/move must verify destination completion before deleting a source. Destructive actions require explicit confirmation and must not silently overwrite. Preserve URI/provider semantics; never assume a content URI has a filesystem path.

### 5. Android permission and storage model

Use Android's supported storage APIs rather than bypasses:

- MediaStore for indexed shared media and media collections.
- Storage Access Framework for user-selected directories, documents, removable storage roots, and providers.
- Persist URI grants where offered and verify them before use.
- Discover mounted storage volumes through supported Android APIs and correlate them with SAF grants where possible.
- Request broad file-management access only if a concrete supported product need and Play policy eligibility justify it; it is not a substitute for SAF or a guarantee of unrestricted access.

Show protected or inaccessible areas honestly. Android scoped storage and provider permissions can prevent access to Android/data, Android/obb, app-private directories, and other restricted locations. Do not promise access or expose a fake empty listing for a protected area. Explain the restriction and offer the permitted route where one exists.

### 6. UX requirements

- The first screen after onboarding is Storage Home, not a single-folder chooser.
- A first-run permission or storage setup step may explain access and request needed grants, but must return to Storage Home and show all known locations.
- A granted folder is displayed as an additional location/shortcut with its own label and path; it does not replace the volume list.
- The navigation model must make it obvious which volume/provider and directory the user is browsing.
- No folder-only empty-state copy may imply that choosing one directory completes storage setup.

## Acceptance criteria

1. Fresh install displays Storage Home and enumerates all storage volumes/locations discoverable on the test device.
2. Internal shared storage opens at its accessible root and displays both folders and files.
3. User can navigate at least three nested directory levels and return using back/up and breadcrumbs.
4. Removable SD and USB/OTG volumes are listed when present; after SAF authorization, root browsing and URI permission persistence survive app restart. Disconnection/reconnection is handled without crash or data loss.
5. A user-granted SAF directory appears as an additional location and does not hide internal/removable storage entries.
6. Global categories/search return items from multiple accessible locations and clearly communicate scope/limitations.
7. Copy, move, rename, delete/trash/restore, and multi-select operations are tested across directories and, where available, across volumes/providers.
8. Permission revocation, unavailable volumes, duplicate names, partial failure, low storage, cancellation, and provider errors have explicit tested outcomes.
9. No test or UI claims unrestricted access to protected Android/app-private locations.
10. CI includes unit tests for volume discovery/navigation/operation policy and emulator/device instrumentation for real Android storage behavior. Evidence must be tied to an exact commit SHA.

## Delivery consequence

The existing folder-picker-first experience is not accepted as completion of the core file manager. Rework the primary navigation and storage repository around a volume/location registry and root browser before treating A3.4 or physical-device acceptance as product acceptance. Keep PRs draft and do not merge to main until these requirements and all existing security/CI gates pass.
