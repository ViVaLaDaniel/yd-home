# OWL Engine — Deep Technical Audit & AI Widget Studio Specification

Code-verified audit of the **OWL (Omalauncher Widget Language)** engine at `Compiler.LEVEL = 31` (`HEAD` `9951fc9`).

> [!IMPORTANT]
> **Verdict on Engine Reuse:** The existing `:owl` engine (`owl/` + `app/.../widgets/`) is mature, pure-Kotlin, zero-dependency, budgeted against infinite loops/ANRs, and **already drives the launcher's home widgets, full-screen faces, app drawer (`drawer.owl`), control shade (`controls.owl`), recent strip (`strip.owl`), terminal keybar (`keybar.owl`), and standalone micro-apps**. **Do NOT build a replacement widget engine.** Instead, layer a restricted schema/capability gate (`AI Widget Studio`) on top of `:owl`.

---

## 1. How OWL Works: Pipeline & File Kinds (`VERIFIED`)

1. **Six Top-Level File Kinds (`OwlKind`, `owl/.../lang/Ast.kt:247-256`):**
   - `widget "name" { ... }` — Grid tile on `HomeGrid` (with optional full-screen detail view `screen { ... }`).
   - `face "name" { ... }` — Full-screen home page (`OwlKind.Face`, supports multi-page faces `page-2.owl`, ...).
   - `app "name" { ... }` — Standalone micro-app listed in App Drawer and launched in `OwlAppActivity`.
   - `panel "name" { ... }` — Gesture-invoked overlay sheet (`drawer.owl` on swipe-up, `controls.owl` on swipe-down, or double-tap).
   - `keybar "name" { ... }` — Soft-keyboard accessory bar for terminals (`keybar.owl`).
   - `strip "name" { ... }` — Dock strip above `PromptBar` (`strip.owl`).
2. **Compilation Pipeline (`owl/src/main/kotlin/dev/omalauncher/widgets/lang/`):**
   - **`Lexer.kt` + `Parser.kt`:** Hand-written recursive-descent lexer/parser producing `WidgetAst` (`meta`, `requires`, `strings`, `asset`, `secret`, `state`, `source`, `let`/functions, `on` triggers, and UI/Draw blocks) with exact line/column `Pos` diagnostics (`Source.format(CompileError)`).
   - **`Compiler.kt` (`LEVEL = 31`) + `Schema.kt`:** Validates node names, property types, handler scopes, `SINCE` language-level requirements (`meta { owl: N }`), HTTPS-only URL literals for secrets/browsers/web-assets, and `ShaderCost.kt` static GPU shader complexity limits; compiles expressions into fast closure evaluators (`Ev`: `(Env) -> Value`, `FastPath.kt`).
   - **`WidgetInstance.kt` + `render/`:** Evaluates reactive slots off/on main thread inside a `Budget`, persists `state` slots via `PersistedValues` (`Versioned` JSON), and renders immutable evaluated node snapshots into Jetpack Compose (`WidgetTile`, `WidgetScreen`, `Canvas.kt`).

---

## 2. Supported UI Components, 2D/3D Drawing, Sources & Actions (`VERIFIED`)

### 2.1. UI Nodes (`Schema.KINDS`, `Schema.kt:15-36`) — 19 Components
- **Layout:** `Column` (`lazy`, `reverse`, `scroll`, `onPull`), `Row` (`wrap`, `scroll`), `Flow`, `Box`, `Grid` (`columns`, `lazy`, `reverse`), `Spacer`, `Popup` (`above`/`below`).
- **Content & Controls:** `Text` (`spans`, `font`: `mono`/`sans`/`serif`/`icon`, weights, spacing), `Image` (SVG, PNG, JPEG, animated GIF/WebP), `Button`, `Input` (single/multi-line, `password`, `focus`, `onSubmit`), `Slider`.
- **Data Viz & Graphics:** `Progress`, `Ring`, `Sparkline`, `Canvas` (15 vector/3D ops: `rect`, `circle`, `arc`, `line`, `path`, `text`, `image`, `translate`, `rotate`, `scale`, `clip`, `layer`, `sprite`, `scene`, `model` with native C `scene3d.c`/`mesh3d.c` + OBJ meshes), `Shader` (AGSL/RuntimeShader isolated in its own offscreen `GraphicsLayer` + `ShaderCost` static analyzer).
- **Embedded Views:** `Terminal` (live PTY tile), `Browser` (hardened HTTPS-only Android `WebView` tile).
- **Common Modifiers (`Schema.COMMON`, `Schema.kt:38-44`):** `width`, `height`, `size`, `fill`, `weight`, `padding`, `background` (solid/gradient), `border`, `borderColor`, `radius` (including `screen`), `opacity`, `rotation`, `scale`, `offset`, `clip`, `visible`, `frost` (C blur), `repeats`, `drag`, `ripple`, plus declarative property animations (`ANIMATABLE`).

