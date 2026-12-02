package io.appfactory.packstride.platform.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.packstride.AppContainer
import io.appfactory.packstride.MainActivity
import io.appfactory.packstride.domain.engine.WeightMatrixEngine
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private data class WidgetSnapshot(
    val tripName: String,
    val baseWeight: String,
    val packWeight: String,
    val progressLabel: String,
)

class PackStrideWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadSnapshot(context)
        provideContent {
            PackStrideWidgetContent(snapshot)
        }
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot = withContext(Dispatchers.IO) {
        runCatching {
            val container = AppContainer.from(context)
            container.backupService.ensureStarterDataSeeded()
            val prefs = container.preferencesRepository.preferences.first()
            val trips = container.tripRepository.observeTrips().first()
            val activeTrip = trips.firstOrNull { it.id == prefs.activeTripId } ?: trips.firstOrNull()
            if (activeTrip == null) {
                WidgetSnapshot(
                    tripName = "PackStride",
                    baseWeight = "0 g",
                    packWeight = "0 g",
                    progressLabel = "Create your first trip",
                )
            } else {
                val items = container.tripChecklistRepository.observeTripItems(activeTrip.id).first()
                val summary = WeightMatrixEngine.summarize(items, activeTrip.targetBaseWeightGrams)
                val unit = prefs.preferredWeightUnit
                val pct = (summary.packProgressFraction * 100).toInt()
                WidgetSnapshot(
                    tripName = activeTrip.name,
                    baseWeight = WeightUnitConverter.format(summary.baseWeightGrams, unit),
                    packWeight = WeightUnitConverter.format(summary.totalPackWeightGrams, unit),
                    progressLabel = "${summary.packedItemUnits}/${summary.totalItemUnits} packed ($pct%)",
                )
            }
        }.getOrElse {
            WidgetSnapshot(
                tripName = "PackStride",
                baseWeight = "--",
                packWeight = "--",
                progressLabel = "Tap to open checklist",
            )
        }
    }
}

@Composable
private fun PackStrideWidgetContent(snapshot: WidgetSnapshot) {
    val bg = ColorProvider(Color(0xFF111618))
    val primary = ColorProvider(Color(0xFF2DD4BF))
    val secondary = ColorProvider(Color(0xFFEAB308))
    val textMain = ColorProvider(Color(0xFFF1F4F4))
    val textSub = ColorProvider(Color(0xFF9CA8AB))

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(bg)
            .cornerRadius(18.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "PACKSTRIDE · ACTIVE TRIP",
            style = TextStyle(color = primary, fontSize = 10.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = snapshot.tripName,
            style = TextStyle(color = textMain, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "BASE",
                    style = TextStyle(color = textSub, fontSize = 10.sp),
                    maxLines = 1,
                )
                Text(
                    text = snapshot.baseWeight,
                    style = TextStyle(color = primary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "PACK TOTAL",
                    style = TextStyle(color = textSub, fontSize = 10.sp),
                    maxLines = 1,
                )
                Text(
                    text = snapshot.packWeight,
                    style = TextStyle(color = secondary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = snapshot.progressLabel,
            style = TextStyle(color = textMain, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

class PackStrideWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PackStrideWidget()
}

object PackStrideWidgetUpdater {
    suspend fun refresh(context: Context) {
        runCatching { PackStrideWidget().updateAll(context) }
    }
}
