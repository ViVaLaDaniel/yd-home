# Module & Subsystem Inventory

Comprehensive code-verified map of every Gradle module, Kotlin package, and native C target in `ViVaLaDaniel/yd-home` at `9951fc9`.

---

## 1. Gradle Modules Overview

| Module | Path | Type & JVM | Purpose | Unit Test Files | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `:owl` | `owl/` | Pure Kotlin JVM library + CLI (`owlJar`), Java 17 toolchain | Lexer, parser, static analyzer (`Review`), compiler (`LEVEL = 31`), runtime AST evaluator, 3D software math (`Space3d`, `Bsp`), store catalog & share codec (`Share`, `Paste`, `Submit`). Zero Android dependencies. | 8 test classes (`261` tests total) in `owl/src/test` | `VERIFIED` |
| `:app` | `app/` | Android Application (`com.android.application`), JVM 11, Compose MP `1.13.0`, CMake NDK `30.0.16248370` | Launcher host, Jetpack Compose UI, OWL renderer & `android.*` bindings, PRoot/Arch bootstrap, Wayland server, built-in Ghostty terminal, sherpa-onnx voice, updates. | ~80+ unit test files in `app/src/test`; **0** `androidTest` files | `VERIFIED` |

---

## 2. Detailed Subsystem Inventory (`:app` & `:owl`)

### 2.1. Root Package (`dev.omalauncher`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/`, `app/src/foss/kotlin/dev/omalauncher/`, `app/src/play/kotlin/dev/omalauncher/`
- **Purpose:** Application entry point, singleton service wiring, and all manifest-registered `Activity`, `Service`, and `ContentProvider` classes.
- **Main Classes:** `App`, `Runtime`, `MainActivity`, `InstantActivity`, `LinuxWindowActivity`, `OwlAppActivity`, `FilesActivity`, `EditorActivity`, `VoiceActivity`, `SettingsActivity`, `ShareInActivity`, `PickActivity`, `PinShortcutActivity`, `SpeakNowActivity`, `LinuxService`, `LauncherUpdates` (`foss` vs `play`), `GitHubUpdateProvider` (`foss`).
- **Inputs / Outputs:** System `HOME`/`LAUNCHER`/`VIEW`/`SEND`/`CONFIRM_PIN_SHORTCUT` Intents → Compose screens, Wayland/Terminal multi-document tasks, foreground notification.
- **Lifecycle & State:** `App.runtime` lives for OS process lifetime. `LinuxWindowActivity` uses `documentLaunchMode="always"` + 19 `<activity-alias>` entries so each Linux window or coding agent gets its own Android Recents card.
- **Known Limitations:** Public class names (`dev.omalauncher.MainActivity`, etc.) cannot be renamed without breaking existing launcher defaults, pinned shortcuts, and `am start` scripts (`ARCHITECTURE.md:32-33`). Process death loses in-memory `TerminalWindows` map (`LinuxWindowActivity.kt:108-112`).
- **Tests:** `LauncherUpdatesTest.kt`, `CommentPolicyTest.kt`, `HardcodedTextTest.kt`.

### 2.2. Android Apps Subsystem (`dev.omalauncher.apps`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/apps/`
- **Purpose:** Queries installed Android launcher activities (`LauncherApps`), shortcuts, work-profile state, usage ranking, launch animations, and ADW/Nova icon packs.
- **Main Classes:** `AndroidAppCatalog`, `AndroidApp`, `AndroidShortcut`, `AppUsage`, `IconPack`, `AppOpenAnimation`.
- **Dependencies:** Android `LauncherApps`, `PackageManager`, `UserManager`, `ui/IconMask`.
- **Resource Footprint:** Loads top-20 recent + pinned app icons first (`Runtime.kt:235-237`), remaining icons lazily on IO pool.
- **Extension Points:** Custom icon pack resolution, work-profile pause/resume (`workApps` OWL action).

