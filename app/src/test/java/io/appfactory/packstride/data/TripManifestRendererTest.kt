package io.appfactory.packstride.data

import io.appfactory.packstride.data.catalog.AirlineCatalog
import io.appfactory.packstride.data.export.TripManifestRenderer
import io.appfactory.packstride.domain.engine.AirlineWeightValidator
import io.appfactory.packstride.domain.engine.PackingExportEngine
import io.appfactory.packstride.domain.engine.WeightMatrixEngine
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.WeightUnit
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowPdfDocumentStub::class])
class TripManifestRendererTest {
    @Test
    fun `renders visual gear grid png, pdf manifest, and text export files`() {
        val context = RuntimeEnvironment.getApplication()
        val trip = Trip(id = 1L, name = "Alpine Test", subtitle = "2-Night Loop")
        val items =
            listOf(
                TripItem(
                    id = 1L,
                    tripId = 1L,
                    name = "Shelter",
                    category = GearCategory.SHELTER,
                    weightGrams = 700.0,
                    classification = CarryClassification.BASE,
                    isPacked = true,
                ),
                TripItem(
                    id = 2L,
                    tripId = 1L,
                    name = "Quilt",
                    category = GearCategory.SLEEP_SYSTEM,
                    weightGrams = 540.0,
                    classification = CarryClassification.BASE,
                ),
            )
        val summary = WeightMatrixEngine.summarize(items, 4000.0)
        val validation =
            AirlineWeightValidator.validate(
                summary.totalPackWeightGrams,
                AirlineCatalog.ALL.first(),
                AirlineBagMode.CARRY_ON,
            )
        val model = PackingExportEngine.buildManifestModel(trip, items, summary, validation, WeightUnit.GRAMS)

        val png = TripManifestRenderer.renderVisualGridPng(context, model, summary.categorySlices)
        assertTrue(png.exists() && png.length() > 1000L)

        val pdf = TripManifestRenderer.renderPdfManifest(context, model)
        assertTrue(pdf.exists() && pdf.readText().startsWith("%PDF-1.4"))

        val csv = TripManifestRenderer.writeTextArtifact(context, "test-export.csv", "a,b,c")
        assertTrue(csv.exists() && csv.readText() == "a,b,c")
    }
}
