package com.example.openwebuimobile.ui.theme

import androidx.compose.ui.graphics.Color

data class ReadingSettings(
    val fontScale: Float = 1.0f,
    val lineHeightMultiplier: Float = 1.25f,
    val fontFamily: String = "system" // system | sans | serif | mono
)

data class AccentSettings(
    val mode: String = "mono", // mono | dynamic | preset | custom
    val presetId: String = "mono",
    val customHex: String = "#4F8BFF"
)

data class AccentPreset(
    val id: String,
    val name: String,
    val color: Color
)

val AccentPresets = listOf(
    AccentPreset("mono", "Монохром", Color(0xFFE4E4E7)),
    AccentPreset("blue", "Синий", Color(0xFF4F8BFF)),
    AccentPreset("green", "Зелёный", Color(0xFF34C759)),
    AccentPreset("violet", "Фиолетовый", Color(0xFF8B7CFF)),
    AccentPreset("orange", "Оранжевый", Color(0xFFFF9F43)),
    AccentPreset("pink", "Розовый", Color(0xFFFF6FAE)),
    AccentPreset("teal", "Бирюзовый", Color(0xFF2EC4B6)),
    AccentPreset("red", "Красный", Color(0xFFFF5D5D))
)

fun parseHexColorOrNull(hex: String): Color? {
    val normalized = hex.trim().removePrefix("#")
    if (normalized.length != 6 && normalized.length != 8) return null
    return runCatching {
        val value = normalized.toLong(16)
        when (normalized.length) {
            6 -> Color((0xFF000000 or value).toInt())
            8 -> Color(value.toInt())
            else -> null
        }
    }.getOrNull()
}

fun resolveAccentColor(accent: AccentSettings, isDark: Boolean): Color {
    return when (accent.mode) {
        "preset" -> AccentPresets.find { it.id == accent.presetId }?.color ?: if (isDark) Color(0xFFE4E4E7) else Color(0xFF18181B)
        "custom" -> parseHexColorOrNull(accent.customHex) ?: if (isDark) Color(0xFFE4E4E7) else Color(0xFF18181B)
        "mono" -> if (isDark) Color(0xFFE4E4E7) else Color(0xFF18181B)
        "dynamic" -> if (isDark) Color(0xFFE4E4E7) else Color(0xFF18181B) // actual dynamic handled in Theme.kt
        else -> if (isDark) Color(0xFFE4E4E7) else Color(0xFF18181B)
    }
}
