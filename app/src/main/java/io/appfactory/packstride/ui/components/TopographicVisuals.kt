package io.appfactory.packstride.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.packstride.R
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.AirlineValidationStatus
import io.appfactory.packstride.domain.model.CategoryWeightSlice
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.ProFeature
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.ui.theme.MonoMetrics
import io.appfactory.packstride.ui.theme.categoryColor
import kotlin.math.min

@Composable
fun TopographicContourCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val accentContour = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.84f, size.height * 0.25f)
                val maxR = min(size.width, size.height) * 1.15f
                for (i in 1..6) {
                    val fraction = i / 6f
                    val rx = maxR * fraction * 1.15f
                    val ry = maxR * fraction * 0.72f
                    val path =
                        Path().apply {
                            moveTo(center.x - rx, center.y)
                            cubicTo(
                                center.x - rx * 0.6f,
                                center.y - ry * 1.15f,
                                center.x + rx * 0.5f,
                                center.y - ry * 0.85f,
                                center.x + rx,
                                center.y + ry * 0.12f,
                            )
                            cubicTo(
                                center.x + rx * 0.7f,
                                center.y + ry * 1.1f,
                                center.x - rx * 0.55f,
                                center.y + ry * 0.9f,
                                center.x - rx,
                                center.y,
                            )
                            close()
                        }
                    drawPath(
                        path = path,
                        color = if (i == 2) accentContour else lineColor,
                        style = Stroke(width = if (i == 2) 2.2f else 1.5f),
                    )
                }
            }
            Box(modifier = Modifier.padding(16.dp)) { content() }
        }
    }
}

@Composable
fun PackProgressRing(progress: Float, packedLabel: String, modifier: Modifier = Modifier) {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = safeProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "packProgress",
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val completeColor = MaterialTheme.colorScheme.secondary

    val ringSize = (72f * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).dp

    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            if (size.width <= stroke || size.height <= stroke) return@Canvas
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = if (animatedProgress >= 0.999f) completeColor else activeColor,
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                style = MonoMetrics.Small,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = packedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun CategoryStackedBarChart(
    slices: List<CategoryWeightSlice>,
    selectedCategory: GearCategory?,
    unit: WeightUnit,
    onSelectCategory: (GearCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(trackColor),
        ) {
            if (slices.isNotEmpty()) {
                val sliceColors = slices.associate { it.category to categoryColor(it.category) }
                val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Canvas(modifier = Modifier.fillMaxSize()) {
                    withTransform({
                        if (isRtl) scale(-1f, 1f, pivot = Offset(size.width / 2f, size.height / 2f))
                    }) {
                        var startX = 0f
                        val gap = if (slices.size > 1) 2.dp.toPx() else 0f
                        val usableWidth = (size.width - gap * (slices.size - 1)).coerceAtLeast(1f)
                        slices.forEach { slice ->
                            val remaining = (size.width - startX).coerceAtLeast(0f)
                            val safeFrac = if (slice.fractionOfSkinOut.isFinite()) slice.fractionOfSkinOut else 0f
                            val w = (safeFrac.coerceIn(0f, 1f).coerceAtLeast(0.02f) * usableWidth)
                                .coerceAtMost(remaining)
                            val isDimmed = selectedCategory != null && selectedCategory != slice.category
                            val baseColor = sliceColors.getValue(slice.category)
                            val color = baseColor.copy(alpha = if (isDimmed) 0.35f else 1f)
                            if (w > 0f) {
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(startX, 0f),
                                    size = Size(w, size.height),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                )
                            }
                            startX += w + gap
                        }
                    }
                }
            }
        }
        if (slices.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                slices.forEach { slice ->
                    val active = selectedCategory == slice.category
                    CategorySliceLegendChip(
                        slice = slice,
                        active = active,
                        unit = unit,
                        onClick = { onSelectCategory(if (active) null else slice.category) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategorySliceLegendChip(
    slice: CategoryWeightSlice,
    active: Boolean,
    unit: WeightUnit,
    onClick: () -> Unit,
) {
    val safeFrac = if (slice.fractionOfSkinOut.isFinite()) slice.fractionOfSkinOut.coerceIn(0f, 1f) else 0f
    val pct = (safeFrac * 100f).toInt()
    val weightText = WeightUnitConverter.format(slice.totalGrams, unit)
    Box(
        modifier =
        Modifier
            .heightIn(min = 48.dp)
            .testTag("chart_slice_${slice.category.name}")
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border =
            BorderStroke(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(categoryColor(slice.category)))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        R.string.chart_slice_legend_format,
                        stringResource(slice.category.shortNameRes),
                        weightText,
                        pct,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun AirlineScaleGauge(utilizationFraction: Float, status: AirlineValidationStatus, modifier: Modifier = Modifier) {
    val safeUtilization = if (utilizationFraction.isFinite()) utilizationFraction.coerceIn(0f, 1.25f) else 0f
    val animatedFill by animateFloatAsState(
        targetValue = safeUtilization,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "airlineScale",
    )
    val fillColor =
        when (status) {
            AirlineValidationStatus.PASS_SAFE -> MaterialTheme.colorScheme.primary
            AirlineValidationStatus.NEAR_LIMIT -> MaterialTheme.colorScheme.secondary
            AirlineValidationStatus.OVERWEIGHT -> MaterialTheme.colorScheme.error
            AirlineValidationStatus.NO_LIMIT_PUBLISHED -> MaterialTheme.colorScheme.tertiary
        }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val markerColor = MaterialTheme.colorScheme.onSurfaceVariant
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Canvas(modifier = modifier.fillMaxWidth().height(18.dp)) {
        withTransform({
            if (isRtl) scale(-1f, 1f, pivot = Offset(size.width / 2f, size.height / 2f))
        }) {
            val barHeight = 12.dp.toPx()
            val top = (size.height - barHeight) / 2f
            val maxScale = 1.25f
            val capX = (1.0f / maxScale) * size.width
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            val fillWidth =
                ((animatedFill / maxScale) * size.width).takeIf { it.isFinite() }?.coerceIn(0f, size.width) ?: 0f
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(0f, top),
                size = Size(fillWidth, barHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawLine(
                color = markerColor,
                start = Offset(capX, 0f),
                end = Offset(capX, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun ProGateBanner(feature: ProFeature, onUnlockPreview: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = stringResource(R.string.cd_pro_feature),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = stringResource(R.string.pro_field_tool_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Text(
                text = stringResource(feature.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = stringResource(feature.subtitleRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Button(
                onClick = onUnlockPreview,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
                modifier = Modifier.testTag("btn_unlock_pro_preview"),
            ) {
                Text(stringResource(R.string.action_explore_pro), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
