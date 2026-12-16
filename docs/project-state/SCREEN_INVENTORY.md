# Complete UX & Screen Inventory (Code-Verified at `9951fc9`)

Exhaustive specification of every Android `Activity`, manifest alias, and Jetpack Compose screen/panel currently implemented in `ViVaLaDaniel/yd-home`.

---

## 1. Android Manifest Activities & Task Architecture (`VERIFIED`)

| Component | Manifest Line | `launchMode` / Document Mode | `exported` | Purpose & Process-Death Behavior |
| :--- | :--- | :--- | :--- | :--- |
| `.MainActivity` | `AndroidManifest.xml:87` | `singleTask`, `clearTaskOnLaunch="true"`, `stateNotNeeded="true"`, `excludeFromRecents="true"` | `true` | `HOME` & `LAUNCHER` root host (`SetupScreen` or `DesktopScreen`) + `simonschubert.github.io/omarchy-widgets/w` deep-link handler. |
| `.LinuxWindowActivity` (+ 19 aliases: `.TerminalWindow`, `.BtopWindow`, `.ClaudeWindow`, `.CodexWindow`, `.AgyWindow`, `.HermesWindow`, etc.) | `AndroidManifest.xml:166-335` | `documentLaunchMode="always"`, `autoRemoveFromRecents="true"` | `false` | Hosts either a Wayland XDG window (`omarchy://window/<handle>`) or a built-in Ghostty terminal (`omarchy://terminal/<id>`). **Process-death bug (`P1`):** `runtime.terminalWindows[id]` / `windowByHandle` returns `null` after OS process kill, causing silent `finishAndRemoveTask()` (`LinuxWindowActivity.kt:89-91, 109-111`). |
| `.OwlAppActivity` | `AndroidManifest.xml:339` | `documentLaunchMode="intoExisting"` | `false` | Full-screen host for `app "name" { }` OWL micro-apps (`OwlKind.App`), one Recents card per `.owl` file. Recompiles `.owl` from disk on recreate (`SAFE`). |
| `.FilesActivity` | `AndroidManifest.xml:349` | `singleTask`, `taskAffinity="${applicationId}.files"` | `false` | Standalone file manager task (`FilesScreen`) spanning Linux rootfs and Android SAF `PhoneFolders`. |
| `.VoiceActivity` | `AndroidManifest.xml:360` | `singleTask`, `taskAffinity="${applicationId}.voice"` | `false` | Full-screen voice conversation with a coding agent (`VoiceScreen` + `VoiceSession`). |
| `.SettingsActivity` | `AndroidManifest.xml:372` | `singleTask`, `taskAffinity="${applicationId}.settings"` | `false` | Dedicated Recents-visible window hosting the `SettingsPages` stack (`SettingsPage` enum, 16 pages). |
| `.EditorActivity` | `AndroidManifest.xml:384` | `documentLaunchMode="intoExisting"` | `false` | Built-in text/code editor (`EditorScreen`); also acts as blocking `$EDITOR` for Linux `omarchy-edit` via reply FIFO (`EditorActivity.kt:17, 60`). |
| `.ShareInActivity` + alias `.ShareToLinux` | `AndroidManifest.xml:129, 137` | `excludeFromRecents="true"` | Alias `true` (enabled only when Linux installed, `Runtime.kt:218`) | Receives Android `ACTION_SEND` / `SEND_MULTIPLE` and writes shared files/URLs into Linux `~/Downloads`. |
| `.PinShortcutActivity` | `AndroidManifest.xml:153` | `noHistory="true"`, `excludeFromRecents="true"` | `false` | Handles `CONFIRM_PIN_SHORTCUT` (`PinShortcutDialog`) when default home app. |
| `.PickActivity` / `.SpeakNowActivity` | `AndroidManifest.xml:113, 121` | Transparent dialog helpers | `false` | Headless trampolines for `omalauncher pick` file chooser and fallback `RECOGNIZE_SPEECH` intent. |

---

## 2. Screen-by-Screen Specification (`S00`–`S22`)

