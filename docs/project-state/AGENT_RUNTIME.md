# Agent Runtime Architecture — Local PRoot vs. Hybrid Remote Execution

Code-verified audit of how coding agents currently execute in `ViVaLaDaniel/yd-home` (`9951fc9`) and the proposed `RuntimeAdapter` architecture allowing a budget Android phone (Redmi 14C) to act as a lightweight client to a desktop/server runtime.

---

## 1. What Exists Today in `9951fc9` (`VERIFIED`)

The codebase already contains **two distinct local execution paths** and **one LAN pairing subsystem**, all currently dependent on local Arch Linux (`Proot`):

1. **Interactive PTY Path (`PromptBar` → `Runtime.terminal()` → `LinuxWindowActivity`):**
   - Spawns `libproot.so` inside a pseudo-terminal (`pty.c` + `libghostty-vt`).
   - User interacts directly with the CLI TUI (`codex`, `claude`, `hermes --yolo`, `agy`, etc.).
   - No structured task state reaches Kotlin — the launcher only sees raw terminal grid cells and process exit.
2. **Structured Bidirectional Protocol Path (`VoiceSession` + `AgentLink.kt:9-902`):**
   - **Major reusable asset!** `voice/AgentLink.kt` already implements:
     - `AcpLink` (**Agent Client Protocol** JSON-RPC over stdio) for **15 agents**, including **`hermes-acp`**, **`agy acp`**, `opencode acp`, `copilot --acp`, `grok agent stdio`, `cursor-agent acp`, `kiro-cli acp`, `devin acp`, `kimi acp`, `qwen --acp`!
     - `ClaudeLink` (`claude -p --input-format stream-json` + `--permission-prompt-tool stdio`).
     - `CodexLink` (structured Codex protocol adapter).
     - `PiLink`.
   - Normalized `LinkEvent` algebra (`AgentLink.kt:9-57`): `Session(id)`, `Ready`, `ResumeFailed`, `Text`, `Thinking`, `Working`, `Step(act, images, sub)`, `Ask(id, act, detail, key)` (explicit user approval/denial!), `Question(id, question, choices)`, `Done(error, cancelled)`, `Retrying(error)`, `Failed(message)`.
   - **Current limitation:** `VoiceSession` spawns `AgentLink.command()` exclusively via `Proot.process(...)` on the phone (`VoiceSession.kt`) and discards session history if Linux isn't installed.
3. **LAN SSH Pairing (`ComputerLink.kt:67-966` & `DeviceSync.kt`):**
   - Uses QR-code invite (`SSH public key + device name + shared secret` + human-compared short verification code in `LinkComputerScreen`) + mDNS/NSD discovery + HMAC host-key proof (`hello`).
   - **Current limitation (`VERIFIED`):** Runs `sshd` *inside the phone's PRoot Arch Linux* as user `omalink` (`ComputerLink.kt:59`) solely to sync themes, backgrounds, and `.owl` files. It **cannot run in `LITE` / `HYBRID` mode without installing the 2.1 GB Arch Linux rootfs**, and it is currently a file/theme sync channel rather than a remote agent task bridge.

---

## 2. Why Budget Phones Need `HYBRID` Remote Execution

On **Redmi 14C** (Helio G81-Ultra, 2× Cortex-A75 + 6× Cortex-A55, eMMC 5.1, 4–8 GB RAM, HyperOS background killer):
- Local `Hermes` (`~1.7 GB` Python/uv/Node runtime before cache cleanup, `Agents.kt:57, 90-91`) or `OpenCode` (runs `git` workspace snapshots on every turn, taking minutes on `/home` under PRoot syscall translation — documented in `AgentLink.kt:109-110`!) suffers high I/O latency, battery drain, and OS process kills when the screen locks.
- By contrast, when the phone acts as a **thin encrypted control surface (`HYBRID`)** talking over **HTTPS / WSS (Tailscale, Cloudflare Tunnel, or LAN mutual-TLS with `Http.kt` SHA-256 cert pinning)** to **Hermes / ORCA / Codex Gateway** running on the user's Windows PC or Hetzner VPS:
  - Phone RAM overhead is **< 15 MB** (zero PRoot, zero Node/Python, zero background wakelock).
  - Tasks continue running on the PC/VPS when the phone goes offline or enters deep sleep.
  - Upon wake/reconnect, the phone fetches missed events from `cursor` (`lastEventSeq`) and presents pending `Approval` requests or completed Markdown artifacts for `AI-Inbox`.

