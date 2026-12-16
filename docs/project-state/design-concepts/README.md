# Non-Production UX & Visual Design Concepts (`design-concepts/`)

> [!NOTE]
> All items indexed here are **exploratory design mockups (`PLANNED` / `CONCEPT`)**, **not** real screenshots of running Android code and **not** proof of performance or layout implementation.

## 1. ChatGPT Master v0.2 Visual Explorations (Stored in Google Drive Workspace)

Folder: `https://drive.google.com/drive/folders/1v4n4W7WqYCJdv7NngXvxUK9GCi2dcaqh`

| ID | File Name in Drive | Drive Link | Role in Target Architecture |
| :--- | :--- | :--- | :--- |
| `UX-01` | `UX-01 — Hybrid Home.png` | `https://drive.google.com/file/d/1XA99713uKVrb7Mym4e3nMiQQ03DNjHLn/view` | Hybrid apps + agent status exploration (judged too dense as default Home). |
| `UX-02` | `UX-02 — Quiet Home.png` | `https://drive.google.com/file/d/1UXbzF_mBsaeLURvJn-2FxbKBRg7ls2sa/view` | **Recommended baseline direction** for `S01` (`LITE` Quiet Home). |
| `UX-03` | `UX-03 — Agent Control Center.png` | `https://drive.google.com/file/d/1uPFutiX9ubOTeh1yaUyfZ2WAKiX3TIar/view` | Dedicated `S04`/`S06` Agent & Task status surface (progressive disclosure, not Home). |
| `UX-04` | `UX-04 — Pocket Ops.png` | `https://drive.google.com/file/d/1h6DYYNHertU4pO4GlmM8MjXJc7zcP1ki/view` | Optional `POWER` / `HYBRID` DevOps & SSH workspace (`S13`). |
| `UX-05` | `UX-05 — Adaptive Studio.png` | `https://drive.google.com/file/d/1HyPDDLl12aBeix3rYMu9NcMDvgImhtTI/view` | `S09`/`S10` layout & safe-OWL preview/apply/undo editor. |
| `UX-06` | `UX-06 — Orbital Experimental.png` | `https://drive.google.com/file/d/1JdTMHb29s-kAQ5kPadbzPPs2-sIyPvMo/view` | Experimental non-MVP concept (`R6+` optional face). |

## 2. Gemini Evolutionary Minimalist Screen Mockups (4-Screen Cohesive System)

Generated during design exploration to illustrate `0.5dp` hairline dividers, `SansSerif` UI + `Monospace` terminal split, removal of outer `panelOutline`, and `≥48dp` controls across real app surfaces:
- **Home + PromptBar** (`kerno_1_home`) — Calm 2-tile header + live `~ › codex` preview + unboxed app row + unified `PromptBar`.
- **App Drawer** (`kerno_2_drawer`) — Quick action pills (`Settings`, `Store`, `Files`, `Terminal`), pinned row, segmented `All / Android / Linux / Shortcuts` tabs.
- **Widget Store** (`kerno_3_store`) — Unframed surface, `Widgets / Apps / Panels` tabs, clean `Add` pills.
- **Codex Terminal Window** (`kerno_4_codex`) — `48dp` `← Home` (keeps session) / `Codex · Arch` / `✕` top bar + `ExtraKeys` row above keyboard.
