# Comprehensive Security & Privacy Audit (Code-Verified at `9951fc9`)

Read-only security audit of `ViVaLaDaniel/yd-home` across archive extraction, network transport, update signing, supply chain, Android Keystore, WebView, OWL sandboxing, shell execution, LAN pairing, and data backup.

---

## 1. Prioritized Findings Register (`P0`–`P3`)

### `P0` — Critical / High-Impact Security & Integrity Risks

#### `SEC-P0-01`: Unchecked Path, Symlink & Hardlink Traversal (Tar-Slip) in `Bootstrap.extract()`
- **Status:** `VERIFIED` (Vulnerable code confirmed)
- **Location:** `app/src/main/kotlin/dev/omalauncher/linux/Bootstrap.kt:475-498`
- **Evidence:**
  - Line `482`: `val file = File(root, name)` — does **not** verify `file.canonicalPath.startsWith(root.canonicalPath + File.separator)` (unlike `storage/Tarball.kt:40` which uses `File.inside()`). An entry containing `../../shared_prefs/...` or `../files/widgets/drawer.owl` escapes `files/arch` into the launcher's private Android data directory!
  - Line `488`: `Os.symlink(entry.linkName, file.path)` — creates arbitrary symlinks before subsequent tar entries are extracted; a directory symlink pointing outside `root` followed by a file inside that directory writes arbitrary files outside `rootfs`.
  - Line `492-493`: `val target = File(root, entry.linkName.removePrefix("./")); if (target.exists()) target.copyTo(file, overwrite = true)` — unvalidated `entry.linkName` with `../` can exfiltrate arbitrary app-private files into the guest rootfs!
- **Remediation (`R0`):** Validate `root.canonicalFile.inside(name)` for `file`, reject symlinks resolving outside `root` during extraction (or defer symlink creation until all regular files are written and verify no parent component is a symlink!), and validate `root.canonicalFile.inside(entry.linkName)` for hardlink copies.

#### `SEC-P0-02`: Unauthenticated Rootfs Tarball (`ArchLinuxARM-aarch64-latest.tar.gz`) — No SHA-256 or PGP Signature Check
- **Status:** `VERIFIED` (Confirmed in code)
- **Location:** `app/src/main/kotlin/dev/omalauncher/linux/Bootstrap.kt:36, 401-463`
- **Evidence:**
  - Downloads `https://ca.us.mirror.archlinuxarm.org/os/ArchLinuxARM-aarch64-latest.tar.gz` over HTTPS, or blindly trusts **any** pre-staged `/sdcard/Android/data/com.vivaladaniel.ydhome/files/ArchLinuxARM-aarch64-latest.tar.gz` (`Bootstrap.kt:402-403`, external app storage accessible to USB/ADB or other media-privileged processes on older Android!) with **zero cryptographic hash or Arch Linux ARM PGP `.sig` verification**.
  - Contrast: `CLIAMP_SHA256` (`Bootstrap.kt:72`), `GpuDrivers.kt`, `ParakeetModel.kt`, and `LauncherUpdates.kt` all enforce pinned SHA-256!
- **Remediation (`R0`):** Verify Arch Linux ARM's detached PGP signature (`.tar.gz.sig` against pinned Arch Linux ARM build key) or pin a maintainer-verified release manifest/hash (hosted on `ViVaLaDaniel/yd-home` releases with SHA-256), and verify pre-staged external files before extraction!

---

### `P1` — Important Reliability, Memory & Isolation Risks

#### `SEC-P1-01`: `Bootstrap.obtainTarball()` Rejects All 3xx HTTPS Redirects
- **Status:** `VERIFIED`
- **Location:** `app/src/main/kotlin/dev/omalauncher/linux/Bootstrap.kt:410, 436`
- **Evidence:** Sets `instanceFollowRedirects = false` and throws on `responseCode !in 200..299`. Any mirror load-balancer `301`/`302`/`307` HTTPS redirect breaks Linux installation completely.
- **Remediation:** Implement a bounded (max 5) HTTPS-only redirect loop (matching `LauncherUpdates.kt:124-135`), rejecting any redirect to `http://` or untrusted ports.

