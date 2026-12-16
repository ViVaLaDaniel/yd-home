# Project State & Git Baseline

## 1. Repository & Branch State

| Property | Value | Status | Evidence |
| :--- | :--- | :--- | :--- |
| Local checkout | `C:\Users\wiwal\GIT\yd-home` | `VERIFIED` | `git status -sb` |
| GitHub `origin` | `https://github.com/ViVaLaDaniel/yd-home.git` | `VERIFIED` | `git remote -v` |
| Upstream remote | `https://github.com/SimonSchubert/omalauncher.git` | `VERIFIED` | `git remote -v` |
| Active base branch | `main` | `VERIFIED` | Tracks `origin/main` (0 ahead, 0 behind) |
| `HEAD` commit SHA | `9951fc9b104f2bafebf7295ae9c3d242bd35dc27` | `VERIFIED` | `git rev-parse HEAD` |
| Legacy branch | `preview` (`94cfc163240e546e606caf1fafebff49e7a8889d`) | `VERIFIED` | `git ls-remote --heads origin` |
| Documentation branch | `docs/project-state` (branched from `9951fc9`) | `VERIFIED` | Isolated worktree `C:\Users\wiwal\GIT\yd-home-docs-state` |
| Uncommitted local files on `main` | `docs/TZ-NEXT-RELEASE.md` (untracked), `local.properties` (gitignored) | `VERIFIED` | Preserved untouched in primary working tree |

### Canonical Branching Model (`ViVaLaDaniel/yd-home`)

- `main` — Stable release branch (protected baseline; matches tagged releases).
- `docs/project-state` — Architecture audit, technical handoff, and project-state documentation.
- `develop` — Future integration branch for gated `R0`–`R6` engineering work (`PLANNED`).
- `feature/*` — Scoped feature and bugfix branches merged via reviewed PRs (`PLANNED`).

---

## 2. Commit History (Fork Lineage on `main`)

All 16 commits from initial upstream import (`1d4ab87`) to `HEAD` (`9951fc9`):

| Commit SHA | Summary | Scope & Verification Status |
| :--- | :--- | :--- |
| `9951fc9` | Fix Android regression test invocation | Updates `scripts/test-android-terminal.py` CLI invocation (`VERIFIED` in CI run `49170434724`). |
| `d81aff6` | Document the Codex Android regression check `[skip ci]` | Updates `docs/YD-HOME-RELEASE.md` (`VERIFIED`). |
| `0164c24` | Keep Codex input and return to Y&D Home from the terminal | Modifies `LinuxWindowActivity.kt`, adds `terminal_return_to_launcher` / `terminal_close_session` across 17 locales, adds `scripts/test-android-terminal.py`; bumps to `0.1.4` (`versionCode = 5`). Code `IMPLEMENTED`; physical Redmi verification on `0.1.4` signing lineage still pending. |
| `7e46ac0` | Document persistent local release signing `[skip ci]` | Documents `YDHome/Signing` local signing flow (`VERIFIED`). |
| `6b64809` | Install signed updates from GitHub Releases | Rewrites `app/src/foss/kotlin/dev/omalauncher/LauncherUpdates.kt` for GitHub Releases download + SHA-256 + signer cert verification; deletes upstream `.github/workflows/release.yml`; bumps to `0.1.3` (`versionCode = 4`) (`IMPLEMENTED`, `LauncherUpdatesTest` in CI). |
| `2aa05d7` | Record successful Arch Linux setup on Redmi `[skip ci]` | Documents staged Arch setup on Redmi 14C (`0.1.1` preview) (`VERIFIED` doc). |
| `aaab843` | Record 0.1.2 APK and Redmi installation checks `[skip ci]` | Records `0.1.2` SHA-256 and certificate lineage mismatch vs `0.1.1` (`VERIFIED` doc). |
| `dd4a3ee` | Fix first-run branding and Arch Linux HTTPS download | Uses `R.string.app_name` in `Setup.kt:133` and switches `Bootstrap.kt:36` `ROOTFS_URL` to `https://ca.us.mirror.archlinuxarm.org/os/ArchLinuxARM-aarch64-latest.tar.gz` with `instanceFollowRedirects = false`; bumps to `0.1.2` (`VERIFIED` in code). |
| `8591b7a` | Record verification of the 0.1.1 APK `[skip ci]` | Docs update (`VERIFIED`). |
| `4e7ba95` | Update comment baseline after removing upstream notes | Adjusts `app/src/test/resources/comment-baseline.txt` (`VERIFIED`). |
| `275dbcb` | Record catalog compatibility and security scan scope `[skip ci]` | Adds `docs/YD-HOME-CATALOG-REVIEW.md` (`VERIFIED`). |
| `791cde1` | Harden catalog downloads and finish Y&D Home branding | Enforces `MAX_STORE_FILE = 24 MiB`, `followRedirects = false`, `PATH_SEGMENT` check in `Market.kt:51-60`; updates strings/icons; bumps to `0.1.1` (`VERIFIED`). |
| `9193bc6` | Record Android preview verification `[skip ci]` | Adds `docs/YD-HOME-RELEASE.md` (`VERIFIED`). |
| `ee5cb63` | Draft Y&D Home Play listing `[skip ci]` | Adds `docs/PLAY-LISTING-DRAFT.md` (`VERIFIED`). |
| `01398e2` | Prepare Y&D Home Android preview | Sets `applicationId = "com.vivaladaniel.ydhome"`, `0.1.0` (`versionCode = 1`), HTTPS-only OWL policy, `yd-home` alias in `PhoneBridge.kt`, points `Announcements` and `GitHubStars` to `ViVaLaDaniel/yd-home` (`VERIFIED`). |
| `1d4ab87` | Import Omalauncher v1.20.0 source (upstream `1d026c7`) | Complete upstream snapshot of `SimonSchubert/omalauncher` `v1.20.0` (`VERIFIED`). |

