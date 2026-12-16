# Reconciled Gate-Driven Roadmap (`R0`–`R6`)

Scope and empirical quality gates — **not** arbitrary calendar promises — govern progression between horizons. Every horizon keeps `main` releasable and preserves upgrade compatibility for `com.vivaladaniel.ydhome`.

---

## Horizon Overview

```mermaid
flowchart LR
    R0["R0: Stabilize,\nBuild & P0 Security"] --> R1["R1: Lite Core,\nMinimal UX & Brand Clean"]
    R1 --> R2["R2: Knowledge Bridge\n(Obsidian SAF + Search)"]
    R2 --> R3["R3: Native AI Provider\n(Keystore + HTTPS)"]
    R3 --> R4["R4: Hybrid Remote Agents\n(ACP over WSS + AI-Inbox)"]
    R4 --> R5["R5: Safe AI Studio\n(AI_SAFE OWL + Undo)"]
    R5 --> R6["R6: Pocket Ops SSH,\nProfiles & Optional Pro"]
```

---

## `R0` — Reproducible Build, Test Determinism & `P0`/`P1` Hardening *(ACTIVE STAGE)*
- **Scope:**
  1. Build `app/libs/sherpa-onnx.aar` (and `.source`) via audited `scripts/fetch-sherpa.sh` in WSL2 so all `:app` unit tests and lint tasks run locally on Windows (`R0-1`).
  2. Fix `LangTest > todayReadsOpenMeteo` host-locale leak (`Locale.US` pin + explicit `ru` test).
  3. Fix **`SEC-P0-01`** (`Bootstrap.extract()` canonical `inside()` + symlink/hardlink traversal guard) + unit test.
  4. Fix **`SEC-P0-02` / `SEC-P1-01`** (rootfs download integrity verification + bounded HTTPS-only 3xx redirect handling) + unit test.
  5. Fix **`SEC-P1-02`** (`Market.StoreImages.fetched` LRU byte cap) + unit test.
  6. Fix **`Codex` / Terminal `P1` lifecycle gaps**: `KeyboardSink.softKeyboard` `WindowInsets` sync on Back, `TerminalWindows` intent metadata relaunch after OS process death, locale-independent `testTag`s in `scripts/test-android-terminal.py`.
- **Mandatory Exit Gate:**
  - `:owl:test` (`261+` tests), `:app:testFossDebugUnitTest`, `:owl:owlJar`, `:app:lintFossDebug`, `:app:lintPlayDebug` all **GREEN** locally and in CI.
  - Physical Redmi 14C verification of Codex session (`PromptBar` + shortcut → Home → Recents → input works → Back hides IME → Back/Arrow returns to launcher → `✕` closes task) and signed APK upgrade check (`v0.1.4` → `v0.1.5`).
  - Baseline Redmi 14C measurements (`am start -W`, `dumpsys meminfo`, `gfxinfo`) recorded in `docs/project-state/evidence/`.

---

## `R1` — True `LITE` Default, Minimalist UX Polish & Clean Self-Hosted Identity
- **Scope:**
  1. Eliminate automatic ~70–80 MB `themes.ensureRelease()` background download (`Runtime.kt:292, 310`); ship 4–6 curated lightweight dark/light themes directly in APK assets; lazy-load `NativeMeshKernel` and `WaylandServer`.
  2. Evolutionary minimalist UI polish (`Theme.kt`, `Components.kt`, `Style.kt`): `SansSerif` UI + `Monospace` terminal/code, remove heavy outer `panelOutline`, replace `[ BracketAction ]` with ≥`48dp × 48dp` accessible controls + `contentDescription`, fix 360dp `StyleScreen` label wrapping.
  3. Rework `S00 SetupScreen` into a calm 2-step flow (Pick Style + Set Default Home App via Android chooser; no forced downloads or Linux prompt noise) and ship a clean **Quiet Home** default layout + refreshed `drawer.owl`.
  4. Remove dead `HallOfFame*` upstream feed, clean remaining 75 localized `Omarchy`/`Omalauncher` UI strings via `scripts/add-string.py`, update `LicensesScreen.kt` source links while preserving all MIT/GPL/LGPL attributions, and point `Market`/`Share` to owned `ViVaLaDaniel` catalog once supply-chain checked.