### 2.2. Data Sources & Capabilities
- **Network (`WidgetServices.kt:688-870`):**
  - `http(url, headers...) every <interval> timeout <dur> json|text` — **HTTPS-only** (`https://`), optional SHA-256 certificate `pin:` (`Pins.kt` / `Http.kt:34` for LAN self-signed servers!), `HTTP_TOO_BIG` response cap, cross-origin redirect stripping/blocking so secrets never leak across hosts.
  - `ws(url)` — **WSS-only** (`wss://`, or pinned TLS), reactive `WsInbox`.
- **Linux Guest (`Program.needsLinux = true` unless marked `optional`):**
  - `cmd("...") every <interval>` — Runs shell command in PRoot, captures stdout.
  - `stream("...")` — Long-running stdout line stream from PRoot.
  - `file("~/path")` — Watches/reads file inside PRoot guest home.
- **24 Android OS Sources (`Schema.ANDROID`, `Schema.kt:265`):**
  - Passive/Launcher state (no dangerous permission): `battery`, `device`, `system`, `power`, `alarm`, `modes`, `apps`, `agents`, `recent`, `drawer`, `strip`, `modifiers`, `motion` (accelerometer/gyro sensors), `network`, `sim`, `volume`.
  - Permission-gated (`Schema.ASKS`, `Schema.kt:263` — **enforced by both `Compiler` and `WidgetInstance` to only prompt on an explicit user `onTap`, never automatically in background!**):
    - `android.location` (`ACCESS_COARSE_LOCATION` only — approximate, while visible)
    - `android.calendar` (`READ_CALENDAR`)
    - `android.airpods` (`BLUETOOTH_CONNECT` over L2CAP `aap.c`)
    - `android.calls` (`READ_CONTACTS` + `CALL_PHONE`; call log in `foss` flavor only)
    - `android.sms` (`foss` flavor only: `READ_SMS` / `SEND_SMS`, send allowed only inside `onTap`/`onLongPress`/`onSubmit`)
    - `android.speech` (`RECORD_AUDIO`, start allowed only from tap; `stop`/`cancel` anywhere)
    - `android.media` & `android.notifications` (`NotificationListenerService` user toggle)

### 2.3. Widget Actions
- **Launcher & Apps:** `open(appKey)`, `ask(agentBin, prompt)`, `appAction("pin"|"info"|"uninstall"|..., key)`, `workApps("pause"|"resume"|"toggle")`, `launcher("lock")` (`foss`), `settings("wifi"|"bluetooth"|...)`, `share(text)`.
- **Device Hardware/Media:** `media(...)`, `volume(...)`, `torch(...)`, `dnd(...)`, `notification(...)`, `haptic(...)`, `airpods(...)`, `calls(...)`, `sms(...)`, `calendar(...)`, `location("request")`, `speech(...)`, `pickImage()` / `pickImages()`, `paste()` (tap/long-press only!).
- **Network & Linux:** `post(url, body, method: "POST"|"PUT"|"PATCH"|"DELETE")` (HTTPS-only), `send(ws, msg)`, `url("https://...")`, `web("back"|"forward"|"reload"|"stop")`, `run("shell cmd")`, `terminal("shell cmd")`.

---

## 3. Sandbox, Security Controls & Failure Isolation (`VERIFIED`)

| Control | Implementation (`File:Line`) | Protection Provided |
| :--- | :--- | :--- |
| **Execution Step & Regex Budget** | `Program.kt:61-110` (`Budget(limit = 200_000, regexNanos = 1_000_000_000L)`) | Aborts runaway loops/recursion after `200,000` AST ticks and regexes after `1.0s` total per update with `WidgetError("too much work in one update")` — prevents UI thread ANRs. |
| **String Memory Cap** | `Value.kt:81-84` (`MAX_TEXT = 4 MiB`) | Throws `WidgetError` if any string exceeds 4M chars; `CodeBlock` (`Components.kt:296`) truncates lines at 10k chars. |
| **Frame Rate Cap** | `Schema.kt:198` (`MAX_FPS = 60`), `fps: 0` idle | Caps animation redraws; off-screen pager pages (>2 away) pause composition while retaining `WidgetInstance` state. |
| **GPU Shader Cost Analyzer** | `ShaderCost.kt`, `Review.kt:91` | Rejects heavy loops/branches in AGSL shaders before compilation so a bad shader cannot hang the phone's GPU. |
| **Keystore Secret Isolation** | `SecretBox.kt:16-51`, `Compiler.kt:144-145` | `secret apiKey` values are encrypted at rest with Android Keystore `AES/GCM/NoPadding` (256-bit key `owl-secrets` never leaves hardware keystore, excluded from Linux and backups) and **compiler-enforced** to only go to a hardcoded literal `https://` host! |
| **Shell Injection Static Check** | `Review.kt:81-89`, `Builtins.kt` (`sh()`) | Store/share reviewer rejects dynamic command interpolation unless wrapped in `${sh(value)}` POSIX single-quote escaping outside quotes. |
| **Untrusted Install & Update Disclosure** | `Market.kt:197-240`, `SharedWidgetScreen.kt` | Lists every shell command (`p.commands`) and `requires { pacman: [...] }` before installation, and **re-prompts user approval** (`changedSinceApproval`) if an update modifies commands or packages! |
| **Broken `.owl` Recovery** | `WidgetEngine.kt`, `Style.kt:266` | Compile/runtime errors render safely inside the widget's own tile error card (with one-tap "Fix with Agent") without crashing the launcher; broken `drawer.owl` automatically falls back to `.stock-drawer.owl`! |

