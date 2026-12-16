# Performance, Hardware Compatibility & 3-Profile Architecture

Target primary device: **Xiaomi Redmi 14C** (Android / Xiaomi HyperOS).

---

## 1. Redmi 14C Hardware Reality & Architectural Implications (`VERIFIED`)

| Component | Redmi 14C Specification | Direct Impact on Kerno Architecture |
| :--- | :--- | :--- |
| **SoC / CPU** | MediaTek Helio G81-Ultra (`2× Cortex-A75 @ 2.0 GHz` + `6× Cortex-A55 @ 1.8 GHz`) | Single-core JVM/Compose layout and PRoot syscall `ptrace` overhead are ~3–4× slower than flagship Cortex-X4/Oryon cores. Heavy per-frame allocations drop 60/120 Hz frames immediately. |
| **GPU** | **ARM Mali-G52 MC2 (Bifrost v7)** | **CRITICAL FINDING:** `linux/GpuDrivers.kt` only accelerates **Mali Valhall v10+** (`PanVK-kbase`) and **Adreno 6xx+** (`Turnip`). Redmi 14C's Mali-G52 is **not supported** for Linux hardware Vulkan/Zink and always falls back to CPU `llvmpipe`/`lavapipe` (`ARCHITECTURE.md:179-186`). Full-screen C `frost` blur (`pixels.c`) and complex AGSL `Shader` widgets must also be disabled by default in `LITE`. |
| **RAM & OS Policy** | `4 GB / 6 GB / 8 GB LPDDR4X` + aggressive Xiaomi HyperOS LMKD / battery killer | Background processes >150–200 MB PSS are aggressively killed when another heavy app (Chrome/Camera) opens. Local 670 MB `Parakeet` ONNX STT or 1.7 GB local `Hermes` runtime will trigger OOM / background kills on the 4 GB SKU. |
| **Storage** | `128 / 256 GB eMMC 5.1` | Sequential reads are decent (~250 MB/s), but random small-file writes (`tar` unpacking 40,000 Arch files or `npm`/`mise` hardlink trees under PRoot) are bottlenecked by eMMC IOPS and heat up the SoC. |

---

## 2. Three-Profile Modularity Audit (`LITE` / `HYBRID` / `POWER`)

Single APK (`ADR-002`) with progressive capability activation:

| Capability / Cost | `LITE` (Default on Install) | `HYBRID` (Phone + Remote PC/VPS) | `POWER` (On-Device Linux & Models) | Current Code Readiness at `9951fc9` |
| :--- | :--- | :--- | :--- | :--- |
| **Launcher Core, App Drawer, Local Search, Pure OWL Widgets** | Enabled | Enabled | Enabled | `VERIFIED` — Works without Linux (`ARCHITECTURE.md:10-12`). |
| **Local Markdown / Obsidian SAF Bridge** | Enabled | Enabled | Enabled | `PARTIAL` — `PhoneFolders.kt` SAF ready; indexer & viewer `PLANNED`. |
| **Cloud / Direct HTTPS `ProviderAdapter`** | Optional (API key / OAuth) | Enabled | Enabled | `PLANNED` — Currently no native Kotlin LLM HTTP client. |
| **Background 70–80 MB Theme Pack Download (`themes.ensureRelease`)** | **Must be OFF** (bundle 4–6 lightweight themes in APK) | Off (fetch on demand only) | On demand | **GAP (`VERIFIED`):** `Runtime.kt:292, 310` currently downloads ~70–80 MB automatically even without Linux! |
| **Remote Agent Control (`Hermes` / `ORCA` / `Codex` on PC/Server)** | Optional | **Primary Mode** (WSS/HTTPS client, <15 MB RAM) | Enabled | **GAP (`VERIFIED`):** Current `ComputerLink.kt:59` requires guest `sshd` inside installed Linux! Needs pure-Kotlin `RuntimeAdapter`. |
| **Native JNI Libraries (`libscene3d`, `libpixels`, `libwlbridge`, `libterminal`)** | Load lazily only when a widget uses 3D/frost or terminal opens | Lazy | Loaded | `PARTIAL` — `libpixels`, `libterminal`, `libaap` are lazy, **but** `App.kt:16` references `NativeMeshKernel` (`libscene3d.so`) and `Runtime.kt:106` constructs `WaylandServer` (`libwlbridge.so`) eagerly. |
| **Foreground Service (`LinuxService`) & PRoot Arch Linux (2.1 GB)** | **Never started** | **Never started** | Opt-in (`Settings › Linux`) | `VERIFIED` — `LinuxService` & `server.start()` only run when `bootstrap.wanted && !linuxStopped` (`Runtime.kt:294-303, 413-435`). |
| **Local `sherpa-onnx` Parakeet (670 MB) & Supertonic TTS** | **Never loaded** (uses Android OS speech if mic tapped) | Optional | Opt-in download, loaded only while `VoiceScreen` visible | `VERIFIED` — `ParakeetModel` downloads on explicit user action and stays unloaded until `Voice` opens (`ARCHITECTURE.md:300-301`). |

