package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.CategoryWeightSlice
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.PackWeightSummary
import io.appfactory.packstride.domain.model.TripItem

object WeightMatrixEngine {
    fun summarize(items: List<TripItem>, targetBaseWeightGrams: Double? = null): PackWeightSummary {
        var baseGrams = 0.0
        var wornGrams = 0.0
        var consumableGrams = 0.0
        var packedGrams = 0.0
        var packedUnits = 0
        var totalUnits = 0
        var packedLines = 0

        items.forEach { item ->
            val qty = item.quantity.coerceIn(1, LighterPackCsvCodec.MAX_ITEM_QUANTITY)
            val rawLine = item.lineWeightGrams
            val lineWeight = if (rawLine.isFinite()) rawLine.coerceAtLeast(0.0) else 0.0
            when (item.classification) {
                CarryClassification.BASE -> baseGrams += lineWeight
                CarryClassification.WORN -> wornGrams += lineWeight
                CarryClassification.CONSUMABLE -> consumableGrams += lineWeight
            }
            totalUnits += qty
            if (item.isPacked) {
                packedGrams += lineWeight
                packedUnits += qty
                packedLines += 1
            }
        }

        val totalPackGrams = baseGrams + consumableGrams
        val skinOutGrams = baseGrams + wornGrams + consumableGrams
        val progress = if (totalUnits == 0) 0f else (packedUnits.toFloat() / totalUnits).coerceIn(0f, 1f)
        val safeTarget = targetBaseWeightGrams?.takeIf { it.isFinite() && it > 0.0 }
        val slices = buildCategorySlices(items, baseGrams, skinOutGrams)

        return PackWeightSummary(
            baseWeightGrams = baseGrams,
            wornWeightGrams = wornGrams,
            consumableWeightGrams = consumableGrams,
            totalPackWeightGrams = totalPackGrams,
            skinOutWeightGrams = skinOutGrams,
            packedWeightGrams = packedGrams,
            packedItemUnits = packedUnits,
            totalItemUnits = totalUnits,
            packedLineCount = packedLines,
            totalLineCount = items.size,
            packProgressFraction = progress,
            targetBaseWeightGrams = safeTarget,
            baseWeightDeltaFromTargetGrams = safeTarget?.let { baseGrams - it },
            categorySlices = slices,
        )
    }

    private fun buildCategorySlices(
        items: List<TripItem>,
        totalBaseGrams: Double,
        totalSkinOutGrams: Double,
    ): List<CategoryWeightSlice> = items
        .groupBy { it.category }
        .map { (category, group) ->
            sliceForCategory(category, group, totalBaseGrams, totalSkinOutGrams)
        }
        .sortedByDescending { it.totalGrams }

    private fun sliceForCategory(
        category: GearCategory,
        group: List<TripItem>,
        totalBaseGrams: Double,
        totalSkinOutGrams: Double,
    ): CategoryWeightSlice {
        var base = 0.0
        var worn = 0.0
        var consumable = 0.0
        group.forEach { item ->
            val rawW = item.lineWeightGrams
            val w = if (rawW.isFinite()) rawW.coerceAtLeast(0.0) else 0.0
            when (item.classification) {
                CarryClassification.BASE -> base += w
                CarryClassification.WORN -> worn += w
                CarryClassification.CONSUMABLE -> consumable += w
            }
        }
        val total = base + worn + consumable
        val skinOutFraction =
            if (totalSkinOutGrams > 0.0 && totalSkinOutGrams.isFinite()) {
                (total / totalSkinOutGrams).toFloat().takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
            } else {
                0f
            }
        val baseFraction =
            if (totalBaseGrams > 0.0 && totalBaseGrams.isFinite()) {
                (base / totalBaseGrams).toFloat().takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
            } else {
                0f
            }
        return CategoryWeightSlice(
            category = category,
            baseGrams = base,
            wornGrams = worn,
            consumableGrams = consumable,
            totalGrams = total,
            itemCount = group.size,
            fractionOfSkinOut = skinOutFraction,
            fractionOfBase = baseFraction,
        )
    }
}
