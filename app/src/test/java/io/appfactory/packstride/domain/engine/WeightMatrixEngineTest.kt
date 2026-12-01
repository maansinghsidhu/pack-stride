package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.TripItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightMatrixEngineTest {
    @Test
    fun `calculates base, worn, consumable, total pack, and skin-out weights`() {
        val items =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "Duplex Tent",
                    category = GearCategory.SHELTER,
                    weightGrams = 525.0,
                    classification = CarryClassification.BASE,
                    quantity = 1,
                    isPacked = true,
                ),
                TripItem(
                    id = 2L,
                    tripId = 1L,
                    name = "Trail Runners",
                    category = GearCategory.CLOTHING,
                    weightGrams = 610.0,
                    classification = CarryClassification.WORN,
                    quantity = 1,
                    isPacked = true,
                ),
                TripItem(
                    id = 3L,
                    tripId = 1L,
                    name = "Trail Mix Pack",
                    category = GearCategory.COOKING_WATER,
                    weightGrams = 250.0,
                    classification = CarryClassification.CONSUMABLE,
                    quantity = 2,
                    isPacked = false,
                ),
            )

        val summary = WeightMatrixEngine.summarize(items, targetBaseWeightGrams = 4500.0)

        assertEquals(525.0, summary.baseWeightGrams, 0.01)
        assertEquals(610.0, summary.wornWeightGrams, 0.01)
        assertEquals(500.0, summary.consumableWeightGrams, 0.01)
        assertEquals(1025.0, summary.totalPackWeightGrams, 0.01)
        assertEquals(1635.0, summary.skinOutWeightGrams, 0.01)
        assertEquals(1135.0, summary.packedWeightGrams, 0.01)
        assertEquals(2, summary.packedItemUnits)
        assertEquals(4, summary.totalItemUnits)
        assertEquals(0.5f, summary.packProgressFraction, 0.001f)
        assertEquals(-3975.0, summary.baseWeightDeltaFromTargetGrams ?: 0.0, 0.01)
        assertEquals(3, summary.categorySlices.size)
        assertEquals(GearCategory.CLOTHING, summary.categorySlices.first().category)
    }

    @Test
    fun `handles empty item list safely`() {
        val summary = WeightMatrixEngine.summarize(emptyList(), targetBaseWeightGrams = null)
        assertEquals(0.0, summary.baseWeightGrams, 0.001)
        assertEquals(0.0, summary.skinOutWeightGrams, 0.001)
        assertEquals(0f, summary.packProgressFraction, 0.001f)
        assertTrue(summary.categorySlices.isEmpty())
    }
}
