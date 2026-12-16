# Device Screenshots Status (`screenshots/`)

- **Live Device / Emulator Capture Status (`2026-12-15`):** `BLOCKED`
- **Reason:** `adb devices -l` returned `0` attached physical devices or running Android emulators on the audit workstation. Per audit integrity rules, **no AI-generated UI mockups are placed in `screenshots/` or represented as real device captures**.

## Existing Reference Captures in Repository

Inherited upstream Omalauncher v1.20.0 reference screenshots exist at:
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/01.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/01.png) — Full-screen face
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/02.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/02.png) — Home grid (`10-today.owl`, `20-fetch.owl`, embedded terminal, `50-koi.owl`, `strip.owl`, `PromptBar`)
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/03.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/03.png) — Home grid (Redshift theme)
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/04.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/04.png) — Coding agent widgets (Tokyo Night)
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/05.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/05.png) — Vantablack theme
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/06.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/06.png) — `VoiceScreen` (`VoiceActivity`)
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/07.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/07.png) — Built-in terminal (`LinuxWindowActivity`)
- [`../../fastlane/metadata/android/en-US/images/phoneScreenshots/08.png`](../../fastlane/metadata/android/en-US/images/phoneScreenshots/08.png) — `StoreScreen` (`widget store`)

## Capture Procedure Once Redmi 14C Is Connected (`R0` / `R1`)

Use `scripts/dev.sh shot --out docs/project-state/screenshots/` (or `adb exec-out screencap -p`) on a test profile containing **zero personal data, tokens, or private notifications** to capture baseline before/after screenshots of `S00`–`S22`.
