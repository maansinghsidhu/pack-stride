# PackStride (`io.appfactory.packstride`)

![PackStride Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="pack-stride screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="pack-stride screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="pack-stride screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="pack-stride screenshot 4" /> |
<!-- SCREENSHOTS:END -->

**Ultralight travel & backpacking gear weight calculator, carry-on luggage weight validator, and smart packing matrix — 100% offline, open source, and zero ads.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](app/src/foss/)
[![Website](https://img.shields.io/badge/Website-PackStride-1F6F54.svg)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/pack-stride.html)
[![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-181717.svg)](https://github.com/maansinghsidhu/pack-stride/releases)

**Download & Info:** [Official App Page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/pack-stride.html) · [GitHub Releases (FOSS APK)](https://github.com/maansinghsidhu/pack-stride/releases)

## Highlights

PackStride replaces clunky spreadsheets and cloud-dependent gear planners with a **Topographic Alpine Field-Guide** native Android app built in Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Jetpack Glance.

### Free Tier (Generous, 100% Offline, Zero Ads)
- **Master Gear Locker**: Reusable equipment library supporting `g`, `oz`, `lb`, and `kg` conversions, brand/notes metadata, favorites, and **Base / Worn / Consumable** classification.
- **Category Weight Matrix**: Interactive stacked-bar Canvas chart computing **Base Weight**, **Total Pack Weight**, and **Skin-Out Weight** in real time.
- **Unlimited Trip Checklists**: Tactile tap-to-pack progress rings, quantity steppers, category/unpacked filters, and instant cold-start templates (*Weekend Carry-On*, *3-Season Overnight Hike*, *Digital Nomad Tech Kit*).
- **Offline Exports**: One-tap shareable Markdown & plain-text packing lists + full JSON backup/restore.
- **Native Android Superpowers**: Resizable **Jetpack Glance Home Widget** (*Active Trip Progress & Base Weight*) + static **App Shortcuts** (*New Trip*, *Add Gear*) + Share-In text/CSV receiver.

### Pro Field Tools (Test Locally via Plan Management & Developer Preview)
- **Airline Carry-On & Checked Validator**: Instant pass/near-limit/overweight checks across **42+ bundled global airlines** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas, etc.) with trim candidate suggestions.
- **Shave Grams Kit A vs. Kit B Simulator**: Toggle gear upgrades to measure exact grams/oz and `%` base weight saved.
- **Multi-Person Group Gear Split**: Assign shared shelter/kitchen/safety gear across hikers and run the deterministic load auto-balancer.
- **LighterPack CSV & Visual Manifests**: Round-trip RFC 4180 LighterPack-compatible CSV import/export plus offline Visual Gear-Grid **PNG** and **PDF** trip manifests.

## Dual-Flavor Architecture & Privacy

PackStride is engineered with a strict dual-flavor architecture separating open-source privacy from optional cloud sync:

| Aspect | `foss` Flavor (F-Droid, IzzyOnDroid, GitHub) | `play` Flavor (Google Play Edition) |
| :--- | :--- | :--- |
| **Internet & Network** | **100% Offline** — Internet permission is completely absent from the manifest. | Optional connection for user-initiated cloud sync and optional Google sign-in. |
| **Telemetry & Trackers** | **Zero** analytics, tracking, or ad libraries. | **Zero** trackers or ad networks. |
| **Cloud Backup & Auth** | None (local JSON export/import only). | Optional Google / Email sign-in with isolated Firebase tenant & named Firestore cloud backup. |
| **Monetization & Plans** | 100% free open-source build with in-app Plan Management & Developer Preview switcher. | Optional Google Play Billing support with in-app Plan Management & Developer Preview switcher. |

## Build & Verify From Source

Requires **JDK 17** and Android SDK (API 35).

```bash
# Build FOSS debug APK
./gradlew assembleFossDebug

# Build reproducible FOSS release APK (R8 full mode)
./gradlew assembleFossRelease

# Run formatting, static analysis, and unit/Robolectric tests
./gradlew spotlessCheck detekt testFossDebugUnitTest
```

## License

Licensed under the [Apache License 2.0](LICENSE).
