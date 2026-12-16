# User Flows & Navigation Map (Code-Verified at `9951fc9`)

---

## 1. Master Screen & Navigation Graph

```mermaid
flowchart TD
    Boot["System HOME / App Launch\n(MainActivity)"] --> ReadyCheck{"runtime.launcherReady?"}
    ReadyCheck -->|"false"| S00["S00 SetupScreen\n(Theme + Optional Linux/Agents)"]
    ReadyCheck -->|"true"| S01["S01 HomeScreen / HomeGrid\n(+ strip.owl + PromptBar)"]
    S00 -->|"Start / Skip"| S01

    S01 -->|"Swipe Up / Focus PromptBar"| S02["S02 AppDrawer\n(drawer.owl)"]
    S01 -->|"Swipe Down (if configured)"| S03["S03 PulledPanel\n(controls.owl)"]
    S01 -->|"Submit Agent Prompt"| S19["S19 LinuxWindowActivity\n(Codex / Terminal / Wayland Task)"]
    S01 -->|"Tap Mic (Voice mode)"| S22["S22 VoiceActivity\n(VoiceScreen + AgentLink)"]
    S01 -->|"Tap OWL Micro-App"| OwlApp["OwlAppActivity\n(app.owl)"]
    S01 -->|"Long-press Tile / Empty Space"| HomeMenu["HomeMenu / Tile Arrange"]

    S02 -->|"Tap Gear"| S07["S07 SettingsActivity\n(SettingsScreen)"]
    S02 -->|"Tap Store Bag"| S17["S17 StoreScreen\n(Widgets / Apps / Faces / Panels)"]
    HomeMenu -->|"Settings / Add Widget"| S07
    HomeMenu -->|"Widget Store"| S17
    HomeMenu -->|"Edit with Agent"| S19
    HomeMenu -->|"Edit File"| S21["S21 EditorActivity\n(EditorScreen)"]

    S07 --> S08["S08 StyleScreen"]
    S08 --> S09["S09 ThemeCatalogScreen"]
    S07 --> S04["S04 PagesScreen"]
    S07 --> S05["S05 GesturesScreen"]
    S07 --> S10["S10 LinuxScreen"]
    S07 --> S11["S11 AgentsScreen"]
    S07 --> S12["S12 PackagesScreen"]
    S07 --> S13["S13 LinkedComputersScreen"]
    S07 --> S14["S14 PermissionsScreen"]
    S07 --> S15["S15 LicensesScreen"]
    S07 -->|"Intent ACTION_HOME_SETTINGS"| SysHome["Android Default Home Chooser"]

    S17 -->|"Share Widget"| S18["S18 ShareWidgetScreen"]
    DeepLink["HTTPS Share Link / QR"] --> SharedIn["S18b SharedWidgetScreen"]
    S02 -->|"Open Files"| S20["S20 FilesActivity\n(FilesScreen)"]
    S20 -->|"Tap Text/OWL File"| S21
```

---

## 2. Critical End-to-End User Flows

### Flow 1: First Launch & Default Launcher Assignment (`PARTIAL`)
1. User installs APK and opens **Y&D Home** from existing launcher (`Xiaomi Home` on Redmi 14C).
2. `MainActivity` sees `launcherReady == false` and renders `S00 SetupScreen`.
3. User picks a theme (optional Linux off by default) and taps **Start**.
4. `themes.fetchPicked()` downloads the picked theme's wallpaper; on network error, user can tap **Retry** or **Skip** (`Setup.kt:105`).
5. `runtime.finishWelcome()` sets `setup_done = true`, transitions to `S01 HomeScreen`, and **immediately spawns `themes.ensureRelease()` in background** (~70–80 MB fetch from `omacom/omarchy*`).
6. **Gap:** Pressing Android's physical/gesture **Home** button returns to `Xiaomi Home` because `S00` never prompts for `Settings.ACTION_HOME_SETTINGS` or `RoleManager.ROLE_HOME`. User must manually open `Settings › Default home app` (`SettingsScreen.kt:140-142`) to set or unset Y&D Home as default.

### Flow 2: PromptBar Search vs. Asking Codex (`VERIFIED` in code)
1. User taps `PromptBar` at the bottom of `S01 HomeScreen`.
2. Focusing `PromptBar` opens `S02 AppDrawer` (`drawer.owl`) above the keyboard (`PromptBar.kt:118-120`).
3. Typing filters Android apps, work apps, shortcuts, OWL apps, and Linux apps locally (`AppSearch.kt` fuzzy ranker, zero network calls).
4. **Branch A (App match highlighted):** Pressing `Enter` launches the highlighted app and clears `state.query`.
5. **Branch B (Sentence / natural-language prompt or "Ask <agent>" tapped):**
   - If Linux is **not installed**: `PromptBar.offerLinux()` (`PromptBar.kt:124-129`) hides keyboard and opens `S10 LinuxScreen`.
   - If Linux is installed but **no default agent installed**: preserves `state.query` and opens `S11 AgentsScreen` (`PromptBar.kt:136-140`).
   - If default agent (e.g., `codex`) is installed: invokes `runtime.terminal("${agentInvocation("codex", prompt)}; exec bash", "Codex", agent)` (`PromptBar.kt:141`), opening `.CodexWindow` (`LinuxWindowActivity`) as a separate task in Android Recents.