---

## 4. What ALREADY Exists for AI Widget & UI Authoring (`VERIFIED`)

Contrary to assuming AI UI editing must be built from scratch, **four working mechanisms already exist in `9951fc9`** (currently tied to local Linux CLI agents):
1. **In-App Agent Documentation Bundle (`app/src/main/assets/widgets/README.md` + `docs/*.md`):** Shipped inside the APK and synced by `ManagedFiles` into `~/.config/omalauncher/widgets/` alongside `~/.config/omalauncher/AGENTS.md` (`WidgetEngine.kt:1101-1194`).
2. **Live Compiler + Headless PNG Previewer (`assets/owl-check.sh` + `:owl:owlJar`):** An agent running on the phone saves a `.owl` file (hot-reloaded by `WidgetEngine` file watcher within seconds) and runs `owl-check <file>`, which compiles it and renders a real PNG preview with live phone data so the agent visually verifies its layout!
3. **Structured Prompt Generators (`WidgetPrompts.kt:38-165`):**
   - `newOwlCommand(agentBin, kind, page)` — creates new `widget`, `face`, `app`, `panel`, `keybar`, or `strip`.
   - `editWidgetCommand(agentBin, spec, problem)` — edits or auto-repairs a broken widget.
   - `editByVoicePrompt(spec)` — **voice-driven live widget editing** via `VoiceSession` (`appAction("voice")`).
   - `checkSecretsCommand` & `reviewSharedWidgetCommand(readOnly = true)` — strips comments to mitigate prompt injection (`Shared.forReview`) and audits untrusted `.owl` files!
4. **Full UI Mutability via `style.toml` + `drawer.owl` / `strip.owl` / `controls.owl`:** Because the drawer, dock strip, shade, keybar, and theme/style settings (`style.toml`) are plain declarative files watched by `StyleStore` and `WidgetEngine`, natural-language full-UI customization is **already supported** at the file layer!

---

## 5. Gap & Design for Safe `AI Widget Studio` (Lite / Cloud Compatible)

### Why Current AI Authoring Doesn't Work in `LITE` Mode Yet
Currently, `WidgetPrompts.kt` requires **Arch Linux + a local CLI agent (`codex`/`claude`)** inside PRoot. On a 4 GB Redmi 14C in `LITE` or `HYBRID` mode (no 2.1 GB Linux rootfs), users cannot generate or tweak layouts/widgets with AI.

### Recommended `AI Widget Studio` Architecture (Zero New Engine Needed)
1. **Tier 1 — Safe Workspace & Style Patch (`JSON/TOML Intent`, `R5-A`):**
   - AI outputs a restricted JSON patch over `style.toml` + `layout.toml` (e.g., changing `corners.scale`, `widgets.opacity`, `widgets.border-width`, `home.columns`, theme name, and placing stock/installed widget IDs).
   - Validated by existing `StyleFile` decoders (`Style.kt:10-110`) — zero code execution risk.
2. **Tier 2 — Capability-Sandboxed Pure-OWL Generation (`Safe-OWL Profile`, `R5-B`):**
   - Add a compiler flag `Compiler.compile(src, policy = CompilePolicy.AI_SAFE)` ( ~40 LOC in `:owl`!) that **forbids**:
     - `cmd(...)`, `stream(...)`, `file(...)`, `run(...)`, `terminal(...)`, `Terminal` node, `requires { pacman }` (no shell execution);
     - `sms(...)`, `calls(...)`, `paste()` (no sensitive side effects);
     - non-allowlisted `http`/`post`/`Browser` hosts unless explicitly approved by the user in a visual diff card.
   - **Preview → Apply → Versioned Rollback Flow (`S09` → `S10`):**
     1. Prompt (via `ProviderAdapter` or remote `RuntimeAdapter`) returns candidate `.owl` / `style.toml` diff.
     2. `Compiler.compile(..., AI_SAFE)` + `Review` + `ShaderCost` validate in memory on JVM (< 20 ms).
     3. Render live sandboxed preview using existing `PanelPreview(WidgetInstance)` (`Panels.kt:105-109`)!
     4. User taps **Apply** → snapshot previous `layout.toml` + `style.toml` + `.owl` into `files/studio-history/<timestamp>/` (ring buffer of last 10 versions) → atomic write → one-tap **Undo**.
