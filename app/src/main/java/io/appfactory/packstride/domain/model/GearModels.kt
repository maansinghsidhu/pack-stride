package io.appfactory.packstride.domain.model

import io.appfactory.packstride.platform.AppTier
import kotlinx.serialization.Serializable

@Serializable
enum class WeightUnit(val shortLabel: String, val displayName: String, val gramsMultiplier: Double) {
    GRAMS(shortLabel = "g", displayName = "Grams", gramsMultiplier = 1.0),
    OUNCES(shortLabel = "oz", displayName = "Ounces", gramsMultiplier = 28.349523125),
    POUNDS(shortLabel = "lb", displayName = "Pounds", gramsMultiplier = 453.59237),
    KILOGRAMS(shortLabel = "kg", displayName = "Kilograms", gramsMultiplier = 1000.0),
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
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Daylight"),
    DARK("Alpine Dark"),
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
