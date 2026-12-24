# AKI FILES — Universal Media Centre

## Product objective

Provide one unified, local-first media experience with adaptive presentation and controls for still images, animated images, video, audio, and safely previewable media formats. The experience should offer the depth of established media players such as VLC and GOM while remaining integrated with AKI FILES' file explorer, storage permissions, and Vault security model.

## Product and packaging strategy: standalone and integrated

AKI Media Player is a product in its own right, not merely a dialog embedded in AKI FILES. The architecture must support both delivery modes without maintaining two playback implementations:

- **Standalone:** a future dedicated AKI Media Player Android application with its own launcher, media library, queues, playback settings, and optional local-network discovery.
- **Integrated:** AKI FILES launches the same media experience for selected files and folders, passing content URIs and granted permissions through a narrow host adapter.
- **Shared engine:** keep media classification, capability policy, playback orchestration, metadata, settings contracts, and viewer components independent of file-manager navigation and Vault internals.
- **Extraction path:** prove the shared core in this repository first; when stable, extract it into a reusable Android library/module and consume that module from both the standalone player and AKI FILES. Do not duplicate the player or prematurely create a second app/repository before the core contracts and acceptance tests are stable.
- **Host adapters:** standalone library scanning and AKI FILES SAF/Vault selection remain host-specific. Vault content is only passed into playback through an explicit in-process authorized handoff; it must never enter shared public media indexes, queues, or history by default.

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

## Advanced and emerging feature roadmap

Expose controls only when the current format, decoder, device, and permission state support them. The capability model is the source of truth for menus and settings.

- **Playback experience:** gesture-driven seek/volume/brightness, configurable double-tap actions, playback speed presets, frame-by-frame video navigation, A-B repeat, bookmarks, resume position, playlists, queue editing, gapless playback and optional crossfade.
- **Video experience:** subtitle file selection and synchronization, track selection, audio delay, aspect-ratio/crop modes, picture-in-picture, external display support, and decoder diagnostics. Hardware/software decoding choices are offered only if the selected engine exposes a reliable switch.
- **Audio experience:** audio visualization, output route awareness, replay gain/loudness normalization, sleep timer, queue/playlist management, gapless playback and optional crossfade. Equalizer, spatial audio and device-specific effects are shown only when supported.
- **Image and animation:** high-resolution tiled/paged viewing where feasible, animated GIF/WebP/APNG support only when the decoder confirms animation, frame timing/step controls, slideshow transitions, EXIF metadata, orientation correction, and non-destructive crop/rotate/export.
- **Media library:** local indexing with user control, smart collections, duplicate discovery, tags, favourites, recently played, continue watching/listening, and configurable privacy/retention.
- **Network and external playback:** local network streams, SMB/WebDAV or UPnP/DLNA discovery, casting and external displays are later opt-in capabilities. Each protocol requires explicit implementation, security review, and device tests; do not present a protocol as supported before it is verified.
- **Accessibility and localization:** full keyboard/headset/media-key support, TalkBack labels, scalable controls, captions, high contrast, multilingual UI and offline-first operation.
- **Diagnostics:** show detected MIME/container/codec, active renderer/decoder, available tracks and a clear reason when a feature is unavailable.

No feature should silently download codecs, scan private storage beyond the user's grants, upload media, or degrade playback to enable analytics.

## Vault and application settings

The Vault remains an isolated private workspace. The current implementation uses app-private no-backup storage, authenticated AES-GCM item encryption, versioned authentication-bound Android Keystore keys, fail-closed key handling, and authenticated legacy migration. The media core excludes PRIVATE_VAULT sources from public indexes and persistent queues by default.

The current branch adds immediate session locking when AKI FILES leaves the foreground, a persisted 5 / 15 / 30-second in-foreground timeout, an explicit Lock now action, and Android secure-window protection while the Vault destination is active. These controls do not replace Keystore authorization.

