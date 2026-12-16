# AI Providers, Authentication & `ProviderAdapter` Architecture

Architectural separation of **AI Providers**, **Agents**, and **Runtimes**, official authentication/billing compliance audit, and target `ProviderAdapter` specification.

---

## 1. Six-Layer Conceptual Separation (`VERIFIED` Audit vs Target)

| Layer | Responsibility | Current State in `9951fc9` | Target State (`Kerno`) |
| :--- | :--- | :--- | :--- |
| **1. AI Provider** | Model inference API (LLM tokens, embeddings, STT/TTS). Stateless or Responses-API stateful. | **None natively in Kotlin.** Delegated entirely to guest CLI binaries inside PRoot (`codex`, `claude`, etc.). Local STT/TTS via `sherpa-onnx`. | Native Kotlin `ProviderAdapter` (`LITE` & `HYBRID` ready without Linux) + delegated provider configs in remote/local runtimes. |
| **2. Agent** | Goal-driven executor with system prompt, tools, permissions, and memory. | 21 CLI definitions in `linux/Agents.kt:63-137` (`codex`, `claude`, `hermes`, `agy`, `opencode`, `kiro-cli`, `devin`, etc.). | Unified `AgentDescriptor` covering lightweight built-in launcher intents (Studio/Search) + external full agents (Hermes, Codex, ORCA, Claude). |
| **3. Runtime** | Execution host where agent loop and tools (`bash`, `git`, `mcp`, files) run. | **Local PRoot Arch Linux only** (`Proot.kt` + `TerminalWindows` PTY or `VoiceSession` stdio). | Pluggable `RuntimeAdapter`: (a) **Remote Desktop/Server** (`HYBRID`), (b) **Local PRoot** (`POWER`), (c) **In-process sandboxed JVM** (`LITE` layout/note Q&A). |
| **4. Authentication** | Credential acquisition, storage, refresh, and scope enforcement. | Managed manually inside Linux guest (`~/.codex`, `~/.claude`, `~/.hermes/.env`) — **unencrypted on app-private ext4**. OWL secrets use `SecretBox` (Android Keystore). | Android Keystore `SecretBox` (`AES-256-GCM`) for all mobile API keys & OAuth tokens; official OAuth/PKCE only; zero token scraping. |
| **5. Orchestrator** | Task routing, state machine, budget enforcement, approvals, retries, `AI-Inbox` delivery. | `PromptBar` (one-shot terminal launch) and `VoiceSession` (single active voice session with `LinkEvent.Ask` approvals). | `TaskOrchestrator` with persistent event log, cursor resume, approval queue, and `AI-Inbox` artifact sink. |
| **6. UI** | Prompt entry, streaming status, diffs, approval cards, history. | `PromptBar.kt`, `LinuxWindowActivity.kt` (raw VT), `VoiceScreen.kt` (bubbles + approval prompts). | Progressive disclosure: calm `PromptBar` / Command Center → dedicated Agent/Task & Studio Preview sheets. |

---

## 2. Official Provider & Tool Connection Audit (`2026-12` Verified Rules)

> [!CAUTION]
> **Strict Compliance Policy:** Kerno must **never** extract session cookies, scrape internal web endpoints, reuse another app's OAuth client ID, or tunnel consumer subscriptions where prohibited by vendor Terms of Service.

