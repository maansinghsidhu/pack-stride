# PackStride — Deep QA Button, Visual & 13-Language Audit Report

**App**: PackStride (`io.appfactory.packstride` FOSS / `com.packstride` Play)  
**Repository**: https://github.com/maansinghsidhu/pack-stride  
**Pull Request**: [#7 (`feat/deep-qa-button-i18n-audit`)](https://github.com/maansinghsidhu/pack-stride/pull/7)  
**Verified Green CI Run**: [Run `47658361738`](https://github.com/maansinghsidhu/pack-stride/actions/runs/47658361738) (100% Green — Stage 1 & Stage 2)  
**Target Locales Verified**: `en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar` (All 13 locales)

---

## 1. Verification Summary

| Gate / Pipeline Stage | Result | Evidence |
| :--- | :--- | :--- |
| Static Analysis & Formatting (`spotlessCheck`, `detekt`) | **Passed** | Zero Detekt weighted issues, 100% ktlint compliance |
| Dual-Flavor Kotlin Compilation (`compileFossDebugKotlin`, `compilePlayDebugKotlin`) | **Passed** | Both flavors compile cleanly against JDK 17 / API 35 |
| Unit & Robolectric Tests (`testFossDebugUnitTest`, `testPlayDebugUnitTest`) | **Passed** | Full JVM + Robolectric suite including localized `UiText` resolution & UI flows |
| Android Lint (`lintFossDebug`) | **Passed** | `abortOnError = true`, isolated sequential invocation |
| 13-Language Resource Validator (`validate_i18n.py`) | **Passed** | 100% string key parity, zero untranslated English leftovers, valid format specifiers |
| Dual-Flavor R8 Release APKs (`assembleFossRelease`, `assemblePlayRelease`) | **Passed** | Both R8 minified/obfuscated release APKs built cleanly |
| FOSS Binary Purity Check (`aapt2` + DEX inspection) | **Passed** | Zero `android.permission.INTERNET`, zero GMS/Firebase/Play/Credential SDKs in `foss` DEX |
| KVM API 33 Emulator Maestro E2E (`4/4` Flows) | **Passed (`350.73s`)** | 43 button screenshots captured & visually inspected (`buttons_contact_sheet.png`) |
| 13-Locale Real Emulator Visual & Logcat Crash Sweep | **Passed (`0` crashes)** | 26 screenshots (`<locale>_01_home.png` + `_02_settings.png`), zero `FATAL EXCEPTION` |

---

## 2. E2E Button & Flow Verification (43 Emulator Screenshots)

All 4 Maestro E2E flows ran on a hardware-accelerated KVM API 33 emulator against the compiled `app-foss-debug.apk` (`maestro-report.xml`: `tests="4" failures="0"`).

### Flow 1 — `launch-and-create-trip.yaml` (`103.06s`, `SUCCESS`)

| # | Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
| :---: | :--- | :--- | :--- |
| 01 | `01_trips_home.png` | Cold launch (`nav_trips`) | Active trip `"3-Season Overnight Hike"` (`3520 g` Base, `5030 g` Pack, `5960 g` Skin-Out, `38% 7/18` donut). |
| 02 | `02_trips_switch_trip.png` | `trip_chip_2` | Switched active trip to `"Weekend Carry-On"` (`2832 g` Base, `2817 g` Pack, `3747 g` Skin-Out). |
| 03 | `03_trips_chart_slice.png` | `chart_slice_CLOTHING` -> `btn_clear_category_slice` | Sliced checklist & matrix to Clothing (`1360 g`), then cleared back to all categories. |
| 04 | `04_trips_filter_unpacked.png` | `filter_chip_UNPACKED` | Filtered checklist to unpacked items only (starting at `100g Isobutane Fuel Canister`, `210 g`). |
| 05 | `05_trips_toggle_packed.png` | `check_item_<fuel>`, `filter_chip_ALL` | Toggled packed checkmark (`40%`), verified all items displayed when switching back to `ALL`. |
| 06 | `06_trips_qty_plus.png` | `qty_plus_8` | Incremented `Trail Rations (Daily Bag)` quantity from `1` to `2` (`780 g` item weight updated in totals). |
| 07 | `07_trips_qty_minus.png` | `qty_minus_8` | Decremented `Trail Rations` quantity from `2` back to `1`; metrics restored cleanly. |
| 08 | `08_trips_quick_add_item.png` | `btn_add_from_locker` -> `chip_quick_new_item` -> `btn_confirm_quick_add` | Created `"Ti Spoon"` (`14 g`) in Master Locker + active trip; visible in checklist. |
| 09 | `09_trips_export_dialog.png` | `btn_export_trip` -> `btn_export_done` | Opened `Export 3-Season Overnight Hike` dialog with live Markdown preview, enabled Free buttons & gated Pro buttons. |
| 10 | `10_trips_template_created.png` | `btn_new_trip` -> `btn_use_template_digital_nomad` | Created `"Digital Nomad Tech Kit"` (`3884 g` Base, `4049 g` Pack) and switched to it. |
| 11 | `11_trips_trip_deleted.png` | `btn_delete_trip` -> `btn_confirm_delete_trip` | Confirmed deletion dialog; removed `"Digital Nomad Tech Kit"` and returned cleanly to `"3-Season Overnight Hike"`. |

### Flow 2 — `gear-locker-and-weight-chart.yaml` (`73.21s`, `SUCCESS`)

| # | Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
| :---: | :--- | :--- | :--- |
| 12 | `12_locker_home.png` | `nav_locker` | Opened Master Gear Locker showing starter gear items (`NB10000`, `35L Carry-On Pack`, `Kakwa 40`). |
| 13 | `13_locker_favorites.png` | `chip_locker_favorites` | Filtered locker list to favorited items (`5` items). |
| 14 | `14_locker_category_filter.png` | `chip_locker_cat_SHELTER` -> `chip_locker_all` | Filtered to Shelter category (`X-Mid 1 Ultralight Shelter`), then restored full list. |
| 15 | `15_locker_gear_added.png` | `fab_add_gear` -> form inputs -> `btn_save_gear` | Added `"Titanium Trowel"` (`18 g`, Brand `Deuce`); snackbar `"Saved 'Titanium Trowel' to Master Locker"`. |
| 16 | `16_locker_search.png` | `input_locker_search` (`"Trowel"` + empty `"zzzz"` -> `btn_reset_locker_filters`) | Filtered to matching Trowel items; also verified empty-state filter reset button restores list. |
| 17 | `17_locker_added_to_trip.png` | `btn_add_to_active_trip_<id>` | Added `"Titanium Trowel"` directly to `"3-Season Overnight Hike"` with confirmation snackbar. |
| 18 | `18_locker_edit_dialog.png` | `btn_edit_gear_<id>` -> `checkbox_gear_favorite` -> `btn_save_gear` | Pre-populated `Edit Gear` dialog with `"Titanium Trowel"`, toggled `Pin to Favorites`, saved update. |
| 19 | `19_locker_deleted.png` | `btn_delete_gear_<id>` -> `btn_confirm_delete_gear` | Confirmed deletion; `"Titanium Trowel"` removed from Master Gear Locker & Room DB. |

### Flow 3 — `pro-preview-and-airline-validator.yaml` (`95.67s`, `SUCCESS`)

| # | Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
| :---: | :--- | :--- | :--- |
| 20 | `20_toolbox_pro_gate_free.png` | `nav_toolbox` | Displayed Pro Paywall Gate (`Unlock PackStride Pro`) and Live Trip Preview while on `FREE` tier. |
| 21 | `21_subscription_lifetime_selected.png` | `btn_unlock_pro_preview` -> `plan_card_LIFETIME` | Opened Subscription screen and highlighted `Lifetime Basecamp ($39.99)` card. |
| 22 | `22_subscription_pro_active.png` | `btn_activate_pro_plan` -> `btn_restore_purchases` -> `btn_subscription_back` | Switched to `PackStride Pro` (`ACTIVE` badge, snackbar `"PackStride Pro unlocked in preview mode"`). |
| 23 | `23_toolbox_airline_checked.png` | `bag_mode_CHECKED` | Unlocked Airline Validator (`PRO` badge); updated allowance limit to `23000 g` (`Lufthansa (LH)` PASS). |
| 24 | `24_toolbox_airline_sq.png` | `input_airline_search` (`"Singapore"`) -> `airline_card_SQ` | Bound validator to `Singapore Airlines (SQ)` (`7000 g` Carry-On PASS) with snackbar confirmation. |
| 25 | `25_toolbox_kit_swaps.png` | `tool_tab_swaps` | Opened `Kit A vs. Kit B Shave Simulator` (`Kit A 3520 g` vs `Kit B 2352 g`, `-1168 g`). |
| 26 | `26_toolbox_swap_toggled.png` | `swap_toggle_1` | Toggled first swap OFF; recalculated `Kit B 3027 g`, savings `-493 g` / `14%`. |
| 27 | `27_toolbox_custom_swap_added.png` | `btn_add_swap` -> custom swap form -> `btn_confirm_add_swap` | Added `"Pad Swap"` (`500 g -> 250 g`, `-250 g`); net savings updated to `-743 g` with snackbar `"Added swap 'Pad Swap'"`. |
| 28 | `28_toolbox_hiker_added.png` | `tool_tab_group` -> `input_hiker_name` (`"Alex"`) -> `btn_add_hiker` | Added hiker `"Alex"` card (`0 g`) alongside `"Me"` (`3625 g`) with snackbar `"Added Alex to group split"`. |
| 29 | `29_toolbox_group_balanced.png` | `btn_auto_balance` | Balanced shared gear: `Unassigned shared: 0 g`, `Alex: 1405 g` (`X-Mid 1` assigned), score `56%`, snackbar `"Auto-balanced shared gear across 2 hikers"`. |
| 30 | `30_toolbox_csv_sample_loaded.png` | `tool_tab_csv` -> `btn_load_sample_csv` | Populated 2-row LighterPack CSV sample (`Carbon Trekking Poles`, `Titanium Spork`). |
| 31 | `31_toolbox_csv_imported.png` | `btn_import_csv` | Parsed and imported 2 items into `"3-Season Overnight Hike"` with snackbar confirmation. |

### Flow 4 — `settings-and-subscription.yaml` (`78.76s`, `SUCCESS`)

| # | Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
| :---: | :--- | :--- | :--- |
| 32 | `32_settings_home.png` | `nav_settings` | Opened `Settings` showing `Offline-First FOSS Edition`, `PackStride Free`, preferences, and legal links. |
| 33 | `33_settings_subscription_plans.png` | `btn_manage_plan` -> `btn_subscription_back` | Opened `Subscription & Plan` from Settings and navigated back cleanly without status leakage. |
| 34 | `34_settings_prefs_dark_oz.png` | `unit_chip_OZ`, `secondary_unit_chip_LB`, `target_weight_chip_6000`, `theme_chip_DARK` | Switched UI immediately to **Alpine Dark**, primary `oz`, secondary `lb`, and `6.0 kg` target base weight. |
| 35 | `35_settings_switches.png` | `theme_chip_LIGHT`, `switch_dynamic_color`, `switch_haptics` | Switched back to **Daylight**, toggled Material You dynamic color and check-off haptic feedback. |
| 36 | `36_settings_language_dialog.png` | `card_language_picker` -> `btn_cancel_language` | Opened `Select App Language` modal displaying `System Default` + all 13 target locales in native scripts. |
| 37 | `37_settings_restore_dialog.png` | `btn_restore_backup` -> `btn_cancel_restore` | Opened `Restore JSON Backup` modal with `Pick json backup file` and raw JSON paste input. |
| 38 | `38_settings_cache_cleared.png` | `btn_clear_cache` -> `btn_confirm_clear_cache` | Cleared export cache cleanly with snackbar `"Cleared 0 cached export files."`. |
| 39 | `39_settings_privacy_dialog.png` | `btn_privacy_policy` -> `btn_close_legal` | Rendered offline privacy guarantee dialog cleanly inside edge-to-edge margins. |
| 40 | `40_settings_terms_dialog.png` | `btn_terms_of_service` -> `btn_close_legal` | Rendered Apache 2.0 Terms of Service & airline advisory dialog cleanly. |
| 41 | `41_settings_licenses_dialog.png` | `btn_open_licenses` -> `btn_close_legal` | Rendered FOSS Open-Source Licenses dialog cleanly (`Zero proprietary libraries`). |
| 42 | `42_settings_dev_pro_on.png` | `section_developer_preview` -> `switch_pro_preview` (`ON`) | Expanded Developer Preview section and activated `PRO` runtime preview badge. |
| 43 | `43_settings_dev_pro_off.png` | `switch_pro_preview` (`OFF`) | Disabled runtime Pro preview and restored `FREE` badge cleanly. |

---

## 3. All 13 Locales Visual & Crash Sweep (`26` Emulator Screenshots)

Every locale below was applied at runtime via `adb shell cmd locale set-app-locales io.appfactory.packstride --locales <LOCALE>`, relaunched cleanly, checked via `adb logcat` for `FATAL EXCEPTION`, and visually inspected in full resolution across both Home (`_01_home.png`) and Settings (`_02_settings.png`).

| Locale | Home Screenshot | Settings Screenshot | Layout / Overflow / RTL / Script Verdict | Logcat Crash |
| :--- | :--- | :--- | :--- | :--- |
| `en` | `en_01_home.png` | `en_02_settings.png` | Crisp Alpine cream palette, balanced metric cards & chip spacing | None |
| `es` | `es_01_home.png` | `es_02_settings.png` | `"Ruta de 1 noche (3 estaciones)"`, `"Gestionar plan y precios"` / `"Restaurar"` fit with zero clipping | None |
| `pt-BR` | `pt-BR_01_home.png` | `pt-BR_02_settings.png` | `"Trilha de 1 noite (3 estações)"`, `"Gerenciar plano e preços"` clean, zero English leftovers | None |
| `fr` | `fr_01_home.png` | `fr_02_settings.png` | `"Bivouac 1 nuit (3 saisons)"`, `"Gérer l'offre et les tarifs"` centered & unclipped | None |
| `de` | `de_01_home.png` | `de_02_settings.png` | `"3-Jahreszeiten-Übernachtung"` wraps cleanly; long CTA `"Tarif & Preise verwalten"` wraps neatly across 2 centered lines | None |
| `it` | `it_01_home.png` | `it_02_settings.png` | `"Escursione 1 notte (3 stagioni)"`, `"Gestisci piano e prezzi"` & `"Ripristina"` balanced | None |
| `ja` | `ja_01_home.png` | `ja_02_settings.png` | Native Japanese brand `"パックストライド"` and kanji/kana labels sharp and readable | None |
| `ko` | `ko_01_home.png` | `ko_02_settings.png` | Hangul `"팩스트라이드"`, compact metric cards and Settings chips evenly aligned | None |
| `zh-CN` | `zh-CN_01_home.png` | `zh-CN_02_settings.png` | Simplified Chinese `"轻装行囊"` renders cleanly with zero font fallback artifacts | None |
| `hi` | `hi_01_home.png` | `hi_02_settings.png` | Devanagari `"पैकस्ट्राइड"` and matras render cleanly without vertical clipping | None |
| `id` | `id_01_home.png` | `id_02_settings.png` | Indonesian `"Pendakian 1 Malam (3 Musim)"` and Settings controls aligned cleanly | None |
| `tr` | `tr_01_home.png` | `tr_02_settings.png` | Long CTA `"Plan & Fiyatlandırmayı Yönet"` wraps cleanly to 2 lines next to `"Geri Yükle"` | None |
| `ar` | `ar_01_home.png` | `ar_02_settings.png` | **Full RTL mirroring verified**: header (`PRO` left / title right), trip chips, hero donut ring, category stacked bar, bottom nav bar, and Settings chips all mirrored properly with clean Arabic ligatures | None |

> **Note**: Starter gear catalog items (`X-Mid 1 Ultralight Shelter`, `Enigma 20F Down Quilt`, `NeoAir XLite NXT Pad`) are intentionally proper brand/product names rather than UI chrome; all UI labels, categories (`Shelter`/`Sleep`/`Base`), trip templates, status snackbars, and dialog controls are 100% localized across all 13 locales.

---

## 4. Bugs & Defects Discovered and Fixed During Audit

1. **Hardcoded English strings in ViewModels & UI helpers (`UiText` Migration)**
   - **Root Cause**: Status snackbars and auth validation messages in `GearLockerViewModel`, `ToolboxViewModel`, `SettingsViewModel`, `AuthViewModel`, `SettingsExternalActions`, and `SubscriptionScreen` used hardcoded English strings.
   - **Fix**: Introduced `UiText` (`ui/common/UiText.kt`), added 30 localized `status_*` and `auth_*` keys across all 13 `values*/strings.xml` files, and migrated all ViewModel/UI banners + updated `SettingsAndAuthViewModelTest`.
2. **Unlocalized Starter Trip Titles, Subtitles & Default Group Member `"Me"`**
   - **Root Cause**: Room pre-populated English starter trip titles/subtitles and `ToolboxSections` showed raw `"Me"` instead of localized strings.
   - **Fix**: Added resource mapping helpers in `TripsDialogs.kt` (`localizedTripTitle` / `localizedTripSubtitle`), `PackStrideWidget.kt`, and localized `member_self_name` in `ToolboxSections.kt`.
3. **Rapid Back-to-Back Snackbar Wipe & Cross-Screen Status Leak (`StatusSnackbarEffect`)**
   - **Root Cause**: All 5 screens used `LaunchedEffect(state.statusMessage) { try { showSnackbar(...) } finally { clearStatus() } }`. When a second action (`btn_auto_balance`) updated `statusMessage` within 4s of `"Added Alex to group split"`, the cancelled coroutine's `finally` block ran `ClearStatus` and erased the newer snackbar before it rendered. Additionally, navigating back from `SubscriptionScreen` re-triggered Settings' snackbar.
   - **Fix**: Created reusable `StatusSnackbarEffect` (`ui/common/StatusSnackbarEffect.kt`) that calls `currentSnackbarData?.dismiss()`, invokes `onClearStatus()` only after `showSnackbar` finishes cleanly, and registers `DisposableEffect.onDispose` cleanup on screen exit.
4. **Long-Locale Button Overflow on Side-by-Side CTAs (`de`, `tr`, `fr`, `pt-BR`)**
   - **Root Cause**: Side-by-side action buttons with single-line ellipsis truncated or crowded translated labels.
   - **Fix**: Updated `SettingsScreen`, `SubscriptionScreen`, `ToolboxSections`, and `TripsDialogs` buttons/metric labels to allow `maxLines = 2` with `TextAlign.Center`.
5. **CI Reliability & KVM Test Infrastructure Fixes**
   - Isolated `lintFossDebug` sequentially in `.github/workflows/ci.yml` with `--no-daemon --no-parallel --no-configuration-cache` to prevent K2 FIR UAST `ArrayIndexOutOfBoundsException`.
   - Added automatic `System UI isn't responding` ANR dialog dismissal (`dismiss_system_dialogs`), RTL-agnostic `uiautomator` `nav_settings` lookup, `-memory 3072` emulator RAM, and `testTagsAsResourceId` semantics across dialogs so Maestro & 13-locale verification runs deterministically on KVM CI.
