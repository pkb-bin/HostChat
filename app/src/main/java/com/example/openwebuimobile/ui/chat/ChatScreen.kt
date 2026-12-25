package com.example.openwebuimobile.ui.chat
import android.view.ViewGroup
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.example.openwebuimobile.ui.settings.*
import com.example.openwebuimobile.ui.drawer.*
import com.example.openwebuimobile.ui.auth.*
import com.example.openwebuimobile.ui.chat.*
import com.example.openwebuimobile.ui.components.*
import com.example.openwebuimobile.ui.state.*

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import android.provider.DocumentsContract
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.openwebuimobile.R
import com.example.openwebuimobile.data.ApiChatMessage
import com.example.openwebuimobile.data.ApiException
import com.example.openwebuimobile.data.AttachmentStatus
import com.example.openwebuimobile.data.CertificateTrustRequiredException
import com.example.openwebuimobile.data.ChatCompletionOptions
import com.example.openwebuimobile.data.ChatDraft
import com.example.openwebuimobile.data.ChatMessage
import com.example.openwebuimobile.data.ChatThread
import com.example.openwebuimobile.data.DraftAttachment
import com.example.openwebuimobile.data.DraftTools
import com.example.openwebuimobile.data.MessageAttachment
import com.example.openwebuimobile.data.MessageRole
import com.example.openwebuimobile.data.NetworkDiagnostics
import com.example.openwebuimobile.data.NetworkDiagnosticEntry
import com.example.openwebuimobile.data.ServerProfile
import com.example.openwebuimobile.data.OpenWebApi
import com.example.openwebuimobile.data.RemoteChat
import com.example.openwebuimobile.data.SecureStore
import com.example.openwebuimobile.data.ServerFileItem
import com.example.openwebuimobile.data.ServerKnowledgeItem
import com.example.openwebuimobile.data.ServerToolItem
import com.example.openwebuimobile.data.ServerUser
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

import com.example.openwebuimobile.data.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.selection.SelectionContainer
import android.widget.Toast

