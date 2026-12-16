# Architecture Diagrams (`diagrams/`)

Standalone Mermaid sources matching the verified implementation at commit `9951fc9` (also rendered inline in [`../CURRENT_ARCHITECTURE.md`](../CURRENT_ARCHITECTURE.md)):

1. [`01-system-context.mmd`](01-system-context.mmd) — System Context & External Network Endpoints
2. [`02-container-architecture.mmd`](02-container-architecture.mmd) — Android Process, Storage & Optional PRoot Guest Containers
3. [`03-component-architecture.mmd`](03-component-architecture.mmd) — `Runtime.kt` Service Wiring & Activities
4. [`04-module-dependency-graph.mmd`](04-module-dependency-graph.mmd) — Gradle Modules, CMake JNI Libraries & Prebuilt Artifacts
5. [`05-data-flow.mmd`](05-data-flow.mmd) — Sources, Keystore `SecretBox`, `WidgetInstance` & Persistence
6. [`06-application-lifecycle.mmd`](06-application-lifecycle.mmd) — Startup, `themes.ensureRelease`, Terminal Tasks & Process Death
7. [`07-agent-execution-flow.mmd`](07-agent-execution-flow.mmd) — Interactive PTY (`PromptBar`) vs Structured ACP (`VoiceSession`/`AgentLink`)
8. [`08-linux-android-integration-flow.mmd`](08-linux-android-integration-flow.mmd) — `PhoneBridge`, `OpenBridge`, `AudioBridge`, `WaylandServer` & SAF
