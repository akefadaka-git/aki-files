# ADR-001: Built-in file viewers and universal file opening

- **Status:** Accepted
- **Date:** 2026-12-10
- **Product:** AKI FILES
- **Decision owner:** Aki Tech PLC product direction

## Context
AKI FILES is a full Android file-management platform. A file manager that can only list files and hand them to other applications does not meet the expected everyday file-opening experience.

## Decision
AKI FILES will provide first-class in-app viewing and playback for common images, galleries, PDFs, text files, audio, and video. A universal open router will choose a built-in handler when the content type is supported and offer a safe external-app fallback for unsupported formats.

“PDP reader” in the user request is interpreted as “PDF reader”; this interpretation can be corrected without blocking implementation.

## Scope
- Image viewer and Gallery.
- PDF reader.
- Text reader.
- Audio/music player.
- Video player.
- Universal MIME-aware file-open routing and external-app fallback.

## Constraints
- Native Android implementation; no WebView wrapper.
- Android scoped storage, MediaStore, SAF and content URI grants remain authoritative.
- Read-only viewing by default; originals preserved.
- No raw-path assumptions, unsafe content execution, silent uploads, or vault leakage.
- Format/codec support is published only after tests on the supported device/API matrix.
- Large files are streamed or incrementally decoded; work is cancellable and lifecycle-aware.
- PDF and media dependencies require API 28+, license, maintenance, compatibility and security review before pinning.

## Consequences
- PRD and architecture baseline advance to v1.1.
- Core file-manager acceptance expands to image preview/viewer, text reader, Gallery baseline and universal open routing.
- PDF and richer Gallery functions are in document/media processing.
- Audio/video playback is in media processing.
- Unsupported types retain a safe external-app chooser.

## Acceptance evidence
Each viewer/player needs format-specific unit and instrumentation tests, malformed/large-input tests, lifecycle and permission coverage, accessibility/theme validation, and exact-SHA CI evidence. UI presence or compilation alone does not satisfy acceptance.
