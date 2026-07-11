package com.darshan.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.darshan.tracker.data.Category

// Brand palette
val GreenPrimary = Color(0xFF14705A)
val GreenContainer = Color(0xFFA5F2D6)
val IndigoSecondary = Color(0xFF44529E)
val IndigoContainer = Color(0xFFDEE0FF)
val AmberTertiary = Color(0xFF7A5900)
val AmberContainer = Color(0xFFFFDF9E)

// Fixed accents (same in light & dark for brand consistency)
val HealthColor = Color(0xFF2E9E68)
val WorkColor = Color(0xFF5C6BC0)
val StreakColor = Color(0xFFFF7A1A)
val GradientStart = Color(0xFF115E4B)
val GradientEnd = Color(0xFF2E3F7F)
val GoldColor = Color(0xFFFFC53D)

// Calendar day-status colors
val StatusComplete = Color(0xFF22A06B)
val StatusPartial = Color(0xFFF59E0B)
val StatusMissed = Color(0xFFE5484D)

fun categoryColor(category: Category): Color =
    when (category) {
        Category.HEALTH -> HealthColor
        Category.WORK -> WorkColor
    }

private val LightColors = lightColorScheme(
    primary = GreenPrimary,
    primaryContainer = GreenContainer,
    onPrimaryContainer = Color(0xFF002015),
    secondary = IndigoSecondary,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = Color(0xFF000F5C),
    tertiary = AmberTertiary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = Color(0xFF261A00),
    surface = Color(0xFFF8FAF7),
    surfaceVariant = Color(0xFFE7EBE6),
    background = Color(0xFFF3F6F2)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF86D6BB),
    primaryContainer = Color(0xFF00513E),
    onPrimaryContainer = Color(0xFFA5F2D6),
    secondary = Color(0xFFBAC3FF),
    secondaryContainer = Color(0xFF2C3A85),
    onSecondaryContainer = Color(0xFFDEE0FF),
    tertiary = Color(0xFFF4BF48),
    tertiaryContainer = Color(0xFF5C4300),
    onTertiaryContainer = Color(0xFFFFDF9E),
    surface = Color(0xFF151816),
    surfaceVariant = Color(0xFF232724),
    background = Color(0xFF101312)
)

@Composable
fun TrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
