package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GroupMember
import io.appfactory.packstride.domain.model.TripItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GroupGearSplitEngineTest {
    @Test
    fun `auto balances shared gear across hikers while preserving personal items`() {
        val alice = GroupMember(id = "alice", name = "Alice")
        val bob = GroupMember(id = "bob", name = "Bob")
        val items =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "Alice Personal Quilt",
                    category = GearCategory.SLEEP_SYSTEM,
                    weightGrams = 550.0,
                    classification = CarryClassification.BASE,
                    isShared = false,
                    assignedMemberId = "alice",
                ),
                TripItem(
                    id = 2L,
                    tripId = 1L,
                    name = "Shared 2P Tent",
                    category = GearCategory.SHELTER,
                    weightGrams = 1100.0,
                    classification = CarryClassification.BASE,
                    isShared = true,
                ),
                TripItem(
                    id = 3L,
                    tripId = 1L,
                    name = "Shared Cookset",
                    category = GearCategory.COOKING_WATER,
                    weightGrams = 380.0,
                    classification = CarryClassification.BASE,
                    isShared = true,
                ),
                TripItem(
                    id = 4L,
                    tripId = 1L,
                    name = "Shared First Aid",
                    category = GearCategory.HYGIENE_FIRST_AID,
                    weightGrams = 170.0,
                    classification = CarryClassification.BASE,
                    isShared = true,
                ),
            )

        val balanced = GroupGearSplitEngine.autoBalanceSharedGear(items, listOf(alice, bob))
        val split = GroupGearSplitEngine.analyze(balanced, listOf(alice, bob))

        assertEquals(0.0, split.unassignedSharedGrams, 0.01)
        val aliceLoad = split.memberLoads.first { it.member.id == "alice" }.totalLoadGrams
        val bobLoad = split.memberLoads.first { it.member.id == "bob" }.totalLoadGrams
        assertEquals(2200.0, aliceLoad + bobLoad, 0.01)
        assertTrue(abs(aliceLoad - bobLoad) <= 10.0)
        assertTrue(split.balanceScorePercent >= 98)
    }
}
