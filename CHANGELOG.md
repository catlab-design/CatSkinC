# Changelog

All notable changes to this project should be documented in this file.

## [4.1.2] - 2026-12-03

### Added

- **Skin Texture Quality** setting (Settings → Performance): **Lossless**, **Auto**,
  **High**, **Balanced** or **Fastest**. Compressed presets store skins as
  S3TC/DXT textures to cut VRAM use with many players or HD skins.
- **Auto** keeps the nearest players' skins lossless (up to **Lossless Nearby
  Players**) and compresses skins further away. Your own skin is never compressed.

### Fixed

- Other players' new skins now show up as soon as they are uploaded, instead of
  after the next 5-second poll. The client no longer limits its live updates to
  your own skin.

## [4.1.1] - 2026-10-23

### Added

- **CatSkinCloud server selection** in Settings: choose **Global** (the server
  published in CatSkinC-Data `servers.json`, falling back to
  `storage-skin.catlabdesign.space` if it can't be fetched) or **Custom** (enter
  any host). The ↻ button re-checks the Global server and reconnects.

### Fixed

- Fabric: slim and classic arm models are now applied to CatSkinC skins.
  Previously Fabric always kept the vanilla model (NeoForge was unaffected).
- Configs from older versions that still pointed at the retired
  `storage-api.catskin.space` server are moved to Global automatically, so
  upgraded clients can connect again. Hosts you entered yourself are kept as Custom.
- Switching to a skin of a different size mid-session (e.g. 64×64 → HD) no
  longer squashes the new skin into the old texture until rejoining.

## [4.1.0] - 2026-09-25

### Fixed

- Skin update events now bypass the short-lived selected-skin cache, so changed
  skins are fetched immediately instead of waiting for the cache to expire.
- Force-refresh events received during an active fetch are coalesced into a
  follow-up fetch; late responses can no longer restore stale cached selections.

## [4.0.1] - 2026-09-25

### Fixed

- Fixed the Myopia settings category so it can be expanded and its controls respond to clicks.
- Fixed the Request Signing Key row label and reset button, and hide its input when General is collapsed.

## [4.0.0] - 2026-08-29

### Added

- **WebSocket client** using native `java.net.http.WebSocket` (Java 11+) for high-performance real-time skin sync.
- **Automatic protocol negotiation** — client sends `x-catskinc-protocol: 3` header on WebSocket handshake.
- **Resilient connection management**:
  - Exponential backoff reconnection (1.5s → 60s max).
  - Shared circuit breaker across REST, SSE, and WebSocket (unified failure tracking).
  - Automatic fallback to SSE when WebSocket fails or protocol is unsupported.
- **Session-token authentication** on WebSocket with auto-subscription to local player UUID.
- **Protocol version verification** in welcome message — closes connection on mismatch.
- **In-game toast notifications** for WebSocket-originated events (skin updates, server messages).
- **Myopia skin LOD** for CatSkinC-managed remote skins. When enabled, distant
  players use lazily cached, pixel-perfect half, quarter, or eighth-resolution
  copies while GUI, inventory, and tab-list skins retain full resolution.
- A Myopia settings screen with an enabled toggle, a 4–128 block base-distance
  control, Normal and Panicked modes, and links to Minecraft's keybinding menu.
- Default keybindings for increasing and decreasing the Myopia range with the
  Up and Down arrow keys. All settings are persisted in `catskinc.json`.

### Changed

- **Join flow** now attempts WebSocket first, falls back to SSE on failure.
- **Shared circuit breaker state** between `ServerApiClient` and `WebSocketClient` — REST/SSE/WS failures all contribute to the same breaker.
- **Heartbeat handling** — application-level JSON ping/pong (30s) replaces binary WebSocket ping frames for consistency.

### Fixed

