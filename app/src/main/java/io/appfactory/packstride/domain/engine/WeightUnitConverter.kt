package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object WeightUnitConverter {
    fun toGrams(value: Double, unit: WeightUnit): Double = value * unit.gramsMultiplier

    fun fromGrams(grams: Double, unit: WeightUnit): Double = grams / unit.gramsMultiplier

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
        if (unit == WeightUnit.GRAMS) {
            val rounded = value.roundToLong().toDouble()
            return if (abs(value - rounded) < 0.05 || abs(value) >= 10.0) {
                value.roundToLong().toString()
            } else {
                String.format(Locale.US, "%.1f", value)
            }
        }
        return String.format(Locale.US, "%.2f", value)
    }
}