@Composable
internal fun ChatScreen(
    messages: List<ChatMessage>,
    draft: String,
    attachments: List<DraftAttachment>,
    tools: DraftTools,
    isSending: Boolean,
    serverFiles: List<ServerFileItem>,
    serverFilesQuery: String,
    serverFilesLoading: Boolean,
    serverFilesError: String,
    knowledgeBases: List<ServerKnowledgeItem>,
    serverTools: List<ServerToolItem>,
    onDraftChange: (String) -> Unit,
    onToolsChange: (DraftTools) -> Unit,
    onAddAttachments: (List<DraftAttachment>) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onRetryAttachment: (String) -> Unit,
    onPickServerFile: (ServerFileItem) -> Unit,
    onOpenServerFiles: () -> Unit,
    onServerFilesQueryChange: (String) -> Unit,
    onOpenTools: () -> Unit,
    onVoiceTranscribed: (String) -> Unit,
    api: OpenWebApi,
    authToken: String,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onSwitchBranch: (String, Int) -> Unit = { _, _ -> },
    onRegenerate: (String) -> Unit = {},
    onContinue: (String) -> Unit = {},
    onEditUserMessage: (String, String) -> Unit = { _, _ -> },
    onDeleteMessage: (String) -> Unit = {},
    readingSettings: com.example.openwebuimobile.ui.theme.ReadingSettings = com.example.openwebuimobile.ui.theme.ReadingSettings()
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var speakingMessageId by remember { mutableStateOf<String?>(null) }
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }
    var previewAttachment by remember { mutableStateOf<MessageAttachment?>(null) }
    DisposableEffect(Unit) {
        val tts = TextToSpeech(context) { }
        ttsRef.value = tts
        onDispose {
            try { tts.stop() } catch (_: Exception) {}
            try { tts.shutdown() } catch (_: Exception) {}
            ttsRef.value = null
        }
    }
    val isNearBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val total = layout.totalItemsCount
            if (total == 0) return@derivedStateOf true
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= total - 2
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty() && isNearBottom) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        previewAttachment?.let { att ->
            ImageViewerDialog(
                attachment = att,
                onDismiss = { previewAttachment = null }
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("message_list"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillParentMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Начните новый диалог",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { message ->
                        MessageBubble(
                            message = message,
                            isSpeaking = speakingMessageId == message.id,
                            isGenerating = isSending,
                            readingSettings = readingSettings,
                            onOpenImage = { previewAttachment = it },
                            onSwitchBranch = onSwitchBranch,
                            onRegenerate = onRegenerate,
                            onContinue = onContinue,
                            onEditUserMessage = onEditUserMessage,
                            onDeleteMessage = onDeleteMessage,
                            onSpeakToggle = {
                                val tts = ttsRef.value ?: return@MessageBubble
                                if (speakingMessageId == message.id) {
                                    try { tts.stop() } catch (_: Exception) {}
                                    speakingMessageId = null
                                } else {
                                    try { tts.stop() } catch (_: Exception) {}
                                    val textToSpeak = parseAssistantContent(message.text).answer.ifBlank { message.text }
                                        .replace(Regex("```[\\s\\S]*?```"), "Генерация ответа...")
                                        .replace(Regex("[#*_>\\-]"), " ")
                                        .trim()
                                    if (textToSpeak.isBlank()) return@MessageBubble
                                    tts.language = Locale.getDefault()
                                    speakingMessageId = message.id
                                    val params = Bundle()
                                    params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, message.id)
                                    tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                                        override fun onStart(utteranceId: String?) {}
                                        override fun onDone(utteranceId: String?) {
                                            if (speakingMessageId == utteranceId) speakingMessageId = null
                                        }
                                        @Deprecated("Deprecated in Java")
                                        override fun onError(utteranceId: String?) {
                                            if (speakingMessageId == utteranceId) speakingMessageId = null
                                        }
                                    })
                                    @Suppress("DEPRECATION")
                                    tts.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, message.id)
                                }
                            }
                        )
                    }
                }
            }

            if (isSending && !ChatRuntime.sendingStatus.value.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ChatRuntime.sendingStatus.value.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isSending && !ChatRuntime.lastFailedUserText.isNullOrBlank() && messages.lastOrNull()?.role == MessageRole.SYSTEM) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = {
                        val txt = ChatRuntime.lastFailedUserText.orEmpty()
                        if (txt.isNotBlank()) {
                            onDraftChange(txt)
                            ChatRuntime.lastFailedChatId = null
                            ChatRuntime.lastFailedUserText = null
                        }
                    }) { Text("Повторить") }
                }
            }
            Composer(
                draft = draft,
                attachments = attachments,
                tools = tools,
                isSending = isSending,
                serverFiles = serverFiles,
                serverFilesQuery = serverFilesQuery,
                serverFilesLoading = serverFilesLoading,
                serverFilesError = serverFilesError,
                knowledgeBases = knowledgeBases,
                serverTools = serverTools,
                onDraftChange = onDraftChange,
                onToolsChange = onToolsChange,
                onAddAttachments = onAddAttachments,
                onRemoveAttachment = onRemoveAttachment,
                onRetryAttachment = onRetryAttachment,
                onPickServerFile = onPickServerFile,
                onOpenServerFiles = onOpenServerFiles,
                onServerFilesQueryChange = onServerFilesQueryChange,
                onOpenTools = onOpenTools,
                onVoiceTranscribed = onVoiceTranscribed,
                api = api,
                authToken = authToken,
                onSend = onSend,
                onStop = onStop
            )
        }

        if (messages.isNotEmpty() && !isNearBottom) {
            SmallFloatingActionButton(
                onClick = {
                    scope.launch {
                        if (messages.isNotEmpty()) {
                            listState.animateScrollToItem(messages.lastIndex)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 112.dp)
                    .size(40.dp),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Вниз"
                )
            }
        }
    }
}