#### `SEC-P1-02`: Unbounded Heap Cache (`StoreImages.fetched`) — Denial of Service / OOM
- **Status:** `VERIFIED`
- **Location:** `app/src/main/kotlin/dev/omalauncher/widgets/Market.kt:400-419`
- **Evidence:** `decoded` bitmaps are capped to `32 MiB`, but `private val fetched = HashMap<String, ByteArray?>()` caches every downloaded raw image `ByteArray` forever without eviction. Browsing hundreds of catalog entries on a 4 GB Redmi 14C exhausts JVM heap.
- **Remediation:** Bound `fetched` with an LRU byte cap (e.g., `16 MiB`) or discard raw `ByteArray` once decoded.

#### `SEC-P1-03`: Unencrypted Guest CLI Agent Credentials on App-Private Storage & Backup Scope
- **Status:** `VERIFIED`
- **Location:** `app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`, `linux/Agents.kt`
- **Evidence:**
  - OWL `secret` values are properly encrypted with Android Keystore AES-256-GCM (`SecretBox.kt:16-51`).
  - However, CLI agents inside PRoot (`~/.codex`, `~/.claude`, `~/.hermes/.env`, `~/.config/gh`) store plaintext OAuth tokens/API keys inside `files/arch/root/...`. Any untrusted OWL widget that the user approves to run `cmd(...)` or `file(...)` executes as the same fake-root UID inside PRoot and can read `~/.hermes/.env` or `~/.claude`!
  - `backup_rules.xml` / `data_extraction_rules.xml` properly exclude `arch` rootfs from cloud backup (`docs/YD-HOME-CATALOG-REVIEW.md:26`), preventing cloud leak of guest files, **but** future native Kotlin `ProviderAdapter` tokens MUST use `SecretBox` (`AndroidKeyStore`) and `noBackupFilesDir`, never plaintext `SharedPreferences`.

#### `SEC-P1-04`: Supply-Chain Execution of Unpinned Remote `install.sh` (`Hermes` & `Muse`)
- **Status:** `VERIFIED`
- **Location:** `app/src/main/kotlin/dev/omalauncher/linux/Agents.kt:85-87, 107`
- **Evidence:** `curl -fsSL https://hermes-agent.nousresearch.com/install.sh | bash -s -- ...` executes an unpinned remote shell script directly inside PRoot. While isolated to the non-root Android app UID, a compromised upstream domain compromises everything inside PRoot and `PhoneBridge` grants.
- **Remediation:** Prefer `HYBRID` remote Hermes on desktop/server, or pin release tags/hashes where upstream provides static tarballs/wheels.

---

### `P2` — Moderate Hardening & Defense-in-Depth Items

1. **`SEC-P2-01` — Upstream Third-Party Control of Live Widget/Theme Feed (`Market.kt:45-48`, `OmarchyRelease.kt:122-123`, `HallOfFamePosts.kt:71`):**
   - Catalog JSON (`simonschubert.github.io/omarchy-widgets/`) and ~70–80 MB theme backgrounds (`raw.githubusercontent.com/omacom/*`) are controlled by external GitHub accounts; `OmarchyRelease` checks file byte size (`OmarchyRelease.kt:91`), **not SHA-256**.
2. **`SEC-P2-02` — `GpuDrivers.kt` `curl -fL` Redirect Protocol Flag (`linux/GpuDrivers.kt:247, 259`):**
   - Uses `curl -fL` without `--proto '=https' --proto-redir '=https'`. Mitigated post-download by `sha256sum -c -`, but adding `--proto-redir '=https'` prevents cleartext downgrade exposure during transit.
