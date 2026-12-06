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
import io.appfactory.packstride.R
import io.appfactory.packstride.data.catalog.StarterCatalog
import io.appfactory.packstride.domain.engine.WeightMatrixEngine
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.platform.AppLocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private data class WidgetSnapshot(
    val headerLabel: String,
    val tripName: String,
    val baseLabel: String,
    val baseWeight: String,
    val packTotalLabel: String,
    val packWeight: String,
    val progressLabel: String,
)

class PackStrideWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val localized = AppLocaleManager.wrapContext(context)
        val snapshot = loadSnapshot(localized)
        provideContent {
            PackStrideWidgetContent(snapshot)
        }
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot = withContext(Dispatchers.IO) {
        val header = context.getString(R.string.widget_header_active_trip)
        val baseLabel = context.getString(R.string.widget_label_base)
        val packTotalLabel = context.getString(R.string.widget_label_pack_total)
        val appName = context.getString(R.string.app_name)
        runCatching {
            val container = AppContainer.from(context)
            container.backupService.ensureStarterDataSeeded()
            val prefs = container.preferencesRepository.preferences.first()
            val trips = container.tripRepository.observeTrips().first()
            val activeTrip = trips.firstOrNull { it.id == prefs.activeTripId } ?: trips.firstOrNull()
            if (activeTrip == null) {
                WidgetSnapshot(
                    headerLabel = header,
                    tripName = appName,
                    baseLabel = baseLabel,
                    baseWeight = "0 g",
                    packTotalLabel = packTotalLabel,
                    packWeight = "0 g",
                    progressLabel = context.getString(R.string.widget_empty_progress),
                )
            } else {
                val items = container.tripChecklistRepository.observeTripItems(activeTrip.id).first()
                val summary = WeightMatrixEngine.summarize(items, activeTrip.targetBaseWeightGrams)
                val unit = prefs.preferredWeightUnit
                val pct = (summary.packProgressFraction * 100).toInt()
                val localizedName =
                    activeTrip.templateKey
                        ?.let { key -> StarterCatalog.TEMPLATES.firstOrNull { it.key == key }?.nameRes }
                        ?.let { resId -> context.getString(resId) }
                        ?: activeTrip.name
                WidgetSnapshot(
                    headerLabel = header,
                    tripName = localizedName,
                    baseLabel = baseLabel,
                    baseWeight = WeightUnitConverter.format(summary.baseWeightGrams, unit),
                    packTotalLabel = packTotalLabel,
                    packWeight = WeightUnitConverter.format(summary.totalPackWeightGrams, unit),
                    progressLabel =
                    context.getString(
                        R.string.widget_packed_progress_format,
                        summary.packedItemUnits,
                        summary.totalItemUnits,
                        pct,
                    ),
                )
            }
        }.getOrElse {
            WidgetSnapshot(
                headerLabel = header,
                tripName = appName,
                baseLabel = baseLabel,
                baseWeight = "--",
                packTotalLabel = packTotalLabel,
                packWeight = "--",
                progressLabel = context.getString(R.string.widget_error_progress),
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
            text = snapshot.headerLabel,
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
                    text = snapshot.baseLabel,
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
                    text = snapshot.packTotalLabel,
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