The advanced Vault roadmap is maintained in docs/VAULT_SECURITY_ROADMAP.md. It covers encrypted metadata and smart collections, folder and bulk import, crash-safe transactions, Vault health and integrity diagnostics, private media viewing, explicit encrypted sharing, recovery design and cryptographic erasure. Important release blockers remain: export currently uses a temporary plaintext staging file that requires crash-cleanup hardening, and no user-controlled recovery-key workflow exists. File deletion is not claimed to physically erase flash storage.

Settings must remain capability- and security-aware. Media controls appear only when the active runtime supports them; Vault lock, screenshot protection and private-data isolation cannot be disabled by ordinary playback preferences.

## IROKA integration boundary

IROKA may provide optional contextual assistance such as explaining metadata, local media organization suggestions, and future transcription/subtitle/image understanding where an authorized implementation exists. All AI actions require explicit user initiation and consent, disclose whether processing is local or remote, and must pass through the existing governed gateway. At this baseline there is no authoritative IROKA endpoint/transport/authentication contract; therefore cloud features remain unavailable until that contract is supplied and validated. Core playback never depends on AI.

## Delivery sequence and acceptance gates

1. **M0 — Read-only reconciliation:** inspect current dialogs, Media3 service/controller lifecycle, image/GIF rendering, MIME routing, manifest, tests, IROKA gateway, and decoder/library licensing. Record supported formats and gaps before implementation.
2. **M1 — Domain and regression foundation:** media kinds, capability descriptors, deterministic classification, user settings model, and unit tests. Preserve existing routes.
4. **M2 — Unified viewer shell and image/GIF:** shared workspace/navigation, still-image gestures, true animated playback controls, metadata and format-aware menus.
5. **M3 — Audio/video:** Media3 controller/service lifecycle, adaptive playback controls, queue/session behavior, track capabilities, background playback and lifecycle/error handling.
6. **M4 — Advanced features and intelligence:** settings, playlists/queue persistence, sleep timer, slideshow, optional IROKA-ready action surface with governance checks.
7. **M5 — Verification:** exact-SHA CI across supported API matrix, non-zero unit/instrumentation results, lint, artifact/checksum verification, then Android 17 physical acceptance.

## M0 inspection findings (2026-12-23)

- Existing media dependencies already include AndroidX Media3 ExoPlayer, UI, and Session.
- `MusicPlaybackService` owns an ExoPlayer and MediaSession, with audio-focus handling and noisy-route handling configured.
- `MediaPlayerDialog` already uses a MediaController, persists a resume position, exposes playback speed, sleep timer, track/subtitle and resize menus, and has additional advanced controls. It is not a blank player foundation.
- `ImageViewerDialog` uses bounded bitmap decoding and supports transform gestures, rotation and gallery navigation. It decodes to a Bitmap; no AnimatedImageDrawable/frame playback path was found, so GIF currently behaves as a still image in this viewer.
- `FileOpenRouter` routes image, PDF, text, audio and video types and preserves external-app fallback. Its GIF classification is IMAGE; the new capability layer now distinguishes GIF animation format without changing that established route.
- Android manifest declares the media playback foreground service and PiP-capable activity. No new permission is required for the capability-model phase.
- Existing `FileOpenRouterTest` covers MIME precedence, generic MIME extension fallback, external Office/archive fallback and gallery eligibility.
- No verified IROKA gateway integration was found in the inspected AKI FILES source files. AI integration remains blocked on an explicit supported gateway contract.
- Decoder/library license and expanded container/codec support still require separate review before adding third-party decoders.

## Non-regression requirements

- Existing image opening must continue to work.
- Preserve storage scanning, dashboard/category explorer, Storage Intelligence, Device Intelligence, file operations, SAF permissions and Vault security.
- No merge, release, or production deployment without explicit authorization.
- Keep the pull request Draft until all CI and physical-device acceptance gates pass.
