package com.example.openwebuimobile.ui.chat
import android.view.ViewGroup
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.input.KeyboardType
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
import android.widget.Toast
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.semantics.Role

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Composer(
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
    onStop: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var showAttachSheet by remember { mutableStateOf(false) }
    var showServerFilesSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showMicPermissionInfo by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isTranscribing by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableStateOf(0) }
    val recorderRef = remember { mutableStateOf<MediaRecorder?>(null) }
    val recordFileRef = remember { mutableStateOf<File?>(null) }
    val speechRecognizerRef = remember { mutableStateOf<SpeechRecognizer?>(null) }
    val attachSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val serverFilesSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val toolsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun releaseRecorder(deleteFile: Boolean) {
        val rec = recorderRef.value
        recorderRef.value = null
        try {
            if (rec != null) {
                try { rec.stop() } catch (_: Exception) {}
                try { rec.reset() } catch (_: Exception) {}
                try { rec.release() } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
        val f = recordFileRef.value
        recordFileRef.value = null
        if (deleteFile) {
            try { f?.delete() } catch (_: Exception) {}
        }
    }

    fun stopSpeechRecognizer() {
        val sr = speechRecognizerRef.value
        speechRecognizerRef.value = null
        try { sr?.stopListening() } catch (_: Exception) {}
        try { sr?.cancel() } catch (_: Exception) {}
        try { sr?.destroy() } catch (_: Exception) {}
    }

    fun startSystemSpeechFallback() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceStatus = "Отправка..."
            isTranscribing = false
            return
        }
        try {
            stopSpeechRecognizer()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizerRef.value = sr
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { voiceStatus = "Слушаю..." }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { voiceStatus = "Остановить" }
                override fun onError(error: Int) {
                    voiceStatus = "Отправить"
                    isTranscribing = false
                    stopSpeechRecognizer()
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty().trim()
                    if (text.isNotBlank()) {
                        onVoiceTranscribed(text)
                        voiceStatus = null
                    } else {
                        voiceStatus = "Речь не распознана"
                    }
                    isTranscribing = false
                    stopSpeechRecognizer()
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            isTranscribing = true
            voiceStatus = "Слушаю..."
            sr.startListening(intent)
        } catch (_: Exception) {
            voiceStatus = "Не удалось распознать речь"
            isTranscribing = false
            stopSpeechRecognizer()
        }
    }

    fun startRecording() {
        if (isRecording || isTranscribing) return
        voiceStatus = null
        try {
            val file = File(context.cacheDir, "voice_" + System.currentTimeMillis() + ".m4a")
            val recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recordFileRef.value = file
            recorderRef.value = recorder
            recordSeconds = 0
            isRecording = true
        } catch (_: Exception) {
            releaseRecorder(deleteFile = true)
            isRecording = false
            voiceStatus = "Не удалось начать запись"
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startRecording()
        } else {
            voiceStatus = "Нужен доступ к микрофону"
            showMicPermissionInfo = true
        }
    }

    fun onMicClick() {
        if (isRecording || isTranscribing) return
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) startRecording() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun cancelRecording() {
        releaseRecorder(deleteFile = true)
        isRecording = false
        recordSeconds = 0
        voiceStatus = null
    }

    fun confirmRecording() {
        val file = recordFileRef.value
        val rec = recorderRef.value
        recorderRef.value = null
        try {
            try { rec?.stop() } catch (_: Exception) {}
            try { rec?.reset() } catch (_: Exception) {}
            try { rec?.release() } catch (_: Exception) {}
        } catch (_: Exception) {}
        isRecording = false
        recordSeconds = 0
        if (file == null || !file.exists() || file.length() <= 0L) {
            try { file?.delete() } catch (_: Exception) {}
            recordFileRef.value = null
            voiceStatus = "Инструменты"
            return
        }
        if (authToken.isBlank()) {
            try { file.delete() } catch (_: Exception) {}
            recordFileRef.value = null
            startSystemSpeechFallback()
            return
        }
        isTranscribing = true
        voiceStatus = "Веб-поиск"
        scope.launch {
            try {
                val text = api.transcribeAudio(authToken, file, "audio/mp4")
                try { file.delete() } catch (_: Exception) {}
                recordFileRef.value = null
                if (text.isNotBlank()) {
                    onVoiceTranscribed(text)
                    voiceStatus = null
                } else {
                    voiceStatus = "Инструменты сервера"
                }
                isTranscribing = false
            } catch (_: Exception) {
                try { file.delete() } catch (_: Exception) {}
                recordFileRef.value = null
                // Fallback to system SpeechRecognizer when server STT unavailable
                startSystemSpeechFallback()
            }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000)
            if (isRecording) recordSeconds += 1
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (isRecording) {
                    releaseRecorder(deleteFile = true)
                    isRecording = false
                    recordSeconds = 0
                    voiceStatus = null
                }
                if (speechRecognizerRef.value != null) {
                    stopSpeechRecognizer()
                    isTranscribing = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releaseRecorder(deleteFile = true)
            stopSpeechRecognizer()
        }
    }

    fun queryMeta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "Базы знаний" }
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameIdx >= 0) name = c.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = c.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNullOrEmpty()) return@rememberLauncherForActivityResult
        val items = uris.mapIndexed { idx, uri ->
            val (name, size) = queryMeta(uri)
            DraftAttachment(
                id = "att-" + System.currentTimeMillis() + "-" + idx + "-" + uri.hashCode(),
                name = name,
                uri = uri.toString(),
                mimeType = context.contentResolver.getType(uri).orEmpty().ifBlank { "image/*" },
                sizeBytes = size,
                status = AttachmentStatus.READY,
                source = "media"
            )
        }
        onAddAttachments(items)
    }

    val pickDocuments = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNullOrEmpty()) return@rememberLauncherForActivityResult
        val items = uris.mapIndexed { idx, uri ->
            val (name, size) = queryMeta(uri)
            DraftAttachment(
                id = "att-" + System.currentTimeMillis() + "-" + idx + "-" + uri.hashCode(),
                name = name,
                uri = uri.toString(),
                mimeType = context.contentResolver.getType(uri).orEmpty(),
                sizeBytes = size,
                status = AttachmentStatus.READY,
                source = "document"
            )
        }
        onAddAttachments(items)
    }

    if (showMicPermissionInfo) {
        AlertDialog(
            onDismissRequest = { showMicPermissionInfo = false },
            title = { Text("Доступ к микрофону") },
            text = { Text("Разрешите доступ к микрофону, чтобы использовать голосовой ввод.") },
            confirmButton = { TextButton(onClick = { showMicPermissionInfo = false }) { Text("Понятно") } }
        )
    }

    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = attachSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Добавить вложение", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                NavigationDrawerItem(selected = false, onClick = { showAttachSheet = false; pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, icon = { Icon(Icons.Default.Image, contentDescription = null) }, label = { Text("Фото и скриншоты") }, modifier = Modifier.padding(vertical = 2.dp))
                NavigationDrawerItem(selected = false, onClick = { showAttachSheet = false; pickDocuments.launch(arrayOf("*/*")) }, icon = { Icon(Icons.Default.Description, contentDescription = null) }, label = { Text("Документы и код") }, modifier = Modifier.padding(vertical = 2.dp))
                NavigationDrawerItem(selected = false, onClick = { showAttachSheet = false; showServerFilesSheet = true; onOpenServerFiles() }, icon = { Icon(Icons.Default.InsertDriveFile, contentDescription = null) }, label = { Text("Файлы на сервере") }, modifier = Modifier.padding(vertical = 2.dp))
                NavigationDrawerItem(selected = false, onClick = { showAttachSheet = false; showToolsSheet = true; onOpenTools() }, icon = { Icon(Icons.Default.Tune, contentDescription = null) }, label = { Text("Поиск и инструменты") }, modifier = Modifier.padding(vertical = 2.dp))
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showServerFilesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showServerFilesSheet = false },
            sheetState = serverFilesSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Файлы на сервере", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = serverFilesQuery,
                    onValueChange = onServerFilesQueryChange,
                    placeholder = { Text("Поиск файлов") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                when {
                    serverFilesLoading -> {
                        Row(modifier = Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Загрузка...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    serverFilesError.isNotBlank() -> {
                        Text(serverFilesError, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 16.dp))
                    }
                    serverFiles.isEmpty() -> {
                        Text("Файлы не найдены", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                    }
                    else -> {
                        LazyColumn {
                            items(serverFiles, key = { it.id.ifBlank { it.name } }) { file ->
                                NavigationDrawerItem(
                                    selected = false,
                                    onClick = { onPickServerFile(file); showServerFilesSheet = false },
                                    icon = { Icon(Icons.Default.InsertDriveFile, contentDescription = null) },
                                    label = { Text(file.name, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            sheetState = toolsSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Инструменты для этого сообщения", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Выберите, что использовать при отправке.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                ToolToggleRow("Веб-поиск", "Разрешить модели искать в интернете", tools.webSearch) { onToolsChange(tools.copy(webSearch = it)) }
                ToolToggleRow("Инструменты сервера", if (serverTools.isEmpty()) "Нет доступных инструментов" else "Доступно: ${serverTools.size}", tools.toolsEnabled) { onToolsChange(tools.copy(toolsEnabled = it)) }
                ToolToggleRow("Базы знаний", if (knowledgeBases.isEmpty()) "Нет доступных баз знаний" else "Доступно: ${knowledgeBases.size}", tools.knowledgeBases) { onToolsChange(tools.copy(knowledgeBases = it)) }
                if (serverTools.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Инструменты: " + serverTools.take(5).joinToString { it.name } + if (serverTools.size > 5) "…" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (knowledgeBases.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Базы знаний: " + knowledgeBases.take(5).joinToString { it.name } + if (knowledgeBases.size > 5) "…" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    val activeToolChips = buildList {
        if (tools.webSearch) add("веб-поиск")
        if (tools.toolsEnabled) add("инструменты")
        if (tools.knowledgeBases) add("базы знаний")
    }
    val hasBlockingAttachments = attachments.any { it.status == AttachmentStatus.UPLOADING || it.status == AttachmentStatus.QUEUED || it.status == AttachmentStatus.ERROR }
    val canSend = draft.isNotBlank() && !hasBlockingAttachments && !isRecording && !isTranscribing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        IconButton(
            onClick = { showAttachSheet = true },
            modifier = Modifier.size(48.dp).testTag("attach"),
            enabled = !isRecording && !isTranscribing
        ) {
            Icon(Icons.Default.Add, contentDescription = "Действие", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.width(4.dp))

        Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if ((attachments.isNotEmpty() || activeToolChips.isNotEmpty()) && !isRecording) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeToolChips.forEach { label -> ActiveToolChip(label = label) }
                        attachments.forEach { attachment ->
                            AttachmentPreviewChip(
                                attachment = attachment,
                                onRemove = { onRemoveAttachment(attachment.id) },
                                onRetry = { onRetryAttachment(attachment.id) }
                            )
                        }
                    }
                }

                if (isRecording) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(MaterialTheme.colorScheme.error, CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Запись " + formatDuration(recordSeconds),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { cancelRecording() }) {
                            Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    TextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        placeholder = { Text(if (isTranscribing) "Распознавание..." else "Сообщение...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth().testTag("message_input"),
                        enabled = !isTranscribing,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        minLines = 1,
                        maxLines = 6
                    )
                }

                if (!voiceStatus.isNullOrBlank() && !isRecording) {
                    Text(
                        text = voiceStatus.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        when {
            isSending -> {
                FilledIconButton(onClick = onStop, modifier = Modifier.size(48.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Icon(Icons.Default.Stop, contentDescription = "Остановить")
                }
            }
            isRecording -> {
                FilledIconButton(onClick = { confirmRecording() }, modifier = Modifier.size(48.dp).testTag("voice_confirm"), colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)) {
                    Icon(Icons.Default.Check, contentDescription = "Готово")
                }
            }
            isTranscribing -> {
                Surface(modifier = Modifier.size(48.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
            }
            !canSend && draft.isBlank() && !hasBlockingAttachments -> {
                IconButton(onClick = { onMicClick() }, modifier = Modifier.size(48.dp).testTag("voice_record")) {
                    Icon(Icons.Default.Mic, contentDescription = "Голосовой ввод", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            else -> {
                FilledIconButton(onClick = onSend, modifier = Modifier.size(48.dp).testTag("send_message"), enabled = canSend, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                }
            }
        }
    }
}


@Composable
internal fun ActiveToolChip(label: String) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), maxLines = 1)
    }
}

@Composable
internal fun AttachmentPreviewChip(
    attachment: DraftAttachment,
    onRemove: () -> Unit,
    onRetry: () -> Unit
) {
    val statusText = when (attachment.status) {
        AttachmentStatus.QUEUED -> "В очереди"
        AttachmentStatus.UPLOADING -> if (attachment.progress > 0) "${attachment.progress}%" else "Загрузка"
        AttachmentStatus.READY -> "Готово"
        AttachmentStatus.ERROR -> "Ошибка"
    }
    val statusColor = when (attachment.status) {
        AttachmentStatus.ERROR -> MaterialTheme.colorScheme.error
        AttachmentStatus.READY -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.widthIn(max = 150.dp)) {
                Text(text = attachment.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = statusText, style = MaterialTheme.typography.labelSmall, color = statusColor, maxLines = 1)
                    if (attachment.status == AttachmentStatus.ERROR) {
                        Spacer(Modifier.width(6.dp))
                        Text(text = "Повторить", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onRetry))
                    }
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Удалить", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun ToolToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

