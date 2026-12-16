# Dependency & Supply-Chain Map

Complete inventory of build-time Gradle plugins, Maven libraries, native C/Zig dependencies, build-script downloads, and runtime network artifacts at commit `9951fc9`.

---

## 1. Build Tooling & Gradle Plugins (`VERIFIED`)

| Tool / Plugin | Version | Source | Notes |
| :--- | :--- | :--- | :--- |
| Gradle Wrapper | `9.9.3` | `gradle/wrapper/gradle-wrapper.properties` | `networkTimeout=10000` |
| Android Gradle Plugin (AGP) | `9.5.3` | `gradle/libs.versions.toml:2` | `com.android.application` |
| Kotlin (`kotlin-compose`, `kotlin-jvm`) | `2.5.0` | `gradle/libs.versions.toml:3` | `:app` JVM 11, `:owl` JVM 17 |
| Android SDK `compileSdk` / `targetSdk` | `37.1` / `37` (`minSdk 29`) | `app/build.gradle.kts:20-28` | Installed locally at `%LOCALAPPDATA%\Android\Sdk` |
| Android NDK | `30.0.16248370` | `scripts/fetch-proot.sh:25` | Shared by `proot`, `sherpa-onnx`, and `CMakeLists.txt` |
| CMake | `3.22.1` | `scripts/fetch-sherpa.sh:18` | Used for JNI libraries and `sherpa-onnx` |
| Zig (for `libghostty-vt`) | Pinned in `scripts/fetch-ghostty-vt.sh` | `ziglang.org/download/` | Downloaded on demand by `fetch-ghostty-vt.sh` |

---

## 2. Maven / JVM Dependencies (`gradle/libs.versions.toml`) (`VERIFIED`)

The project keeps an extraordinarily small Maven dependency footprint (12 libraries total; **no OkHttp, no Retrofit, no Room, no Hilt, no Material3, no DataStore, no WorkManager**):

| Coordinate | Version | License | Used In | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| `androidx.activity:activity-compose` | `1.13.0` | Apache-2.0 | `:app` | Activity Compose host & `BackHandler` |
| `androidx.navigationevent:navigationevent` | `1.2.0` | Apache-2.0 | `:app` | Predictive back / navigation events |
| `androidx.fragment:fragment` | `1.9.1` | Apache-2.0 | `:app` | AndroidX activity/permission plumbing |
| `org.jetbrains.compose.runtime:runtime` | `1.13.0` | Apache-2.0 | `:app` | Compose state & recomposition runtime |
| `org.jetbrains.compose.foundation:foundation` | `1.13.0` | Apache-2.0 | `:app` | Layout, lazy lists/grids, pagers, gestures, text |
| `org.jetbrains.compose.ui:ui` | `1.13.0` | Apache-2.0 | `:app` | Canvas, graphics layers, focus, key input |
| `org.apache.commons:commons-compress` | `1.28.0` | Apache-2.0 | `:app` | `TarArchiveInputStream` for Arch rootfs extraction |
| `com.caverock:androidsvg-aar` | `1.4` | Apache-2.0 | `:app` | SVG vector rendering for icons & OWL images |
| `com.google.zxing:core` | `3.5.4` | Apache-2.0 | `:app` | QR code generation (`ShareWidgetScreen`, `LinkComputer`) |
| `com.google.android.play:app-update` | `2.1.0` | Play SDK ToS (Proprietary) | `:app` (`play` flavor only!) | Play In-App Updates (`app/src/play/.../LauncherUpdates.kt`) |
| `org.json:json` | `20260814` | MIT-like (JSON License) | `:owl`, `:app` unit tests | JSON parsing in JVM `:owl` and unit tests |
| `junit:junit` | `4.13.2` | EPL-1.0 | `:owl` test, `:app` test | JVM unit test runner |

---

## 3. Fetched Build-Time Native Artifacts (Gitignored) (`VERIFIED`)

| Artifact | Build Script | Upstream Source & Pin | License | Local Status (`2026-12-15`) |
| :--- | :--- | :--- | :--- | :--- |
| `app/libs/sherpa-onnx.aar` | `scripts/fetch-sherpa.sh` | `k2-fsa/sherpa-onnx` (pinned commit) + `csukuangfj/onnxruntime-libs` | Apache-2.0 / MIT | **MISSING locally on Windows** (`BLOCKED` without WSL/POSIX build); cached & passing in GitHub CI |
| `app/src/main/cpp/ghostty-vt/` | `scripts/fetch-ghostty-vt.sh` | `ghostty-org/ghostty` @ `573c4a21e02311ae87844af26b6a7a179f82858e` (+ `simdutf`, `highway`, `wuffs`, `uucode`) | MIT / Apache-2.0 / Unicode-3.0 | Optional (`noterminal.c` fallback when absent, though required for built-in terminal) |
| `app/src/main/jniLibs/arm64-v8a/libproot.so`, `libproot-loader.so`, `libtalloc.so`, `libandroid-shmem.so` | `scripts/fetch-proot.sh` + `patches/proot/` | `termux/proot` `v5.1.107.105`, `samba.org` `talloc-2.5.0`, `termux/libandroid-shmem` `v0.7` | **GPL-2.0** (`proot` separate executable via `execve`), **LGPL-3.0** (`talloc`), **BSD-3-Clause** (`shmem`) | Optional for debug lint/tests; **mandatory** for `pre*ReleaseBuild` (`app/build.gradle.kts:102-105`) |

