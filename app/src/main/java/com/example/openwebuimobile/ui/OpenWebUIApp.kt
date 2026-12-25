package com.example.openwebuimobile.ui

import androidx.compose.runtime.Composable
import com.example.openwebuimobile.ui.theme.AccentSettings
import com.example.openwebuimobile.ui.theme.ReadingSettings

@Composable
internal fun OpenWebUIApp(
    darkTheme: Boolean,
    readingSettings: ReadingSettings,
    accentSettings: AccentSettings,
    pendingAuthCallbackToken: String = "",
    onAuthCallbackConsumed: () -> Unit = {},
    pendingSharePayload: com.example.openwebuimobile.ui.state.IncomingSharePayload? = null,
    onSharePayloadConsumed: () -> Unit = {},
    onToggleTheme: () -> Unit,
    onReadingSettingsChange: (ReadingSettings) -> Unit,
    onAccentSettingsChange: (AccentSettings) -> Unit,
    onResetAppearance: () -> Unit
) {
    HostChatRoot(
        darkTheme = darkTheme,
        readingSettings = readingSettings,
        accentSettings = accentSettings,
        pendingAuthCallbackToken = pendingAuthCallbackToken,
        onAuthCallbackConsumed = onAuthCallbackConsumed,
        pendingSharePayload = pendingSharePayload,
        onSharePayloadConsumed = onSharePayloadConsumed,
        onToggleTheme = onToggleTheme,
        onReadingSettingsChange = onReadingSettingsChange,
        onAccentSettingsChange = onAccentSettingsChange,
        onResetAppearance = onResetAppearance
    )
}
