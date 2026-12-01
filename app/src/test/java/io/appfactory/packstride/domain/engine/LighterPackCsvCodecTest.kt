package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LighterPackCsvCodecTest {
    @Test
    fun `round trips lighterpack csv with quoted commas, units, worn, and consumable flags`() {
        val items =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "X-Mid 1, Solid",
                    category = GearCategory.SHELTER,
                    weightGrams = 795.0,
                    classification = CarryClassification.BASE,
                    quantity = 1,
                    notes = "Includes \"dyneema\" stakes",
                ),
                TripItem(
                    id = 2L,
                    tripId = 1L,
                    name = "Sun Hoody",
                    category = GearCategory.CLOTHING,
                    weightGrams = 185.0,
                    classification = CarryClassification.WORN,
                    quantity = 1,
                ),
                TripItem(
                    id = 3L,
                    tripId = 1L,
                    name = "Isobutane Fuel",
                    category = GearCategory.COOKING_WATER,
                    weightGrams = 200.0,
                    classification = CarryClassification.CONSUMABLE,
                    quantity = 2,
                ),
            )

        val csv = LighterPackCsvCodec.exportCsv(items, WeightUnit.GRAMS)
        assertTrue(csv.startsWith("Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable"))

        val parsed = LighterPackCsvCodec.importCsv(csv)
        assertEquals(0, parsed.skippedRows)
        assertEquals(3, parsed.items.size)
        assertEquals("X-Mid 1, Solid", parsed.items[0].name)
        assertEquals("Includes \"dyneema\" stakes", parsed.items[0].notes)
        assertEquals(795.0, parsed.items[0].weightGrams, 0.01)
        assertEquals(CarryClassification.WORN, parsed.items[1].classification)
        assertEquals(CarryClassification.CONSUMABLE, parsed.items[2].classification)
        assertEquals(2, parsed.items[2].quantity)
    }

    @Test
    fun `imports ounce and pound rows from external lighterpack csv`() {
        val externalCsv =
            """
            Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable
            Quilt 20F,Sleep System,850fp down,1,21.5,ounce,,,false,false
            Trekking Poles,Misc,Carbon pair,1,0.75,pound,,,Worn,
            """.trimIndent()

        val parsed = LighterPackCsvCodec.importCsv(externalCsv)
        assertEquals(2, parsed.items.size)
        assertEquals(GearCategory.SLEEP_SYSTEM, parsed.items[0].category)
        assertEquals(609.51, parsed.items[0].weightGrams, 0.1)
        assertEquals(CarryClassification.WORN, parsed.items[1].classification)
        assertEquals(340.19, parsed.items[1].weightGrams, 0.1)
    }
}
