package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.KitSwapPair
import org.junit.Assert.assertEquals
import org.junit.Test

class KitSwapSimulatorTest {
    @Test
    fun `simulates kit a vs kit b net gram savings across enabled swaps`() {
        val swaps =
            listOf(
                KitSwapPair(
                    id = 1L,
                    name = "Shelter Swap",
                    category = GearCategory.SHELTER,
                    kitAName = "Freestanding 2P Tent",
                    kitAGrams = 1480.0,
                    kitBName = "DCF Trekking Pole Tent",
                    kitBGrams = 490.0,
                    quantity = 1,
                    isEnabled = true,
                ),
                KitSwapPair(
                    id = 2L,
                    name = "Stakes Swap",
                    category = GearCategory.SHELTER,
                    kitAName = "Steel Pegs",
                    kitAGrams = 18.0,
                    kitBName = "Carbon Stakes",
                    kitBGrams = 6.0,
                    quantity = 6,
                    isEnabled = true,
                ),
                KitSwapPair(
                    id = 3L,
                    name = "Disabled Swap",
                    category = GearCategory.CLOTHING,
                    kitAName = "Heavy Fleece",
                    kitAGrams = 420.0,
                    kitBName = "Alpha Direct Hoodie",
                    kitBGrams = 135.0,
                    quantity = 1,
                    isEnabled = false,
                ),
            )

        val summary = KitSwapSimulator.simulate(baselineBaseWeightGrams = 5000.0, swaps = swaps)

        assertEquals(5000.0, summary.kitABaseWeightGrams, 0.01)
        assertEquals(1062.0, summary.netSavingsGrams, 0.01)
        assertEquals(3938.0, summary.kitBBaseWeightGrams, 0.01)
        assertEquals(2, summary.enabledSwapCount)
        assertEquals(21.24, summary.savingsPercent, 0.05)
    }
}
