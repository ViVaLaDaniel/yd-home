# Known Issues & Technical Debt Backlog (`9951fc9`)

Consolidated, deduplicated register of all verified bugs, security vulnerabilities, build blockers, UX/accessibility defects, and remaining upstream couplings.

---

## `P0` — Release & Security Blockers (`R0`)

| ID | Category | Location (`File:Line`) | Description | Status |
| :--- | :--- | :--- | :--- | :--- |
| **`ISS-P0-01`** | Security (Tar-Slip) | `linux/Bootstrap.kt:480-496` | `Bootstrap.extract()` creates files (`File(root, name)`), symlinks (`Os.symlink`), and hardlink copies without canonical `root.inside(...)` path validation. | `VERIFIED` (Open) |
| **`ISS-P0-02`** | Security (Supply Chain) | `linux/Bootstrap.kt:36, 401-463` | `ArchLinuxARM-aarch64-latest.tar.gz` (both downloaded and external `/sdcard/Android/data/...` staged) has no SHA-256 or PGP `.sig` verification before extraction. | `VERIFIED` (Open) |
| **`ISS-P0-03`** | Local Build Blocker | `app/build.gradle.kts:138-148`, `scripts/fetch-sherpa.sh` | Missing gitignored `app/libs/sherpa-onnx.aar` on Windows blocks local `:app:testFossDebugUnitTest` and `:app:lint*` until built once via WSL2/POSIX. | `BLOCKED` locally (`PASS` in CI) |

---

## `P1` — Stability, Memory, Lifecycle & Core UX Issues (`R0`–`R1`)

| ID | Category | Location (`File:Line`) | Description | Status |
| :--- | :--- | :--- | :--- | :--- |
| **`ISS-P1-01`** | Network / Bootstrap | `linux/Bootstrap.kt:410, 436` | `obtainTarball()` disables HTTP redirects and aborts on `301`/`302` HTTPS mirror redirects instead of following bounded HTTPS-only redirects. | `VERIFIED` (Open) |
| **`ISS-P1-02`** | Memory / OOM | `widgets/Market.kt:403-419` | `StoreImages.fetched` caches raw downloaded image `ByteArray` objects in an unbounded `HashMap` with zero eviction. | `VERIFIED` (Open) |
| **`ISS-P1-03`** | Codex / Process Death | `LinuxWindowActivity.kt:108-112`, `TerminalWindows.kt:39-49` | Terminal IDs are keyed per OS process (`$process-$next`). If HyperOS kills the background process while Codex is in Recents, tapping the Recents card silently exits (`finishAndRemoveTask()`). | `VERIFIED` (Open) |
| **`ISS-P1-04`** | Codex / IME State | `ui/Keyboard.kt:265-276, 425-434` | When Android's system Back dismisses the soft keyboard directly, `KeyboardSink.softKeyboard` stays `true` (out of sync with `WindowInsetsCompat.Type.ime()`). | `VERIFIED` (Open) |
| **`ISS-P1-05`** | Test Determinism | `owl/src/test/.../LangTest.kt:147` | `LangTest > todayReadsOpenMeteo` fails on non-English (`ru_RU`) host JVMs unless `-Duser.language=en -Duser.country=US` is set. | `VERIFIED` (Open) |
| **`ISS-P1-06`** | Unwanted Traffic in Lite | `Runtime.kt:292, 310`, `OmarchyRelease.kt:58-123` | `themes.ensureRelease()` automatically downloads **~70–80 MB** of Omarchy wallpapers in background after first-run setup even when Linux is disabled (`LITE` mode). | `VERIFIED` (Open) |
| **`ISS-P1-07`** | Accessibility (<48dp) | `ui/Components.kt:160, 229, 242, 254, 394`, `LinuxWindowActivity.kt:393` | `PanelIcon` (`32dp`), `ClearTextButton` (`32dp`), `RefreshButton` (`32dp`), `BracketAction` (`~32dp`), `OverlayPanel` close (`~34dp`, no `contentDescription`), and `KeyboardButton` (`40dp`, no `contentDescription`) are below Android's 48dp minimum. | `VERIFIED` (Open) |
| **`ISS-P1-08`** | Device Signing Lineage | Redmi 14C physical phone (`docs/YD-HOME-RELEASE.md:35, 47`) | Existing `0.1.1` debug preview on Redmi 14C uses a different certificate than `0.1.3`/`0.1.4` GitHub releases (`cffd3201...`), preventing in-place APK update without a secondary test profile/device or data backup. | `VERIFIED` (Operational constraint) |

