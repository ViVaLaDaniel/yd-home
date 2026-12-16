# Single Next Priority Action (`R0-1`)

Following the strict execution loop:
`CURRENT STAGE → CURRENT TASK → DEFINITION OF DONE → EVIDENCE → QUALITY GATE → NEXT TASK`

---

## 1. `CURRENT STAGE`
**`R0 — Build Reproducibility, Test Determinism & P0 Security Hardening`**

*(Full project-state audit and architecture handoff `v1.0.0` are now complete on branch `docs/project-state`.)*

---

## 2. `CURRENT TASK` (`R0-1`)
**Unblock full local `:app` Gradle verification on Windows + fix `LangTest` locale determinism + patch `SEC-P0-01` (`Bootstrap.extract` Tar-Slip) with failing-first regression tests.**

Specifically, on a new branch `feature/r0-build-and-bootstrap-security` (branched from `main` `9951fc9`):
1. Build gitignored `app/libs/sherpa-onnx.aar` (and `app/libs/sherpa-onnx.aar.source`) via `scripts/fetch-sherpa.sh` using WSL2/Linux toolchain (or audited CI cache artifact matching `fetch-sherpa.sh` SHA-256) so `:app:testFossDebugUnitTest`, `:app:lintFossDebug`, and `:app:lintPlayDebug` execute locally on the Windows workstation.
2. Pin `Locale.US` in `owl/src/test/kotlin/dev/omalauncher/widgets/lang/LangTest.kt` (and add a dedicated localized weather assertion) so `:owl:test` passes `261+/261+` deterministically on Russian/German/non-US machines without CLI flags.
3. Write `BootstrapExtractSecurityTest` in `app/src/test/kotlin/dev/omalauncher/linux/` proving path traversal (`../`), escaping symlinks, and escaping hardlinks fail, then harden `Bootstrap.extract()` (`Bootstrap.kt:480-496`) and bounded HTTPS redirect handling in `Bootstrap.obtainTarball()` (`Bootstrap.kt:410`).

---

## 3. `DEFINITION OF DONE`
- `app/libs/sherpa-onnx.aar` is present locally (gitignored) and passes `:app:preFossDebugBuild` / `:app:prePlayDebugBuild` `.source` SHA-256 validation.
- `.\gradlew.bat :owl:test :app:testFossDebugUnitTest :owl:owlJar :app:lintFossDebug :app:lintPlayDebug --no-daemon` exits `0` on Windows with default OS locale (`ru_RU`).
- `BootstrapExtractSecurityTest` passes and covers regular-file `../` traversal, symlink directory escape, hardlink target escape, and HTTP downgrade redirect rejection.
- `CommentPolicyTest`, `HardcodedTextTest`, and `checkPlayDebugPermissions` pass with zero baseline inflation.

---

## 4. `EVIDENCE` Required to Close `R0-1`
- Exact Gradle console summary and JUnit XML counts for `:owl:test` and `:app:testFossDebugUnitTest`.
- `git diff` confirming zero changes to `applicationId`, signing configuration, `play-permissions.txt`, or `comment-baseline.txt` (unless comments shrunk).
- Green GitHub Actions CI run ID on the `feature/r0-build-and-bootstrap-security` PR.

---

## 5. `QUALITY GATE`
- **STOP** and do **not** start `R1` UI redesign, string rebranding, or store URL migration until `:app:testFossDebugUnitTest` and `:app:lintPlayDebug` are green locally and `SEC-P0-01` is closed.

---

## 6. `NEXT TASK` (After `R0-1` Gate Passes)
- **`R0-2`:** Fix `SEC-P1-02` (`Market.StoreImages.fetched` LRU byte cap), `ISS-P1-03` (`LinuxWindowActivity` / `TerminalWindows` Recents process-death restoration), and `ISS-P1-04` (`KeyboardSink.softKeyboard` `WindowInsets` sync on Back), followed by physical Redmi 14C verification via `scripts/test-android-terminal.py`.