3. **`SEC-P2-03` — `Http.httpGet()` Does Not Self-Enforce `https://` (`net/Http.kt:66-87`):**
   - Relies on `android:usesCleartextTraffic="false"` (`AndroidManifest.xml:84`) and caller checks. Adding `require(url.lowercase().startsWith("https://"))` inside `openHttp()` provides defense-in-depth against regressions.
4. **`SEC-P2-04` — Case-Sensitive `"https://"` Check in `EmbeddedBrowser.load()` (`ui/BrowserView.kt:181`):**
   - `if (link.startsWith("https://"))` rejects valid uppercase `"HTTPS://..."` URLs (safe fail-closed, minor bug).
5. **`SEC-P2-05` — MobSFScan `taskAffinity` Warning on Android 10 (`minSdk 29`) (`AndroidManifest.xml:356, 368, 378`):**
   - `FilesActivity`, `VoiceActivity`, and `SettingsActivity` use custom `taskAffinity="${applicationId}.*"` (all `exported="false"`). Android 11+ mitigates StrandHogg v2 natively; keeping `exported="false"` mitigates unexported launch hijacking on API 29.

---

### `P3` — Verified Strong Security Controls Already Present (`VERIFIED`)

| Control Area | Verification Result & Location |
| :--- | :--- |
| **APK Self-Update Signature & Digest Verification** | **STRONG (`VERIFIED`):** `app/src/foss/.../LauncherUpdates.kt:124-179, 189-218` restricts redirects to `github.com` / `release-assets.githubusercontent.com` / `objects.githubusercontent.com`, enforces `MAX_APK = 200 MiB`, checks exact byte size + SHA-256 digest before parsing, and verifies `packageName`, `longVersionCode > current`, and **exact `apkContentsSigners` certificate set equality** before invoking package installer. |
| **Debug `exec` Intent Guard** | **STRONG (`VERIFIED`):** `MainActivity.kt:91-101` checks `if (!BuildConfig.DEBUG || BuildConfig.FLAVOR != "foss") return` before reading `--es exec` or `--es theme` extras. Play and Release builds cannot execute guest commands via external intents. |
| **Android Keystore `SecretBox`** | **STRONG (`VERIFIED`):** `SecretBox.kt:16-51` generates 256-bit `AES/GCM/NoPadding` key in `AndroidKeyStore` with random 12-byte IV; `Compiler.kt:144-145` statically blocks sending secrets to dynamic URLs or `http://`, and `WidgetServices.kt` blocks cross-origin redirects. |
| **Hardened `BrowserView` (WebView)** | **STRONG (`VERIFIED`):** `BrowserView.kt:218-267, 334-345` disables `file://` and `content://` access, blocks mixed content (`MIXED_CONTENT_NEVER_ALLOW`), disables third-party cookies, exposes **zero `@JavascriptInterface` bridges**, enables JS/DOM storage only when widget declares `js: true`, and blocks non-HTTPS requests in both `shouldOverrideUrlLoading` and `shouldInterceptRequest`. |
| **Prompt Injection Mitigation in Widget Review** | **GOOD (`VERIFIED`):** `WidgetPrompts.kt:134-152` (`reviewSharedWidgetCommand`) strips comments via `Shared.forReview`, passes `readOnly = true` to the agent, forbids executing `owl-check` or following URLs, and explicitly frames widget content as untrusted data. |
| **PhoneBridge Permission Boundary** | **STRONG (`VERIFIED`):** `PhoneBridge.kt` never prompts for Android permissions on behalf of guest scripts (returns exit code `3` `denied:`), and `PhoneFolders.kt:73, 141` strips symlinks/FIFOs (`clearForCopy`, `copiesOut`) and rejects `".."` path segments. |
| **LAN Pairing (`ComputerLink`)** | **GOOD (`VERIFIED`):** `ComputerLink.kt:59-66` restricts paired SSH keys strictly to `omalauncher-link.sh` command forced-execution, displays a human-compared verification code (`LinkComputer.kt:84-85`) before linking, and signs the host key with the QR secret (`HMAC`) to defeat LAN MITM. |
