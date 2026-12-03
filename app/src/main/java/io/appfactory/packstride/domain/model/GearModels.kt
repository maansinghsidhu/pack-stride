package io.appfactory.packstride.domain.model

import androidx.annotation.StringRes
import io.appfactory.packstride.R
import io.appfactory.packstride.platform.AppTier
import kotlinx.serialization.Serializable

@Serializable
enum class WeightUnit(val shortLabel: String, val displayName: String, val gramsMultiplier: Double) {
    GRAMS(shortLabel = "g", displayName = "Grams", gramsMultiplier = 1.0),
    OUNCES(shortLabel = "oz", displayName = "Ounces", gramsMultiplier = 28.349523125),
    POUNDS(shortLabel = "lb", displayName = "Pounds", gramsMultiplier = 453.59237),
    KILOGRAMS(shortLabel = "kg", displayName = "Kilograms", gramsMultiplier = 1000.0),
    ;

    @get:StringRes
    val shortLabelRes: Int
        get() =
            when (this) {
                GRAMS -> R.string.unit_grams_short
                OUNCES -> R.string.unit_ounces_short
                POUNDS -> R.string.unit_pounds_short
                KILOGRAMS -> R.string.unit_kilograms_short
            }

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                GRAMS -> R.string.unit_grams_name
                OUNCES -> R.string.unit_ounces_name
                POUNDS -> R.string.unit_pounds_name
                KILOGRAMS -> R.string.unit_kilograms_name
            }
}

@Serializable
enum class CarryClassification(
    val label: String,
    val countsTowardBaseWeight: Boolean,
    val countsTowardPackWeight: Boolean,
) {
    BASE(label = "Base", countsTowardBaseWeight = true, countsTowardPackWeight = true),
    WORN(label = "Worn", countsTowardBaseWeight = false, countsTowardPackWeight = false),
    CONSUMABLE(label = "Consumable", countsTowardBaseWeight = false, countsTowardPackWeight = true),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                BASE -> R.string.class_base
                WORN -> R.string.class_worn
                CONSUMABLE -> R.string.class_consumable
            }
}

@Serializable
enum class GearCategory(val displayName: String, val shortName: String, val colorTokenIndex: Int) {
    SHELTER(displayName = "Shelter & Tarps", shortName = "Shelter", colorTokenIndex = 0),
    SLEEP_SYSTEM(displayName = "Sleep System", shortName = "Sleep", colorTokenIndex = 1),
    PACKS_BAGS(displayName = "Packs & Pouches", shortName = "Packs", colorTokenIndex = 2),
    COOKING_WATER(displayName = "Kitchen & Water", shortName = "Kitchen", colorTokenIndex = 3),
    CLOTHING(displayName = "Apparel & Layers", shortName = "Clothing", colorTokenIndex = 4),
    ELECTRONICS(displayName = "Tech & Power", shortName = "Tech", colorTokenIndex = 5),
    HYGIENE_FIRST_AID(displayName = "Hygiene & First Aid", shortName = "Hygiene", colorTokenIndex = 6),
    NAVIGATION_SAFETY(displayName = "Navigation & Safety", shortName = "Safety", colorTokenIndex = 7),
    MISC(displayName = "Misc & Essentials", shortName = "Misc", colorTokenIndex = 8),
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                SHELTER -> R.string.cat_shelter_name
                SLEEP_SYSTEM -> R.string.cat_sleep_name
                PACKS_BAGS -> R.string.cat_packs_name
                COOKING_WATER -> R.string.cat_cooking_name
                CLOTHING -> R.string.cat_clothing_name
                ELECTRONICS -> R.string.cat_electronics_name
                HYGIENE_FIRST_AID -> R.string.cat_hygiene_name
                NAVIGATION_SAFETY -> R.string.cat_safety_name
                MISC -> R.string.cat_misc_name
            }

    @get:StringRes
    val shortNameRes: Int
        get() =
            when (this) {
                SHELTER -> R.string.cat_shelter_short
                SLEEP_SYSTEM -> R.string.cat_sleep_short
                PACKS_BAGS -> R.string.cat_packs_short
                COOKING_WATER -> R.string.cat_cooking_short
                CLOTHING -> R.string.cat_clothing_short
                ELECTRONICS -> R.string.cat_electronics_short
                HYGIENE_FIRST_AID -> R.string.cat_hygiene_short
                NAVIGATION_SAFETY -> R.string.cat_safety_short
                MISC -> R.string.cat_misc_short
            }
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Daylight"),
    DARK("Alpine Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

enum class ProFeature(val title: String, val subtitle: String) {
    AIRLINE_VALIDATOR(
        title = "Airline Carry-On & Checked Validator",
        subtitle = "Instant pass/overweight alerts across 42+ global airline kg/lb limits",
    ),
    KIT_SWAP_SIMULATOR(
        title = "Shave Grams Kit A vs. B Simulator",
        subtitle = "Compare ultralight gear swaps and track exact net grams & oz saved",
    ),
    GROUP_GEAR_SPLIT(
        title = "Multi-Person Group Gear Split",
        subtitle = "Assign & auto-balance shared tents, stoves, and medical kits across hikers",
    ),
    LIGHTERPACK_CSV(
        title = "LighterPack CSV Import & Export",
        subtitle = "Round-trip RFC 4180 CSV compatible with LighterPack gear lists",
    ),
    VISUAL_MANIFEST_EXPORT(
        title = "Visual Gear-Grid PNG & PDF Manifest",
        subtitle = "Generate printable pack manifests and visual gear-grid cards offline",
    ),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                AIRLINE_VALIDATOR -> R.string.pro_airline_title
                KIT_SWAP_SIMULATOR -> R.string.pro_swaps_title
                GROUP_GEAR_SPLIT -> R.string.pro_group_title
                LIGHTERPACK_CSV -> R.string.pro_csv_title
                VISUAL_MANIFEST_EXPORT -> R.string.pro_manifest_title
            }

    @get:StringRes
    val subtitleRes: Int
        get() =
            when (this) {
                AIRLINE_VALIDATOR -> R.string.pro_airline_subtitle
                KIT_SWAP_SIMULATOR -> R.string.pro_swaps_subtitle
                GROUP_GEAR_SPLIT -> R.string.pro_group_subtitle
                LIGHTERPACK_CSV -> R.string.pro_csv_subtitle
                VISUAL_MANIFEST_EXPORT -> R.string.pro_manifest_subtitle
            }
}

object EntitlementGate {
    fun isUnlocked(tier: AppTier, @Suppress("UNUSED_PARAMETER") feature: ProFeature): Boolean = tier == AppTier.PRO
}

@Serializable
data class GearItem(
    val id: Long = 0L,
    val name: String,
    val brand: String = "",
    val category: GearCategory = GearCategory.MISC,
    val weightGrams: Double,
    val classification: CarryClassification = CarryClassification.BASE,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val templateSlug: String? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)