### `S00` — First-Run Welcome & Theme/Linux Setup (`SetupScreen`)
- **File:** `app/src/main/kotlin/dev/omalauncher/ui/settings/Setup.kt:77-563`
- **Purpose:** First-touch onboarding when `runtime.launcherReady == false` (`prefs["setup_done"] == false && !bootstrap.wanted`).
- **Entry → Exit:** App cold start (`LauncherRoot`, `Launcher.kt:111`) → `runtime.finishWelcome()` → `S01` (`DesktopScreen`).
- **Controls & Inputs:** Theme carousel (`LazyRow` of 23 bundled Omarchy themes), optional Linux toggle, multi-select coding agent list (`AGENTS`, defaults to `claude` first at `Setup.kt:81`), `StartButton`, retry/skip actions on theme wallpaper fetch error.
- **Loading / Empty / Error / Offline:** `ThemeDownloadProgress` while fetching picked theme's wallpaper; shows error string + `[ retry ]` and `[ skip ]` (`onSkip = runtime::finishWelcome`) when offline (`Setup.kt:105`).
- **Back / IME / Process Death:** System Back exits activity if not default home; `linux` boolean and `picked` agents use `rememberSaveable` (`Setup.kt:79-81`), surviving rotation/process death; `started` uses `remember` (resets to welcome view if killed mid-fetch).
- **Permissions:** Requests `POST_NOTIFICATIONS` on Android 13+ only if user enables Linux (`LinuxScreen.kt:85-95`).
- **Accessibility & UX Flaws:**
  - `linux_welcome_title` / `linux_welcome_body` / `linux_welcome_start_hint` (`strings_linux.xml:104-112`) still advertise **Omarchy** and a **~70 MB background download** of Omarchy themes (`themes.ensureRelease()` runs immediately in `finishWelcome()`, `Runtime.kt:310`).
  - Default pre-selected agent is `claude` (`AGENTS.first().bin`) rather than `codex` or none.
  - Does **not** guide or explain default launcher selection (`ROLE_HOME` / `ACTION_HOME_SETTINGS`) during onboarding.

### `S01` — Home Desktop & Widget Grid (`DesktopScreen` / `HomeScreen` / `HomeGrid`)
- **Files:** `ui/home/Launcher.kt:116-450`, `ui/home/Home.kt:116-722`, `ui/home/HomeGrid.kt`, `ui/home/PageCurl.kt`, `ui/home/SideRail.kt`
- **Purpose:** Primary launcher workspace: multi-page 6-column grid (or 12-column unfolded foldable / 2-page spread), ` OwlKind.Face` full-screen pages, `strip.owl` recent-apps dock, and `PromptBar`.
- **Entry → Exit:** `MainActivity` (`HOME` intent) → `S02` (swipe up / tap `PromptBar`), `S03` (swipe down `PulledPanel`), `S07+` (`SettingsActivity` via long-press `HomeMenu`), `S19` (`LinuxWindowActivity` via agent prompt or Linux shortcut), Android apps (`LauncherApps.startMainActivity`).
- **Gestures & Keyboard:** Horizontal swipe (`HorizontalPager` + optional 3D `PageCurl`), swipe up (`gestures.swipe-up`, default `drawer.owl`), swipe down (`gestures.swipe-down`, default `"none"`), double-tap (`gestures.double-tap`, optional screen lock on `foss`), long-press tile (enter `Arrange` drag/resize/remove/edit menu), `Super+D` (drawer), `Super+T` (terminal), `Super+1..9` (pages), D-pad/arrow tile traversal.
- **States & Offline:** Works 100% offline for Android apps and non-network OWL widgets; widgets requiring Linux (`Program.needsLinux`) render placeholder cells until Linux is installed (`ARCHITECTURE.md:14-16`).
- **Back / IME / Process Death:** `BackHandler` (`Launcher.kt:121-129`) closes shared-widget dialog → share sheet → open widget screen → pulled panel → drawer/menu → deactivates embedded tile input. `HomeGrid` lifts active `Terminal` / `Browser` / `Input` tile above IME. Layout persists in `files/home/layout.toml`.
- **UX & Accessibility Flaws:** Heavy 2dp square frames (`CORNER_SCALE = 0.0`, `TILE_BORDER_WIDTH = 2.0` in `Style.kt:215, 229`) stack visually with `strip.owl` and `PromptBar`; tile edit context menu targets are dense on 360dp screens (Redmi 14C).

