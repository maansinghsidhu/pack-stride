package io.appfactory.packstride.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.appfactory.packstride.domain.model.GearCategory

// Daylight — Warm Limestone Field Paper
val LightBackground = Color(0xFFF5F4F0)
val LightSurface = Color(0xFFFCFBF8)
val LightSurfaceVariant = Color(0xFFEAE7DF)
val LightSurfaceContainer = Color(0xFFEFECE3)
val LightSurfaceContainerHigh = Color(0xFFE4E0D4)
val LightOnSurface = Color(0xFF141A1C)
val LightOnSurfaceVariant = Color(0xFF4B5558)
val LightOutline = Color(0xFF788284)
val LightOutlineVariant = Color(0xFFD2CEC4)

val LightPrimary = Color(0xFF0F766E)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCCFBF1)
val LightOnPrimaryContainer = Color(0xFF064E48)

val LightSecondary = Color(0xFFB45309)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFEF3C7)
val LightOnSecondaryContainer = Color(0xFF451A03)

val LightTertiary = Color(0xFF0369A1)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFE0F2FE)
val LightOnTertiaryContainer = Color(0xFF0C4A6E)

val LightError = Color(0xFFB91C1C)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF7F1D1D)

// Alpine Slate — Night Trail Dark
val DarkBackground = Color(0xFF0C1012)
val DarkSurface = Color(0xFF111618)
val DarkSurfaceVariant = Color(0xFF1C2427)
val DarkSurfaceContainer = Color(0xFF161D20)
val DarkSurfaceContainerHigh = Color(0xFF212B2F)
val DarkOnSurface = Color(0xFFF1F4F4)
val DarkOnSurfaceVariant = Color(0xFF9CA8AB)
val DarkOutline = Color(0xFF5A6669)
val DarkOutlineVariant = Color(0xFF2B3538)

val DarkPrimary = Color(0xFF2DD4BF)
val DarkOnPrimary = Color(0xFF032B27)
val DarkPrimaryContainer = Color(0xFF0F4C46)
val DarkOnPrimaryContainer = Color(0xFF99F6E4)

val DarkSecondary = Color(0xFFEAB308)
val DarkOnSecondary = Color(0xFF261C00)
val DarkSecondaryContainer = Color(0xFF453506)
val DarkOnSecondaryContainer = Color(0xFFFEF08A)

val DarkTertiary = Color(0xFF38BDF8)
val DarkOnTertiary = Color(0xFF06283D)
val DarkTertiaryContainer = Color(0xFF0C4A6E)
val DarkOnTertiaryContainer = Color(0xFFBAE6FD)

val DarkError = Color(0xFFF87171)
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF7F1D1D)
val DarkOnErrorContainer = Color(0xFFFEE2E2)

// Semantic Status & Rescue Accents
val SignalRescueYellow = Color(0xFFEAB308)
val AlpineSafeGreen = Color(0xFF15803D)
val AlpineSafeGreenDark = Color(0xFF4ADE80)
val AlpineWarningAmber = Color(0xFFD97706)
val AlpineWarningAmberDark = Color(0xFFFBBF24)

// Category Chart Palette (9 distinct field-guide pigments — light & high-contrast dark)
private val CategoryColorsLight =
    listOf(
        Color(0xFF0F766E), // Shelter - Pine Teal
        Color(0xFF0284C7), // Sleep - Glacier Blue
        Color(0xFFD97706), // Packs - Ochre Amber
        Color(0xFFEA580C), // Kitchen - Terracotta
        Color(0xFF4D7C0F), // Clothing - Alpine Moss
        Color(0xFF6D28D9), // Electronics - Beacon Violet
        Color(0xFFBE123C), // Hygiene - First Aid Crimson
        Color(0xFFB45309), // Navigation - Rescue Amber
        Color(0xFF475569), // Misc - Slate
    )

private val CategoryColorsDark =
    listOf(
        Color(0xFF2DD4BF), // Shelter - Luminous Pine
        Color(0xFF38BDF8), // Sleep - Glacier Sky
        Color(0xFFFBBF24), // Packs - Ochre Gold
        Color(0xFFFB923C), // Kitchen - Warm Terracotta
        Color(0xFFA3E635), // Clothing - Alpine Lime
        Color(0xFFA78BFA), // Electronics - Beacon Lavender
        Color(0xFFFB7185), // Hygiene - Coral Crimson
        Color(0xFFFACC15), // Navigation - Rescue Yellow
        Color(0xFF94A3B8), // Misc - Alpine Slate
    )

@Composable
fun categoryColor(category: GearCategory): Color {
    val palette =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
            CategoryColorsDark
        } else {
            CategoryColorsLight
        }
    return palette[category.colorTokenIndex % palette.size]
}
