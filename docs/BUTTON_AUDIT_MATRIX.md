# PackStride — Complete Button, Feature & Screen Audit Matrix

**App**: PackStride (`io.appfactory.packstride` FOSS / `com.packstride` Play)  
**Audit Scope**: Every screen, top-bar control, bottom-nav tab, FAB, chip, switch, dialog, menu, and native Android superpower.

---

## 1. Global Shell (`AppRoot.kt` & `MainActivity.kt`)

| Screen / Component | Control / TestTag | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Top App Bar | `topbar_tier_badge` | Displays live entitlement tier (`FREE` / `PRO` localized) from `AppRootViewModel.shellState.tier`. | Verified |
| Bottom Navigation | `nav_trips` | Navigates to Trips Checklist & Weight Matrix (`saveState`/`restoreState`). | Verified |
| Bottom Navigation | `nav_locker` | Navigates to Master Gear Locker (`saveState`/`restoreState`). | Verified |
| Bottom Navigation | `nav_toolbox` | Navigates to Pro Field Tools (`saveState`/`restoreState`). | Verified |
| Bottom Navigation | `nav_settings` | Navigates to Settings (`saveState`/`restoreState`). | Verified |
| App Shortcuts | `new_trip`, `quick_add_gear` (`shortcuts.xml`) | Launches `MainActivity` with `ACTION_NEW_TRIP` / `ACTION_QUICK_ADD_GEAR` and opens Create Trip / Quick Add Gear dialog. | Verified |
| Share Target | `ACTION_SEND` (`text/plain`) | Receives shared LighterPack CSV text, switches to Toolbox CSV tab (if Pro + active trip), and imports items. | Verified |
| Glance Home Widget | `PackStrideWidget` | Displays localized active trip title, base weight, pack total, and packed progress; tapping opens `MainActivity`. | Fixed (localized starter trip title) |

---

## 2. Trips Screen (`TripsScreen.kt` & `TripsDialogs.kt`)

| Control / TestTag | Expected Real Function | Code Status |
| :--- | :--- | :--- |
| `trip_chip_<id>` | Switches `activeTripId` in DataStore preferences, updates checklist/hero/chart/widget, clears category slice. | Verified (localized starter trip names) |
| `btn_export_trip` | Opens `ExportTripDialog` with live Markdown preview for active trip. | Verified |
| `btn_new_trip` | Opens `CreateTripDialog` (from Selector Bar or `EmptyTripsState`). | Verified |
| `btn_delete_trip` | Opens `AlertDialog` confirmation for deleting the active trip. | Verified (`testTag` added) |
| `btn_confirm_delete_trip` | Deletes active trip from Room (and its trip-scoped swaps) and selects next available trip. | Verified (`testTag` added) |
| `btn_cancel_delete_trip` | Dismisses delete trip dialog without modifying data. | Verified (`testTag` added) |
| `chart_slice_<CATEGORY>` | Toggles category filter on checklist and dims non-selected slices in `CategoryStackedBarChart`. | Verified |
| `btn_clear_category_slice` | Clears active category slice filter back to all categories. | Verified (`testTag` added) |
| `filter_chip_ALL` | Shows all checklist items for the active trip. | Verified |
| `filter_chip_UNPACKED` | Filters checklist to items where `!isPacked`. | Verified |
| `filter_chip_BASE` | Filters checklist to `CarryClassification.BASE` items. | Verified |
| `filter_chip_WORN` | Filters checklist to `CarryClassification.WORN` items. | Verified |
| `filter_chip_CONSUMABLE` | Filters checklist to `CarryClassification.CONSUMABLE` items. | Verified |
| `btn_show_all_items` | Shown when filter yields 0 items; resets category + filter to `ALL`. | Verified (`testTag` added) |
| `check_item_<id>` | Toggles `isPacked` in Room, triggers optional haptic feedback, updates progress ring & widget. | Verified |
| `qty_minus_<id>` | Decrements item quantity (min 1) in Room, recalculates line weight & summary metrics. | Verified |
| `qty_plus_<id>` | Increments item quantity in Room, recalculates line weight & summary metrics. | Verified |
| `delete_item_<id>` | Removes item from active trip checklist in Room and updates totals. | Verified (`testTag` added) |
| `btn_add_from_locker` (FAB) | Opens `AddTripItemDialog` to pick from Master Locker or Quick-Add new item. | Verified |
| `btn_use_template_<key>` | Creates new trip from starter template (`overnight-3season`, `weekend-carryon`, `digital-nomad-tech`) and activates it. | Verified |
| `input_trip_name`, `input_trip_subtitle`, `input_trip_target` | Custom trip inputs with non-blank name & positive target weight validation. | Verified |
| `btn_confirm_create_trip` | Validates and creates custom trip in Room, activates it, and closes dialog. | Verified |
| `btn_cancel_create_trip` | Dismisses `CreateTripDialog`. | Verified (`testTag` added) |
| `chip_from_locker` / `chip_quick_new_item` | Switches `AddTripItemDialog` between Locker Picker and Quick New Item form. | Verified (`testTag` added) |
| `input_picker_search`, `picker_gear_<id>` | Filters Master Locker gear and adds tapped item to active trip. | Verified (`testTag` added) |
| `input_quick_gear_name`, `input_quick_gear_weight`, unit/class/category chips, shared checkbox, `btn_confirm_quick_add` | Validates weight/name, inserts into Master Gear Locker + active trip checklist, closes dialog. | Verified |
| `btn_close_add_item` | Dismisses `AddTripItemDialog`. | Verified (`testTag` added) |
| `btn_export_markdown`, `btn_export_plain` | Launches Android share chooser with rendered Markdown or plain text checklist. | Verified (`testTag` added) |
| `btn_export_dialog_csv`, `btn_export_dialog_png`, `btn_export_dialog_pdf` | Enabled in Pro; writes CSV/PNG/PDF via `FileProvider` and launches share chooser. | Verified (`testTag` added) |
| `btn_export_done` | Dismisses `ExportTripDialog`. | Verified (`testTag` added) |