### `S02` — App Drawer (`UpPanel` + `drawer.owl` + `AppDrawer.kt`)
- **Files:** `ui/home/Panels.kt:32-67`, `ui/home/AppDrawer.kt:76-433`, `app/src/main/assets/widgets/drawer.owl:1-410`
- **Purpose:** Categorized list/grid of personal Android apps, work-profile apps (with pause toggle), Linux apps, OWL micro-apps, and shortcuts, filtered live by `PromptBar` `state.query`.
- **Entry → Exit:** Swipe up on `S01` or focus `PromptBar` → tap app to launch, tap gear to `S07` (`Settings`), tap bag to `S15` (`AppStore`), long-press app for `ShortcutMenu` (`pin`, `info`, `uninstall`, `edit`, `voice`, `share`), swipe down / tap backdrop / Back to `S01`.
- **Loading / Empty / Offline:** Pre-composed 3 seconds after `S01` settles (`ARCHITECTURE.md:120-122`) to avoid first-open frame drops; when no app matches `state.query`, offers `ask <agent>: <query>` (or `install linux` / `install agent` if absent, `drawer.owl:18-19`). Fully offline for local search.
- **Process Death & Safety Fallback:** If user/AI breaks `drawer.owl`, engine automatically falls back to `.stock-drawer.owl` (`Style.kt:266`).
- **UX Flaws:** Default `drawer.owl` uses all-lowercase `Monospace` text headers and dense layout; work/personal/Linux visual hierarchy is subtle for non-technical users.

### `S03` — Swipe-Down Control Panel (`PulledPanel` + `controls.owl`)
- **Files:** `ui/home/Panels.kt:70-102`, `app/src/main/assets/widgets/controls.owl`
- **Purpose:** Optional top pull-down OWL panel for quick settings (`wifi`, `bluetooth`, `torch`, `dnd`, `volume`, media) and notification actions (`MediaListener`).
- **Permissions:** Requires `NotificationListenerService` user grant in Android settings for media/notifications, `BLUETOOTH_CONNECT` for AirPods.
- **UX Flaws:** Disabled (`"none"`) by default in `Style.SWIPE_DOWN` (`Style.kt:268-270`), so new users don't discover it unless configured.

### `S04` — Home Pages Manager (`PagesScreen`)
- **File:** `ui/home/PagesScreen.kt` (hosted as `SettingsPage.Pages`)
- **Purpose:** Reorder, add, or delete home grid pages and full-screen `Face` pages (`≡` drag handle or keyboard `Enter` + arrows).

### `S05` — Gestures Configuration (`GesturesScreen`)
- **File:** `ui/home/Gestures.kt` (hosted as `SettingsPage.Gestures`)
- **Purpose:** Assigns `swipe-up`, `swipe-down`, and `double-tap` to `"none"`, `"lock"` (`foss` `ScreenLock` AccessibilityService), or any installed `.owl` `panel` file; allows sharing a custom panel.

### `S06` — Pin Shortcut Confirmation (`PinShortcutDialog`)
- **Files:** `PinShortcutActivity.kt`, `ui/home/PinShortcutDialog.kt`
- **Purpose:** System-invoked confirmation sheet when an external app or browser ("Add to Home screen") pins a shortcut.

