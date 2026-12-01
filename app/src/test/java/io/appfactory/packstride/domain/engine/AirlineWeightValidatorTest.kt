package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.data.catalog.AirlineCatalog
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.AirlineValidationStatus
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.TripItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AirlineWeightValidatorTest {
    @Test
    fun `catalog provides at least 40 global airline presets`() {
        assertTrue(AirlineCatalog.ALL.size >= 40)
    }

    @Test
    fun `validates safe, near-limit, and overweight carry-on bags with trim candidates`() {
        val airline = AirlineCatalog.ALL.first { it.iataCode == "LH" } // Lufthansa 8 kg carry-on
        val heavyItem =
            TripItem(
                id = 1L,
                tripId = 1L,
                name = "Camera Kit",
                category = GearCategory.ELECTRONICS,
                weightGrams = 3200.0,
                classification = CarryClassification.BASE,
                quantity = 1,
                isPacked = true,
            )
        val mediumItem =
            TripItem(
                id = 2L,
                tripId = 1L,
                name = "Pack + Clothes",
                category = GearCategory.PACKS_BAGS,
                weightGrams = 5600.0,
                classification = CarryClassification.BASE,
                quantity = 1,
                isPacked = true,
            )

        val safe = AirlineWeightValidator.validate(6200.0, airline, AirlineBagMode.CARRY_ON)
        assertEquals(AirlineValidationStatus.PASS_SAFE, safe.status)
        assertTrue(safe.deltaGrams > 1000.0)

        val near = AirlineWeightValidator.validate(7700.0, airline, AirlineBagMode.CARRY_ON)
        assertEquals(AirlineValidationStatus.NEAR_LIMIT, near.status)

        val overweight =
            AirlineWeightValidator.validate(
                packWeightGrams = 8800.0,
                airline = airline,
                bagMode = AirlineBagMode.CARRY_ON,
                items = listOf(heavyItem, mediumItem),
            )
        assertEquals(AirlineValidationStatus.OVERWEIGHT, overweight.status)
        assertEquals(-800.0, overweight.deltaGrams, 0.01)
        assertEquals(800.0, overweight.suggestedTrimGrams, 0.01)
        assertEquals(mediumItem.id, overweight.trimCandidates.first().id)
    }

    @Test
    fun `reports no published limit when personal item cap is null`() {
        val delta = AirlineCatalog.ALL.first { it.iataCode == "DL" }
        val result = AirlineWeightValidator.validate(4000.0, delta, AirlineBagMode.PERSONAL_ITEM)
        assertEquals(AirlineValidationStatus.NO_LIMIT_PUBLISHED, result.status)
    }
}