@Composable
internal fun MessageBubble(
    message: ChatMessage,
    isSpeaking: Boolean = false,
    isGenerating: Boolean = false,
    readingSettings: com.example.openwebuimobile.ui.theme.ReadingSettings = com.example.openwebuimobile.ui.theme.ReadingSettings(),
    onOpenImage: (MessageAttachment) -> Unit = {},
    onSwitchBranch: (String, Int) -> Unit = { _, _ -> },
    onRegenerate: (String) -> Unit = {},
    onContinue: (String) -> Unit = {},
    onEditUserMessage: (String, String) -> Unit = { _, _ -> },
    onDeleteMessage: (String) -> Unit = {},
    onSpeakToggle: () -> Unit = {}
) {
    val messageFontFamily = when (readingSettings.fontFamily) {
        "sans" -> androidx.compose.ui.text.font.FontFamily.SansSerif
        "serif" -> androidx.compose.ui.text.font.FontFamily.Serif
        "mono" -> androidx.compose.ui.text.font.FontFamily.Monospace
        else -> androidx.compose.ui.text.font.FontFamily.Default
    }
    val messageTextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = MaterialTheme.typography.bodyMedium.fontSize * readingSettings.fontScale,
        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * readingSettings.lineHeightMultiplier,
        fontFamily = messageFontFamily
    )
    var editing by androidx.compose.runtime.remember(message.id) { androidx.compose.runtime.mutableStateOf(false) }
    var editText by androidx.compose.runtime.remember(message.id, message.text) { androidx.compose.runtime.mutableStateOf(message.text) }
    val isUser = message.role == MessageRole.USER
    val clipboard = LocalClipboardManager.current

    if (isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Column(
                modifier = Modifier.widthIn(max = 320.dp),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                if (message.attachments.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    MessageAttachmentsBlock(attachments = message.attachments, onOpenImage = onOpenImage, compact = true)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(message.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                    if (message.siblingCount > 1) {
                        IconButton(onClick = { onSwitchBranch(message.id, -1) }, enabled = !isGenerating && message.siblingIndex > 0, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev", modifier = Modifier.size(16.dp)) }
                        Text(text = (message.siblingIndex + 1).toString() + "/" + message.siblingCount.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { onSwitchBranch(message.id, 1) }, enabled = !isGenerating && message.siblingIndex < message.siblingCount - 1, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next", modifier = Modifier.size(16.dp)) }
                    }
                    IconButton(onClick = { editing = !editing; editText = message.text }, enabled = !isGenerating, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(message.text)) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = { onDeleteMessage(message.id) }, enabled = !isGenerating, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp)) }
                }
                if (editing) {
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(value = editText, onValueChange = { editText = it }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 8)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { if (!isGenerating && editText.isNotBlank()) { onEditUserMessage(message.id, editText); editing = false } }, enabled = !isGenerating && editText.isNotBlank()) { Text("Сохранить и отправить") }
                        TextButton(onClick = { editing = false; editText = message.text }) { Text("Отмена") }
                    }
                }
            }
        }
        return
    }

    val parsed = remember(message.text) { parseAssistantContent(message.text) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp)
    ) {
        Text(
            text = when (message.role) {
                MessageRole.USER -> "Вы"
                MessageRole.SYSTEM -> "Система"
                MessageRole.ASSISTANT -> "HostChat"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        if (parsed.thinking.isNotBlank()) {
            ThinkingBlock(text = parsed.thinking)
            Spacer(Modifier.height(8.dp))
        }

        if (parsed.answer.isNotBlank()) {
            MarkdownText(
                text = parsed.answer,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                message.time,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (message.role == MessageRole.ASSISTANT) {
                if (message.siblingCount > 1) {
                    IconButton(onClick = { onSwitchBranch(message.id, -1) }, enabled = !isGenerating && message.siblingIndex > 0, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev", modifier = Modifier.size(16.dp)) }
                    Text(text = (message.siblingIndex + 1).toString() + "/" + message.siblingCount.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { onSwitchBranch(message.id, 1) }, enabled = !isGenerating && message.siblingIndex < message.siblingCount - 1, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next", modifier = Modifier.size(16.dp)) }
                }
                IconButton(onClick = { clipboard.setText(AnnotatedString(parseAssistantContent(message.text).answer.ifBlank { message.text })) }, modifier = Modifier.size(28.dp).testTag("copy_answer")) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Копировать", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onRegenerate(message.id) }, enabled = !isGenerating, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Перегенерировать", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onContinue(message.id) }, enabled = !isGenerating, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Продолжить", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onSpeakToggle, modifier = Modifier.size(28.dp)) {
                    Icon(if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp, contentDescription = if (isSpeaking) "Остановить озвучивание" else "Озвучить", modifier = Modifier.size(16.dp), tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onDeleteMessage(message.id) }, enabled = !isGenerating, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

internal data class AssistantContent(
    val thinking: String = "",
    val answer: String = ""
)

internal fun parseAssistantContent(text: String): AssistantContent {
    val patterns = listOf("think", "thinking", "reasoning")
    for (tag in patterns) {
        val open = "<$tag>"
        val close = "</$tag>"
        val start = text.indexOf(open, ignoreCase = true)
        if (start >= 0) {
            val contentStart = start + open.length
            val end = text.indexOf(close, startIndex = contentStart, ignoreCase = true)
            if (end >= 0) {
                val thinking = text.substring(contentStart, end).trim()
                val answer = (text.substring(0, start) + text.substring(end + close.length)).trim()
                return AssistantContent(thinking = thinking, answer = answer)
            } else {
// Показать превью вложений (картинки/файлы)
                val thinking = text.substring(contentStart).trim()
                val answer = text.substring(0, start).trim()
                return AssistantContent(thinking = thinking, answer = answer)
            }
        }
    }
    return AssistantContent(answer = text)
}


@Composable
internal fun ThinkingBlock(text: String) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (expanded) "Свернуть" else "Показать ещё",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (expanded) "Свернуть" else "Показать ещё",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Composable

internal fun isImageAttachment(att: MessageAttachment): Boolean {
    val mime = att.mimeType.lowercase(Locale.getDefault())
    val name = att.name.lowercase(Locale.getDefault())
    val url = att.url.lowercase(Locale.getDefault())
    return mime.startsWith("image/") || url.startsWith("data:image") ||
        name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
        name.endsWith(".webp") || name.endsWith(".gif") || name.endsWith(".bmp")
}

internal fun fileTypeLabel(name: String, mime: String): String {
    val ext = name.substringAfterLast('.', "").uppercase(Locale.getDefault())
    if (ext.isNotBlank() && ext.length <= 8) return ext
    val m = mime.lowercase(Locale.getDefault())
    return when {
        m.contains("pdf") -> "PDF"
        m.contains("json") -> "JSON"
        m.contains("zip") -> "ZIP"
        m.contains("word") || m.contains("msword") -> "DOC"
        m.contains("sheet") || m.contains("excel") -> "XLS"
        m.startsWith("text/") -> "TXT"
        m.startsWith("audio/") -> "AUDIO"
        m.startsWith("video/") -> "VIDEO"
        m.startsWith("image/") -> "IMG"
        else -> "FILE"
    }
}

internal fun loadBitmapFromAttachment(context: Context, att: MessageAttachment): Bitmap? {
    return runCatching {
        when {
            att.url.startsWith("data:image") -> {
                val b64 = att.url.substringAfter(",", "")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            att.uri.startsWith("content://") || att.uri.startsWith("file://") -> {
                context.contentResolver.openInputStream(Uri.parse(att.uri))?.use { BitmapFactory.decodeStream(it) }
            }
            att.url.startsWith("content://") || att.url.startsWith("file://") -> {
                context.contentResolver.openInputStream(Uri.parse(att.url))?.use { BitmapFactory.decodeStream(it) }
            }
            att.url.startsWith("http://") || att.url.startsWith("https://") -> {
                java.net.URL(att.url).openStream().use { BitmapFactory.decodeStream(it) }
            }
            else -> null
        }
    }.getOrNull()
}

@Composable
internal fun MessageAttachmentsBlock(
    attachments: List<MessageAttachment>,
    onOpenImage: (MessageAttachment) -> Unit,
    compact: Boolean
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        attachments.forEach { att ->
            val isImage = isImageAttachment(att)
            if (isImage) {
                var bitmap by remember(att.url, att.uri, att.serverFileId) { mutableStateOf<Bitmap?>(null) }
                LaunchedEffect(att.url, att.uri, att.serverFileId) {
                    bitmap = withContext(Dispatchers.IO) { loadBitmapFromAttachment(context, att) }
                }
                if (bitmap != null) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 160.dp else 220.dp)
                            .clickable { onOpenImage(att) }
                    ) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = att.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    AttachmentFileCard(att = att)
                }
            } else {
                AttachmentFileCard(att = att)
            }
        }
    }
}

@Composable
internal fun AttachmentFileCard(att: MessageAttachment) {
    val context = LocalContext.current
    val target = att.url.ifBlank { att.uri }
    val canOpen = target.startsWith("http://") || target.startsWith("https://") ||
        target.startsWith("content://") || target.startsWith("file://")
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canOpen) {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (att.mimeType.isNotBlank()) setDataAndType(Uri.parse(target), att.mimeType)
                    }
                    context.startActivity(intent)
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = att.name.ifBlank { "Файл" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = fileTypeLabel(att.name, att.mimeType),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun ImageViewerDialog(attachment: MessageAttachment, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(attachment.url, attachment.uri, attachment.serverFileId) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(attachment.url, attachment.uri, attachment.serverFileId) {
        bitmap = withContext(Dispatchers.IO) { loadBitmapFromAttachment(context, attachment) }
    }
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        val bmp = bitmap ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.scrim) {
            Box(modifier = Modifier.fillMaxSize()) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = attachment.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 5f)
                                    if (scale > 1f) {
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            }
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )
                } else {
                    Text(
                        text = "Изображение",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    IconButton(onClick = {
                        val name = attachment.name.ifBlank { "image_" + System.currentTimeMillis() + ".jpg" }
                        val safe = if (name.contains('.')) name else name + ".jpg"
                        saveLauncher.launch(safe)
                    }) {
                        Icon(Icons.Default.Download, contentDescription = "Сохранить", tint = Color.White)
                    }
                }
            }
        }
    }
}