### `S07` — Main Settings Hub (`SettingsScreen`)
- **Files:** `SettingsActivity.kt`, `ui/settings/SettingsPages.kt:30-185`, `ui/settings/SettingsScreen.kt:80-411`
- **Purpose:** Top-level settings menu + `UpdatesBox` (FOSS GitHub APK updates / Play updates + Linux `pacman`/`mise` updates) + `AnnouncementDialog` + `CommunityChips` (GitHub stars).
- **Entry → Exit:** Gear icon in `drawer.owl` or long-press `HomeMenu` → pushes subpages onto `SnapshotStateList<SettingsPage>` (`Style`, `Pages`, `Gestures`, `Linux`, `Agents`, `Packages`, `Computers`, `Permissions`, `Licenses`) or fires system intents (`ACTION_HOME_SETTINGS` for default launcher, `ACTION_SETTINGS`).
- **Back / Process Death:** `BackHandler` pops `SettingsPage` stack (`SettingsPages.kt:77`); stack is in-memory (`SnapshotStateList`), resetting to root `Settings` after OS process kill.
- **Accessibility & UX Flaws:** `OverlayPanel` close glyph (`Components.kt:160`, ~34dp, no `contentDescription`) and `[ BracketAction ]` (~32dp height) violate 48dp touch minimum; flat ungrouped list of 13 rows.

### `S08` — Style & Appearance Customizer (`StyleScreen`)
- **File:** `ui/settings/StyleScreen.kt:152-1096`
- **Purpose:** Edits all `style.toml` settings: active theme, wallpaper picker, live wallpaper activation, launcher/terminal font, columns (`4..9`), gaps, tile opacity, `frost` blur, border widths/colors, corner scale (`0..2`), `page-turn` (`flat`/`curl`), monochrome icons, icon packs, status/nav bar bands, terminal splash animations.
- **UX & Accessibility Flaws:** Very long scrolling form (~1,100 LOC) without a sticky live preview; fixed `LabelWidth = 104.dp` (`StyleScreen.kt:818`) squeezes controls and wraps Russian/German labels on 360dp displays; `NumberSlider` height is `40.dp` (< 48dp); strings reference `Omarchy` and `github.com/omacom/omarchy` (`strings_style.xml:113-116`).

### `S09` — Community Theme Catalog (`ThemeCatalogScreen`)
- **Files:** `ui/settings/ThemeCatalogScreen.kt:84-381`, `theme/ThemeCatalog.kt`
- **Purpose:** Browses, previews, sorts (`LISTED`, `NEWEST`, `RATING`), and installs community themes from `themes.json` (`simonschubert.github.io/omarchy-widgets/themes.json`) and GitHub tarballs (`codeload.github.com`).
- **UX Flaws:** Hardcoded `omarchy.org/themes` branding (`strings_store.xml:226, 252`).

### `S10` — Linux Environment Setup & Control (`LinuxScreen`)
- **File:** `ui/settings/LinuxScreen.kt:62-291`
- **Purpose:** Installs (~830 MB download / ~2.1 GB extracted), monitors (`Stage.Download` → `Extract` → `Configure` → `Packages` → `Agents`), stops/starts (`Runtime.stopLinux`/`startLinux`), retries on network failure, toggles Mesa Zink GPU driver (`PanVK`/`Turnip`), or deletes (`files/arch`) the Arch Linux ARM environment.
- **States:** `Checking`, `NotInstalled` (`InstallOffer` with agent checklist), `Installing` (progress + live `JobLog`), `Failed` (stage + error message + log + `[ retry ]` / `[ cancel ]`), `Installed` (storage usage, stop/start, GPU toggle, remove), `Removing`.
- **UX Flaws:** Raw scrolling terminal log (`JobLog`) shown inline without collapsible summary; stage label `linux_stage_packages` says `"install omarchy's apps"` (`strings_linux.xml:9`).

### `S11` — Coding Agents Manager (`AgentsScreen`)
- **Files:** `ui/settings/AgentsScreen.kt:34-93`, `linux/Agents.kt:63-137`
- **Purpose:** Lists all 19 supported coding agent CLIs (`Claude Code`, `OpenCode`, `Codex`, `Grok`, `GitHub Copilot`, `Crush`, `Cursor CLI`, `Antigravity`, `Pi`, `Hermes`, `Oh My Pi`, `Ori`, `Muse Code`, `Kimi`, `Qwen Code`, `MiniMax Code`, `Kiro CLI`, `Kilo`, `Devin CLI`, `Amp`, `Command Code` — 21 entries total in `AGENTS` list!), installs/removes via `mise` or `OwnInstaller` (`Hermes`), sets default `PromptBar` agent, or launches agent terminal.
- **UX Flaws:** Requires Linux installed first (no cloud/API-only or remote-desktop agent option without local Arch Linux); uses ~32dp `[ open ]` / `[ remove ]` / `[ install ]` `BracketAction` buttons.

