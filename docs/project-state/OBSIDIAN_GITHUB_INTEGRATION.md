# Knowledge Bridge — Obsidian, Markdown & GitHub Integration Architecture

Feasibility audit, Android SAF & Git constraint analysis, and target design for integrating a user's Obsidian / Markdown knowledge base with Kerno.

---

## 1. What Already Exists in the Codebase (`9951fc9`) (`VERIFIED`)

| Capability | Current Status | Code Location & Evidence |
| :--- | :--- | :--- |
| **Android SAF Folder Grants (`ACTION_OPEN_DOCUMENT_TREE`)** | `VERIFIED` (`IMPLEMENTED`) | `storage/PhoneFolders.kt:82-314` & `ui/settings/PhoneFoldersRow.kt`: persists `READ` + `WRITE` tree URIs across reboots/updates, resolves `DocumentsContract` child trees, prevents `".."` traversal (`line 141`), performs atomic temp-file writes, and exposes folders to `FilesScreen` and Linux `omalauncher` CLI. |
| **Plain-Text / Markdown File Editing** | `PARTIAL` | `ui/files/EditorScreen.kt` edits plain UTF-8 files (`.md`, `.owl`, `.toml`), **without** Markdown preview rendering, wikilink (`[[...]]`) navigation, or frontmatter parsing. |
| **Local Fuzzy Search Engine** | `VERIFIED` (Reusable) | `owl/.../lang/AppSearch.kt` implements fast zero-dependency fuzzy ranking (`rank`, `strongMatch`, tested in `AppSearchTest.kt`) ready to reuse for note title/heading search. |
| **Obsidian URI Deep-Linking (`obsidian://`)** | `PLANNED` | Not yet in codebase; `system/Urls.kt` (`openUrl`) currently handles `https://` links. |
| **Local FTS / Note Index** | `PLANNED` | No SQLite/FTS index for Markdown vaults exists yet. |
| **Native Git / GitHub Vault Sync** | `PLANNED` | `git` exists only inside optional PRoot Linux (`Bootstrap.kt:63`), not in Lite Android layer. |

---

## 2. Critical Technical Constraints on Android (Verified Research)

### 2.1. SAF vs. Obsidian Mobile Vault Location
- On Android 11–17, Obsidian Mobile stores **local (non-Obsidian-Sync) vaults** in a user-selected shared storage directory (e.g., `Documents/MyVault` via SAF/MediaStore), whereas *App-Private* vaults inside Obsidian's sandbox cannot be accessed by any third-party app.
- **Confirmed Compatibility:** When a user's Obsidian vault lives in shared storage (e.g., `Documents/Vault`), Kerno's existing `PhoneFolders.add(treeUri)` (`PhoneFolders.kt:126-129`) can obtain persistent read/write access to that exact same folder **with zero storage permissions in `AndroidManifest.xml`** (preserving Google Play compliance!).
- *Mandatory Redmi 14C Spike:* Verify Xiaomi HyperOS's document picker behavior when granting `ACTION_OPEN_DOCUMENT_TREE` to a subfolder already opened by Obsidian Mobile.

### 2.2. The "Git over SAF" Corruption Trap (Why Single Sync Owner is Mandatory)
- Running a native `git` binary or second Git client directly over Android SAF / FUSE `/storage/emulated/0/...` while Obsidian Git (`isomorphic-git`) or MGit also manages `.git` causes **index lock contention, stripped hidden `.git` metadata, zero-byte files, and unrecoverable mobile merge conflicts**.
- **Architectural Rule (`ADR-005`):**
  1. **Single Sync Owner:** A vault has **at most ONE sync engine**. If the user already uses **Obsidian Sync**, **Obsidian Git**, **Syncthing**, or **MGit**, Kerno operates in **Local Vault Mode** — reading/writing plain `.md` files via SAF and **never touching `.git/` or `.obsidian/workspace*.json`**.
  2. **Excluded Paths by Default:** Indexer and AI context **must always ignore** `.git/`, `.obsidian/` (especially `workspace.json`, `workspace-mobile.json`, plugin tokens in `.obsidian/plugins/*/data.json`), `.trash/`, `.env*`, and files matching secret patterns (`*secret*`, `*token*`, `*.pem`, `*.key`).
  3. **Optional GitHub Direct Bridge (No Local `.git` Required!):** For users without desktop/Obsidian sync who want cloud backup or `AI-Inbox` delivery to a private GitHub repo, Kerno should use a **scoped GitHub App OAuth (Device Flow / PKCE with single-repo `Contents` permission)** calling the GitHub REST Contents/Trees API (storing base blob `sha` to detect conflicts cleanly without cloning `.git` onto SAF!).

### 2.3. Official `obsidian://` URI Handoff
- Opening an existing note in Obsidian:
  `obsidian://open?vault=<URLEncodedVaultName>&file=<URLEncodedRelativePathWithoutMd>`
  *(Note: `URLEncoder.encode(..., "UTF-8").replace("+", "%20")` MUST be used, as Obsidian rejects `+` in spaces — the same pattern already used in `ThemeCatalog.kt:117`!)*
- Creating/appending or quick capture: write `.md` atomically via `PhoneFolders` first (works offline even if Obsidian isn't installed!), then optionally launch `obsidian://open` if `packageManager` resolves `md.obsidian` (`<queries>` entry needed in `AndroidManifest.xml`!).

---

## 3. Security & Privacy Model for AI + Notes

1. **Zero Whole-Vault Exposure:** AI providers and remote agents **never** receive automatic read access to the entire vault.
2. **Folder-Level Read Grants & Explicit Snippet Consent:**
   - User explicitly selects allowed read folders (e.g., `Projects/`, `Reference/` — default: **none**) or explicitly shares a single note/selection from `Note Details` (`S08`).
3. **`AI-Inbox/` Write Quarantine:**
   - Agents and automated tasks may **only** create new Markdown artifacts inside `<Vault>/AI-Inbox/YYYY-MM-DD-<slug>.md` (with YAML frontmatter recording `source_agent`, `task_id`, `created_at`, `reviewed: false`).
   - Modifying an existing user note outside `AI-Inbox/` **always** requires a side-by-side diff preview and explicit user confirmation, saving a `.bak` snapshot before atomic overwrite.
4. **Prompt Injection Defense:** Note text and clipped web Markdown are tagged as untrusted data blocks; links/commands inside notes cannot auto-trigger OWL actions, shell commands, or agent tool approvals.

---

## 4. Frictionless 5-Step Onboarding Flow

1. **Pick or Create Vault:** Tap *"Connect Notes"* → choose existing Obsidian folder via Android folder picker (`PhoneFolders` SAF) **or** create a new `Documents/KernoVault` folder (auto-creates `AI-Inbox/` and `Daily/`).
2. **Grant Folder Access:** Single Android system `"Use this folder"` confirmation (persisted URI grant; zero scary `MANAGE_EXTERNAL_STORAGE` prompt).
3. **Sync Mode Check (Optional):** Select *"Already synced by Obsidian / Syncthing / MGit (Recommended)"* → Kerno stays local-only; **or** *"Connect single private GitHub repo"* (later `R2+` spike).
4. **Instant Local Search & Open:** Background worker indexes `.md` filenames, headings, and modified timestamps (skipping `.git`/`.obsidian`); typing in `PromptBar` / Command Center immediately surfaces matching notes → opens built-in lightweight Markdown viewer with one-tap **"Open in Obsidian"** button.
5. **Optional AI Scope:** Toggle *"Allow AI to save outputs to `AI-Inbox/`"* (on by default when connected) and optionally pick specific folders AI may search when explicitly asked.