internal fun codeExtension(language: String): String = when (language.lowercase(Locale.getDefault())) {
    "kt", "kotlin" -> ".kt"
    "java" -> ".java"
    "js", "javascript" -> ".js"
    "ts", "typescript" -> ".ts"
    "py", "python" -> ".py"
    "sh", "bash", "shell", "zsh" -> ".sh"
    "json" -> ".json"
    "xml", "html" -> "." + language.lowercase(Locale.getDefault())
    "yaml", "yml" -> ".yml"
    "md", "markdown" -> ".md"
    "sql" -> ".sql"
    "go" -> ".go"
    "rs", "rust" -> ".rs"
    "c" -> ".c"
    "cpp", "c++" -> ".cpp"
    "cs", "csharp" -> ".cs"
    "swift" -> ".swift"
    "dart" -> ".dart"
    "gradle" -> ".gradle"
    "toml" -> ".toml"
    "csv" -> ".csv"
    else -> ".txt"
}

@Composable
internal fun CodeBlock(language: String, code: String) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember(code) { mutableStateOf(false) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(code.toByteArray()) }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "код" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(code))
                    copied = true
                    scope.launch { delay(1500); copied = false }
                }) {
                    Text(if (copied) "Скопировано" else "Копировать", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = {
                    val ext = codeExtension(language)
                    val name = "snippet_" + System.currentTimeMillis() + ext
                    saveLauncher.launch(name)
                }) {
                    Text("Сохранить", style = MaterialTheme.typography.labelSmall)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = code,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
internal fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium
) {
    val parts = text.split("```")
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEachIndexed { index, part ->
            val raw = part.trim('\n', '\r')
            val value = raw.trim()
            if (value.isEmpty()) return@forEachIndexed

            if (index % 2 == 1) {
                val lines = raw.trimEnd('\n', '\r').lines()
                val first = lines.firstOrNull().orEmpty().trim()
                val isLang = first.isNotEmpty() && first.length <= 32 && first.matches(Regex("[a-zA-Z0-9_+#.\\-]+"))
                val language = if (isLang) first else ""
                val code = if (isLang) lines.drop(1).joinToString("\n").trimEnd() else raw.trim('\n', '\r')
                CodeBlock(language = language, code = code.ifEmpty { value })
            } else {
                MarkdownRichText(text = raw.trim('\n', '\r'), textStyle = textStyle)
            }
        }
    }
}

