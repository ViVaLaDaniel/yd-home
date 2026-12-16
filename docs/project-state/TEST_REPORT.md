# Test Execution & Verification Report (`9951fc9`)

Empirical record of all Gradle tasks, unit tests, static checks, and device tests inspected and executed during the `2026-12-15` audit. **Nothing is marked tested unless actually executed.**

---

## 1. Local Test Environment (`VERIFIED`)

- **OS:** Windows 11 (`10.0 amd64`), PowerShell 5.1
- **JDKs Installed:**
  - Microsoft OpenJDK `17.0.21.103-hotspot` (`JAVA_HOME` + `-Dorg.gradle.java.installations.paths`, required by `:owl` Java 17 toolchain and `fetch-sherpa.sh`)
  - Microsoft OpenJDK `21.0.11.10-hotspot`
- **Android SDK Installed (`%LOCALAPPDATA%\Android\Sdk`):**
  - `cmdline-tools;latest` (Android CLI `1.1.17205650`)
  - `platform-tools` (`r37.0.3`, `adb.exe`)
  - `platforms;android-37.1`
  - `build-tools;36.0.0`
  - `ndk;30.0.16248370`
  - `cmake;3.22.1`
- **Gradle Wrapper:** Gradle `9.9.3` (`--no-daemon`)
- **Attached Physical Devices / Emulators:** `0` (`adb devices -l` returned empty list)

---

## 2. Verified Gradle Task Matrix & Execution Results

All task names were verified first via `.\gradlew.bat tasks --all`.

| Task / Script | Exact Command Executed | Result | Metrics / Root Cause | Status |
| :--- | :--- | :--- | :--- | :--- |
| **`:owl:owlJar`** | `.\gradlew.bat :owl:owlJar --no-daemon` | **PASS** | Built standalone CLI analyzer `owl/build/cli/owl.jar` | `VERIFIED` |
| **`:owl:test` (Host `ru_RU` locale)** | `.\gradlew.bat :owl:test --no-daemon` | **260 / 261 PASS** (`1 FAIL`) | `LangTest > todayReadsOpenMeteo` failed at `LangTest.kt:147` (`expected: "partly cloudy"`, host default locale leaked `"ru"` into `10-today.owl` `lang()`) | `VERIFIED` |
| **`:owl:test` (`en_US` locale)** | `.\gradlew.bat :owl:test --rerun-tasks --no-daemon "-Duser.language=en" "-Duser.country=US"` | **261 / 261 PASS** (`0 FAIL`, `55s`) | `AppSearchTest` (13), `BspTest` (5), `LangTest` (170), `ShaderCostTest` (5), `Space3dTest` (20), `MarketTest` (31), `ShareTest` (14), `SubmitTest` (3) | `VERIFIED` |
| **`:app:testFossDebugUnitTest`** | `.\gradlew.bat :app:testFossDebugUnitTest --no-daemon` | **BLOCKED** at `:app:preFossDebugBuild` | `app/build.gradle.kts:144`: `app\libs\sherpa-onnx.aar is missing; run scripts/fetch-sherpa.sh` | `BLOCKED` (Local Windows) |
| **`:app:lintFossDebug`** | `.\gradlew.bat :app:lintFossDebug --no-daemon` | **BLOCKED** at `:app:preFossDebugBuild` | Same `sherpa-onnx.aar` pre-build gate (`app/build.gradle.kts:138-148`) | `BLOCKED` (Local Windows) |
| **`:app:lintPlayDebug`** | Verified in task graph; blocked by same `prePlayDebugBuild` check locally | **BLOCKED** locally; **PASS** in GitHub CI | Passed in GitHub Actions run `49170434724` on `9951fc9` (`checkPlayDebugPermissions` + lint) | `BLOCKED` locally / `VERIFIED` in CI |
| **`:app:assemblePlayDebug`** | Verified in task graph; blocked by `sherpa-onnx.aar` locally | **BLOCKED** locally; **PASS** in GitHub CI | Produced `yd-home-preview` artifact in CI run `49170434724` | `BLOCKED` locally / `VERIFIED` in CI |
| **`:app:assembleFossRelease`** | Verified in task graph; requires `sherpa-onnx.aar` + `jniLibs/arm64-v8a/libproot.so` (`app/build.gradle.kts:102-105`) | **BLOCKED** locally; **PASS** in GitHub CI | Produced `yd-home-github-unsigned` in CI run `49170434724`; locally signed into `yd-home-0.1.4.apk` (`22,519,416` B) | `BLOCKED` locally / `VERIFIED` in CI |
| **`scripts/sanitize-c.sh`** | Inspected; requires Linux `gcc` with ASan + UBSan | **BLOCKED** locally on Windows; **PASS** in GitHub CI | Passed in GitHub Actions run `49170434724` (`ubuntu-latest`) | `BLOCKED` locally / `VERIFIED` in CI |
| **`scripts/test-android-terminal.py`** | Inspected (`117` LOC, `uiautomator2==3.11.1`) | **BLOCKED** (No ADB device connected + Redmi signing lineage mismatch) | Requires attached Android device with Arch + Codex shortcut and `v0.1.4` APK installed | `BLOCKED` (Hardware not attached) |

