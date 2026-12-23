# AKI FILES — Universal Media Centre

## Product objective

Provide one unified, local-first media experience with adaptive presentation and controls for still images, animated images, video, audio, and safely previewable media formats. The experience should offer the depth of established media players such as VLC and GOM while remaining integrated with AKI FILES' file explorer, storage permissions, and Vault security model.

## Architectural baseline

- Preserve the existing AndroidX Media3 dependency set and `MusicPlaybackService`; inspect and extend before replacing.
- Introduce a deterministic media capability model. MIME type is authoritative when specific; extension is a fallback only. Runtime decoder/renderer capability must be checked separately from file classification.
- Keep content access through Android Storage Access Framework/content URIs and existing URI grants. Never assume filesystem paths.
- Keep image viewing separate from audio/video playback engines, but present them through one adaptive media workspace and shared navigation/metadata/action model.
- Keep all core viewing/playback local and usable offline.
- Use Android platform APIs and Media3 where supported. Unsupported codecs/containers must show an explicit unsupported state and expose Android's native Open with action. Do not imply VLC-level codec coverage without adding and testing a decoder implementation.
- Maintain Vault isolation: do not leak Vault content into public queues, recent-media lists, metadata indexing, or AI requests without explicit authorized behavior.
- IROKA actions must use the existing governed gateway and explicit consent. No hard-coded endpoint, invented transport/authentication, silent upload, or permission bypass.

## Adaptive media capabilities

### Still images
- Fit/fill, zoom, pan, double-tap zoom, rotate, reset, fullscreen, image navigation, slideshow.
- File metadata including dimensions, MIME, byte size and timestamps where available.
- Crop/export/share actions only when implemented safely and with clear source-preservation behavior.

### Animated images (GIF and supported animated formats)
- Correct animated rendering rather than a static first-frame thumbnail.
- Play/pause, restart, loop, playback speed and frame stepping where the decoder exposes frames.
- Frame count/timing metadata only when reliably available.

### Video
- Media3 playback surface, play/pause, timeline seek, skip, playback speed, aspect/scale modes, fullscreen and orientation handling.
- Subtitle/text tracks and audio-track selection when exposed by the active renderer/container.
- Picture-in-picture where supported by platform/activity policy.
- Gesture controls for seek/brightness/volume with discoverable settings.
- Unsupported track/codec states must be explicit.

### Audio
- Background playback through MediaSessionService, system notification and headset/Bluetooth transport controls.
- Queue, playlists, next/previous, seek, speed, repeat, shuffle, sleep timer and metadata/artwork.
- Equalizer/audio effects only when supported by platform/device APIs; expose unavailable states instead of fake controls.

### Other media
- Format-aware preview/metadata for supported document and media types.
- Use existing built-in PDF/text viewers where appropriate.
- Use Android Open with for unsupported, proprietary, or unsafe-to-preview formats.

## Shared workspace

- Adaptive menus and settings are driven by the detected media kind and verified capabilities.
- Shared actions: file details, share, open with, add/remove from queue where relevant, and safe navigation to adjacent files.
- Remember user playback/view preferences locally; do not persist transient sensitive Vault metadata outside the Vault.
- Clear loading, decode, permission, missing-file, and unsupported-format errors with retry/fallback actions.
- Respect system dark/light mode and AKI NEXUS visual language.

## IROKA integration boundary

IROKA may provide optional contextual assistance such as explaining metadata, local media organization suggestions, and future transcription/subtitle/image understanding where an authorized implementation exists. All AI actions require explicit user initiation and consent, disclose whether processing is local or remote, and must pass through the existing governed gateway. At this baseline there is no authoritative IROKA endpoint/transport/authentication contract; therefore cloud features remain unavailable until that contract is supplied and validated. Core playback never depends on AI.

## Delivery sequence and acceptance gates

1. **M0 — Read-only reconciliation:** inspect current dialogs, Media3 service/controller lifecycle, image/GIF rendering, MIME routing, manifest, tests, IROKA gateway, and decoder/library licensing. Record supported formats and gaps before implementation.
2. **M1 — Domain and regression foundation:** media kinds, capability descriptors, deterministic classification, user settings model, and unit tests. Preserve existing routes.
3. **M2 — Unified viewer shell and image/GIF:** shared workspace/navigation, still-image gestures, true animated playback controls, metadata and format-aware menus.
4. **M3 — Audio/video:** Media3 controller/service lifecycle, adaptive playback controls, queue/session behavior, track capabilities, background playback and lifecycle/error handling.
5. **M4 — Advanced features and intelligence:** settings, playlists/queue persistence, sleep timer, slideshow, optional IROKA-ready action surface with governance checks.
6. **M5 — Verification:** exact-SHA CI across supported API matrix, non-zero unit/instrumentation results, lint, artifact/checksum verification, then Android 17 physical acceptance.

## Non-regression requirements

- Existing image opening must continue to work.
- Preserve storage scanning, dashboard/category explorer, Storage Intelligence, Device Intelligence, file operations, SAF permissions and Vault security.
- No merge, release, or production deployment without explicit authorization.
- Keep the pull request Draft until all CI and physical-device acceptance gates pass.