### 2.3. UI & Design System (`dev.omalauncher.ui.*`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/ui/` (`home/`, `settings/`, `store/`, `files/`, `terminal/`, `voice/`)
- **Purpose:** All Compose UI primitives, theme palette tokens, keyboard/gamepad focus traversal, soft keyboard bridge, embedded WebView, and screen implementations.
- **Main Classes:**
  - Core (`ui/`): `ThemePalette`, `Palette`, `LauncherStyle`, `TextSize` (`Theme.kt`), `OverlayPanel`, `PanelFrame`, `BracketAction`, `ChoicePopup`, `PanelIcon` (`Components.kt`), `KeyboardBridge`, `KeyboardSink` (`Keyboard.kt`), `ExtraKeys`, `EmbeddedBrowser` / `TileWebView` (`BrowserView.kt`), `WindowManager`.
  - Home (`ui/home/`): `LauncherRoot`, `LauncherState`, `HomeScreen`, `HomeGrid`, `PageCurlStage` (`PageCurl.kt`), `PromptBar`, `AppDrawer`, `UpPanel`/`PulledPanel` (`Panels.kt`), `WidgetTile`, `ShortcutTile`, `Folders`, `SideRail`, `TerminalTiles`, `PagesScreen`, `Gestures`.
  - Settings (`ui/settings/`): `SetupScreen`, `SettingsPages`, `SettingsScreen`, `StyleScreen`, `ThemeCatalogScreen`, `LinuxScreen`, `AgentsScreen`, `PackagesScreen`, `PermissionsScreen`, `LinkComputerScreen`/`LinkedComputersScreen`, `LicensesScreen`, `HallOfFameScreen`/`HallOfFamePosts`.
  - Store (`ui/store/`): `StoreScreen`, `ShareWidgetScreen`, `SharedWidgetScreen`, `StoreRating`.
  - Files (`ui/files/`): `FilesScreen`, `FilesFs`, `FilesChrome`, `EditorScreen`, `EditorText`.
  - Terminal (`ui/terminal/`): `NativeTerminalView`, `TerminalWindows`, `GlyphAtlas`, `BoxDrawing`, `LaunchSplash`, `AsciiArt`.
  - Voice (`ui/voice/`): `VoiceScreen`.
- **Known Limitations:** `Monospace`-heavy styling; outer `panelOutline` border; multiple interactive controls (`PanelIcon` 32dp, `BracketAction` ~32dp, `KeyboardButton` 40dp) below Android 48dp accessibility minimum; `KeyboardSink.softKeyboard` desync when IME hides via system Back; **zero** Compose UI tests (`androidTest`).
- **Tests:** `PageCurlTest.kt`, `PixelsNativeTest.kt`, `TerminalKeyboardTest.kt`.

### 2.4. OWL Language & Market Core (`:owl` — `dev.omalauncher.widgets.lang`, `.market`, `.cli`)
- **Path:** `owl/src/main/kotlin/dev/omalauncher/widgets/`
- **Purpose:** Pure-Kotlin compiler, runtime evaluator, 3D mesh/scene math, static security/cost reviewer, and share link encoder.
- **Main Classes:** `Lexer`, `Parser`, `Compiler` (`LEVEL = 31`), `Schema`, `Ast`/`OwlKind` (`Widget`, `Face`, `App`, `Panel`, `Keybar`, `Strip`), `Program`, `Budget` (`200,000` steps / `1s` regex cap), `Builtins`, `ShaderCost`, `Space3d`, `Bsp`, `Pins`, `Catalog`, `Review`, `Share`, `Paste`, `Submit`, `cli/Main.kt`.
- **Extension Points:** New builtins/nodes/sources gated by `Compiler.LEVEL` and `Schema.SINCE`.
- **Tests:** `LangTest` (170), `MarketTest` (31), `Space3dTest` (20), `ShareTest` (14), `AppSearchTest` (13), `BspTest` (5), `ShaderCostTest` (5), `SubmitTest` (3) — **261 unit tests**.

### 2.5. OWL Runtime & Renderer (`dev.omalauncher.widgets.*`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/widgets/` (`render/`, `runtime/`)
- **Purpose:** Manages `.owl` lifecycle on disk, binds 24 `android.*` live sources, executes `http`/`ws`/`cmd`/`stream`/`file` sources, encrypts secrets via Android Keystore, fetches store catalogs, and renders OWL nodes into Compose.
- **Main Classes:** `WidgetEngine`, `HomeStore`, `Market`, `WidgetPrompts`, `WidgetServices`, `WidgetInstance`, `SecretBox` (Android Keystore AES-256-GCM), `Canvas`/`ShaderNode`/`Scene3d`, `AirPods`, `PhoneCalls`, `PhoneSms`, `PhoneLocation`, `PhoneCalendar`, `MediaListener`, `NotificationDots`.
- **Known Limitations:** `Market.StoreImages.fetched` (`Market.kt:403`) caches raw image `ByteArray` payloads without eviction/size cap (OOM risk); `Market.BASE` hardcoded to `simonschubert.github.io/omarchy-widgets/`.
- **Tests:** `StoreOriginTest.kt`, `SecretsTest.kt`, `SceneNativeTest.kt`, `MeshNativeTest.kt`.

