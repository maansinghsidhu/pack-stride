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
            val qty = item.quantity.coerceAtLeast(1)
            val lineWeight = item.weightGrams.coerceAtLeast(0.0) * qty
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
            targetBaseWeightGrams = targetBaseWeightGrams,
            baseWeightDeltaFromTargetGrams = targetBaseWeightGrams?.let { baseGrams - it },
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
            val w = item.lineWeightGrams
            when (item.classification) {
                CarryClassification.BASE -> base += w
                CarryClassification.WORN -> worn += w
                CarryClassification.CONSUMABLE -> consumable += w
            }
        }
        val total = base + worn + consumable
        return CategoryWeightSlice(
            category = category,
            baseGrams = base,
            wornGrams = worn,
            consumableGrams = consumable,
            totalGrams = total,
            itemCount = group.size,
            fractionOfSkinOut = if (totalSkinOutGrams > 0.0) (total / totalSkinOutGrams).toFloat() else 0f,
            fractionOfBase = if (totalBaseGrams > 0.0) (base / totalBaseGrams).toFloat() else 0f,
        )
    }
}
