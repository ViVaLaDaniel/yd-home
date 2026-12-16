# Current System Architecture (Code-Verified at `9951fc9`)

This document describes the **actual runtime architecture** implemented in `ViVaLaDaniel/yd-home` at commit `9951fc9`, not the proposed target architecture.

---

## 1. Architectural Overview

The application is a **two-module Gradle build** (`:app` and `:owl`) backed by **five JNI native shared libraries** (built via CMake in `app/src/main/cpp/CMakeLists.txt`), **gitignored prebuilt/fetched native payloads** (`libproot.so` + `libtalloc.so` + `libandroid-shmem.so`, `libghostty-vt`, and `sherpa-onnx.aar`), and an **optional user-space Arch Linux ARM rootfs** executed without root via PRoot.

### Key Architectural Facts (`VERIFIED`)

1. **Single Service Locator (`Runtime`):** `App` (`App.kt:11-31`) holds `val runtime by lazy { Runtime(this) }`. There is **no Hilt/Dagger, no AndroidX `ViewModel`, no `Room`/SQLite database, no Jetpack `DataStore`, and no `WorkManager`** (`gradle/libs.versions.toml:15-28`). All state is held in Kotlin objects, `SharedPreferences`, `Versioned` JSON files (`upgrade/Versioned.kt`), TOML files (`theme/Toml.kt`), and Compose `mutableStateOf` / Kotlin `StateFlow`.
2. **Compose Multiplatform UI:** Uses `org.jetbrains.compose.{runtime,foundation,ui}:1.13.0` (custom primitives in `ui/Components.kt` and `BasicText`/`BasicTextField` — **not** Material 3 `androidx.compose.material3`).
3. **Declarative OWL Engine (`:owl`):** Not just home-screen widgets — the **app drawer** (`drawer.owl`), **recent app strip** (`strip.owl`), **swipe-down control center** (`controls.owl`), **terminal extra-keys bar** (`keybar.owl`), **full-screen home pages** (`face`), and **standalone micro-apps** (`OwlAppActivity`) all run on the OWL interpreter (`Compiler.LEVEL = 31`).
4. **In-Process Wayland Compositor + Built-in VT Terminal:**
   - Graphical Linux apps render via `WaylandServer` (`wayland/`) + `wlbridge.c` (`wl_shm` shared-memory buffers) into per-window `LinuxWindowActivity` tasks (`documentLaunchMode="always"`).
   - Terminal & CLI coding agent sessions (`Codex`, `Claude Code`, etc.) run in the built-in terminal (`TerminalSession` + `pty.c` + `vt.c` wrapping `libghostty-vt`) rendered by `NativeTerminalView` inside `LinuxWindowActivity` (aliased per agent in `AndroidManifest.xml:177-335` for distinct Recents cards).
5. **Eager vs. Lazy Behavior on Cold Start (`PARTIAL` Lite Readiness):**
   - `App.onCreate()` (`App.kt:16`) eagerly assigns `NativeMeshKernel` (triggers `System.loadLibrary("scene3d")` on first 3D mesh use).
   - `Runtime` constructor (`Runtime.kt:101-258`) eagerly constructs `Proot`, `WaylandServer` (socket not bound until `onLinuxReady()`), `StyleStore`, `ThemeStore`, `AgentStore`, `Pacman`, `WidgetEngine`, `AndroidAppCatalog`, `Bootstrap`, and starts `androidApps.start()`.
   - `Runtime.start()` (`Runtime.kt:280-305`) runs `themes.ensureRelease()` (`Runtime.kt:292`) whenever `launcherReady` is true — **downloading ~70–80 MB of Omarchy theme wallpapers in the background even when Linux is NOT installed** (`VERIFIED` in `Runtime.kt:292, 310` and `OmarchyRelease.kt:58-109`).
   - `LinuxService` (foreground service), `WaylandServer.start()`, `AudioBridge`, `SessionBus`, `OpenBridge`, `PhoneBridge`, and `LinuxDns` start **only** when Linux is installed and not stopped (`Runtime.onLinuxReady()`, lines `413-451`).
   - `ComputerLink` and `DeviceSync` are `by lazy` (`Runtime.kt:137-139`), **but require guest `sshd` inside installed Arch Linux** (`ComputerLink.kt:59`, `LinkComputer.kt:110`).