### 2.6. Theme Engine (`dev.omalauncher.theme`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/theme/`
- **Purpose:** Parses `style.toml` and `colors.toml`, applies palettes/wallpapers (`OmarchyWallpaperService`), syncs theme configs into Linux guest apps (`GuestThemeConfig`), and downloads bundled/community themes.
- **Main Classes:** `Style`, `StyleFile`, `StyleStore`, `ThemeStore`, `OmarchyRelease`, `ThemeCatalog`, `ThemeColors`, `ThemeRepo`, `Toml`, `OmarchyWallpaperService`.
- **Known Limitations:** `OmarchyRelease` fetches ~70–80 MB from `raw.githubusercontent.com/omacom/omarchy*` automatically via `themes.ensureRelease()` even when Linux is not installed; `ThemeCatalog` points to `omarchy.org/themes/`.
- **Tests:** `StyleTest.kt`, `ThemeColorsTest.kt`, `TomlTest.kt`.

### 2.7. Linux, PRoot, GPU, Agents & Desktop Link (`dev.omalauncher.linux`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/linux/`
- **Purpose:** Downloads/extracts Arch Linux ARM rootfs, runs guest processes under `libproot.so`, manages `pacman`/AUR and 19 coding agent CLIs via `mise`, configures Mesa Zink + Turnip/PanVK GPU drivers, bridges audio/URLs/phone data/DNS/`/proc`, and pairs computers/phones over SSH (`ComputerLink`, `DeviceSync`).
- **Main Classes:** `Bootstrap`, `Proot`, `Pacman`, `Mirrors`, `Aur`, `Agents`/`AgentStore` (19 agents), `Gpu`/`GpuDrivers`, `PhoneBridge`, `OpenBridge`, `AudioBridge`, `SessionBus`, `LinuxDns`, `ProcShim`, `ComputerLink`, `DeviceSync`, `SystemUpdates`, `LinuxAppCatalog`, `TerminalFont`, `LauncherFont`.
- **Known Limitations:**
  - **P0 Security:** `Bootstrap.extract()` (`Bootstrap.kt:480-496`) lacks canonical path/symlink traversal checks (`inside()`) and cryptographic tarball verification.
  - **P1 Network:** `Bootstrap.obtainTarball()` (`Bootstrap.kt:410`) sets `instanceFollowRedirects = false` without handling 3xx HTTPS redirects.
  - **Hardware GPU:** `GpuDrivers.kt` only supports Mali Valhall v10+ (`PanVK`) and Adreno 6xx+ (`Turnip`); Redmi 14C's Mali-G52 MC2 (Bifrost v7) is unsupported and uses CPU `llvmpipe`.
  - **Hybrid Constraint:** `ComputerLink` requires guest `sshd` inside installed Linux (`ComputerLink.kt:59`).
- **Tests:** `AgentsTest.kt`, `MirrorsTest.kt`, `SystemUpdatesTest.kt`, `OmalauncherScriptTest.kt`, `ProcStatNativeTest.kt`, `ComputerLinkTest.kt`.

### 2.8. Wayland Compositor (`dev.omalauncher.wayland`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/wayland/` + `app/src/main/cpp/wlbridge.c`
- **Purpose:** In-process Wayland display server (`wl_compositor`, `wl_shm`, `wl_subcompositor`, `wl_seat`, `wl_output`, `wl_data_device_manager`, `xdg_wm_base`, `xdg-decoration`, `text-input-v3`) compositing dirty `wl_shm` rectangles into `SurfaceView`/`TextureView` `ANativeWindow` buffers.
- **Main Classes:** `WaylandServer`, `WindowRenderer`, `BufferDamage`, `XdgToplevel`, `AndroidClipboard`, `GuestImages`.