---

## 3. Existing Performance Optimizations Worth Preserving (`VERIFIED`)

Upstream Omalauncher already engineered critical low-end optimizations that **must not be broken** during UI redesign (`ARCHITECTURE.md:101-132`):
1. **Staggered Pager Tile Composition (`ui/home/HomeGrid.kt`):** Keeps `PAGES_KEPT_EITHER_SIDE = 2` and composes off-screen incoming page tiles *one tile per frame* (`TilesMadeOutOfSight`) once scrolling settles, cutting swipe latency from 17 ms to 2 ms.
2. **Pre-warmed Persistent Drawer (`ui/home/Launcher.kt`):** `AppDrawer` (`drawer.owl`) pre-composes 3 seconds after home settles and stays composed, avoiding a 120–220 ms first-open stall on budget Cortex-A55/A75 devices.
3. **Isolated `GraphicsLayer` for `ShaderNode` (`widgets/render/Canvas.kt`):** Prevents animated shaders from invalidating sibling home tiles, and caches static shaders offscreen.
4. **`derivedStateOf` in `StoreScreen.kt`:** Prevents per-keystroke disk `exists()` checks while typing in store search.

---

## 4. Measured vs. Unmeasured Metrics & Reproducible Benchmark Plan

### Measured Artifact Metrics (`VERIFIED`)
- **Signed Release APK Size (`yd-home-0.1.4.apk`):** **`22,519,416` bytes (`21.48 MiB`)** (`arm64-v8a` only, R8 minified, includes `libproot.so`, `libtalloc.so`, `libandroid-shmem.so`, `libwlbridge.so`, `libterminal.so` with `libghostty-vt`, `libscene3d.so`, `libpixels.so`, `libaap.so`, and `sherpa-onnx` JNI `.so`).
- **Previous Release (`yd-home-0.1.3.apk`):** **`22,515,320` bytes (`21.47 MiB`)**.
- **Required Disk for Optional Linux (`Bootstrap.kt:43-45`):** `900 MB` tarball staging + `2.1 GB` extracted rootfs (`3.0 GB` free space check).
- **Optional Parakeet STT Model (`ParakeetModel.kt`):** `~670 MB` in `noBackupFilesDir`.

### Unmeasured Runtime Metrics (`BLOCKED` — Redmi 14C Not Attached Over ADB During Audit)
`adb devices -l` returned `0` attached devices on `2026-12-15`. Therefore **Cold Start, Warm Start, Idle PSS/RAM, Search p95, Frame Jank, Thermal, and 24h Idle Battery** are currently `UNKNOWN` (unmeasured) and must be captured in `R0`/`R1` using the exact protocol below.

### Reproducible Redmi 14C ADB Benchmark Protocol
Run against a **release** build (`yd-home-0.1.4.apk` vs Xiaomi HyperOS Stock Launcher, airplane-mode & Wi-Fi runs, 10 iterations after 3 warmups):

```powershell
# 1. Cold & Warm Start Timing (Target Lite: Cold <= 1500 ms, Warm <= 400 ms)
adb shell am force-stop com.vivaladaniel.ydhome
adb shell am start -W -n com.vivaladaniel.ydhome/dev.omalauncher.MainActivity

# 2. Memory Footprint / PSS Breakdown (Target Lite Idle PSS <= 100 MB)
adb shell dumpsys meminfo com.vivaladaniel.ydhome

# 3. Compose Frame Timing & Jank (90th/95th/99th percentile frame time during 10 home swipes & drawer opens)
adb shell dumpsys gfxinfo com.vivaladaniel.ydhome reset
# [Run uiautomator2 swipe sequence]
adb shell dumpsys gfxinfo com.vivaladaniel.ydhome framestats

# 4. Idle CPU, Wakelocks & Battery Stats (24h Lite idle vs Power Linux idle)
adb shell dumpsys batterystats --reset
# [After idle window]
adb shell dumpsys batterystats com.vivaladaniel.ydhome
adb shell top -b -n 5 | Select-String "ydhome|proot"
```