---

## 2. Architecture Diagrams (Verified Against Code)

### 2.1. System Context Diagram

```mermaid
flowchart TD
    User["Android User"]
    subgraph Phone["Android 10+ ARM64 Device"]
        Kerno["Y&D Home / Kerno APK\n(com.vivaladaniel.ydhome)"]
        AndroidOS["Android OS Services\n(LauncherApps, SAF, Keystore,\nWebView, Speech, Bluetooth, Notifications)"]
    end

    subgraph ExternalNet["External Network Endpoints (HTTPS)"]
        GHReleases["GitHub Releases & Raw\n(ViVaLaDaniel/yd-home)"]
        WidgetCatalog["Upstream Widget & Theme Store\n(simonschubert.github.io/omarchy-widgets)"]
        OmarchyRepos["Upstream Theme Wallpaper Repos\n(raw.githubusercontent.com/omacom/*)"]
        ArchMirror["Arch Linux ARM Mirror & Pacman\n(ca.us.mirror.archlinuxarm.org)"]
        ModelHosts["Voice & GPU Blob Hosts\n(HuggingFace, GitHub Releases)"]
        AgentAPIs["Coding Agent CLIs & LLM APIs\n(mise.run, npm, OpenAI, Anthropic, etc.)"]
    end

    LANPeer["Linked Desktop / Peer Phone\n(SSH over LAN via ComputerLink)"]

    User -->|"Touch, Gestures, Voice, Keyboard"| Kerno
    Kerno <-->|"Intents, SAF Tree URIs, Media, Perms"| AndroidOS
    Kerno -->|"FOSS Update Check & Announcements"| GHReleases
    Kerno -->|"Catalog JSON & .owl Fetch"| WidgetCatalog
    Kerno -->|"70-80 MB Background Theme Sync"| OmarchyRepos
    Kerno -->|"Optional Rootfs & Packages"| ArchMirror
    Kerno -->|"Optional Parakeet/Supertonic & PanVK/Turnip"| ModelHosts
    Kerno <-->|"Agent Prompts & Tool Streams"| AgentAPIs
    LANPeer <-->|"SSH Port + NSD mDNS"| Kerno
```

### 2.2. Container Architecture

```mermaid
flowchart TB
    subgraph APK["Android Process (com.vivaladaniel.ydhome)"]
        UI["Jetpack Compose UI Layer\n(Home, Drawer, Store, Settings, Files, Voice)"]
        RT["Runtime Service Locator\n(App.runtime singleton)"]
        OWL["OWL Engine (:owl + widgets/)\nCompiler v31 + Compose Renderer"]
        Term["Built-in Terminal Engine\n(TerminalWindows + pty.c + libghostty-vt)"]
        WL["Kotlin Wayland Compositor\n(WaylandServer + wlbridge.c shm)"]
        Voice["Speech & TTS Engine\n(sherpa-onnx Parakeet/Supertonic + Android Speech)"]
        Sec["Android Keystore SecretBox\n(AES-256-GCM)"]
    end

    subgraph Storage["App & Shared Storage"]
        AppFiles["filesDir\n(widgets/, style/, home/, omarchy/, link/, arch/)"]
        NoBackup["noBackupFilesDir\n(670 MB Parakeet & Supertonic ONNX models)"]
        SAF["Android SAF Grants\n(PhoneFolders persisted tree URIs)"]
    end

    subgraph Guest["Optional PRoot Guest (files/arch)"]
        PRootBin["libproot.so\n(User-space syscall translator)"]
        ArchFS["Arch Linux ARM Userland\n(pacman, bash, foot, git, sshd, mise)"]
        CLIAgents["Installed CLI Agents\n(codex, claude, opencode, hermes, agy, ...)"]
    end

    UI <--> RT
    RT --> OWL
    RT --> Term
    RT --> WL
    RT --> Voice
    OWL --> Sec
    RT <--> AppFiles
    Voice <--> NoBackup
    RT <--> SAF
    Term <-->|"forkpty + proot"| PRootBin
    WL <-->|"Unix domain socket + shm fd"| ArchFS
    PRootBin --> ArchFS
    ArchFS --> CLIAgents
```