### `S12` — Linux Packages Manager (`PackagesScreen`)
- **File:** `ui/settings/PackagesScreen.kt`
- **Purpose:** Searches official Arch Linux ARM `pacman` repositories and `aur.archlinux.org/rpc/v5/search/` (`Aur.kt:12`), installs/removes packages with `JobLog` output.

### `S13` — Desktop & Device Pairing (`LinkComputerScreen` / `LinkedComputersScreen`)
- **Files:** `ui/settings/LinkComputer.kt:57-333`, `linux/ComputerLink.kt`, `linux/DeviceSync.kt`
- **Purpose:** Pairs desktop computers or peer phones via QR code (`Invite` with SSH pubkey + secret + verification code) to sync themes, wallpapers, and selected `.owl` widgets over LAN SSH.
- **Permissions:** Requests `ACCESS_LOCAL_NETWORK` on Android 17+ (`LinkComputer.kt:70`).
- **UX Flaws:** Blocked completely when Linux is not installed (`LinkComputer.kt:110`); instructions tell user `"in omarchy, omalauncher in the bar, devices"` (`strings_linux.xml:256`).

### `S14` — App & Widget Permissions (`PermissionsScreen`)
- **File:** `ui/settings/PermissionsScreen.kt`
- **Purpose:** Central dashboard of SAF `PhoneFolders` grants (`PhoneFoldersRow.kt`) and Android runtime/special permissions (`NotificationListener`, `RECORD_AUDIO`, `ACCESS_COARSE_LOCATION`, `READ_CALENDAR`, `READ_CONTACTS`, `CALL_PHONE`, `BLUETOOTH_CONNECT`, and `foss`-only `READ_CALL_LOG`, `READ_SMS`, `ScreenLock` AccessibilityService), dynamically filtered by `context.declares(...)`.

### `S15` — Open-Source Licenses (`LicensesScreen`)
- **File:** `ui/settings/LicensesScreen.kt:1-185`
- **Purpose:** Renders third-party attributions and full license texts (`assets/licenses/`) for PRoot (GPL-2.0), talloc (LGPL-3.0), libandroid-shmem (BSD-3), Mesa, Wayland, Omarchy themes, libghostty-vt, Nerd Fonts, Weather Icons, MDI, Compose, AndroidX, Kotlin, Commons Compress, AndroidSVG, ZXing, JSON-java, plus `omalauncher-upstream.txt`.

### `S16` — Hall of Fame (`HallOfFameScreen` — Legacy Upstream)
- **Files:** `ui/settings/HallOfFameScreen.kt`, `ui/settings/HallOfFamePosts.kt`
- **Status:** Removed from `SettingsScreen` rows in fork commit `01398e2`/`791cde1` (`SettingsPages.kt` still retains `SettingsPage.HallOfFame` enum and code still compiles `HallOfFamePosts` in `Runtime.kt:155` pointing to `SimonSchubert/omalauncher` and `@simonschubert`). Dead/legacy upstream surface — candidate for clean removal.

### `S17` — Widget, App, Face & Panel Store (`StoreScreen`)
- **Files:** `ui/store/StoreScreen.kt:115-1168`, `widgets/Market.kt`
- **Purpose:** Two-pane (≥720dp) or single-pane catalog for `Widgets`, `Full-screen Faces`, `Micro-Apps`, and `Panels`, with search, category tabs, localized descriptions (`de, es, id, pt, ru, tr, zh`), built-in agent terminal tile templates, permission/command change disclosure (`changedSinceApproval`), placement picker, and updates.
- **Accessibility & UX Flaws:** `RefreshButton` & `ClearTextButton` are `32.dp × 32.dp`; outer `OverlayPanel` frame + inner card frames create heavy box-in-box clutter; displays `github.com/SimonSchubert/omarchy-widgets`; unbounded `StoreImages.fetched` byte map (`Market.kt:403`).

