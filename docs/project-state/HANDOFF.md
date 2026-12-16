# Multi-Agent Engineering Handoff Guide (`Kerno` / `ViVaLaDaniel/yd-home`)

Operational rules for **Codex** (accountable implementation/verification orchestrator), **ChatGPT** (product/architecture reviewer), **Gemini / Antigravity** (research, local workspace audit, Google Workspace sync, UI concepts), and **Worker Agents** (Devin, Kiro, ORCA).

---

## 1. Canonical Sources of Truth

1. **Executable Truth:** `https://github.com/ViVaLaDaniel/yd-home` (`main` @ `9951fc9`, local checkout `C:\Users\wiwal\GIT\yd-home`).
2. **Technical Audit & Architecture Truth:** `docs/project-state/` (on branch `docs/project-state`, to be merged via reviewed PR).
3. **Product & Visual Workspace:** Google Drive folder `Разработка проектов / Kerno (ex Y&D Home)` (`https://drive.google.com/drive/folders/1v4n4W7WqYCJdv7NngXvxUK9GCi2dcaqh`).
4. **Repository Coding Rules:** Root [`AGENTS.md`](../../AGENTS.md) — **mandatory reading before touching any `.kt`, `.c`, `.sh`, `.py`, or `.xml` file**.

---

## 2. Hard Invariants (What Every Agent Must Obey)

1. **Comment Policy (`CommentPolicyTest.kt`):**
   - Every `.kt`, `.kts`, `.c`, `.h`, `.sh`, and `.py` file is held to its exact line count in `app/src/test/resources/comment-baseline.txt`.
   - **Never** add explanatory comments or raise `comment-baseline.txt`. Comments are permitted *only* when starting with an external system name (`Android`, `Compose`, `proot`, `Wayland`, `Mesa`, `WebView`, etc.), an issue/URL (`#123`, `https://...`), or a license/tool directive. If you delete comments, shrink the baseline via `UPDATE_COMMENT_BASELINE=1`.
2. **UI String Localization (`HardcodedTextTest` + `scripts/add-string.py`):**
   - Never hardcode user-visible strings in Compose calls. Every UI string belongs in `app/src/main/res/values/strings_<area>.xml` **and all 16 `values-*` folders** (`ar, de, es, fa, fr, in, it, ja, ko, pl, pt, ru, tr, uk, vi, zh`).
   - German (`values-de`) uses lowercase wherever English does, and informal `du`. Use `python scripts/add-string.py <area> <key> en=... de=... ru=...`.
3. **JVM 11 vs JVM 17 Boundary:**
   - `:owl` compiles to Java 17; `:app` compiles to JVM 11. **Never** declare an `inline fun` in `:owl` called by `:app` (`INLINE_FROM_HIGHER_PLATFORM`).
4. **Two-Flavor Permission Gate (`CheckPlayPermissions`):**
   - `play` flavor merged permissions must match `app/play-permissions.txt` byte-for-byte. Play-restricted permissions (`READ_CALL_LOG`, `READ_SMS`, `REQUEST_INSTALL_PACKAGES`, `ScreenLock`) live exclusively in `app/src/foss/AndroidManifest.xml` and must be checked via `context.declares(...)`, never `BuildConfig.FLAVOR`.
5. **Upgrade & Data Compatibility:**
   - Do **not** change `applicationId = "com.vivaladaniel.ydhome"` or rename exported Activity/Service classes (`.MainActivity`, `.theme.OmarchyWallpaperService`, `.widgets.runtime.MediaListener`).
   - Saved JSON formats must migrate via `upgrade/Versioned.kt`; `style.toml` renames via `StyleFile.MIGRATIONS`; rootfs changes via new step IDs in `Bootstrap.kt`; stock `.owl` changes via bumped `version` in `meta { }`.
6. **Clean-Room Licensing:**
   - Never copy code from GPL-3.0 launchers (`Kvaesitso`, `KISS`, `Olauncher`). Keep `LICENSE`, `THIRD_PARTY.md`, and `LicensesScreen.kt` intact.
7. **Secrets & Device Safety:**
   - Never commit keystores, `keystore.properties`, `.env`, tokens, or personal Obsidian notes.
   - Never uninstall `com.vivaladaniel.ydhome` from the user's primary Redmi 14C without explicit backup approval (`files/arch` and user widgets live in app storage).

---

## 3. Local Windows + WSL2 Verification Commands

```powershell
# PowerShell (Windows 11 — Android SDK at %LOCALAPPDATA%\Android\Sdk, JDK 17 required):
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot"

# 1. Pure JVM OWL compiler & market test suite (works today without WSL):
.\gradlew.bat :owl:test :owl:owlJar --no-daemon "-Dorg.gradle.java.installations.paths=$env:JAVA_HOME" "-Duser.language=en" "-Duser.country=US"

# 2. One-time native prerequisites (run inside WSL2 Ubuntu in repo root):
#    ./scripts/fetch-sherpa.sh
#    ./scripts/fetch-ghostty-vt.sh
#    ./scripts/fetch-proot.sh

# 3. Full pre-PR verification gate (once sherpa-onnx.aar is present):
.\gradlew.bat :owl:test :app:testFossDebugUnitTest :owl:owlJar :app:lintFossDebug :app:lintPlayDebug --no-daemon "-Dorg.gradle.java.installations.paths=$env:JAVA_HOME"
```

---

## 4. Branch & PR Workflow

- Base stable branch: `main` (`9951fc9`).
- Audit & architecture docs branch: `docs/project-state`.
- Future integration branch: `develop`, with scoped work on `feature/<horizon>-<topic>` (e.g., `feature/r0-build-and-bootstrap-security`).
- Stage files explicitly by name (`git add <file>`), never `git add -A`. Never `push --force` or auto-merge to `main`.