@Composable
internal fun MarkdownRichText(text: String, textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium) {
    val lines = text.lines()
    var i = 0
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> {
                    i++
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = markdownInline(trimmed.removePrefix("### ").trim()),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = textStyle.fontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    i++
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = markdownInline(trimmed.removePrefix("## ").trim()),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = textStyle.fontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    i++
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = markdownInline(trimmed.removePrefix("# ").trim()),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = textStyle.fontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    i++
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val itemText = trimmed.drop(2).trim()
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp)) {
                        Text("•", style = textStyle, color = if (textStyle.color != androidx.compose.ui.graphics.Color.Unspecified) textStyle.color else MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = markdownInline(itemText),
                            style = textStyle,
                            color = if (textStyle.color != androidx.compose.ui.graphics.Color.Unspecified) textStyle.color else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    i++
                }
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val number = trimmed.substringBefore('.')
                    val itemText = trimmed.substringAfter('.').trim()
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp)) {
                        Text("$number.", style = textStyle, color = if (textStyle.color != androidx.compose.ui.graphics.Color.Unspecified) textStyle.color else MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = markdownInline(itemText),
                            style = textStyle,
                            color = if (textStyle.color != androidx.compose.ui.graphics.Color.Unspecified) textStyle.color else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    i++
                }
                else -> {
                    val paragraph = mutableListOf<String>()
                    while (i < lines.size) {
                        val t = lines[i].trim()
                        if (t.isEmpty() || t.startsWith("#") || t.startsWith("- ") || t.startsWith("* ") || t.matches(Regex("^\\d+\\.\\s+.*"))) break
                        paragraph.add(lines[i].trimEnd())
                        i++
                    }
                    if (paragraph.isNotEmpty()) {
                        Text(
                            text = markdownInline(paragraph.joinToString("\n")),
                            style = textStyle,
                            color = if (textStyle.color != androidx.compose.ui.graphics.Color.Unspecified) textStyle.color else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

internal fun markdownInline(input: String): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < input.length) {
            if (input.startsWith("**", i)) {
                val end = input.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(input.substring(i + 2, end))
                    }
                    i = end + 2
                    continue
                }
            }
            if (input.startsWith("`", i)) {
                val end = input.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x1A888888))) {
                        append(input.substring(i + 1, end))
                    }
                    i = end + 1
                    continue
                }
            }
            if (input.startsWith("*", i) && !input.startsWith("**", i)) {
                val end = input.indexOf('*', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                        append(input.substring(i + 1, end))
                    }
                    i = end + 1
                    continue
                }
            }
            append(input[i])
            i++
        }
    }
}