> [!WARNING]
> **GPL-2.0 / LGPL-3.0 Compliance Boundary:** `libproot.so` is GPL-2.0 and executed as a separate child binary via `execve` (not linked into `libwlbridge.so` or the JVM process). Every binary distribution **must** preserve the GPL-2.0 / LGPL-3.0 license texts and a valid link to the exact `patches/proot` and build scripts in `LicensesScreen.kt` (`lines 70-88`) and `THIRD_PARTY.md`. Currently `LicensesScreen.kt:71` and `:96` still point to `SimonSchubert/omalauncher/tree/main/...` and should be updated to `ViVaLaDaniel/yd-home/tree/main/...` (or tagged release commit) whenever patches or repo paths change.

---

## 4. Runtime Network Endpoints & Integrity Verification (`VERIFIED`)

| Feature | File & Line | Host / URL | Integrity Check | Status / Ownership |
| :--- | :--- | :--- | :--- | :--- |
| FOSS APK Self-Updater | `app/src/foss/.../LauncherUpdates.kt:185, 207` | `https://api.github.com/repos/ViVaLaDaniel/yd-home/releases` + `github.com` / `*.githubusercontent.com` | HTTPS host allowlist + exact size + `sha256:` digest + package/versionCode + `apkContentsSigners` cert equality | **Owned (`ViVaLaDaniel`)** — `VERIFIED` |
| Announcements | `net/Announcements.kt:103` | `https://raw.githubusercontent.com/ViVaLaDaniel/yd-home/main/store/announcements.json` | HTTPS only, JSON schema parse | **Owned (`ViVaLaDaniel`)** — `VERIFIED` |
| GitHub Stars chip | `net/GitHubStars.kt:47-48` | `https://api.github.com/repos/ViVaLaDaniel/yd-home` | HTTPS only | **Owned (`ViVaLaDaniel`)** — `VERIFIED` |
| Widget / App / Face / Panel / Theme Store | `widgets/Market.kt:45-60`, `ThemeCatalog.kt:80` | `https://simonschubert.github.io/omarchy-widgets/` | HTTPS, `followRedirects = false`, `24 MiB` cap, entry `sha256` verified on install | **Upstream (`SimonSchubert`)** — Needs migration decision |
| Shared Widget Deep Links & Paste | `owl/.../Share.kt:27`, `Paste.kt:25` | `https://simonschubert.github.io/omarchy-widgets/w#...`, `https://dpaste.com/api/v2/` | Compiler + static `Review` + user confirmation | **Upstream / Third-party** |
| Bundled Theme Wallpapers (~70–80 MB) | `theme/OmarchyRelease.kt:122-123` | `https://raw.githubusercontent.com/omacom/omarchy-themes-backgrounds/<REF>/...` & `omacom/omarchy/<REF>/...` | Exact byte size check (`assets/omarchy-files.txt`), **no SHA-256** | **Upstream (`omacom`)** — Eager background fetch! |
| Hall of Fame X/Twitter feed | `ui/settings/HallOfFamePosts.kt:71` | `https://raw.githubusercontent.com/SimonSchubert/omalauncher/main/app/src/main/assets/halloffame.txt` | Regex tweet ID filter | **Upstream (`SimonSchubert`)** — Remove/replace |
| Arch Linux ARM Rootfs (~830 MB) | `linux/Bootstrap.kt:36, 401-423` | `https://ca.us.mirror.archlinuxarm.org/os/ArchLinuxARM-aarch64-latest.tar.gz` | HTTPS (`followRedirects = false`), Content-Length check, **NO SHA-256 or PGP verification** | **Arch Linux ARM Mirror** — **P0 Integrity & Tar-Slip risk** |
| `cliamp` Linux player | `linux/Bootstrap.kt:70-72` | `https://github.com/bjarneo/cliamp/releases/download/v2.3.0/cliamp-linux-arm64` | Pinned `CLIAMP_SHA256` | Third-party OSS — `VERIFIED` |
| Mali & Adreno Vulkan Drivers | `linux/GpuDrivers.kt:149, 165` | `zenithblue-oss/panvk-kbase-android` (`v26.3.1`), `lfdevs/mesa-for-android-container` (`turnip-26.3.0`) | Pinned `sha256sum -c` | Third-party OSS — `VERIFIED` |
| Parakeet STT & Supertonic TTS Models | `voice/ParakeetModel.kt:8, 18`, `SupertonicModel.kt:8` | `huggingface.co/csukuangfj*`, `github.com/k2-fsa/sherpa-onnx` | Exact byte size + pinned SHA-256 per model part | Third-party OSS — `VERIFIED` |
| Coding Agent Installers | `linux/Agents.kt:63-137` | `mise.run`, npm registry, GitHub Releases, `hermes-agent.nousresearch.com/install.sh`, `api.meta.ai`, `prod.download.cli.kiro.dev`, `static.devin.ai` | HTTPS transport (`curl -fsSL` / `mise`); `install.sh` piped to `bash` for Hermes | Third-party Vendor CLIs |
