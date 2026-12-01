package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GroupMember
import io.appfactory.packstride.domain.model.TripItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeCaseEngineTest {
    @Test
    fun `weight matrix safely clamps non-finite and negative weights`() {
        val items =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "Corrupted NaN",
                    category = GearCategory.MISC,
                    weightGrams = Double.NaN,
                    classification = CarryClassification.BASE,
                    quantity = 0,
                ),
                TripItem(
                    id = 2L,
                    tripId = 1L,
                    name = "Negative",
                    category = GearCategory.SHELTER,
                    weightGrams = -250.0,
                    classification = CarryClassification.BASE,
                    quantity = 2,
                ),
                TripItem(
                    id = 3L,
                    tripId = 1L,
                    name = "Valid Pole",
                    category = GearCategory.MISC,
                    weightGrams = 120.0,
                    classification = CarryClassification.BASE,
                    quantity = 1,
                ),
            )

        val summary = WeightMatrixEngine.summarize(items, targetBaseWeightGrams = 100.0)
        assertEquals(120.0, summary.baseWeightGrams, 0.001)
        assertEquals(20.0, summary.baseWeightDeltaFromTargetGrams ?: 0.0, 0.001)
    }

    @Test
    fun `csv codec skips malformed rows and empty input without crashing`() {
        val empty = LighterPackCsvCodec.importCsv("   \n  ")
        assertTrue(empty.items.isEmpty())

        val partial =
            LighterPackCsvCodec.importCsv(
                """
                Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable
                ,Shelter,No name row,1,500,gram,,,,
                Bad Weight,Misc,Invalid weight,1,notanumber,gram,,,,
                Valid Mug,Kitchen,Ti mug,1,75,gram,,,,
                """.trimIndent(),
            )
        assertEquals(2, partial.skippedRows)
        assertEquals(1, partial.items.size)
        assertEquals("Valid Mug", partial.items.first().name)
    }

    @Test
    fun `group split engine handles single member and empty members gracefully`() {
        val items =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "Shared Tent",
                    category = GearCategory.SHELTER,
                    weightGrams = 900.0,
                    isShared = true,
                ),
            )

        val emptyMembers = GroupGearSplitEngine.analyze(items, emptyList())
        assertEquals(1, emptyMembers.memberLoads.size)
        assertEquals(100, emptyMembers.balanceScorePercent)
        assertEquals(900.0, emptyMembers.unassignedSharedGrams, 0.01)

        val balanced = GroupGearSplitEngine.autoBalanceSharedGear(items, listOf(GroupMember("solo", "Solo")))
        assertEquals("solo", balanced.first().assignedMemberId)
    }
}