- **Mandatory Exit Gate:**
  - Redmi 14C daily-driver stability: cold start `≤ 1.5s`, `LITE` idle PSS `≤ 100 MB`, zero network traffic on idle first run, 100% offline usability, 360dp RU/DE/EN layout & TalkBack pass, Compose UI tests green.

---

## `R2` — Knowledge Bridge MVP (Local Obsidian / Markdown over SAF)
- **Scope:**
  1. Guided Vault connection reusing `PhoneFolders.kt` SAF (`ACTION_OPEN_DOCUMENT_TREE`), enforcing strict exclusion of `.git/`, `.obsidian/`, `.trash/`, and secret patterns.
  2. Lightweight incremental Markdown filename/heading index + integration into `PromptBar` / Command Sheet local search (`p95 ≤ 150 ms`, zero network).
  3. Built-in fast read-only Markdown previewer (`S08`), quick-note capture, and `obsidian://open` URI handoff (`%20`-encoded, graceful fallback when Obsidian is not installed).
  4. Single-sync-owner enforcement (compatible with Obsidian Sync / Obsidian Git / Syncthing / MGit without touching `.git`).
- **Mandatory Exit Gate:**
  - Zero file corruption or sync conflicts across 50 test edits/renames/Unicode paths on Redmi 14C alongside Obsidian Mobile; graceful recovery when SAF permission is revoked.

---

## `R3` — Native `ProviderAdapter` (`LITE`-Ready Cloud & LAN Inference)
- **Scope:**
  1. Implement `ProviderAdapter` with Keystore-backed `SecretBox` credential storage, strict log redaction, per-request token/timeout `BudgetLimit`, and cancellation.
  2. Ship first two verified adapters: **OpenAI Responses API** (API key + separate spike on official *Sign in with ChatGPT* PKCE eligibility) and **Google Gemini API** (AI Studio API key) / **OpenRouter PKCE**.
- **Mandatory Exit Gate:**
  - Real end-to-end streaming prompt, cancellation, offline/401/429 error recovery, and verified zero credential leakage in logcat/backups.

---

## `R4` — `HYBRID` Remote Agent Runtime (`Hermes` / `ORCA` / ACP over WSS)
- **Scope:**
  1. Extract `AgentLink` & `LinkEvent` out of `voice/` into transport-agnostic `RuntimeAdapter`.
  2. Pair phone with desktop/VPS (`Hermes` / `ORCA` / `Codex` gateway) via QR code + SHA-256 TLS cert pinning (`Http.kt:34` / `WebSocket.kt`) without requiring local Arch Linux (`Proot`).
  3. Persistent task state machine (`QUEUED`, `RUNNING`, `AWAITING_APPROVAL`, `STALE_UNKNOWN`, `SUCCEEDED`, `FAILED`, `CANCELLED`), monotonic `sequence` cursor replay, interactive tool-approval cards, and reviewed Markdown output delivery into `<Vault>/AI-Inbox/`.
- **Mandatory Exit Gate:**
  - Submit multi-step task on Redmi 14C → enable Airplane Mode for 2 minutes → reconnect → task state & missed events recover accurately and output saves cleanly to `AI-Inbox/`.

---

## `R5` — Safe `AI Widget Studio` (`CompilePolicy.AI_SAFE` + Versioned Undo)
- **Scope:**
  1. Profile/theme JSON intent patches + `Compiler.compile(..., CompilePolicy.AI_SAFE)` pure-OWL micro-app generation (no shell/SMS/calls, allowlisted hosts only).
  2. Sandbox live preview (`PanelPreview`) → explicit **Apply** → 10-version atomic `studio-history` ring buffer → 1-tap **Undo**.
- **Mandatory Exit Gate:**
  - 20 diverse natural-language layout/widget prompts + adversarial malformed inputs produce zero home-screen crashes and 100% 1-tap rollback fidelity.

---

## `R6` — Pocket Ops SSH, Context Profiles & Post-PMF Expansion
- **Scope:** Built-in SSH key/host quick-launch manager for `POWER`/`HYBRID` users, `Personal / Work / Focus` workspace switching, optional single-repo GitHub REST `AI-Inbox` sync, additional providers (`Claude`, `NVIDIA NIM`, `Ollama`), and commercial validation only after `R1`–`R5` retention metrics succeed.
