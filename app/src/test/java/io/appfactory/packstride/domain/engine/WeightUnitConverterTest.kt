package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightUnitConverterTest {
    @Test
    fun `converts between grams, ounces, pounds, and kilograms accurately`() {
        assertEquals(28.3495, WeightUnitConverter.toGrams(1.0, WeightUnit.OUNCES), 0.001)
        assertEquals(453.59237, WeightUnitConverter.toGrams(1.0, WeightUnit.POUNDS), 0.001)
        assertEquals(1000.0, WeightUnitConverter.toGrams(1.0, WeightUnit.KILOGRAMS), 0.001)
        assertEquals(16.0, WeightUnitConverter.fromGrams(453.59237, WeightUnit.OUNCES), 0.001)
        assertEquals(2.20462, WeightUnitConverter.fromGrams(1000.0, WeightUnit.POUNDS), 0.001)
    }

    @Test
    fun `formats weight and dual weight deterministically in US locale`() {
        assertEquals("840 g", WeightUnitConverter.format(840.0, WeightUnit.GRAMS))
        assertEquals("4.5 g", WeightUnitConverter.format(4.5, WeightUnit.GRAMS))
        assertEquals("16.00 oz", WeightUnitConverter.format(453.59237, WeightUnit.OUNCES))
        assertEquals("10.00 lb", WeightUnitConverter.format(4535.9237, WeightUnit.POUNDS))
        assertEquals("7.00 kg", WeightUnitConverter.format(7000.0, WeightUnit.KILOGRAMS))
        assertEquals(
            "4536 g · 10.00 lb",
            WeightUnitConverter.formatDual(4535.9237, WeightUnit.GRAMS, WeightUnit.POUNDS),
        )
    }

    @Test
    fun `formats signed weight deltas`() {
        assertEquals("-320 g", WeightUnitConverter.formatDelta(-320.0, WeightUnit.GRAMS))
        assertEquals("+145 g", WeightUnitConverter.formatDelta(145.0, WeightUnit.GRAMS))
        assertEquals("0 g", WeightUnitConverter.formatDelta(0.0, WeightUnit.GRAMS))
    }

    @Test
    fun `parses unit aliases case insensitively`() {
        assertEquals(WeightUnit.GRAMS, WeightUnitConverter.parseUnit("grams"))
        assertEquals(WeightUnit.OUNCES, WeightUnitConverter.parseUnit("OZ"))
        assertEquals(WeightUnit.POUNDS, WeightUnitConverter.parseUnit("lbs"))
        assertEquals(WeightUnit.KILOGRAMS, WeightUnitConverter.parseUnit("Kilogram"))
        assertNull(WeightUnitConverter.parseUnit("stones"))
    }

    @Test
    fun `handles non-finite and extreme numbers safely without crashing`() {
        assertEquals("0 g", WeightUnitConverter.format(Double.NaN, WeightUnit.GRAMS))
        assertEquals("0.00 oz", WeightUnitConverter.format(Double.POSITIVE_INFINITY, WeightUnit.OUNCES))
        assertEquals("0.00 kg", WeightUnitConverter.format(Double.NEGATIVE_INFINITY, WeightUnit.KILOGRAMS))
        assertEquals("0 g", WeightUnitConverter.formatDelta(Double.NaN, WeightUnit.GRAMS))
        assertEquals("0 lb", WeightUnitConverter.formatDelta(Double.POSITIVE_INFINITY, WeightUnit.POUNDS))
        assertEquals(0.0, WeightUnitConverter.toGrams(Double.NaN, WeightUnit.GRAMS), 0.0)
        assertEquals(
            WeightUnitConverter.MAX_WEIGHT_GRAMS,
            WeightUnitConverter.toGrams(Double.POSITIVE_INFINITY, WeightUnit.KILOGRAMS),
            0.0,
        )
        assertEquals(
            WeightUnitConverter.MAX_WEIGHT_GRAMS,
            WeightUnitConverter.toGrams(1e12, WeightUnit.KILOGRAMS),
            0.0,
        )
    }
}