### 2.3. Component Architecture (`Runtime.kt` Wiring)

```mermaid
flowchart LR
    MainAct["MainActivity"] --> Runtime["Runtime"]
    LinuxWinAct["LinuxWindowActivity\n(+19 Agent Aliases)"] --> Runtime
    OwlAppAct["OwlAppActivity"] --> Runtime
    FilesAct["FilesActivity"] --> Runtime
    EditorAct["EditorActivity"] --> Runtime
    VoiceAct["VoiceActivity"] --> Runtime
    SettingsAct["SettingsActivity"] --> Runtime

    Runtime --> Apps["AndroidAppCatalog\n+ AppUsage"]
    Runtime --> Themes["ThemeStore + StyleStore\n+ OmarchyRelease + ThemeCatalog"]
    Runtime --> Widgets["WidgetEngine + HomeStore\n+ Market (x4 kinds)"]
    Runtime --> Boot["Bootstrap + Pacman\n+ Provisioner + StepJournal"]
    Runtime --> Proot["Proot + ProcShim\n+ LinuxDns + Gpu"]
    Runtime --> Bridges["PhoneBridge + OpenBridge\n+ AudioBridge + SessionBus"]
    Runtime --> Sync["ComputerLink + DeviceSync"]
    Runtime --> TermMgr["TerminalWindows\n+ TerminalTiles"]
    Runtime --> Wayland["WaylandServer\n+ WindowManager"]
    Runtime --> VoiceMgr["VoiceSession + AgentLink\n+ Speech + Speaker"]
    Runtime --> Upd["LauncherUpdates (foss/play)\n+ SystemUpdates + Announcements"]
```

### 2.4. Module & Native Dependency Graph

```mermaid
flowchart TD
    AppMod[":app (Android Application, JVM 11)"]
    OwlMod[":owl (Pure Kotlin JVM Library & CLI, JVM 17)"]

    subgraph NativeCMake["CMake Native Targets (app/src/main/cpp)"]
        LibWl["libwlbridge.so (wlbridge.c)"]
        LibScene["libscene3d.so (scene3d.c + mesh3d.c)"]
        LibPix["libpixels.so (pixels.c)"]
        LibProc["libprocstat.so (procstat.c)"]
        LibTerm["libterminal.so (pty.c + vt.c / noterminal.c)"]
        LibAap["libaap.so (aap.c Bluetooth L2CAP)"]
    end

    subgraph ExternalFetched["Fetched Build/Prebuilt Artifacts (Gitignored)"]
        Ghostty["libghostty-vt (Zig static/shared)"]
        Sherpa["app/libs/sherpa-onnx.aar (JNI + ONNX Runtime)"]
        PRootSo["jniLibs/arm64-v8a/libproot.so\n+ libproot-loader.so + libtalloc.so + libandroid-shmem.so"]
    end

    AppMod --> OwlMod
    AppMod --> LibWl
    AppMod --> LibScene
    AppMod --> LibPix
    AppMod --> LibProc
    AppMod --> LibTerm
    AppMod --> LibAap
    LibTerm --> Ghostty
    AppMod --> Sherpa
    AppMod -.->|"execve from nativeLibraryDir"| PRootSo
```

### 2.5. Data Flow Diagram

```mermaid
flowchart LR
    Sources["Data Sources\n(android.*, https://, wss://,\nproot cmd/stream/file, SAF)"]
    SecretBox["SecretBox (Android Keystore)\nAES-256-GCM"]
    WidgetInst["WidgetInstance\n(OWL Env + Budget 200k steps)"]
    ComposeTree["Compose Render Tree\n(WidgetTile / WidgetScreen)"]
    Persist["Versioned JSON & TOML\n(layout.toml, style.toml, .market.json)"]

    SecretBox -->|"Injects header/query secret\nto literal HTTPS host only"| Sources
    Sources -->|"JSON / Text / State"| WidgetInst
    Persist <-->|"Atomic tmp+rename"| WidgetInst
    WidgetInst -->|"Evaluated Node Tree"| ComposeTree
```

### 2.6. Application & Activity Lifecycle

