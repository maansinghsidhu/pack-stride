package io.appfactory.packstride.domain.model

import androidx.annotation.StringRes
import io.appfactory.packstride.R
import kotlinx.serialization.Serializable

@Serializable
enum class AirlineBagMode(val label: String) {
    CARRY_ON("Carry-On"),
    PERSONAL_ITEM("Personal Item"),
    CHECKED("Checked Bag"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                CARRY_ON -> R.string.bag_mode_carry_on
                PERSONAL_ITEM -> R.string.bag_mode_personal_item
                CHECKED -> R.string.bag_mode_checked
            }
}

@Serializable
data class GroupMember(val id: String, val name: String)

@Serializable
data class Trip(
    val id: Long = 0L,
    val name: String,
    val subtitle: String = "",
    val templateKey: String? = null,
    val targetBaseWeightGrams: Double? = 4536.0,
    val airlinePresetId: String? = "lh-eu",
    val bagMode: AirlineBagMode = AirlineBagMode.CARRY_ON,
    val groupMembers: List<GroupMember> = listOf(GroupMember(id = "self", name = "Me")),
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class TripItem(
    val id: Long = 0L,
    val tripId: Long,
    val gearItemId: Long? = null,
    val name: String,
    val brand: String = "",
    val category: GearCategory = GearCategory.MISC,
    val weightGrams: Double,
    val classification: CarryClassification = CarryClassification.BASE,
    val quantity: Int = 1,
    val isPacked: Boolean = false,
    val isShared: Boolean = false,
    val assignedMemberId: String? = null,
    val notes: String = "",
    val sortOrder: Int = 0,
) {
    val lineWeightGrams: Double
        get() {
            val safeWeight = if (weightGrams.isFinite()) weightGrams.coerceAtLeast(0.0) else 0.0
            return safeWeight * quantity.coerceAtLeast(1)
        }
}

@Serializable
data class KitSwapPair(
    val id: Long = 0L,
    val tripId: Long? = null,
    val name: String,
    val category: GearCategory = GearCategory.MISC,
    val kitAName: String,
    val kitAGrams: Double,
    val kitBName: String,
    val kitBGrams: Double,
    val quantity: Int = 1,
    val isEnabled: Boolean = true,
)

data class StarterTemplateItem(
    val gearSlug: String,
    val name: String,
    val brand: String,
    val category: GearCategory,
    val weightGrams: Double,
    val classification: CarryClassification,
    val quantity: Int = 1,
    val notes: String = "",
    val isShared: Boolean = false,
)

data class StarterTemplate(
    val key: String,
    val name: String,
    val subtitle: String,
    val targetBaseWeightGrams: Double,
    val defaultAirlinePresetId: String,
    val defaultBagMode: AirlineBagMode,
    val items: List<StarterTemplateItem>,
) {
    @get:StringRes
    val nameRes: Int?
        get() =
            when (key) {
                "overnight-3season" -> R.string.template_overnight_name
                "weekend-carryon" -> R.string.template_weekend_name
                "digital-nomad-tech" -> R.string.template_nomad_name
                else -> null
            }

    @get:StringRes
    val subtitleRes: Int?
        get() =
            when (key) {
                "overnight-3season" -> R.string.template_overnight_subtitle
                "weekend-carryon" -> R.string.template_weekend_subtitle
                "digital-nomad-tech" -> R.string.template_nomad_subtitle
                else -> null
            }
}
