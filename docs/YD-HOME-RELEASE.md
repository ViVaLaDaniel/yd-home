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

## Version 0.1.1 preview verification

GitHub Actions run 49159874982 passed Kotlin tests, native sanitizer tests, Android lint and the Play-variant debug APK build. The extracted manifest identified com.vivaladaniel.ydhome at version 0.1.1 (version code 2), with cleartext traffic disabled and without SMS and call-log permissions. The ARM64 APK includes PRoot and the upstream MIT license. SHA-256: 31e062c8137dc7d4913815cd06867c479291105e32f9c1103a6eb0308f109bf7.

The Redmi 14C was reachable over USB with Xiaomi's launcher as the default. Xiaomi returned INSTALL_FAILED_USER_RESTRICTED when the APK install was attempted. Opening the catalog, downloading a widget and checking its screen placement on a physical Redmi are pending.

## Version 0.1.2 preview verification

On Redmi 14C, 0.1.1 displayed the inherited Omalauncher wordmark at first launch. It also tried to load the Arch Linux ARM root filesystem over HTTP, which the app's Android network policy blocked. Version 0.1.2 uses the app name resource on the welcome screen and downloads the root filesystem directly from the Arch Linux ARM HTTPS mirror ca.us.mirror.archlinuxarm.org. Redirects are disabled for that download.

GitHub Actions run 49163631160 passed Kotlin and native tests, Android lint and the ARM64 APK build. Binary inspection confirmed the new archive URL, removal of the old cleartext URL and removal of the inherited welcome wordmark. SHA-256: 9fcfe5e42a1682f6b7b17d4c89f24315f51c4cb68668673cf6ed9c1377dff7b0.

The 0.1.1 and 0.1.2 CI previews have different signing certificates. The 0.1.1 installation and its data stay on the test phone. Subsequent installable preview builds should be signed with a persistent preview key kept outside Git.

The 0.1.1 catalog displayed 494 widgets and 97 apps on Redmi 14C. For the Linux installation test, the Arch Linux ARM release signature was verified locally using the build-system key fingerprint published by Arch Linux ARM. The archive was copied to the app's external files directory over USB and its SHA-256 was compared on the phone. The existing installation then finished unpacking the root filesystem and setting up pacman. These checks cover the locally staged archive on 0.1.1, rather than a full network install performed by 0.1.2.

The Redmi test subsequently completed: the app recorded setup=true and the Linux settings screen reported Arch Linux installed and running. Omarchy packages finished installing and the Codex 0.177.3 payload and shim were present. Codex was not signed in or run. Xiaomi Home remained the Android default launcher.

## GitHub distribution from version 0.1.3

The FOSS APK checks public GitHub releases, announces a new compatible version once and lists it in Y&D Home settings. Updates require a stable vX.Y.Z release with a yd-home-X.Y.Z.apk asset and a GitHub SHA-256 digest. The updater restricts downloads to GitHub HTTPS hosts, checks the advertised byte count and hash, then verifies package name, version and signing certificates before handing the file to Android. The user approves installation in Android. F-Droid installs keep their store as the update source, and the Play build still uses Play In-App Updates.

CI produces the unsigned FOSS APK as the yd-home-github-unsigned artifact. The Windows maintainer runs scripts/publish-github-release.ps1 with the successful main CI run ID, official Android SDK apksigner.jar, and output directory. With -Publish it signs locally, verifies the APK, and publishes it with SHA256SUMS at the checked commit. The persistent GitHub key and its Windows-protected password stay in the local YDHome/Signing directory. Preserve that key securely for future GitHub releases. GitHub Actions receives unsigned artifacts and no signing credentials.

Earlier debug previews are a different signing lineage. Installing the GitHub release over an existing debug preview is incompatible with Android's update rules. Physical testing of a GitHub-to-GitHub update requires an existing APK in this release lineage.

GitHub Actions run 49167168112 passed for 0.1.3. The public APK is signed with certificate SHA-256 `cffd32013f828724e04b83f80c3c793b96fdba3f87334baf540c9a2f0012ea18`. A fresh public download matched the asset digest and the locally signed APK. The manifest identifies `com.vivaladaniel.ydhome` at version 0.1.3, version code 4.

## Android terminal regression check

From a checkout, run `uv run --no-project --with uiautomator2==3.11.1 python scripts/test-android-terminal.py --serial DEVICE_SERIAL` with a connected Android device that has Arch and a Codex shortcut configured in Y&D Home. Use English, Russian or Ukrainian app text and keep the terminal keyboard button enabled. The script opens the shortcut, backgrounds it with Home, returns to the same task from Android Recents, checks Android's input connection, and tests both Back and the terminal navigation controls. The default Recents selector is for Xiaomi Home. Use `--recents-card` with the card's accessibility description pattern on other launchers. The test opens a new Codex session and does not submit a prompt.

On the existing 0.1.1 preview, the Redmi 14C reproduced the lost terminal input after returning to the same Codex task. A separate check returned to Xiaomi Home after pressing Back on a resumed Codex task. On-device verification of the signed fix requires the GitHub build installed on a separate test device or a compatible installation.