| Provider / Platform | Role | Official Auth & Connection Method | Subscription vs Separate Billing | Mobile / `LITE` Feasibility & Constraints |
| :--- | :--- | :--- | :--- | :--- |
| **OpenAI API** | Provider | User-supplied Platform API Key (`sk-proj-...`) stored in `SecretBox` over HTTPS (`api.openai.com/v1/responses`). | Separate pay-as-you-go API billing. | **High (`R3` MVP candidate).** Direct HTTPS from Kotlin; zero backend needed. |
| **Sign in with ChatGPT** (`developers.openai.com/siwc`) | Provider Auth + Plan Quota | Official OAuth 2.0 + OIDC (`auth.openai.com`) with PKCE. Self-serve client registration is officially open for **open-source / local tools**; commercial hosted distribution requires OpenAI partner approval (`oaiapp_...`). | Optional **ChatGPT Plan Usage** lets eligible Responses API calls draw from the user's Plus/Pro subscription within user-set weekly `%` caps! | **Medium–High (Spike required).** Verify Android custom-scheme / App Link redirect URI registration and OSS vs Play Store commercial tier rules before promising "free with Plus". |
| **Google Gemini API** (`ai.google.dev`) | Provider | Restricted Google AI Studio API Key (`generativelanguage.googleapis.com`) stored in `SecretBox`, or developer-billed Vertex AI backend. | Separate pay-as-you-go (plus AI Studio free tier rate limits). | **High (`R3` MVP candidate).** Direct HTTPS from Kotlin. |
| **Google Consumer OAuth** | Identity / Workspace APIs | Official Android Credential Manager / OAuth 2.0 for user-authorized scopes (e.g., Drive/Docs if ever needed). | **Does NOT grant consumer Gemini Advanced/Pro quota to third-party indie apps.** Siphoning consumer Gemini OAuth tokens violates Google ToS. | Use Google OAuth **only** for identity or explicit Google APIs — **never** as an unofficial Gemini subscription bypass. |
| **Anthropic Claude API** | Provider | User API Key (`x-api-key`, `api.anthropic.com/v1/messages`) in `SecretBox`. | Separate API billing (no third-party consumer Claude Pro OAuth sharing). | **High (`R6` adapter).** Clean SSE streaming over HTTPS. |
| **OpenRouter** | Provider Gateway | User API Key (`openrouter.ai/api/v1`) or **OpenRouter OAuth PKCE** (`openrouter.ai/auth` officially supports client-side PKCE key exchange without a backend!). | User's OpenRouter credit balance (supports free & paid models across 100+ providers). | **Very High (`R3`/`R6`).** Best single gateway for giving users 100+ models + official keyless PKCE onboarding! |
| **NVIDIA NIM** | Provider | User API Key (`integrate.api.nvidia.com/v1`, OpenAI-compatible schema) or self-hosted NIM container URL. | NVIDIA developer credits / enterprise billing. | **High** via shared `OpenAICompatibleProvider`. |
| **Ollama / Local OpenAI-Compatible** | Provider (LAN / Self-hosted) | Base URL (`https://...` or pinned LAN TLS certificate via `Http.kt:34` `pin()`, or Android 17 `ACCESS_LOCAL_NETWORK` permission) + optional Bearer token. | Free (runs on user's PC/home server GPU). | **High (`HYBRID`).** Note: `AndroidManifest.xml:84` sets `usesCleartextTraffic="false"`, so LAN Ollama needs either HTTPS/Caddy/Tailscale TLS (supported today via `HttpsURLConnection.pin`!) or an explicit scoped network-security-config decision. |
| **Hermes Agent** (`NousResearch/hermes-agent`) | Agent + Runtime | Currently installed locally in PRoot via `install.sh` (`Agents.kt:75-99`) and bridged via `hermes-acp` (`AgentLink.kt:125`). Supports `.env` keys, OpenRouter, Nous Portal login, and MCP. | Uses configured provider keys or Nous Portal account. | **Best as Remote `HYBRID` Runtime** on PC/VPS (avoids 1.7 GB Python/Node footprint and mobile RAM kills on Redmi 14C); optional `POWER` local install. |
| **Codex CLI** (`@openai/codex`) | Agent (CLI / Server) | Installed in PRoot via `mise` (`Agents.kt:68`); bridged via PTY (`LinuxWindowActivity`) and `CodexLink` (`AgentLink.kt:107`). Authenticates via official OpenAI login / `OPENAI_API_KEY`. | Supports official ChatGPT login or OpenAI API key inside Codex CLI. | `POWER` local PRoot (`IMPLEMENTED`) + `HYBRID` remote over SSH/ORCA (`PLANNED`). |
| **ORCA** | Personal Desktop Runtime & Orchestrator | Installed on user's desktop (`orca serve` / managed agent accounts & workspaces). | Uses desktop's configured agent accounts. | **High (`HYBRID` target).** Ideal desktop orchestrator for delegating repo/code tasks from a budget phone over Tailscale/TLS. |
| **MCP (Model Context Protocol)** | Tooling Protocol | Streamable HTTP / SSE (remote HTTPS MCP servers) or stdio (inside `POWER` Linux / `HYBRID` desktop runtime). | Per MCP server. | Do **not** spawn heavy Node/Python stdio MCP servers on Redmi 14C in `LITE`; consume MCP via remote `RuntimeAdapter` (Hermes/ORCA) or stateless HTTPS MCP. |
| **n8n** | Workflow Automation Webhook | Outbound HTTPS webhook (`POST https://<user-n8n>/webhook/...`) with HMAC/Bearer secret in `SecretBox`. | Self-hosted (e.g., Hetzner) or n8n Cloud. | **Very High & Low-Cost.** Already partially possible from OWL `post()`! Great lightweight automation bridge for `LITE`/`HYBRID`. |

---

## 3. Proposed `ProviderAdapter` Interface (Design Only — Not Yet Implemented)

```kotlin
package dev.omalauncher.ai.provider

enum class AuthKind { API_KEY, OAUTH_PKCE, NONE_LOCAL }

data class ProviderCapabilities(
    val streaming: Boolean,
    val structuredJson: Boolean,
    val toolCalling: Boolean,
    val vision: Boolean,
    val cancellation: Boolean,
    val reportsTokenUsage: Boolean,
)

data class BudgetLimit(
    val maxInputTokens: Int? = null,
    val maxOutputTokens: Int = 2_048,
    val timeoutMs: Int = 30_000,
    val maxRetries: Int = 1,
)

data class UsageMetrics(
    val inputTokens: Int?,
    val outputTokens: Int?,
    val cachedInputTokens: Int? = null,
    val estimatedCostUsdMicros: Long? = null,
)

sealed interface ProviderEvent {
    data class TextDelta(val delta: String) : ProviderEvent
    data class Completed(val fullText: String, val usage: UsageMetrics?) : ProviderEvent
    data class Failure(val error: ProviderError, val retryable: Boolean) : ProviderEvent
}

enum class ProviderErrorKind {
    UNAUTHORIZED, TOKEN_EXPIRED, RATE_LIMITED, QUOTA_EXCEEDED,
    NETWORK_UNAVAILABLE, TIMEOUT, INVALID_REQUEST, SERVER_ERROR, CANCELLED
}

data class ProviderError(val kind: ProviderErrorKind, val message: String, val retryAfterSeconds: Int? = null)

interface ProviderAdapter {
    val id: String
    val displayName: String
    val authKind: AuthKind
    fun capabilities(): ProviderCapabilities
    suspend fun healthCheck(): Result<Unit>
    suspend fun listModels(): Result<List<String>>
    suspend fun stream(
        request: ProviderRequest,
        budget: BudgetLimit,
        onEvent: (ProviderEvent) -> Unit,
    ): CancellationHandle
}
```