### 2.9. Built-in Terminal (`dev.omalauncher.terminal`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/terminal/` + `app/src/main/cpp/pty.c`, `vt.c`, `noterminal.c`
- **Purpose:** Pseudo-terminal (`forkpty`) and terminal emulator screen state powered by `libghostty-vt` (`573c4a21e02311ae87844af26b6a7a179f82858e`). Falls back to external `foot` Wayland terminal if `ghostty-vt` is absent at build time.
- **Main Classes:** `TerminalSession`, `PtyNative`, `Vt`, `TerminalLibrary`.
- **Tests:** `TerminalSessionTest.kt`, `VtTest.kt`.

### 2.10. Voice & Structured Agent Protocol (`dev.omalauncher.voice`)
- **Path:** `app/src/main/kotlin/dev/omalauncher/voice/`
- **Purpose:** On-device STT (`ParakeetModel` 670 MB + Silero VAD via `sherpa-onnx`, or Android `SpeechRecognizer`), on-device TTS (`SupertonicModel` via `sherpa-onnx`, or Android `TextToSpeech`), and **structured bidirectional JSON/ACP streaming (`AgentLink`)** to 18 coding agents.
- **Main Classes:** `VoiceSession`, `AgentLink`, `LinkEvent`, `ClaudeLink`, `CodexLink`, `AcpLink`, `PiLink`, `Speech`, `Parakeet`, `ParakeetModel`, `Speaker`, `SupertonicModel`.
- **Architectural Gem:** `AgentLink` already models `Session`, `Thinking`, `Working`, `Step`, `Ask` (tool permission approval), `Question`, `Retrying`, `Done`, and `Failed` across `Codex`, `Claude`, `Hermes` (`hermes-acp`), `Antigravity` (`agy acp`), `OpenCode`, etc.!
- **Tests:** `AgentLinkTest.kt` / voice unit tests in `app/src/test`.

### 2.11. Networking, Storage, System & Upgrade (`net/`, `storage/`, `system/`, `upgrade/`)
- **Paths:** `app/src/main/kotlin/dev/omalauncher/{net,storage,system,upgrade}/`
- **Main Classes:**
  - `net/`: `Http.kt` (`openHttp`, `httpGet`, `HttpsURLConnection.pin` SHA-256 cert pinning), `WebSocket.kt` (RFC 6455 client), `LocalNetwork.kt` (Android 17 `ACCESS_LOCAL_NETWORK`), `Announcements.kt`, `GitHubStars.kt`.
  - `storage/`: `LauncherData.kt` (directory layout), `PhoneFolders.kt` (Android SAF persisted tree URIs), `Tarball.kt` (includes safe `File.inside()` helper).
  - `system/`: `AppLanguage.kt`, `Permissions.kt` (`context.declares(...)`), `ScreenLock.kt` (`foss`-only `AccessibilityService` for double-tap lock).
  - `upgrade/`: `Versioned.kt` (`{"v": N, "data": ...}` atomic JSON persistence), `ManagedFiles.kt` & `Provisioner.kt` (`Owned` vs `Seeded` hash-tracked files), `StepJournal.kt` (idempotent rootfs step tracker), `SyncedFile.kt`.
- **Tests:** `WebSocketAutobahnTest.kt`, `ManagedFilesTest.kt`, `VersionedTest.kt`.

### 2.12. Native C Libraries (`app/src/main/cpp/`)
- `wlbridge.c` (`libwlbridge.so`): Unix domain socket `SCM_RIGHTS` fd passing, `ashmem`/`memfd` `mmap`, dirty-rect `ANativeWindow` blitting.
- `scene3d.c` + `mesh3d.c` (`libscene3d.so`): Fast C triangle rasterizer, OBJ parser, smooth normals, and BSP tree for OWL 3D scenes (with pure-Kotlin fallback).
- `pixels.c` (`libpixels.so`): Fast stack/box blur (`frost`) and icon silhouette masking (with Kotlin fallback).
- `procstat.c` (`libprocstat.so`): Host `/proc` stat synthesis helper for PRoot.
- `pty.c` + `vt.c` (`libterminal.so`): POSIX `forkpty` + `libghostty-vt` terminal state machine (`noterminal.c` stub if `ghostty-vt` is not fetched).
- `aap.c` (`libaap.so`): Classic Bluetooth L2CAP socket for Apple AirPods AAP protocol (`android.airpods`).
