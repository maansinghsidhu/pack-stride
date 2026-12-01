package io.appfactory.packstride.domain.model

data class CategoryWeightSlice(
    val category: GearCategory,
    val baseGrams: Double,
    val wornGrams: Double,
    val consumableGrams: Double,
    val totalGrams: Double,
    val itemCount: Int,
    val fractionOfSkinOut: Float,
    val fractionOfBase: Float,
)

data class PackWeightSummary(
    val baseWeightGrams: Double,
    val wornWeightGrams: Double,
    val consumableWeightGrams: Double,
    val totalPackWeightGrams: Double,
    val skinOutWeightGrams: Double,
    val packedWeightGrams: Double,
    val packedItemUnits: Int,
    val totalItemUnits: Int,
    val packedLineCount: Int,
    val totalLineCount: Int,
    val packProgressFraction: Float,
    val targetBaseWeightGrams: Double?,
    val baseWeightDeltaFromTargetGrams: Double?,
    val categorySlices: List<CategoryWeightSlice>,
)

data class AirlinePreset(
    val id: String,
    val airlineName: String,
    val iataCode: String,
    val region: String,
    val carryOnMaxGrams: Double,
    val personalItemMaxGrams: Double?,
    val checkedMaxGrams: Double,
    val dimensionsSummary: String,
    val notes: String,
)

enum class AirlineValidationStatus {
    PASS_SAFE,
    NEAR_LIMIT,
    OVERWEIGHT,
    NO_LIMIT_PUBLISHED,
}

data class AirlineValidationResult(
    val airline: AirlinePreset,
    val bagMode: AirlineBagMode,
    val status: AirlineValidationStatus,
    val actualBagGrams: Double,
    val limitGrams: Double?,
    val deltaGrams: Double,
    val utilizationFraction: Float,
    val suggestedTrimGrams: Double,
    val trimCandidates: List<TripItem>,
)

data class KitSwapPairDelta(val pair: KitSwapPair, val deltaGrams: Double, val savingsPercent: Double)

data class KitSwapSummary(
    val kitABaseWeightGrams: Double,
    val kitBBaseWeightGrams: Double,
    val netSavingsGrams: Double,
    val savingsPercent: Double,
    val enabledSwapCount: Int,
    val pairDeltas: List<KitSwapPairDelta>,
)

data class MemberLoadSummary(
    val member: GroupMember,
    val personalGrams: Double,
    val assignedSharedGrams: Double,
    val totalLoadGrams: Double,
    val itemCount: Int,
    val deviationFromAverageGrams: Double,
)

data class GroupSplitSummary(
    val memberLoads: List<MemberLoadSummary>,
    val unassignedSharedGrams: Double,
    val unassignedSharedItems: List<TripItem>,
    val totalAssignedGrams: Double,
    val averageMemberLoadGrams: Double,
    val maxSpreadGrams: Double,
    val balanceScorePercent: Int,
)

data class TripManifestModel(
    val tripName: String,
    val subtitle: String,
    val baseWeightLabel: String,
    val packWeightLabel: String,
    val skinOutWeightLabel: String,
    val packedProgressLabel: String,
    val airlineStatusLabel: String?,
    val categoryRows: List<Pair<String, String>>,
    val checklistLines: List<String>,
)
