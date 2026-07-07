package com.darshan.tracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val GreenPrimary = Color(0xFF1B5E4A)
val GreenContainer = Color(0xFFA8F0D4)
val IndigoSecondary = Color(0xFF4356B0)
val IndigoContainer = Color(0xFFDDE1FF)
val AmberTertiary = Color(0xFF7A5900)
val AmberContainer = Color(0xFFFFDF9E)

val HealthColor = Color(0xFF2E7D32)
val WorkColor = Color(0xFF3949AB)
val StreakColor = Color(0xFFE65100)

private val LightColors = lightColorScheme(
    primary = GreenPrimary,
    primaryContainer = GreenContainer,
    onPrimaryContainer = Color(0xFF002015),
    secondary = IndigoSecondary,
    secondaryContainer = IndigoContainer,
    tertiary = AmberTertiary,
    tertiaryContainer = AmberContainer
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8CD5B8),
    primaryContainer = Color(0xFF00513E),
    secondary = Color(0xFFB9C3FF),
    secondaryContainer = Color(0xFF2A3D97),
    tertiary = Color(0xFFF4BF48),
    tertiaryContainer = Color(0xFF5C4300)
)

@Composable
fun TrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