- **Broadcast framing** — WebSocket clients now receive raw JSON (SSE `data: ` prefix stripped server-side).
- **Handshake protocol header** — added `X-CatSkinC-Protocol` to WebSocket upgrade request.
- **Auth race** — session token acquired synchronously before WebSocket connection attempt.
- **Protocol defense** — client verifies `protocol_version` in welcome message, closes on mismatch.
- **Fallback trigger** — SSE fallback now activates on abnormal post-connect disconnections, not just initial connect failure.
- **Toast handler** — implemented proper `Toasts.info()` with translatable titles.
- **Select-Fetch race eliminated**: `selectSkin()` now chains `thenRun(refresh)` so the POST completes before the GET, eliminating the 4-8s skin delay after upload.
- **Pending selections cache**: `PENDING_SELECTIONS` returns the uploaded skin URL immediately after select, avoiding old-skin flashing.
- **LAST_CHECK on success only**: failed fetches no longer reset the 5s poll timer, preventing a 15s blackout window.
- **Fast-retry after null skin**: retries fetch in 2s when the server has no cached skin yet, reducing initial sync from 15s to 2s.
- **Poll interval reduced**: 15s → 5s for faster periodic sync.
- **SSE clear-skin handling**: clears `BASE_CACHE`/`TALKING_CACHE` on null URL, so players properly revert to the default skin.
- **SSE reconnect delay**: added 1.5s–60s exponential backoff on stream close (was instant reconnect), preventing server flooding.
- **Circuit breaker in SSE**: SSE checks `circuitOpenUntilMs` before connecting, eliminating useless retries during outage.
- **AtomicInteger**: `consecutiveFailures` switched to `AtomicInteger` for correct failure counting.
- **Always destroy old textures**: removed identity check gate on texture release to prevent GPU memory leaks.
- **Fixed HTTP 401 on skin downloads**: Added `signDownloadUrl()` method that appends `?exp=&sig=` HMAC-signed query parameters to download URLs using the client's `requestSigningKey`. This matches the server's `verify_download_signature()` check when `ENFORCE_SIGNED_DOWNLOADS=true`.
- **Replaced per-player TextureManager registrations with a single shared dynamic texture**: CatSkinC no longer registers per-player textures with the vanilla `TextureManager`. Downloaded `NativeImage` objects are cached and pixel-copied into one shared `catskinc:dynamic/active` texture on each render frame. This prevents F3+S debug dumps from saving every player's skin to disk.
- **Security**: **Request signing** (HMAC-SHA256) applied to WebSocket upgrade request.
- **Hardened transitive dependencies against Dependabot advisories.** Added `resolutionStrategy { force ... }` constraints in `build.gradle` to pin patched versions of vulnerable transitive libraries on both the project and buildscript classpaths:
  - Netty → `4.1.136.Final` (fixes GHSA-558v-64gr-wgg4 Bzip2Decoder infinite loop and related netty advisories).
  - Log4j → `2.25.4` (fixes Log4j TLS hostname verification, XML escaping, and related advisories).
  - Guava → `32.0.0-jre` (fixes temp-dir and information-disclosure advisories).
  - Commons IO → `2.16.1`, Commons Compress → `1.26.0`, Commons Lang3 → `3.18.0`.
  - Buildscript classpath: Commons Text → `1.12.0`, Commons Beanutils → `1.11.0`, Plexus Utils → `3.6.1`.
- These libraries are Minecraft-provided runtime/build-tooling dependencies and are **not bundled** into the shipped mod JAR, so the end-user artifact is unaffected; the constraints keep the dev runtime and CI dependency graph clean.

## [3.1.0] - 2026-06-12

### Added

- Added editable `catskinCloudIp` setting to specify custom server addresses. The server URL is automatically normalized and prepended with a protocol (`http://` or `https://`) if missing.
- Added toggle settings to selectively enable or disable various toast notifications (`showConnectionToast`, `showUploadToast`, `showInfoToast`, and `showErrorToast`).
- Added the original button click sound to the Slim Model toggle switch.

### Changed

- Redesigned the client Settings screen: replaced the dropdown menu with search-filterable and collapsible accordion categories.

### Fixed

- Decoupled connection checks from skin downloads: increased client concurrent connection limit to 50 and executed pings on a separate thread pool to ensure player skins load instantly without queueing.
- Fixed the "Clear Skin" action: attached the Mojang verification session token to clear selection requests to prevent HTTP 401 Unauthorized errors on session-enforced servers.

## [3.0.5] - 2026-06-03

### Changed

- CatSkinC now takes precedence over Figura. When a player has both a Figura
  avatar and a CatSkinC skin, the CatSkinC skin is applied — with the correct
  slim/wide model — instead of yielding to Figura as 3.0.3 did. The reflective
  Figura-yield probe added in 3.0.3 has been removed.

