package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.WeightUnit
import org.junit.Assert.assertTrue
import org.junit.Test

class PackingExportEngineTest {
    @Test
    fun `exports structured markdown and plain text checklist`() {
        val trip =
            Trip(
                id = 1L,
                name = "Sierra High Route",
                subtitle = "3-Day Alpine Loop",
                targetBaseWeightGrams = 4000.0,
            )
        val items =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "Dyneema Tarp",
                    category = GearCategory.SHELTER,
                    weightGrams = 310.0,
                    classification = CarryClassification.BASE,
                    quantity = 1,
                    isPacked = true,
                ),
                TripItem(
                    id = 2L,
                    tripId = 1L,
                    name = "Oatmeal Packs",
                    category = GearCategory.COOKING_WATER,
                    weightGrams = 90.0,
                    classification = CarryClassification.CONSUMABLE,
                    quantity = 3,
                    isPacked = false,
                ),
            )
        val summary = WeightMatrixEngine.summarize(items, trip.targetBaseWeightGrams)

        val markdown = PackingExportEngine.toMarkdown(trip, items, summary, WeightUnit.GRAMS)
        assertTrue(markdown.contains("# Sierra High Route"))
        assertTrue(markdown.contains("- [x] **Dyneema Tarp**"))
        assertTrue(markdown.contains("- [ ] **Oatmeal Packs** (x3)"))
        assertTrue(markdown.contains("Base Weight: 310 g"))

        val plain = PackingExportEngine.toPlainText(trip, items, summary, WeightUnit.GRAMS)
        assertTrue(plain.contains("[PACKED] Dyneema Tarp"))
        assertTrue(plain.contains("[TODO] Oatmeal Packs x3"))
    }
}