---

## 3. Master Gear Locker Screen (`GearLockerScreen.kt`)

| Control / TestTag | Expected Real Function | Code Status |
| :--- | :--- | :--- |
| `input_locker_search` | Filters master gear list live by name, brand, or notes. | Verified |
| `chip_locker_favorites` | Toggles favorites-only filter (`SavedStateHandle` persisted). | Verified (`testTag` added) |
| `chip_locker_all` | Clears category filter (`selectedCategory = null`). | Verified (`testTag` added) |
| `chip_locker_cat_<CAT>` | Filters master gear by `GearCategory`. | Verified (`testTag` added) |
| `btn_reset_locker_filters` | Shown on empty filtered state; clears search, category, and favorites filters. | Verified (`testTag` added) |
| `btn_favorite_gear_<id>` | Toggles `isFavorite` on `GearItem` in Room. | Verified (`testTag` added) |
| `btn_edit_gear_<id>` | Opens `GearEditorDialog` pre-populated with item fields for editing. | Verified (`testTag` added) |
| `btn_delete_gear_<id>` | Opens `DeleteGearConfirmDialog` for the selected gear item. | Verified (`testTag` added) |
| `btn_confirm_delete_gear` / `btn_cancel_delete_gear` | Deletes gear item from Room or cancels dialog. | Verified (`testTag` added) |
| `btn_add_to_active_trip_<id>` | Adds gear item to active trip checklist, refreshes widget, shows localized snackbar. | Fixed (localized snackbar) |
| `fab_add_gear` | Opens blank `GearEditorDialog` to add new Master Gear item. | Verified |
| `input_gear_name`, `input_gear_brand`, `input_gear_weight`, unit/class/cat chips, notes, `checkbox_gear_favorite`, `btn_save_gear`, `btn_cancel_gear` | Validates name & weight, saves/updates item in Room, shows localized snackbar. | Fixed (localized snackbar + tags) |

---

## 4. Field Toolbox Screen (`ToolboxScreen.kt` & `ToolboxSections.kt`)

| Control / TestTag | Expected Real Function | Code Status |
| :--- | :--- | :--- |
| `tool_tab_airline` | Selects Airline Carry-On & Checked Validator tab. | Verified |
| `tool_tab_swaps` | Selects Shave Grams Kit A vs. B Simulator tab. | Verified |
| `tool_tab_group` | Selects Multi-Person Group Gear Split tab. | Verified |
| `tool_tab_csv` | Selects LighterPack CSV & Printable Manifests tab. | Verified |
| `btn_unlock_pro_preview` | Shown on Free tier; navigates to `SubscriptionScreen`. | Verified |
| `bag_mode_CARRY_ON`, `bag_mode_PERSONAL_ITEM`, `bag_mode_CHECKED` | Updates active trip `bagMode` in Room and recalculates airline pass/near/overweight validation. | Verified |
| `input_airline_search` | Filters 42+ airlines by name, IATA code, or region. | Verified |
| `airline_card_<IATA>` | Binds selected airline preset to active trip and shows localized confirmation snackbar. | Fixed (localized snackbar) |
| `btn_add_swap` | Opens `AddKitSwapDialog` (`input_swap_title`, `input_swap_item_a`, `input_swap_weight_a`, `input_swap_item_b`, `input_swap_weight_b`, `btn_confirm_add_swap`). | Verified (`testTag`s added) |
| `swap_toggle_<id>` | Toggles kit swap enabled state in Room and recalculates Kit B simulated weight & net shaved grams. | Verified |
| `input_hiker_name` + `btn_add_hiker` | Adds hiker to `trip.groupMembers` in Room and shows localized snackbar. | Fixed (localized snackbar) |
| `btn_remove_hiker_<id>` | Removes hiker (when >1 member), unassigns their shared items, updates load chart. | Verified (`testTag` added) |
| `btn_auto_balance` | Distributes shared items evenly across hikers, updates balance score %, shows localized snackbar. | Fixed (localized snackbar) |
| `group_item_<id>` | Toggles item between `Personal` and `Shared` in Room. | Verified (`testTag` added) |
| `btn_load_sample_csv` | Populates `input_csv_text` with 2-row LighterPack CSV sample. | Verified |
| `btn_open_csv_file` | Launches system `OpenDocument` picker to import a `.csv` file. | Verified (`testTag` added) |
| `btn_import_csv` | Parses CSV via `LighterPackCsvCodec`, adds rows to active trip & locker, shows localized snackbar. | Fixed (localized snackbar) |
| `btn_export_csv`, `btn_export_png`, `btn_export_pdf` | Generates CSV / Visual Gear-Grid PNG / PDF Trip Manifest and opens Android share chooser. | Verified |

