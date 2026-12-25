package com.example.openwebuimobile.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val NeutralDarkSurfaces = darkColorScheme(
    primary = Color(0xFFE4E4E7),
    onPrimary = Color(0xFF111114),
    secondary = Color(0xFFE4E4E7),
    onSecondary = Color(0xFF111114),
    background = Color(0xFF111114),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF111114),
    onSurface = Color(0xFFF4F4F5),
    surfaceContainerLow = Color(0xFF17171B),
    surfaceContainer = Color(0xFF1B1B20),
    surfaceContainerHigh = Color(0xFF232329),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0x14FFFFFF),
)

private val NeutralLightSurfaces = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF18181B),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F7F8),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18181B),
    surfaceContainerLow = Color(0xFFF4F4F5),
    surfaceContainer = Color(0xFFEFEFF1),
    surfaceContainerHigh = Color(0xFFE4E4E7),
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0xFFD4D4D8),
    outlineVariant = Color(0xFFE4E4E7),
)

private val HostChatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private fun Color.contrastingOn(): Color {
    // simple luminance check
    val l = (0.299f * red + 0.587f * green + 0.114f * blue)
    return if (l > 0.55f) Color(0xFF111114) else Color(0xFFF4F4F5)
}

@Composable
fun OpenWebUITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentSettings = AccentSettings(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val base = if (darkTheme) NeutralDarkSurfaces else NeutralLightSurfaces

    val colorScheme = when (accent.mode) {
        "dynamic" -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                dynamic.copy(
                    background = base.background,
                    onBackground = base.onBackground,
                    surface = base.surface,
                    onSurface = base.onSurface,
                    surfaceVariant = base.surfaceContainerHigh,
                    onSurfaceVariant = base.onSurfaceVariant,
                    surfaceContainerLowest = base.surface,
                    surfaceContainerLow = base.surfaceContainerLow,
                    surfaceContainer = base.surfaceContainer,
                    surfaceContainerHigh = base.surfaceContainerHigh,
                    surfaceContainerHighest = base.surfaceContainerHigh,
                    outline = base.outline,
                    outlineVariant = base.outlineVariant
                )
            } else {
                base
            }
        }
        "preset", "custom", "mono" -> {
            val accentColor = resolveAccentColor(accent, darkTheme)
            val onAccent = accentColor.contrastingOn()
            base.copy(
                primary = accentColor,
                onPrimary = onAccent,
                secondary = accentColor,
                onSecondary = onAccent,
                tertiary = accentColor,
                onTertiary = onAccent,
                primaryContainer = accentColor.copy(alpha = 0.20f),
                onPrimaryContainer = base.onSurface,
                secondaryContainer = accentColor.copy(alpha = 0.16f),
                onSecondaryContainer = base.onSurface
            )
        }
        else -> base
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaterialTheme.typography,
        shapes = HostChatShapes,
        content = content
    )
}