### Flow 3: Codex Session Lifecycle — Home, Recents, Back, Arrow & Close (`IMPLEMENTED`, physical Redmi re-test pending)
1. **Opening Codex:** Via `.CodexWindow` shortcut or `PromptBar` ("ask codex"). `TerminalWindows` allocates ID `$process-$n` and spawns `libproot.so` + `codex` inside `libghostty-vt` PTY.
2. **Typing & `ExtraKeys`:** Tapping terminal or `⌨` calls `showTerminalKeyboard()`; `KeyboardSink` becomes focusable and connects Android IME; `ExtraKeys` (`keybar.owl`) appears above IME.
3. **System Back with Keyboard Open:** `BackHandler` (`LinuxWindowActivity.kt:118-121`) checks `if (keyboard?.showing == true)` and hides the keyboard while staying inside Codex. *(Edge case: if IME consumes Back directly, `KeyboardSink.softKeyboard` remains `true` until next `hide()`, `Keyboard.kt:265-270`).*
4. **System Back with Keyboard Closed OR Top-Left `←` Arrow:** Calls `returnToLauncher()` (`LinuxWindowActivity.kt:120, 166, 200-203`), starting `MainActivity` (`FLAG_ACTIVITY_NEW_TASK`) **without** `finishAndRemoveTask()`. The PTY process and `TerminalWindows.Window` stay alive in memory and visible as a `Codex` card in Android Recents.
5. **Home → Recents → Resume Same Session:** While the app process stays alive in RAM, selecting the `Codex` Recents card resumes `LinuxWindowActivity`; `NativeTerminalView.onResume()` / `onWindowFocusChanged(true)` re-attaches `runtime.keyboard.target` (`NativeTerminalView.kt:183, 228-243`) so typing continues. **If HyperOS killed the process while backgrounded**, `runtime.terminalWindows[id]` is `null` and the window closes silently (`LinuxWindowActivity.kt:109-111`).
6. **Top-Right `✕` Close Button (or `exit` in shell):** Calls `closeTerminal()` (`LinuxWindowActivity.kt:168, 205-208`), returning to `MainActivity` and calling `finishAndRemoveTask()` (destroying the Recents card and PTY).

### Flow 4: Optional Arch Linux ARM Installation & Network Retry (`PARTIAL`)
1. User opens `S10 LinuxScreen` (or toggles Linux in `S00`), selects agents (e.g., `Codex`), and taps **Install**.
2. `LinuxService` (`foregroundServiceType="specialUse"`) starts (`Runtime.kt:336`).
3. `Bootstrap` checks free space (`900 MB` tarball + `2.1 GB` rootfs = `3.0 GB` required when downloading, `Bootstrap.kt:43-45, 408`).
4. **Stage 1 (`Download`):** Fetches `https://ca.us.mirror.archlinuxarm.org/os/ArchLinuxARM-aarch64-latest.tar.gz` to `cacheDir/ArchLinuxARM-aarch64-latest.tar.gz.part` using HTTP `Range` + `If-Range` (`ETag`/`Last-Modified`) up to `NETWORK_TRIES = 3` (`Bootstrap.kt:39, 430-439`). *(Or skips download if user pre-staged the tarball in `/sdcard/Android/data/com.vivaladaniel.ydhome/files/`, verified on Redmi 14C in `0.1.1`).*
5. **Network Failure & Retry:** Enters `LinuxState.Failed(stage, message, log)`; tapping **Retry** calls `runtime.retryLinux()` (`LinuxScreen.kt:72`), resuming the `.part` download via `Range` header (`VERIFIED` in code; full un-staged HTTPS download on Redmi 14C not yet physically executed).
6. **Stages 2–5 (`Extract` → `Configure` → `Packages` → `Agents`):** Unpacks tar.gz, orders geo-mirrors (`Mirrors.kt`), runs `pacman -Syu` + core packages, installs `cliamp`, and installs chosen agents via `mise`. Each step records completion in `files/rootfs-steps.json` (`StepJournal`), so retries skip completed steps.

### Flow 5: Signed APK Self-Update via GitHub Releases (`IMPLEMENTED`)
1. On `foss` builds (not installed via F-Droid), `MainActivity.onResume()` triggers `runtime.launcherUpdates.check()` at most once per hour (`LauncherUpdates.kt:49-70, 186`).
2. Queries `https://api.github.com/repos/ViVaLaDaniel/yd-home/releases?per_page=20`, picks highest non-draft, non-prerelease `vX.Y.Z` > `BuildConfig.VERSION_NAME` having asset `yd-home-X.Y.Z.apk` with a `sha256:` digest (`LauncherUpdates.kt:197-218`).
3. Announces once via toast (`MainActivity.kt:74-81`) and shows update banner in `UpdatesBox` (`SettingsScreen.kt:157`).
4. On user tap: checks `canRequestPackageInstalls()` (opens `ACTION_MANAGE_UNKNOWN_APP_SOURCES` and resumes via `onResult` if needed, `LauncherUpdates.kt:76-84, 105-109`), streams APK following up to 5 HTTPS redirects restricted to `github.com` / `release-assets.githubusercontent.com` / `objects.githubusercontent.com`, verifies exact byte count and SHA-256, then calls `verifyApk()` (`LauncherUpdates.kt:167-179`) to enforce matching `packageName`, `versionName`, `longVersionCode > current`, and **identical `apkContentsSigners` set** before launching Android's `ACTION_INSTALL_PACKAGE` via `GitHubUpdateProvider`.
