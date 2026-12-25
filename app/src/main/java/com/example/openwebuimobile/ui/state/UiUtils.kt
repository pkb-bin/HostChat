package com.example.openwebuimobile.ui.state
import java.io.File
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.compose.ui.viewinterop.AndroidView
import android.view.ViewGroup
import android.webkit.WebViewClient
import android.webkit.WebView
import android.provider.OpenableColumns
import android.media.MediaRecorder
import android.content.pm.PackageManager
import android.Manifest
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import com.example.openwebuimobile.data.*
import com.example.openwebuimobile.ui.settings.*
import com.example.openwebuimobile.ui.drawer.*
import com.example.openwebuimobile.ui.auth.*
import com.example.openwebuimobile.ui.chat.*
import com.example.openwebuimobile.ui.components.*
import com.example.openwebuimobile.ui.state.*

import com.example.openwebuimobile.data.ChatDraft
import com.example.openwebuimobile.data.DraftAttachment
import com.example.openwebuimobile.data.DraftTools
import com.example.openwebuimobile.data.MessageRole
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal fun currentTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

internal fun firstJsonString(obj: JSONObject, vararg keys: String): String {
    for (key in keys) {
        val value = obj.opt(key) ?: continue
        val text = when (value) {
            is String -> value
            is Number -> value.toString()
            is Boolean -> value.toString()
            else -> continue
        }
        if (text.isNotEmpty() && text != "null") return text
    }
    return ""
}

internal fun firstJsonStringOrEmpty(obj: JSONObject?, vararg keys: String): String =
    if (obj == null) "" else firstJsonString(obj, *keys)

internal fun messageRole(value: String): MessageRole? = when (value.lowercase(Locale.getDefault())) {
    "user" -> MessageRole.USER
    "assistant" -> MessageRole.ASSISTANT
    "system" -> MessageRole.SYSTEM
    else -> null
}

internal fun normalizeMessageTimestamp(value: Long): Long = when {
    value <= 0L -> 0L
    value < 10_000_000_000L -> value * 1000L
    else -> value
}

internal fun encodeDraft(draft: ChatDraft): String {
    val obj = JSONObject()
    obj.put("text", draft.text)
    obj.put("web_search", draft.tools.webSearch)
    obj.put("tools_enabled", draft.tools.toolsEnabled)
    obj.put("knowledge_bases", draft.tools.knowledgeBases)
    val arr = JSONArray()
    draft.attachments.forEach { att ->
        val a = JSONObject()
        a.put("id", att.id)
        a.put("name", att.name)
        a.put("uri", att.uri)
        a.put("mime_type", att.mimeType)
        a.put("size_bytes", att.sizeBytes)
        a.put("status", att.status.name)
        a.put("source", att.source)
        a.put("error", att.error)
        a.put("progress", att.progress)
        a.put("server_file_id", att.serverFileId)
        arr.put(a)
    }
    obj.put("attachments", arr)
    return obj.toString()
}

internal fun decodeDraft(raw: String): ChatDraft {
    if (raw.isBlank()) return ChatDraft()
    return try {
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("attachments") ?: JSONArray()
        val attachments = (0 until arr.length()).mapNotNull { i ->
            val a = arr.optJSONObject(i) ?: return@mapNotNull null
            val statusName = a.optString("status", "READY")
            val status = runCatching { com.example.openwebuimobile.data.AttachmentStatus.valueOf(statusName) }
                .getOrDefault(com.example.openwebuimobile.data.AttachmentStatus.READY)
            DraftAttachment(
                id = a.optString("id"),
                name = a.optString("name"),
                uri = a.optString("uri"),
                mimeType = a.optString("mime_type"),
                sizeBytes = a.optLong("size_bytes", 0L),
                status = status,
                source = a.optString("source", "local"),
                error = a.optString("error"),
                progress = a.optInt("progress", if (status == com.example.openwebuimobile.data.AttachmentStatus.READY) 100 else 0),
                serverFileId = a.optString("server_file_id")
            )
        }
        ChatDraft(
            text = obj.optString("text", ""),
            attachments = attachments,
            tools = DraftTools(
                webSearch = obj.optBoolean("web_search", false),
                toolsEnabled = obj.optBoolean("tools_enabled", false),
                knowledgeBases = obj.optBoolean("knowledge_bases", false)
            )
        )
    } catch (_: Exception) {
        ChatDraft()
    }
}

internal fun chatPeriodLabel(updatedAtMs: Long): String {
    val ts = normalizeMessageTimestamp(updatedAtMs)
    if (ts <= 0L) return "Давно"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = ts }
    val sameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return "Сегодня"
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (isYesterday) return "Вчера"
    val daysDiff = ((now.timeInMillis - ts) / (24L * 60L * 60L * 1000L)).toInt()
    return when {
        daysDiff in 2..6 -> "На этой неделе"
        daysDiff in 7..30 -> "Ранее"
        else -> "Давно"
    }
}

internal fun formatMessageTime(timestamp: Long): String = if (timestamp <= 0L) {
    ""
} else {
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
}

internal fun jsonText(value: Any?): String = when (value) {
    null, JSONObject.NULL -> ""
    is String -> value
    is JSONArray -> {
        val parts = ArrayList<String>()
        for (i in 0 until value.length()) {
            val item = value.opt(i)
            when (item) {
                is String -> if (item.isNotBlank()) parts.add(item)
                is JSONObject -> {
                    val t = firstJsonString(item, "text", "content", "value")
                    if (t.isNotBlank()) parts.add(t)
                }
            }
        }
        parts.joinToString("\n")
    }
    is JSONObject -> firstJsonString(value, "text", "content", "value")
    else -> value.toString().takeIf { it != "null" }.orEmpty()
}

internal fun firstModelFromChat(chatObj: JSONObject): String {
    val models = chatObj.optJSONArray("models")
    if (models != null && models.length() > 0) {
        val m = models.opt(0)
        if (m is String && m.isNotBlank()) return m
        if (m is JSONObject) {
            val id = firstJsonString(m, "id", "name", "model")
            if (id.isNotBlank()) return id
        }
    }
    val history = chatObj.optJSONObject("history")
    val messages = history?.optJSONObject("messages")
    if (messages != null) {
        val keys = messages.keys()
        while (keys.hasNext()) {
            val msg = messages.optJSONObject(keys.next()) ?: continue
            val model = firstJsonString(msg, "model", "modelName")
            if (model.isNotBlank()) return model
        }
    }
    return ""
}

internal fun formatDuration(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", m, s)
}

internal fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "?"
    if (parts.size == 1) return parts[0].take(2).uppercase(Locale.getDefault())
    return (parts[0].take(1) + parts[1].take(1)).uppercase(Locale.getDefault())
}

internal fun roleLabel(role: String): String = when (role.lowercase(Locale.getDefault())) {
    "admin" -> "Администратор"
    "user" -> "Пользователь"
    "pending" -> "Ожидает"
    else -> role.ifBlank { "Пользователь" }
}
