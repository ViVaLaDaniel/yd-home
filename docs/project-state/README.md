# Kerno (ex Y&D Home) — Project State & Architecture Audit Suite

- **Audit Version:** `1.0.0` (`2026-12-15`)
- **Baseline Branch & Commit:** `main` @ `9951fc9b104f2bafebf7295ae9c3d242bd35dc27` (`v0.1.4`)
- **Upstream Base:** `SimonSchubert/omalauncher` `v1.20.0` (`1d026c7`, imported in `1d4ab87`)
- **Documentation Branch:** `docs/project-state`
- **Repository:** `https://github.com/ViVaLaDaniel/yd-home`

## Purpose

This directory is the **single canonical engineering source of truth** for human developers and AI agents (Gemini / Antigravity, ChatGPT, Codex, Devin, Kiro, ORCA) working on **Kerno** (currently packaged as **Y&D Home**, `com.vivaladaniel.ydhome`).

Where existing product proposals (Google Drive documents, ChatGPT Master Architecture v0.2, or earlier Gemini plans) diverge from source code, **verified source code and reproducible test outputs take precedence**.

## Status Taxonomy

Every claim across this documentation suite uses six strict statuses:

| Status | Meaning |
| :--- | :--- |
| `VERIFIED` | Confirmed directly in source code at `9951fc9` AND/OR reproduced via automated test, CLI inspection, or published artifact verification. |
| `IMPLEMENTED` | Present in source code at `9951fc9`, but end-to-end runtime or physical-device verification has not been executed in this audit. |
| `PARTIAL` | Only part of the requirement exists in code (e.g., local-only or missing edge-case guards). |
| `PLANNED` | Proposed in architecture/roadmap docs; zero implementation in `9951fc9`. |
| `BLOCKED` | Verification or execution is currently prevented by a concrete environment, dependency, or hardware blocker. |
| `UNKNOWN` | Cannot be determined from repository code, CI logs, or official documentation without live device measurement. |

## Document Index

| Document | Scope |
| :--- | :--- |
| [PROJECT_STATE.md](PROJECT_STATE.md) | Git state, branch strategy, fork diff vs upstream, build/signing/release state. |
| [CURRENT_ARCHITECTURE.md](CURRENT_ARCHITECTURE.md) | Verified runtime architecture + 8 Mermaid diagrams matching real code. |
| [MODULE_INVENTORY.md](MODULE_INVENTORY.md) | Per-module/package map: inputs, outputs, classes, lifecycle, tests, limits. |
| [DEPENDENCY_MAP.md](DEPENDENCY_MAP.md) | Gradle, Maven, native C/Zig/JNI, runtime binary downloads, and licenses. |
| [SCREEN_INVENTORY.md](SCREEN_INVENTORY.md) | Complete inventory of all Activities, aliases, and Compose screens (`S00`–`S24`). |
| [USER_FLOWS.md](USER_FLOWS.md) | Navigation graph, first-run, default launcher, Codex/Recents, updates, offline flows. |
| [OWL_ENGINE.md](OWL_ENGINE.md) | Deep audit of OWL v31 (`:owl`), sandbox/budget, permissions, and AI Widget Studio design. |
| [AI_PROVIDERS.md](AI_PROVIDERS.md) | Separation of Provider vs Agent vs Runtime; official auth/billing rules; `ProviderAdapter` spec. |
| [AGENT_RUNTIME.md](AGENT_RUNTIME.md) | Existing `AgentLink`/ACP/Proot/Voice runtime + proposed remote/hybrid `RuntimeAdapter`. |
| [OBSIDIAN_GITHUB_INTEGRATION.md](OBSIDIAN_GITHUB_INTEGRATION.md) | Knowledge Bridge design over existing SAF (`PhoneFolders`), `obsidian://`, and single-owner sync. |
| [PERFORMANCE.md](PERFORMANCE.md) | Redmi 14C hardware analysis, `LITE` / `HYBRID` / `POWER` profile audit, and benchmark protocol. |
| [SECURITY_AUDIT.md](SECURITY_AUDIT.md) | P0–P3 security review with exact file/line evidence and remediation specs. |
| [TEST_REPORT.md](TEST_REPORT.md) | Executed tests (`261/261` `:owl:test`), `sherpa-onnx.aar` blocker, CI status, regression plan. |
| [COMPETITOR_RESEARCH.md](COMPETITOR_RESEARCH.md) | Technical, UX, battery, and license comparison across 11 Android launchers. |
| [ARCHITECTURE_GAP_ANALYSIS.md](ARCHITECTURE_GAP_ANALYSIS.md) | Independent critique comparing ChatGPT Master v0.2, Gemini plans, and actual code. |
| [ROADMAP.md](ROADMAP.md) | Gate-driven horizons (`R0`–`R6`) reconciled across stability, UX, knowledge, and AI. |
| [DECISIONS.md](DECISIONS.md) | Proposed & active Architecture Decision Records (`ADR-001` through `ADR-010`). |
| [KNOWN_ISSUES.md](KNOWN_ISSUES.md) | Consolidated bug, security, memory, UX, and branding backlog with file/line pointers. |
| [NEXT_ACTION.md](NEXT_ACTION.md) | Single highest-priority next action (`R0-1`) with Definition of Done and quality gate. |
| [HANDOFF.md](HANDOFF.md) | Operating rules and handoff packet for Codex, ChatGPT, Gemini/Antigravity, and ORCA workers. |
| [manifest.json](manifest.json) | Machine-readable audit manifest, test metrics, blockers, and document registry. |

## Supporting Directories

- [`diagrams/`](diagrams/) — Standalone Mermaid `.mmd` sources for all 8 architecture diagrams.
- [`screenshots/`](screenshots/) — Device screenshot status and pointers to inherited reference captures.
- [`evidence/`](evidence/) — Reproducible test summaries, GitHub release digests, and fork diff evidence.
- [`design-concepts/`](design-concepts/) — Index of non-production UX exploration mockups stored in Google Drive.

## Relationship to Existing `docs/` Files

Existing files in `docs/` remain untouched for historical continuity:
- [`../ARCHITECTURE.md`](../ARCHITECTURE.md) — Inherited upstream Omalauncher architecture notes.
- [`../RELEASING.md`](../RELEASING.md) — Upstream Play release notes.
- [`../YD-HOME-RELEASE.md`](../YD-HOME-RELEASE.md) — Y&D Home `0.1.0`–`0.1.4` verification log.
- [`../YD-HOME-CATALOG-REVIEW.md`](../YD-HOME-CATALOG-REVIEW.md) — `2026-12-13` upstream widget catalog transport & static scan snapshot.
- [`../PLAY-LISTING-DRAFT.md`](../PLAY-LISTING-DRAFT.md) — Draft Play Store listing text.