---

## 3. Fork Delta vs Upstream Omalauncher (`1d4ab87..9951fc9`)

- **Scale of diff:** `110 files changed, 1069 insertions(+), 520 deletions(-)` (`VERIFIED` via `git diff --stat 1d4ab87..9951fc9`).
- **What changed in our fork:**
  1. **Package Identity:** `applicationId` changed from `dev.omalauncher` to `com.vivaladaniel.ydhome` (`app/build.gradle.kts:26`), while `namespace = "dev.omalauncher"` (`app/build.gradle.kts:19`) and all 390 Kotlin package declarations remain `dev.omalauncher*`.
  2. **HTTPS Enforcement:** `Bootstrap.kt:36` moved Arch rootfs tarball from HTTP to `https://ca.us.mirror.archlinuxarm.org/...`; `WidgetServices.kt` / `Http.kt` / `Market.kt` enforce HTTPS and bounded non-redirected store fetches.
  3. **Self-Hosted App Updates & Announcements:** `LauncherUpdates.kt` (FOSS flavor) checks `https://api.github.com/repos/ViVaLaDaniel/yd-home/releases?per_page=20`, downloads `yd-home-<ver>.apk`, verifies byte length, GitHub `sha256:` asset digest, package name, higher `longVersionCode`, and exact `apkContentsSigners` match before invoking Android package installer. `Announcements.kt:103` and `GitHubStars.kt:47-48` point to `ViVaLaDaniel/yd-home`.
  4. **Local Release Signing Pipeline:** Removed upstream GitHub-hosted signing workflow (`.github/workflows/release.yml`); `.github/workflows/ci.yml` uploads unsigned `yd-home-github-unsigned` (`assembleFossRelease`) and debug `yd-home-preview` (`assemblePlayDebug`); maintainer signs locally on Windows via `scripts/publish-github-release.ps1`.
  5. **Terminal / Codex Return & Input Handling:** `LinuxWindowActivity.kt:118-121, 166-169, 200-208` separates `←` (`returnToLauncher()`, keeping session alive in Recents) from `✕` (`closeTerminal()`, calling `finishAndRemoveTask()`) and makes `BackHandler` dismiss soft keyboard before returning to launcher.
  6. **Partial Rebranding:** `app_name` is `Y&D Home`, launcher vector icon was updated (`ic_launcher_foreground.xml`), `PhoneBridge.kt:74` adds `yd-home` CLI alias alongside `omalauncher` and `phone`. However, **75 string files**, `Market.kt` (`SimonSchubert/omarchy-widgets`), `OmarchyRelease.kt` (`omacom/omarchy*`), `ThemeCatalog.kt` (`omarchy.org`), `Share.kt`, `AndroidManifest.xml:107`, and `HallOfFamePosts.kt` still point to upstream Omalauncher/Omarchy (`VERIFIED`).

