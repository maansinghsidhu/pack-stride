package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object WeightUnitConverter {
    const val MAX_WEIGHT_GRAMS: Double = 1_000_000.0
    private const val MAX_DISPLAY_VALUE: Double = 1_000_000_000.0

    fun toGrams(value: Double, unit: WeightUnit): Double {
        if (!value.isFinite() || value <= 0.0) return 0.0
        val grams = value * unit.gramsMultiplier
        return if (grams.isFinite()) grams.coerceAtMost(MAX_WEIGHT_GRAMS) else MAX_WEIGHT_GRAMS
    }

    fun fromGrams(grams: Double, unit: WeightUnit): Double {
        if (!grams.isFinite()) return 0.0
        val converted = grams / unit.gramsMultiplier
        return if (converted.isFinite()) converted else 0.0
    }

    fun format(grams: Double, unit: WeightUnit, includeUnit: Boolean = true): String {
        val converted = fromGrams(grams, unit)
        val numberStr = formatNumber(converted, unit)
        return if (includeUnit) "$numberStr ${unit.shortLabel}" else numberStr
    }

    fun formatDual(grams: Double, primary: WeightUnit, secondary: WeightUnit): String {
        val left = format(grams, primary, includeUnit = true)
        if (primary == secondary) return left
        val right = format(grams, secondary, includeUnit = true)
        return "$left · $right"
    }

    fun formatDelta(deltaGrams: Double, unit: WeightUnit): String {
        if (!deltaGrams.isFinite()) return "0 ${unit.shortLabel}"
        val absFormatted = format(abs(deltaGrams), unit, includeUnit = true)
        return when {
            abs(deltaGrams) < 0.05 -> "0 ${unit.shortLabel}"
            deltaGrams > 0.0 -> "+$absFormatted"
            else -> "-$absFormatted"
        }
    }

    fun parseUnit(raw: String): WeightUnit? = when (raw.trim().lowercase(Locale.US)) {
        "g", "gram", "grams", "gr" -> WeightUnit.GRAMS
        "oz", "ounce", "ounces" -> WeightUnit.OUNCES
        "lb", "lbs", "pound", "pounds" -> WeightUnit.POUNDS
        "kg", "kilo", "kilos", "kilogram", "kilograms" -> WeightUnit.KILOGRAMS
        else -> null
    }

    private fun formatNumber(value: Double, unit: WeightUnit): String {
        if (!value.isFinite()) {
            return if (unit == WeightUnit.GRAMS) "0" else "0.00"
        }
        val clamped = value.coerceIn(-MAX_DISPLAY_VALUE, MAX_DISPLAY_VALUE)
        return if (unit == WeightUnit.GRAMS) {
            val rounded = clamped.roundToLong().toDouble()
            if (abs(clamped - rounded) < 0.05 || abs(clamped) >= 10.0) {
                clamped.roundToLong().toString()
            } else {
                String.format(Locale.US, "%.1f", clamped)
            }
        } else {
            String.format(Locale.US, "%.2f", clamped)
        }
    }
}