---

## 5. Settings, Language Picker, Subscription & Auth Screens

| Screen | Control / TestTag | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Settings | `btn_open_auth` (Play) | Opens optional `AuthScreen` (FOSS shows offline-first notice card). | Verified |
| Settings | `btn_sync_now`, `btn_restore_cloud`, `btn_logout`, `btn_delete_account` (Play signed-in) | Cloud backup sync, pull, logout confirmation, and 2-step + reauth account deletion. | Fixed (localized status messages) |
| Settings | `btn_manage_plan` | Opens `SubscriptionScreen`. | Verified |
| Settings | `btn_settings_restore_purchases` | Calls `entitlementRepository.restorePurchases()` and shows localized status snackbar. | Fixed (localized status message) |
| Settings | `unit_chip_<UNIT>`, `secondary_unit_chip_<UNIT>` | Persists primary and secondary weight units in DataStore & refreshes Glance widget. | Verified (`testTag`s added) |
| Settings | `target_weight_chip_<GRAMS>` | Persists default target base weight (3.5 / 4.5 / 6.0 / 8.0 kg) in DataStore. | Verified (`testTag`s added) |
| Settings | `theme_chip_SYSTEM`, `theme_chip_LIGHT`, `theme_chip_DARK` | Persists theme mode and updates `PackStrideTheme`. | Verified |
| Settings | `switch_dynamic_color`, `switch_haptics` | Persists Material You dynamic color and check-off haptic feedback toggles. | Verified |
| Settings | `card_language_picker` | Opens `LanguagePickerDialog` with `lang_option_<tag>` for System Default + all 13 locales. | Verified (`testTag`s added) |
| Settings | `btn_export_backup` | Exports JSON snapshot via `FileProvider` share chooser. | Verified |
| Settings | `btn_restore_backup` | Opens `RestoreBackupDialog` (`btn_pick_json_file`, `input_restore_json`, `btn_confirm_restore_json`). | Fixed (localized status + tags) |
| Settings | `btn_clear_cache` -> `btn_confirm_clear_cache` | Clears temporary export cache files and shows localized count snackbar. | Verified |
| Settings | `btn_privacy_policy`, `btn_terms_of_service`, `btn_open_licenses` | Opens scrollable `LegalDocumentDialog` (`btn_close_legal`). | Verified (`testTag` added) |
| Settings | `btn_rate_app`, `btn_share_app`, `btn_send_feedback` | Launches store rating / share chooser / mailto feedback with localized snackbar fallbacks. | Verified |
| Settings | `section_developer_preview`, `switch_pro_preview` | Expands Developer Preview and toggles runtime Free ↔ Pro tier (`EntitlementRepository`). | Verified |
| Subscription | `btn_subscription_back` | Pops back to previous screen. | Verified |
| Subscription | `plan_card_MONTHLY`, `plan_card_YEARLY`, `plan_card_LIFETIME` | Selects billing plan option. | Verified |
| Subscription | `btn_activate_pro_plan` | Switches Free ↔ Pro preview and shows localized confirmation snackbar. | Verified |
| Subscription | `btn_restore_purchases`, `btn_manage_subscription`, `btn_sub_terms`, `btn_sub_privacy` | Restores purchases, opens Play subscriptions (with fallback snackbar), or opens legal dialogs. | Verified |
| Auth | `btn_auth_back`, `auth_mode_signin`, `auth_mode_signup`, `btn_auth_google`, `btn_toggle_password`, `btn_forgot_password`, `btn_auth_submit`, `btn_auth_continue_offline` | Full Google Credential Manager / Email+Password / Password Reset / Offline bypass flow (or FOSS offline-only notice). | Fixed (localized errors & statuses) |