### Fixed

- Uploaded skins no longer silently fail to apply when Figura is installed. The
  3.0.3 yield meant an upload could report success while the skin never changed
  for any player who had a Figura avatar loaded. CatSkinC only overrides players
  who actually have a CatSkinC skin selected, so players using only Figura (with
  no CatSkinC skin) are unaffected.

## [3.0.4] - 2026-06-03

### Fixed

- Fixed a crash on launch on Fabric (`NoClassDefFoundError:
  net.minecraft.server.level.ServerPlayer` during mod init). The 3.0.3 Fabric jar
  was packaged without the Minecraft name → intermediary remap, so every Minecraft
  reference used development (Mojmap) names that do not exist at runtime and the
  mod failed to initialize. 3.0.4 is rebuilt with the remap correctly applied.
  This is a packaging fix only — there are no gameplay or code changes versus
  3.0.3, and the Figura compatibility fix from 3.0.3 is included. (NeoForge runs
  with Mojang-mapped names at runtime and was not affected.)

## [3.0.3] - 2026-06-03

### Fixed

- Figura compatibility: CatSkinC now yields to an active Figura avatar instead of
  fighting it. On 1.21.1 the texture, model (slim/wide), cape and elytra all flow
  through a single `AbstractClientPlayer#getSkin()` call, which Figura also hooks.
  CatSkinC used to rewrite that result unconditionally, so depending on mixin
  order a player ended up with the CatSkinC texture but the wrong (wide) arm model
  *and* with Figura body parts overwritten. CatSkinC now detects a loaded Figura
  avatar (reflective, optional dependency) and performs no skin/model override for
  that player.
- Slim skins uploaded while Figura is installed now render with the correct slim
  arms again. The symptom ("uploaded a slim skin but it stays wide") was caused by
  the same `getSkin()` conflict above; when no Figura avatar is active the slim
  model is applied as before.

## [3.0.2] - 2026-05-31

### Fixed

- Player skins no longer flicker or randomly swap between the remote skin,
  vanilla, and Steve. A failed skin fetch (HTTP 404, a cache-TTL race, or an
  open circuit breaker) used to destroy the live texture on every poll; the
  currently rendered skin is now kept until a real update or clear arrives.
- A failed texture download no longer marks the URL as "applied", so the next
  poll retries instead of getting stuck on a half-applied state.

## [3.0.0] - 2026-05-30

### Added

- Auto-update now resolves the exact download for your platform: when a newer
  version is detected, it queries Modrinth for that version filtered by your
  loader and Minecraft version and surfaces the matching file (falling back to
  the project page when no direct file matches).

### Changed

- Upload errors caused by session/identity checks now show clear, actionable
  messages (verify Minecraft session, premium-account-only) instead of raw
  server text.

### Fixed

- Mouth PNGs that do not match the base skin size are now rejected up front with
  a clear message, instead of failing later during upload.
- Fixed a native-image leak and double-free on the skin texture apply error path.

## [2.0.0] - 2026-03-08

### Added

- New in-game upload workspace with three main panels: `Library`, `Live Preview`, and `Controls`.
- Live 3D player preview with support for model rotation from mouse movement and a dedicated `Slim Model` toggle.
- Support for separate `mouth_open` and `mouth_close` PNG overlays during preview and upload.
- Drag-and-drop support for PNG files, including bulk import into the local Library/history panel.
- Automatic update notification using the Modrinth API for the `catskinc` project.

### Changed

- Default storage backend now points to `https://storage-skin.catlabdesign.space`.
- Skin uploads now keep a reusable local Library/history with thumbnails, quick reselect, and delete actions.
- Join flow now reports cloud connection status in-game and refreshes player skin state more reliably.
- CatSkinC `2.0.0` is now aligned across Minecraft `1.20.1` and `1.21.1` release lines.

### Fixed

- Fixed release-jar runtime issues caused by remapped identifiers and resource-location creation.
- Fixed voice-state network channel initialization for production builds.
- Fixed 3D preview rendering in packaged builds.
- Fixed preview nameplate rendering so the 3D preview no longer shows a floating name or empty label space.
- Fixed multi-file drag-and-drop so Library imports can handle multiple PNGs instead of only using the first few files.
- Improved general runtime stability around preview texture registration, preview player creation, and upload UI behavior.