```mermaid
stateDiagram-v2
    [*] --> AppOnCreate: Process Start
    AppOnCreate --> MainActivityOnCreate: HOME or LAUNCHER Intent
    MainActivityOnCreate --> RuntimeStart: runtime.start() (idempotent)

    state RuntimeStart {
        [*] --> CheckSetup
        CheckSetup --> SetupScreen: launcherReady == false
        CheckSetup --> DesktopScreen: launcherReady == true
        SetupScreen --> ThemeEnsureRelease: finishWelcome()
        DesktopScreen --> ThemeEnsureRelease: Background 70-80MB check
        DesktopScreen --> LinuxIdle: !bootstrap.wanted || linuxStopped
        DesktopScreen --> LinuxServiceActive: bootstrap.wanted && !linuxStopped
    }

    DesktopScreen --> LinuxWindowActivity: Launch Terminal / Codex / Wayland App
    LinuxWindowActivity --> DesktopScreen: Back arrow (Session kept in TerminalWindows)
    LinuxWindowActivity --> SessionClosed: Close X or process exit (finishAndRemoveTask)
    LinuxWindowActivity --> KilledByOS: Low RAM process death on Redmi 14C
    KilledByOS --> SilentFinish: Tap Recents card -> terminalWindows[id] == null -> finishAndRemoveTask()
```

### 2.7. Agent Execution Flow (Current Implementation)

```mermaid
sequenceDiagram
    participant U as User
    participant PB as PromptBar / VoiceScreen
    participant RT as Runtime
    participant TW as LinuxWindowActivity + TerminalWindows
    participant AL as VoiceSession + AgentLink (ACP / stream-json)
    participant PR as PRoot Guest (Arch ARM)

    alt Text Prompt from PromptBar
        U->>PB: Types prompt & submits
        PB->>RT: runtime.terminal("codex <quoted>; exec bash", "Codex", agent)
        RT->>TW: Opens CodexWindow (NEW_DOCUMENT task)
        TW->>PR: forkpty() -> libproot.so -> bash -> codex
        PR-->>TW: ANSI VT stream rendered via libghostty-vt
    else Voice / Structured Session via VoiceScreen
        U->>PB: Taps Mic / Voice
        PB->>AL: VoiceSession starts AgentLink (CodexLink / ClaudeLink / AcpLink)
        AL->>PR: Spawns agent stdio / ACP process via Proot
        PR-->>AL: JSON-RPC / stream-json events (Thinking, Step, Ask, Text, Done)
        AL-->>U: Displays bubbles, speaks TTS, prompts user on LinkEvent.Ask approval
    end
```

### 2.8. Linux / Android Integration Flow

```mermaid
flowchart LR
    subgraph AndroidSide["Android Host (Kotlin + JNI)"]
        PB["PhoneBridge\n(Unix socket /tmp/omalauncher.sock)"]
        OB["OpenBridge\n(URLs, FilesActivity, Editor FIFO)"]
        AB["AudioBridge\n(PulseAudio TCP/Unix -> AudioTrack)"]
        WL["WaylandServer\n(wayland-0 + wl_shm)"]
        PS["ProcShim + LinuxDns\n(/proc stat synthesis + resolv.conf)"]
        SF["PhoneFolders (SAF)"]
    end

    subgraph GuestSide["PRoot Arch Linux Guest"]
        OmaCLI["/usr/local/bin/omalauncher\n(aliases: yd-home, phone)"]
        XdgOpen["xdg-open / omarchy-edit / omarchy-files"]
        Pulse["PulseAudio Client Apps"]
        GuiApps["foot / GTK / Mesa Zink Apps"]
        BindMounts["Bind Mounts:\n~/.config/omalauncher/widgets -> files/widgets\n~/.local/share/omarchy -> files/omarchy\n/sdcard -> externalFiles"]
    end

    OmaCLI <-->|"JSON over socket (exit codes 0..4)"| PB
    PB <-->|"Persisted Tree URIs"| SF
    XdgOpen <-->|"FIFO & Intent bridge"| OB
    Pulse --> AB
    GuiApps <-->|"wl_shm fd passing"| WL
    PS --> GuestSide
    BindMounts <--> AndroidSide
```