---

## 4. Application Build & Artifact Metadata

| Attribute | Value | File Reference | Status |
| :--- | :--- | :--- | :--- |
| App Display Name | `Y&D Home` (working target name: `Kerno`) | `app/src/main/res/values/strings.xml:3` | `VERIFIED` |
| `namespace` | `dev.omalauncher` | `app/build.gradle.kts:19` | `VERIFIED` |
| `applicationId` | `com.vivaladaniel.ydhome` | `app/build.gradle.kts:26` | `VERIFIED` |
| `versionName` | `0.1.4` | `app/build.gradle.kts:30` | `VERIFIED` |
| `versionCode` | `5` | `app/build.gradle.kts:29` | `VERIFIED` |
| `minSdk` | `29` (Android 10) | `app/build.gradle.kts:27` | `VERIFIED` |
| `targetSdk` | `37` | `app/build.gradle.kts:28` | `VERIFIED` |
| `compileSdk` | `release(37) { minorApiLevel = 1 }` (`android-37.1`) | `app/build.gradle.kts:20-22` | `VERIFIED` |
| Supported ABIs | `arm64-v8a` only | `app/build.gradle.kts:31` | `VERIFIED` |
| Product Flavors | `foss` (default, dimension `store`), `play` (dimension `store`) | `app/build.gradle.kts:42-49` | `VERIFIED` |
| Build Types | `debug` (pseudo-locales enabled), `release` (R8 minify + ProGuard) | `app/build.gradle.kts:80-88` | `VERIFIED` |
| JVM Targets | `:app` = JVM 11 (AGP default), `:owl` = Java 17 toolchain | `AGENTS.md`, `owl/build.gradle.kts` | `VERIFIED` |
| Gradle / AGP / Kotlin | Gradle `9.9.3`, AGP `9.5.3`, Kotlin `2.5.0`, Compose MP `1.13.0` | `gradle-wrapper.properties`, `libs.versions.toml` | `VERIFIED` |
| NDK / CMake | NDK `30.0.16248370`, CMake `3.22.1` | `scripts/fetch-proot.sh:25`, `scripts/fetch-sherpa.sh:18` | `VERIFIED` |

---

## 5. Published GitHub Releases & Signing State

Verified via `gh release view` against `ViVaLaDaniel/yd-home`:

1. **`v0.1.4` (`Latest`, published `2026-12-13T22:28:12Z`)** — `VERIFIED`
   - Target commit: `9951fc9b104f2bafebf7295ae9c3d242bd35dc27`
   - Asset: `yd-home-0.1.4.apk` (`22,519,416` bytes / `21.48 MiB`)
   - APK SHA-256: `46c5b262f9a4b8e2f06372429bf68b847d1310eab1bf03ff75148635fdcf0dd4`
   - Companion asset: `SHA256SUMS` (`84` bytes)
2. **`v0.1.3` (published `2026-12-13T21:53:42Z`)** — `VERIFIED`
   - Target commit: `6b64809caa8edb297be7b22f6eb17f66fafc6726`
   - Asset: `yd-home-0.1.3.apk` (`22,515,320` bytes / `21.47 MiB`)
   - APK SHA-256: `f12154e1958313d5c66266e38f825f7c382db1ff2949be92fd356d0cda0ce38f` (asset digest `f12154e1958313d5c66266e38f825f7c382db1ff29a8edb5bc9997b014b0b827`)
   - Release signing certificate SHA-256 (documented in `docs/YD-HOME-RELEASE.md:49`): `cffd32013f828724e04b83f80c3c793b96fdba3f87334baf540c9a2f0012ea18` (stored outside Git under maintainer's Windows profile; never exposed to CI).

> [!IMPORTANT]
> **Signing Lineage Constraint on Redmi 14C:** The physical Redmi 14C currently holds an earlier `0.1.1` CI debug preview signed with a different debug certificate (`docs/YD-HOME-RELEASE.md:35, 47, 55`). Android forbids in-place upgrades across mismatched signing certificates without uninstalling (which wipes `files/arch` and user widgets). Testing `v0.1.3` → `v0.1.4+` signed upgrades requires either a second device/work profile or backing up user data before switching the device onto the persistent GitHub release signing lineage.