### `S18` — Share & Import Widget (`ShareWidgetScreen` / `SharedWidgetScreen`)
- **Files:** `ui/store/ShareWidgetScreen.kt`, `ui/store/SharedWidgetScreen.kt`, `owl/.../Share.kt`, `Paste.kt`, `Submit.kt`
- **Purpose:** Encodes a widget into a compressed `#owl1.<data>` URL/QR code (or uploads >large widgets to `dpaste.com` for 7 days and opens a GitHub Issue PR submission), or reviews & imports an incoming shared widget (with optional read-only AI security review via `reviewSharedWidgetCommand`, `WidgetPrompts.kt:137-152`).

### `S19` — Built-in Terminal, Codex & Wayland Window (`LinuxWindowActivity`)
- **Files:** `LinuxWindowActivity.kt:74-460`, `ui/terminal/NativeTerminalView.kt`, `ui/terminal/TerminalWindows.kt`, `ui/terminal/LaunchSplash.kt`, `ui/ExtraKeys.kt`
- **Purpose:** Dedicated task window for interactive CLI coding agents (`Codex`, `Claude`, etc.), shell terminals, and graphical Wayland apps.
- **Controls:** Top bar with `←` (`PanelIcon` `Icons.Chevron` → `returnToLauncher()`, preserves live PTY session in `TerminalWindows`) and `✕` (`PanelIcon` `Icons.Close` → `closeTerminal()`, terminates task), floating `⌨` (`KeyboardButton`), and OWL-driven `ExtraKeys` (`keybar.owl`: `Esc`, `Tab`, `Ctrl`, `Alt`, arrows, paste) when IME is visible.
- **Back & IME Behavior:** `BackHandler` (`LinuxWindowActivity.kt:118-121`) hides soft keyboard first (`if (keyboard?.showing == true) keyboard.hide()`), then calls `returnToLauncher()`.
- **Bugs & Accessibility Gaps (`VERIFIED`):**
  1. `PanelIcon` (`←` and `✕`) hit target is **`32.dp × 32.dp`** (`Components.kt:229-230`), `KeyboardButton` is **`40.dp × 40.dp`** without `contentDescription` (`LinuxWindowActivity.kt:386-401`).
  2. `KeyboardSink.softKeyboard` stays `true` when Android's system Back dismisses IME directly without calling `KeyboardSink.hide()` (`Keyboard.kt:265-276`).
  3. OS process death while backgrounded in Recents destroys `runtime.terminalWindows` and causes tapping the Recents card to exit silently (`LinuxWindowActivity.kt:109-111`).

### `S20` — Dual-Space File Manager (`FilesScreen`)
- **Files:** `FilesActivity.kt`, `ui/files/FilesScreen.kt:69-400`, `ui/files/FilesFs.kt`, `ui/files/FilesChrome.kt`
- **Purpose:** Unified browser for Linux guest filesystem (`~/`, `/`) and granted Android SAF folders (`PhoneFolders`), supporting search, multi-select, copy/move/rename/delete, image viewer, Android `ACTION_VIEW` / share via `FileProvider`, and opening text files in `S21`.

### `S21` — Built-in Code & Config Editor (`EditorScreen`)
- **Files:** `EditorActivity.kt`, `ui/files/EditorScreen.kt`, `ui/files/EditorText.kt`
- **Purpose:** Edits `.owl`, `.toml`, `.sh`, Markdown, and Linux config files; replies to `omarchy-edit` FIFO on close so interactive CLI tools (`git commit`) resume cleanly.

### `S22` — Voice Agent Interface (`VoiceScreen`)
- **Files:** `VoiceActivity.kt`, `ui/voice/VoiceScreen.kt:1-1332`, `voice/VoiceSession.kt`, `voice/AgentLink.kt`
- **Purpose:** Hands-free / push-to-talk multimodal conversation with any of 18 ACP/stdio coding agents, including image attachment, live tool-step stream (`LinkEvent.Step`), interactive tool permission approval prompts (`LinkEvent.Ask`: Allow / Always / Deny), multi-choice agent questions (`LinkEvent.Question`), and optional offline 670 MB NVIDIA Parakeet TDT STT + Supertonic TTS model download.
