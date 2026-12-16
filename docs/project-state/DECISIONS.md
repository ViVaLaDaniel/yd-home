# Architecture Decision Records (`ADR-001` – `ADR-010`)

Status definitions: `ACCEPTED` (active baseline rule), `PROPOSED` (agreed target direction pending `R0`–`R5` spike/implementation), `REJECTED` (explicitly ruled out).

---

## `ADR-001`: Retain & Evolve the `ViVaLaDaniel/yd-home` Fork (`ACCEPTED`)
- **Context:** Starting a greenfield launcher would discard 390+ Kotlin files of tested Wayland compositing, `libghostty-vt` terminal emulation, `:owl` v31 (`261` passing unit tests), `SecretBox` Keystore encryption, `PhoneFolders` SAF, and `LauncherUpdates` GitHub APK verification.
- **Decision:** Keep `ViVaLaDaniel/yd-home` as the single codebase. Preserve `applicationId = "com.vivaladaniel.ydhome"`, `namespace = "dev.omalauncher"` (internally), and exported manifest class names until upgrade migration paths are verified.

## `ADR-002`: Single APK with `LITE` (Default), `HYBRID`, and `POWER` Profiles (`ACCEPTED`)
- **Context:** Budget devices like Redmi 14C (4 GB RAM, Mali-G52 MC2 without PanVK, eMMC 5.1) suffer if forced to unpack 2.1 GB Arch Linux or download 70–80 MB of wallpapers on first start.
- **Decision:** Ship one APK (`foss` and `play` flavors) where **`LITE` is the zero-download, zero-background-daemon default**. Disable unconditional `themes.ensureRelease()` 70–80 MB downloads; keep `POWER` (PRoot Linux + local ONNX models) strictly opt-in; introduce `HYBRID` (pure-Kotlin WSS/HTTPS client to desktop/VPS agents) without requiring local Linux.

## `ADR-003`: Strict Separation of `ProviderAdapter` ≠ `Agent` ≠ `RuntimeAdapter` (`PROPOSED` for `R3`–`R4`)
- **Context:** Currently all AI prompts spawn a local PRoot CLI process. Conflating LLM inference, agent loops, and execution hosts prevents cloud/LAN use in `LITE`/`HYBRID`.
- **Decision:** Separate model inference (`ProviderAdapter`), agent definition, and execution host (`RuntimeAdapter`). Extract and generalize existing `voice/AgentLink.kt` (ACP JSON-RPC + `LinkEvent.Ask` approvals) so it works over both remote WSS/HTTPS (`Hermes`/`ORCA`) and local PRoot stdio.

## `ADR-004`: Reuse `:owl` v31 + Add `CompilePolicy.AI_SAFE` & Versioned Rollback (`ACCEPTED`)
- **Context:** `:owl` v31 already has a `200,000`-step / `1s`-regex `Budget`, `ShaderCost` GPU guard, `4 MiB` string cap, and `PanelPreview`. Building a second JSON UI renderer would duplicate work.
- **Decision:** Keep `:owl` as the sole custom UI/widget engine. For natural-language `AI Widget Studio` (`R5`), add `CompilePolicy.AI_SAFE` (blocking `cmd`, `stream`, `file`, `run`, `terminal`, `sms`, `calls`, `paste`, and unapproved hosts) plus mandatory preview, explicit user **Apply**, and a 10-version atomic rollback ring buffer (`files/studio-history/`).

## `ADR-005`: Markdown as Portable Knowledge Truth & Single Sync Owner (`ACCEPTED`)
- **Context:** Running native `git` over Android SAF alongside Obsidian Git / MGit / Obsidian Sync corrupts `.git` metadata and triggers unresolvable mobile conflicts.
- **Decision:** Access existing vaults via `PhoneFolders.kt` SAF (`ACTION_OPEN_DOCUMENT_TREE`), exclude `.git/`, `.obsidian/`, `.trash/`, and secrets by default, delegate full editing via `obsidian://open` (`%20`-encoded) with a built-in read-only viewer fallback, quarantine AI writes strictly to `<Vault>/AI-Inbox/`, and never run a competing Git sync engine on a vault already managed by another sync tool.

## `ADR-006`: Local-First, Zero Mandatory Backend & Official Auth Only (`ACCEPTED`)
- **Context:** Users expect a launcher to work 100% offline with zero account wall, zero telemetry, and zero ToS-violating OAuth token scraping.
- **Decision:** Core launcher, app search, OWL widgets, and local vault search require no account and make zero network requests. Cloud providers connect only via user-supplied API keys stored in Android Keystore (`SecretBox`) or officially documented OAuth 2.0 PKCE flows (*OpenRouter PKCE*, or *Sign in with ChatGPT* subject to OpenAI client eligibility verification). Consumer Google OAuth must **never** be misused to siphon Gemini subscription quota.

## `ADR-007`: Keep Lightweight Zero-Bloat Android Stack (`REJECTED` Heavy Jetpack Sprawl)
- **Context:** ChatGPT v0.2 listed `Room`, `DataStore`, `OkHttp`, `WorkManager`, and `ViewModel` as candidates, whereas the existing APK is only `21.48 MiB` because it uses Compose Multiplatform, `Versioned` atomic JSON, `Toml`, `Http.kt` (with SHA-256 cert pinning), and `WebSocket.kt`.
- **Decision:** **Do not add `OkHttp`, `Room`, `DataStore`, `Hilt`, or `WorkManager`** unless an empirical spike proves existing primitives insufficient. If Markdown indexing exceeds in-memory fuzzy search (`>1,000` notes), use Android's built-in `android.database.sqlite` FTS4/5 directly (0 KB dependency cost).

## `ADR-008`: Calm Progressive-Disclosure Home UX (`REJECTED` 4-Tab Home Bottom Bar)
- **Context:** Adding a permanent 4-tab bottom navigation bar (`Home / Agents / Knowledge / Studio`) steals vertical space above `PromptBar` on 360dp phones and clutters the home screen.
- **Decision:** Keep `Quiet Home` as the single clean home surface (`PromptBar` at bottom, optional favorites/today summary, swipe-up `AppDrawer`). Access `Notes`, `Agents`, and `Studio` progressively through `PromptBar` / Command Sheet and modal sheets, with all interactive touch targets `≥ 48dp × 48dp`.

## `ADR-009`: Strict License & GPL-3.0 Clean-Room Policy (`ACCEPTED`)
- **Context:** Competitor FOSS launchers (`Kvaesitso`, `KISS`, `Olauncher`) are **GPL-3.0**, whereas our codebase is **MIT** (with `libproot.so` GPL-2.0 executed as an external process via `execve`).
- **Decision:** Zero code copying from GPL-3.0 repositories. Preserve all MIT, GPL-2.0 (`proot`), LGPL-3.0 (`talloc`), and BSD-3 (`libandroid-shmem`) attributions and corresponding source links in `LICENSE`, `THIRD_PARTY.md`, and `LicensesScreen.kt`.

## `ADR-010`: Security & Build Stabilization (`R0`) Precedes Rebranding (`R1`) (`ACCEPTED`)
- **Context:** Fixing `SEC-P0-01` (`Bootstrap.extract` Tar-Slip), `SEC-P0-02` (rootfs integrity), `SEC-P1-02` (`StoreImages` OOM), and local WSL `sherpa-onnx.aar` test execution is prerequisite to safe refactoring.
- **Decision:** Complete and verify all `R0` gates before executing `R1` UI/brand/catalog migrations.