---

## `P2` — Branding, Responsive Layout, Hybrid Architecture & Test Gaps (`R1`–`R4`)

| ID | Category | Location (`File:Line`) | Description | Status |
| :--- | :--- | :--- | :--- | :--- |
| **`ISS-P2-01`** | Upstream Branding & URLs | 75 `res/values*/strings*.xml` files, `Market.kt:45-48`, `Share.kt:27`, `AndroidManifest.xml:107`, `ThemeCatalog.kt:155`, `HallOfFamePosts.kt:71`, `20-fetch.owl:512` | User-facing strings, widget/theme store URLs, deep links, and dead `HallOfFamePosts` still reference `Omarchy`, `Omalauncher`, and `SimonSchubert`. | `VERIFIED` (Open) |
| **`ISS-P2-02`** | GPL/MIT Source Pointers | `ui/settings/LicensesScreen.kt:71, 96` | Source links for `patches/proot` and `scripts/mesa` still point to `SimonSchubert/omalauncher` instead of `ViVaLaDaniel/yd-home`. | `VERIFIED` (Open) |
| **`ISS-P2-03`** | Narrow Screen Layout | `ui/settings/StyleScreen.kt:818, 901` | Fixed `LabelWidth = 104.dp` and `40.dp` `NumberSlider` squeeze controls and wrap Russian/German labels awkwardly on 360dp screens. | `VERIFIED` (Open) |
| **`ISS-P2-04`** | Hybrid Blocker | `linux/ComputerLink.kt:59`, `ui/settings/LinkComputer.kt:110` | `ComputerLink` relies on guest `sshd` inside PRoot Arch Linux, making desktop pairing unavailable in `LITE`/`HYBRID` without a pure-Kotlin `RuntimeAdapter`. | `VERIFIED` (Architectural limitation) |
| **`ISS-P2-05`** | Hardware GPU Limit | `linux/GpuDrivers.kt:149, 165` | PanVK requires Mali v10+; Redmi 14C's Mali-G52 MC2 (Bifrost v7) cannot use Linux hardware Vulkan/Zink and runs CPU `llvmpipe`. | `VERIFIED` (Hardware limitation) |
| **`ISS-P2-06`** | Test Coverage Gaps | `app/src/androidTest` (absent), `scripts/test-android-terminal.py:13-14, 108` | Zero Compose UI tests; `test-android-terminal.py` hardcodes `en|ru|uk` strings and `"Y&D Home Codex,.*"` Recents pattern. | `VERIFIED` (Open) |
| **`ISS-P2-07`** | Onboarding Gap | `ui/settings/Setup.kt` | First-run `SetupScreen` does not offer or explain setting the app as Android's default home launcher (`ACTION_HOME_SETTINGS`). | `VERIFIED` (Open) |

---

## `P3` — Minor Code Polish

- **`ISS-P3-01` (`ui/BrowserView.kt:181`):** `EmbeddedBrowser.load()` checks `link.startsWith("https://")` case-sensitively (`HTTPS://` ignored).
- **`ISS-P3-02` (`LinuxWindowActivity.kt:200-203`):** `returnToLauncher()` uses `startActivity(...)` instead of `InstantActivity.startInstantly(...)`, causing inconsistent transition animation vs Wayland app windows (`backInstantly()`).
- **`ISS-P3-03` (`linux/GpuDrivers.kt:247, 259` & `net/Http.kt:66`):** Add `--proto '=https' --proto-redir '=https'` to `curl` calls and explicit `https://` assertion inside `openHttp()`.
