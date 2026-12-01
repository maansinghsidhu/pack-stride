package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.AirlineValidationResult
import io.appfactory.packstride.domain.model.AirlineValidationStatus
import io.appfactory.packstride.domain.model.PackWeightSummary
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.TripManifestModel
import io.appfactory.packstride.domain.model.WeightUnit

object PackingExportEngine {
    fun toMarkdown(trip: Trip, items: List<TripItem>, summary: PackWeightSummary, unit: WeightUnit): String {
        val sb = StringBuilder()
        sb.appendLine("# ${trip.name}")
        if (trip.subtitle.isNotBlank()) {
            sb.appendLine("_${trip.subtitle}_")
        }
        sb.appendLine()
        sb.appendLine("## Weight Matrix")
        sb.appendLine("- Base Weight: ${WeightUnitConverter.format(summary.baseWeightGrams, unit)}")
        sb.appendLine("- Consumables: ${WeightUnitConverter.format(summary.consumableWeightGrams, unit)}")
        sb.appendLine("- Worn Weight: ${WeightUnitConverter.format(summary.wornWeightGrams, unit)}")
        sb.appendLine("- Total Pack Weight: ${WeightUnitConverter.format(summary.totalPackWeightGrams, unit)}")
        sb.appendLine("- Skin-Out Weight: ${WeightUnitConverter.format(summary.skinOutWeightGrams, unit)}")
        sb.appendLine(
            "- Packed: ${summary.packedItemUnits}/${summary.totalItemUnits} units " +
                "(${(summary.packProgressFraction * 100).toInt()}%)",
        )
        sb.appendLine()

        items.groupBy { it.category }.forEach { (category, catItems) ->
            val catTotal = catItems.sumOf { it.lineWeightGrams }
            sb.appendLine("### ${category.displayName} (${WeightUnitConverter.format(catTotal, unit)})")
            catItems.forEach { item ->
                val check = if (item.isPacked) "x" else " "
                val qtyBadge = if (item.quantity > 1) " (x${item.quantity})" else ""
                val lineWeight = WeightUnitConverter.format(item.lineWeightGrams, unit)
                sb.appendLine(
                    "- [$check] **${item.name}**$qtyBadge — $lineWeight [${item.classification.label}]",
                )
            }
            sb.appendLine()
        }
        return sb.toString().trimEnd()
    }

    fun toPlainText(trip: Trip, items: List<TripItem>, summary: PackWeightSummary, unit: WeightUnit): String {
        val sb = StringBuilder()
        sb.appendLine("${trip.name} — PackStride Checklist")
        sb.appendLine(
            "Base: ${WeightUnitConverter.format(summary.baseWeightGrams, unit)} | " +
                "Pack: ${WeightUnitConverter.format(summary.totalPackWeightGrams, unit)} | " +
                "Skin-Out: ${WeightUnitConverter.format(summary.skinOutWeightGrams, unit)}",
        )
        sb.appendLine()
        items.groupBy { it.category }.forEach { (category, catItems) ->
            sb.appendLine("[${category.displayName}]")
            catItems.forEach { item ->
                val tag = if (item.isPacked) "[PACKED]" else "[TODO]"
                val qty = if (item.quantity > 1) " x${item.quantity}" else ""
                val wt = WeightUnitConverter.format(item.lineWeightGrams, unit)
                sb.appendLine("  $tag ${item.name}$qty ($wt, ${item.classification.label})")
            }
            sb.appendLine()
        }
        return sb.toString().trimEnd()
    }

    fun buildManifestModel(
        trip: Trip,
        items: List<TripItem>,
        summary: PackWeightSummary,
        airlineValidation: AirlineValidationResult?,
        unit: WeightUnit,
    ): TripManifestModel {
        val airlineText =
            airlineValidation?.let { res ->
                val statusStr =
                    when (res.status) {
                        AirlineValidationStatus.PASS_SAFE -> "PASS"
                        AirlineValidationStatus.NEAR_LIMIT -> "NEAR LIMIT"
                        AirlineValidationStatus.OVERWEIGHT -> "OVERWEIGHT"
                        AirlineValidationStatus.NO_LIMIT_PUBLISHED -> "NO WEIGHT CAP"
                    }
                val limitStr =
                    res.limitGrams?.let { WeightUnitConverter.format(it, unit) } ?: "Unrestricted"
                "${res.airline.airlineName} (${res.airline.iataCode}) " +
                    "${res.bagMode.label}: $statusStr / Cap $limitStr"
            }

        return TripManifestModel(
            tripName = trip.name,
            subtitle = trip.subtitle,
            baseWeightLabel = WeightUnitConverter.format(summary.baseWeightGrams, unit),
            packWeightLabel = WeightUnitConverter.format(summary.totalPackWeightGrams, unit),
            skinOutWeightLabel = WeightUnitConverter.format(summary.skinOutWeightGrams, unit),
            packedProgressLabel = "${summary.packedItemUnits}/${summary.totalItemUnits} packed",
            airlineStatusLabel = airlineText,
            categoryRows =
            summary.categorySlices.map { slice ->
                slice.category.displayName to WeightUnitConverter.format(slice.totalGrams, unit)
            },
            checklistLines =
            items.map { item ->
                val mark = if (item.isPacked) "[x]" else "[ ]"
                val qty = if (item.quantity > 1) " x${item.quantity}" else ""
                val wt = WeightUnitConverter.format(item.lineWeightGrams, unit)
                "$mark ${item.name}$qty — $wt (${item.category.shortName})"
            },
        )
    }
}