---

## 3. Deep Dive on Specific Blockers & Test Defects

### 3.1. `app/libs/sherpa-onnx.aar` Blocker (`app/build.gradle.kts:138-148`)
- **Why it blocks even JVM unit tests and Lint:** `app/build.gradle.kts:138` attaches a `doFirst` check to `tasks.matching { it.name.matches(Regex("pre\\w*(Debug|Release)Build")) }`, verifying both `app/libs/sherpa-onnx.aar` and `app/libs/sherpa-onnx.aar.source` (which must equal the SHA-256 of `scripts/fetch-sherpa.sh`).
- **How to unblock locally on Windows (`R0-1`):** Run `scripts/fetch-sherpa.sh` (and optionally `scripts/fetch-ghostty-vt.sh` + `scripts/fetch-proot.sh`) inside **WSL2 Ubuntu** (passing Linux JDK 17 + Android NDK `30.0.16248370` + CMake `3.22.1`) targeting `/mnt/c/Users/wiwal/GIT/yd-home`, which populates `app/libs/sherpa-onnx.aar` + `.source` and immediately unlocks `:app:testFossDebugUnitTest`, `:app:lintFossDebug`, `:app:lintPlayDebug`, and APK builds on Windows PowerShell!

### 3.2. `LangTest > todayReadsOpenMeteo` Locale Defect (`owl/src/test/.../LangTest.kt:147`)
- **Root Cause (`VERIFIED`):** `10-today.owl` chooses localized weather condition strings using OWL's `lang()` builtin (`Locale.getDefault().language`). `LangTest.todayReadsOpenMeteo` asserts English `"partly cloudy"` without pinning `Locale.setDefault(Locale.US)` in `@Before` / `try-finally` or configuring `tasks.test { systemProperty("user.language", "en"); systemProperty("user.country", "US") }` in `owl/build.gradle.kts`.
- **Fix (`R0`):** Pin `Locale.US` inside `LangTest` (with a separate explicit test for Russian/non-English `lang()` weather strings!) so `:owl:test` is 100% deterministic on every developer workstation regardless of OS language.

---

## 4. Required Regression Test Additions (`R0`–`R1`)

1. **`BootstrapExtractSecurityTest` (`app/src/test`):**
   - Reject tar entries with `../` (`../../evil`), absolute `/etc/...` paths escaping root, directory symlinks pointing outside `rootfs` followed by child writes, and hardlink targets pointing outside `rootfs` (`SEC-P0-01`).
   - Verify bounded HTTPS-only 301/302 redirect handling and HTTP downgrade rejection in `obtainTarball()` (`SEC-P1-01`).
2. **`StoreImagesCacheTest` (`app/src/test`):**
   - Feed 50 MB of synthetic image `ByteArray` entries into `StoreImages` and assert total retained `fetched` + `decoded` bytes never exceed configured LRU caps (`SEC-P1-02`).
3. **`KeyboardSinkInsetsSyncTest` & `TerminalProcessRestoreTest` (`app/src/test`):**
   - Verify `KeyboardSink.wanted` (`softKeyboard`) resets to `false` when IME `WindowInsets` transitions from visible to hidden via system Back.
   - Verify `LinuxWindowActivity` terminal intent carries relaunch metadata and restores cleanly when `terminalWindows[id]` is empty after simulated process death.
4. **Locale-Independent `test-android-terminal.py` + Compose UI Tests (`R1`):**
   - Add stable `testTag` / semantics identifiers to terminal `←`, `✕`, `⌨`, `PromptBar`, and `SetupScreen` so `uiautomator2` and Compose UI tests (`robolectric` / `compose-ui-test-junit4`) work across all 17 languages (`en`, `ru`, `de`, `uk`, etc.).
