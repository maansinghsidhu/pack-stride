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

    @Test
    fun `rejects non-finite and oversized weights while capping quantity`() {
        val malformedCsv =
            """
            Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable
            NaN Item,Misc,,1,NaN,gram,,,,
            Inf Item,Misc,,1,Infinity,gram,,,,
            Neg Inf Item,Misc,,1,-Infinity,gram,,,,
            Too Heavy,Misc,,1,5000000,gram,,,,
            Capped Qty,Misc,,999999,50,gram,,,,
            Overflow Qty,Misc,,999999999999,25,gram,,,,
            """.trimIndent()

        val result = LighterPackCsvCodec.importCsv(malformedCsv)
        assertEquals(4, result.skippedRows)
        assertEquals(2, result.items.size)
        assertEquals("Capped Qty", result.items[0].name)
        assertEquals(LighterPackCsvCodec.MAX_ITEM_QUANTITY, result.items[0].quantity)
        assertEquals("Overflow Qty", result.items[1].name)
        assertEquals(1, result.items[1].quantity)
    }

    @Test
    fun `enforces max row cap and byte size cap`() {
        val sb = StringBuilder("Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable\n")
        repeat(LighterPackCsvCodec.MAX_CSV_ROWS + 5) { idx ->
            sb.append("Item $idx,Misc,,1,10,gram,,,,\n")
        }
        val capped = LighterPackCsvCodec.importCsv(sb.toString())
        assertEquals(LighterPackCsvCodec.MAX_CSV_ROWS, capped.items.size)
        assertTrue(capped.warnings.any { it.contains(LighterPackCsvCodec.MAX_CSV_ROWS.toString()) })

        val oversized = "A".repeat(LighterPackCsvCodec.MAX_CSV_BYTES + 64)
        val rejected = LighterPackCsvCodec.importCsv(oversized)
        assertTrue(rejected.items.isEmpty())
        assertTrue(rejected.warnings.isNotEmpty())
    }

    @Test
    fun `escapes spreadsheet formula injection prefixes on export`() {
        val malicious =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "=cmd|'/C calc'!A0",
                    category = GearCategory.MISC,
                    weightGrams = 100.0,
                    notes = "  +SUM(A1:A2)",
                ),
                TripItem(
                    id = 2L,
                    tripId = 1L,
                    name = "-1+1",
                    category = GearCategory.MISC,
                    weightGrams = 50.0,
                    notes = "@SUM(1,2)",
                ),
            )

        val csv = LighterPackCsvCodec.exportCsv(malicious, WeightUnit.GRAMS)
        assertTrue(csv.contains("'=cmd|'/C calc'!A0"))
        assertTrue(csv.contains("'  +SUM(A1:A2)"))
        assertTrue(csv.contains("'-1+1"))
        assertTrue(csv.contains("'@SUM(1,2)"))
    }
}
