# PackStride (`io.appfactory.packstride`)

**Ultralight travel & backpacking gear weight calculator, carry-on luggage weight validator, and smart packing matrix — 100% offline, open source, and zero ads.**

[![License](https://img.shields.io/badge/License-Apache--2.0-teal.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-brightgreen.svg)](app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS-Zero%20Trackers-0F766E.svg)](app/src/foss/)

## Highlights

PackStride replaces clunky spreadsheets and cloud-dependent gear planners with a **Topographic Alpine Field-Guide** native Android app built in Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Jetpack Glance.

### Free Tier (Generous, 100% Offline, Zero Ads)
- **Master Gear Locker**: Reusable equipment library supporting `g`, `oz`, `lb`, and `kg` conversions, brand/notes metadata, favorites, and **Base / Worn / Consumable** classification.
- **Category Weight Matrix**: Interactive stacked-bar Canvas chart computing **Base Weight**, **Total Pack Weight**, and **Skin-Out Weight** in real time.
- **Unlimited Trip Checklists**: Tactile tap-to-pack progress rings, quantity steppers, category/unpacked filters, and instant cold-start templates (*Weekend Carry-On*, *3-Season Overnight Hike*, *Digital Nomad Tech Kit*).
- **Offline Exports**: One-tap shareable Markdown & plain-text packing lists + full JSON backup/restore.
- **Native Android Superpowers**: Resizable **Jetpack Glance Home Widget** (*Active Trip Progress & Base Weight*) + static **App Shortcuts** (*New Trip*, *Add Gear*) + Share-In text/CSV receiver.

### Pro Field Tools (Test Locally via `Free <-> Pro Preview` Switcher in Settings)
- **Airline Carry-On & Checked Validator**: Instant pass/near-limit/overweight checks across **42+ bundled global airlines** (Lufthansa, Ryanair, Emirates, Singapore Airlines, Delta, United, ANA, Qantas, etc.) with trim candidate suggestions.
- **Shave Grams Kit A vs. Kit B Simulator**: Toggle gear upgrades to measure exact grams/oz and `%` base weight saved.
- **Multi-Person Group Gear Split**: Assign shared shelter/kitchen/safety gear across hikers and run the deterministic load auto-balancer.
- **LighterPack CSV & Visual Manifests**: Round-trip RFC 4180 LighterPack-compatible CSV import/export plus offline Visual Gear-Grid **PNG** and **PDF** trip manifests.

## Privacy & Flavor Architecture

| Aspect | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| Internet Permission | None (100% offline) | Optional (for future Play services/OAuth only) |
| Trackers & Analytics | Zero | Zero |
| Auth / Firebase SDKs | None | Strictly isolated in `src/play/` (optional Local Preview fallback) |
| Reproducible Build | `dependenciesInfo` excluded | Standard Play AAB / APK |
| Monetization State | `BuildConfig.BILLING_ENABLED = false` (`Free <-> Pro Preview` switcher) | `BuildConfig.BILLING_ENABLED = false` (`Free <-> Pro Preview` switcher) |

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
