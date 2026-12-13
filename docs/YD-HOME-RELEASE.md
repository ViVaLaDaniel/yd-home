# Y&D Home release notes

Version 0.1.0 is a development preview of Omalauncher 1.20.0 (upstream commit 1d026c7). It retains MIT attribution and the separate notices in THIRD_PARTY.md. Review third-party redistribution terms when shipping a binary.

## Before publishing a Play release

- Verify clean launch, using the system launcher chooser in both directions, and continued access to Android Settings on a physical Redmi.
- Test OWL previews and one HTTPS widget while the optional Linux environment is idle, booting, and running an agent. Record launch timing and memory. Capture per-app destinations in a test profile with dummy data.
- Build the `play` variant, confirm its merged permissions and update the store screenshots and localized metadata for this fork. Review the privacy policy and Data safety answers against the exact release build and optional agent integrations.
- Prepare the Play Console app under `com.vivaladaniel.ydhome`. Use a securely stored upload key and Play App Signing. Keep `keystore.properties`, key files and Play API credentials out of Git. Do not upload a CI debug artifact.
- Proceed through the Play Console test tracks applicable to the developer account before requesting production access.

## Build outputs

The GitHub workflow publishes a debug Play-variant APK as the `yd-home-preview` workflow artifact after the tests and Android lint. The maintained build instructions are in AGENTS.md. A release build without the local `keystore.properties` is unsigned. The inherited Fastlane metadata and screenshots are reference material until reviewed for this product.

## Preview verification

GitHub Actions run 49147536477 passed the Kotlin tests, native sanitizer tests, both variant lint tasks, and the Play-variant debug APK build. The downloaded ARM64 APK identifies as com.vivaladaniel.ydhome version 0.1.0, disables cleartext traffic in the manifest, includes PRoot, and has no SMS or call-log permissions in the manifest. Its SHA-256 is 15f09d2b32ff281a8123ead4d9a59afe339d4b506b7905d0a3b5219103bca8a7.

Physical Redmi testing and a signed Play release are pending.
