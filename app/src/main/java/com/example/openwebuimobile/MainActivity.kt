package com.example.openwebuimobile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.openwebuimobile.ui.OpenWebUIApp
import com.example.openwebuimobile.ui.state.IncomingSharePayload
import com.example.openwebuimobile.ui.theme.AccentSettings
import com.example.openwebuimobile.ui.theme.OpenWebUITheme
import com.example.openwebuimobile.ui.theme.ReadingSettings

class MainActivity : ComponentActivity() {

    private val pendingAuthCallbackTokenState = mutableStateOf("")
    private val pendingSharePayloadState = mutableStateOf<IncomingSharePayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingAuthCallbackTokenState.value = extractAuthCallbackToken(intent)
        pendingSharePayloadState.value = extractSharePayload(intent)

        val prefs = getSharedPreferences("openwebui_prefs", Context.MODE_PRIVATE)

        setContent {
            var darkTheme by remember {
                mutableStateOf(prefs.getBoolean("dark_theme", false))
            }
            var readingFontScale by remember {
                mutableFloatStateOf(prefs.getFloat("reading_font_scale", 1.0f).coerceIn(0.85f, 1.4f))
            }
            var readingLineHeight by remember {
                mutableFloatStateOf(prefs.getFloat("reading_line_height", 1.25f).coerceIn(1.0f, 1.5f))
            }
            var readingFontFamily by remember {
                mutableStateOf(prefs.getString("reading_font_family", "system") ?: "system")
            }
            var accentMode by remember {
                mutableStateOf(prefs.getString("accent_mode", "mono") ?: "mono")
            }
            var accentPresetId by remember {
                mutableStateOf(prefs.getString("accent_preset_id", "mono") ?: "mono")
            }
            var accentCustomHex by remember {
                mutableStateOf(prefs.getString("accent_custom_hex", "#4F8BFF") ?: "#4F8BFF")
            }

            val reading = ReadingSettings(
                fontScale = readingFontScale,
                lineHeightMultiplier = readingLineHeight,
                fontFamily = readingFontFamily
            )
            val accent = AccentSettings(
                mode = accentMode,
                presetId = accentPresetId,
                customHex = accentCustomHex
            )

            OpenWebUITheme(darkTheme = darkTheme, accent = accent) {
                OpenWebUIApp(
                    darkTheme = darkTheme,
                    readingSettings = reading,
                    accentSettings = accent,
                    pendingAuthCallbackToken = pendingAuthCallbackTokenState.value,
                    onAuthCallbackConsumed = { pendingAuthCallbackTokenState.value = "" },
                    pendingSharePayload = pendingSharePayloadState.value,
                    onSharePayloadConsumed = { pendingSharePayloadState.value = null },
                    onToggleTheme = {
                        darkTheme = !darkTheme
                        prefs.edit().putBoolean("dark_theme", darkTheme).apply()
                    },
                    onReadingSettingsChange = { next ->
                        readingFontScale = next.fontScale.coerceIn(0.85f, 1.4f)
                        readingLineHeight = next.lineHeightMultiplier.coerceIn(1.0f, 1.5f)
                        readingFontFamily = next.fontFamily
                        prefs.edit()
                            .putFloat("reading_font_scale", readingFontScale)
                            .putFloat("reading_line_height", readingLineHeight)
                            .putString("reading_font_family", readingFontFamily)
                            .apply()
                    },
                    onAccentSettingsChange = { next ->
                        accentMode = next.mode
                        accentPresetId = next.presetId
                        accentCustomHex = next.customHex
                        prefs.edit()
                            .putString("accent_mode", accentMode)
                            .putString("accent_preset_id", accentPresetId)
                            .putString("accent_custom_hex", accentCustomHex)
                            .apply()
                    },
                    onResetAppearance = {
                        darkTheme = false
                        readingFontScale = 1.0f
                        readingLineHeight = 1.25f
                        readingFontFamily = "system"
                        accentMode = "mono"
                        accentPresetId = "mono"
                        accentCustomHex = "#4F8BFF"
                        prefs.edit()
                            .putBoolean("dark_theme", false)
                            .putFloat("reading_font_scale", 1.0f)
                            .putFloat("reading_line_height", 1.25f)
                            .putString("reading_font_family", "system")
                            .putString("accent_mode", "mono")
                            .putString("accent_preset_id", "mono")
                            .putString("accent_custom_hex", "#4F8BFF")
                            .apply()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val token = extractAuthCallbackToken(intent)
        if (token.isNotBlank()) pendingAuthCallbackTokenState.value = token
        val share = extractSharePayload(intent)
        if (share != null && !share.isEmpty) pendingSharePayloadState.value = share
    }

    private fun extractAuthCallbackToken(intent: Intent?): String {
        val data = intent?.data ?: return ""
        if (data.scheme != "hostchat" || data.host != "auth") return ""
        if (!data.path.orEmpty().startsWith("/callback")) return ""
        val qp = data.getQueryParameter("token")
            ?: data.getQueryParameter("access_token")
            ?: data.getQueryParameter("jwt")
            ?: data.getQueryParameter("id_token")
        if (!qp.isNullOrBlank()) return qp
        val fragment = data.fragment.orEmpty()
        if (fragment.isBlank()) return ""
        val params = fragment.split("&").mapNotNull {
            val parts = it.split("=", limit = 2)
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toMap()
        return params["token"] ?: params["access_token"] ?: params["jwt"] ?: params["id_token"] ?: ""
    }

    private fun extractSharePayload(intent: Intent?): IncomingSharePayload? {
        if (intent == null) return null
        val action = intent.action ?: return null
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return null

        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            .ifBlank { intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty() }

        val uris = when (action) {
            Intent.ACTION_SEND -> {
                val uri = getParcelableUri(intent, Intent.EXTRA_STREAM)
                listOfNotNull(uri?.toString())
            }
            Intent.ACTION_SEND_MULTIPLE -> getParcelableUriList(intent).map { it.toString() }
            else -> emptyList()
        }.distinct()

        val payload = IncomingSharePayload(text = text, streamUris = uris)
        return if (payload.isEmpty) null else payload
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUri(intent: Intent, key: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(key, Uri::class.java)
        } else {
            intent.getParcelableExtra(key)
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUriList(intent: Intent): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) ?: emptyList()
        } else {
            (intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) ?: emptyList())
        }
    }
}
