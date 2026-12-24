# ADR-003 — Storage Statistics and Advanced Storage Intelligence

**Status:** Accepted for implementation  
**Date:** 2026-12-19  
**Scope:** Storage Home, statistics dashboard, global discovery, and future local-first storage intelligence.

## Goal

Provide a device-storage statistics experience similar to a desktop storage analyzer. The dashboard must explain both volume capacity and the composition of browsable user files, with live numbers derived from Android or an explicit scan. Example numbers in product discussions are mock examples only and must never be presented as the device's real values.

## 1. Volume overview

For every physical/shared volume that Android exposes, display:

- Volume label and type: internal, SD/removable, USB/OTG, or provider.
- Total capacity, used space, free/available space, and used percentage when reliable values are exposed by Android.
- Mount/availability and permission state.
- Last scan time and whether the file breakdown is complete, partial, or not yet scanned.

Do not calculate free space as total minus file sizes. Filesystem metadata, reserved blocks, app data, caches, and inaccessible content mean these measures are different. Display filesystem used/free separately from the sum of files AKI FILES could scan.

## 2. File-category statistics

Show total file count and bytes per category, including:

- Documents total, with PDF, Word, Excel/spreadsheets, PowerPoint, text/notes, and other document formats as subcategories.
- Images, with common image types.
- Videos, with common video formats.
- Music/audio, with common audio formats.
- Archives, APKs, code/development files, and other/unknown files.
- Folder count and total browsable-file count.

For every category show file count, bytes, and percentage of scanned file bytes. A category's percentage denominator is the scanned-file total, not the entire device capacity. Clearly disclose partial scans, unreadable folders, and safety limits.

The product must preserve distinct types: PDF and FDF are separate formats; do not classify FDF as PDF. If the user meant PDF when writing “FDF”, the PDF row is the intended metric.

## 3. Advanced local-first insights

Plan and deliver these capabilities incrementally:

1. Largest files and largest folders, with size and location.
2. Recent files and recently modified folders.
3. File-type and extension breakdowns.
4. Per-folder storage map and drill-down.
5. Potential duplicate candidates based on metadata, followed by content verification before calling files duplicates. Never delete automatically.
6. Old/unused file candidates with configurable age thresholds.
7. Empty-folder discovery.
8. Downloads, screenshots, camera, documents, media, archives, and app-package collections.
9. Storage growth history from locally persisted periodic snapshots; explain that historical tracking begins only after the feature is enabled.
10. Storage health warnings for low free space, disconnected drives, inaccessible directories, scan truncation, and unusually large files.
11. Safe cleanup recommendations with explicit review, destination, effect, and confirmation. No automatic deletion.
12. Exportable storage report (CSV/PDF) with volume totals, category counts/sizes, scan timestamp, and coverage limitations.

## 4. System and reserved storage

Android may report filesystem capacity and available bytes, but a third-party app cannot reliably attribute all remaining bytes to the operating system, reserved partitions, caches, or other applications on every device. Show a distinct “System / reserved / other app data — not fully exposed by Android” row or explanatory state. Never derive an OS-size estimate by subtracting browsable files from total capacity.

## 5. Privacy and performance

- All indexing and statistics remain on-device by default.
- Vault files and private app data are excluded.
- Scan on an IO dispatcher, support cancellation, bound traversal, and surface partial results.
- Avoid retaining full file contents; use metadata only unless the user explicitly opens a file.
- No content upload, cloud AI, telemetry, or automatic file mutation.
- Persisted scan history must be local, transparent, and user-clearable.

## Acceptance

- Live capacity/free/used figures match Android's volume APIs and display the source of the measurement.
- File count and category sizes match a controlled fixture tree with mixed formats.
- PDF, FDF, Word, spreadsheet, presentation, image, video, audio, archive, APK, and unknown formats classify correctly.
- Percentages use the correct denominator and sum approximately to 100% subject to rounding.
- Permission denial, revoked SAF grants, disconnected media, inaccessible subfolders, malformed metadata, cancellation, and scan limits are visible.
- Repeated scans do not leak memory or crash and do not include vault contents.
- No system/OS size is fabricated.
