# Y&D Home catalog review

## Catalog origin

The Android app reads the public Omarchy Widgets catalog at https://simonschubert.github.io/omarchy-widgets/. The four root indexes are index.json, apps.json, faces.json and panels.json. The repository is https://github.com/SimonSchubert/omarchy-widgets. The themes catalog is served at themes.json on the same origin. The app keeps the existing localized catalog fallback, install disclosure and SHA-256 verification.

The Android catalog transport accepts relative paths under that HTTPS prefix, rejects HTTP redirects and limits each response to 24 MiB. OWL network calls use HTTPS and WSS. Optional Arch Linux processes use their own tools and are outside the OWL network policy. A catalog hash verifies consistency with the catalog entry. It does not verify how the publisher selected the entry or what it does in use.

## Source inventory

| Index | Entries | OWL files matched by SHA-256 | Entries mentioning HTTP or WS |
| --- | ---: | ---: | ---: |
| Widgets | 494 | 494 | 28 |
| Apps | 97 | 97 | 4 |
| Faces | 91 | 107 | 7 |
| Panels | 15 | 15 | 0 |

This snapshot combined the four public indexes on 2026-12-13 UTC. The indexes reported generation times between 19:55 and 20:01 UTC. The transport audit downloaded the listed OWL files and the extra pages referenced by faces, compared every SHA-256 and searched the text for literal URLs. It excluded the standard SVG namespace from the cleartext count. It did not execute packages, scripts or widgets, visit widget-specified endpoints, infer computed URLs, or inspect live traffic. The 39 mentions are candidates for reviewing compatibility with HTTPS-only mode. The apps and widgets remain the authors' originals.

## Product identity

Y&D Home uses its own GitHub releases, project links, announcements and changelog. The original widget feed remains its public upstream source. The upstream MIT license is bundled. Linux commands, paths and internal Android class names retain stable identifiers for existing packages and integrations. The Play preview has no FOSS shell debug entry point.

## Static analysis and compatibility

Semgrep 1.185.0 ran nine Kotlin rules across 263 files with no matches. MobSFScan 1.2.0 completed with two task-affinity rule matches, one backup warning and six informational checks. The task-affinity flags are manifest pattern matches. Android 11 and newer include the platform mitigation documented by Android, while the fork still declares Android 10 support. Launcher task behavior was retained for compatibility. Android Auto Backup stays configured as in upstream. App backup excludes the Linux rootfs and archived call data from cloud backup. OWL secret values use an Android Keystore key. A static scan does not establish which backups exist on a device.

The release candidate's public and Russian indexes returned their expected HTTPS URLs without redirects. A path syntax check accepted the published file, preview and icon paths it extracted from those indexes. Physical-device catalog rendering, downloading, installation and live network behavior require a Redmi test.

The four full-screen apps with literal cleartext references were TV Remote, Ollama, Send Files to Linux and Cook. Their source mentions local or LAN connections. A hosted HTTPS endpoint and a per-app compatibility check are needed before replacing any of those integrations. The upstream files were left as published.