---

## 3. Proposed `RuntimeAdapter` Contract (Design Only — Not Yet Implemented)

Designed to unify **Remote WebSocket/HTTPS Runtimes (`HYBRID`)** and **Extracted Local `AgentLink` over PRoot (`POWER`)** behind one domain contract:

```kotlin
package dev.omalauncher.ai.runtime

enum class RuntimeKind { REMOTE_ACP_WS, REMOTE_HERMES, REMOTE_ORCA, LOCAL_PROOT_ACP }

enum class ConnectionState {
    NOT_CONFIGURED, PAIRING, CONNECTED, OFFLINE,
    AUTH_EXPIRED, RATE_LIMITED, ERROR, REVOKED
}

enum class TaskPhase {
    DRAFT, QUEUED, RUNNING, AWAITING_APPROVAL,
    SUCCEEDED, FAILED, CANCELLED,
    STALE_UNKNOWN // Network lost; never falsify as SUCCEEDED or FAILED
}

data class RuntimeCapabilities(
    val supportsStreamingEvents: Boolean,
    val supportsCursorResume: Boolean,
    val supportsInteractiveApproval: Boolean,
    val supportsCancel: Boolean,
    val availableAgents: List<String>,
)

data class TaskSubmission(
    val clientTaskId: String,      // UUIDv4 idempotency key
    val agentId: String,
    val prompt: String,
    val scopedContext: List<ContextAttachment> = emptyList(), // Explicit user-approved snippets only
    val budget: RuntimeBudget,
)

data class RuntimeBudget(
    val maxTokens: Int? = null,
    val maxCostUsdMicros: Long? = null,
    val maxToolCalls: Int = 25,
    val wallTimeoutSeconds: Int = 600,
)

data class TaskEvent(
    val taskId: String,
    val sequence: Long,            // Monotonic cursor for reconnect replay
    val timestampEpochMs: Long,
    val payload: TaskEventPayload, // Maps cleanly to existing LinkEvent (Thinking, Step, Ask, Question, Text, Artifact, Done)
)

interface RuntimeAdapter {
    val id: String
    val kind: RuntimeKind
    val state: kotlinx.coroutines.flow.StateFlow<ConnectionState>

    suspend fun health(): Result<RuntimeCapabilities>
    suspend fun pair(invite: PairingInvite): Result<PairedEndpoint>
    suspend fun revoke(): Result<Unit>

    suspend fun submit(submission: TaskSubmission): Result<String> // Returns remote taskId
    suspend fun status(taskId: String): Result<TaskSnapshot>
    fun subscribeEvents(taskId: String, afterSequence: Long): kotlinx.coroutines.flow.Flow<TaskEvent>

    suspend fun respondApproval(taskId: String, approvalId: String, decision: ApprovalDecision): Result<Unit>
    suspend fun requestCancel(taskId: String): Result<CancelAck> // Request != terminal CANCELLED until confirmed by event
}
```

### Key Architectural Invariants
1. **Refactor, Don't Duplicate `AgentLink`:** Promote `LinkEvent` and `AcpLink` (`voice/AgentLink.kt`) into a shared agent-protocol package so **both** `VoiceScreen` and text/UI agent tasks share the exact same ACP JSON-RPC parser and approval state machine.
2. **Pairing Security:** Remote pairing QR code encodes `{ endpointUrl, oneTimeToken, expiresAt, serverCertSha256 }`. Using `Http.kt:34` (`HttpsURLConnection.pin(serverCertSha256)`) + `WebSocket.kt` (`pinnedSocketFactory`), the phone authenticates a LAN/Tailscale desktop daemon **with cryptographic mutual proof and zero CA setup**!
3. **Honest Progress & Cancellation:** Never fabricate progress percentages or ETAs; display the latest verified `TaskEvent` step (`3/5 files checked`) and mark tasks `STALE_UNKNOWN` (with last-seen timestamp) when offline.
