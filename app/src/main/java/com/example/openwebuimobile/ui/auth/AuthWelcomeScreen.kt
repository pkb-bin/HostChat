package com.example.openwebuimobile.ui.auth
import android.view.ViewGroup
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions

@Composable
internal fun AccountScreen(
    accountName: String,
    accountEmail: String,
    accountRole: String,
    serverUrl: String,
    loginEmail: String,
    password: String,
    authError: String,
    authBusy: Boolean,
    showHttpWarning: Boolean,
    pendingHttpHost: String,
    serverProfiles: List<ServerProfile>,
    activeProfileId: String,
    loginMode: String = "password",
    apiKeyLoginInput: String = "",
    manualOidcTokenInput: String = "",
    onSelectProfile: (String) -> Unit,
    onServerUrlChange: (String) -> Unit,
    onLoginEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onConfirmHttp: () -> Unit,
    onDismissHttpWarning: () -> Unit,
    onLogout: () -> Unit,
    isAdmin: Boolean = false,
    onOpenAdmin: () -> Unit = {},
    onLoginModeChange: (String) -> Unit = {},
    onApiKeyLoginInputChange: (String) -> Unit = {},
    onManualOidcTokenInputChange: (String) -> Unit = {},
    onApiKeyLogin: () -> Unit = {},
    onManualTokenLogin: () -> Unit = {},
    onOpenOidcLogin: () -> Unit = {}
) {
    if (accountName.isNotBlank()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                initials(accountName),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(accountName, style = MaterialTheme.typography.titleMedium)
                    if (accountEmail.isNotBlank()) {
                        Text(
                            accountEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        roleLabel(accountRole),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(20.dp))
                    if (isAdmin) {
                        OutlinedButton(
                            onClick = onOpenAdmin,
                            shape = MaterialTheme.shapes.extraLarge,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("account_admin")
                        ) {
                            Text(
                                "Админ-панель",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Button(
                        onClick = onLogout,
                        shape = MaterialTheme.shapes.extraLarge,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("logout_account")
                    ) {
                        Text(
                            "Выйти",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        return
    }

    var passwordVisible by remember { mutableStateOf(false) }
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent
    )

    if (showHttpWarning) {
        AlertDialog(
            onDismissRequest = onDismissHttpWarning,
            title = { Text("Подключение по HTTP") },
            text = {
                Text(
                    "HTTP без шифрования небезопасен. Продолжить только для доверенной локальной сети."
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmHttp) { Text("Продолжить") }
            },
            dismissButton = {
                TextButton(onClick = onDismissHttpWarning) { Text("Отмена") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(76.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_hostchat_hc_mark),
                    contentDescription = "HostChat",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(46.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "HostChat",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Подключение к серверу",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(28.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (serverProfiles.isNotEmpty()) {
                    Text("Укажите адрес сервера, email и пароль.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(serverProfiles, key = { it.id }) { profile ->
                            val selected = profile.id == activeProfileId
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectProfile(profile.id) },
                                label = { Text(profile.name, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                )
                            )
                        }
                    }
                }
                val serverFocus = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val emailFocus = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val passFocus = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val apiKeyFocus = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val oidcTokenFocus = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val serverFocused by serverFocus.collectIsFocusedAsState()
                val emailFocused by emailFocus.collectIsFocusedAsState()
                val passFocused by passFocus.collectIsFocusedAsState()
                val apiKeyFocused by apiKeyFocus.collectIsFocusedAsState()
                val oidcTokenFocused by oidcTokenFocus.collectIsFocusedAsState()

                TextField(
                    value = serverUrl,
                    onValueChange = onServerUrlChange,
                    label = { Text("Адрес сервера") },
                    placeholder = { Text("http://192.168.0.10:3000") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors,
                    interactionSource = serverFocus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (serverFocused) MaterialTheme.colorScheme.outline else Color.Transparent, MaterialTheme.shapes.medium)
                        .testTag("login_server_url")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("password" to "Пароль", "api_key" to "API-ключ", "oidc" to "Браузер").forEach { (mode, label) ->
                        FilterChip(
                            selected = loginMode == mode,
                            onClick = { onLoginModeChange(mode) },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                when (loginMode) {
                    "api_key" -> {
                        Text("Введите API-ключ или JWT токен Open WebUI. Ключ проверяется через /api/v1/auths/ и сохраняется только в защищённом хранилище.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        var apiKeyVisible by remember { mutableStateOf(false) }
                        TextField(
                            value = apiKeyLoginInput,
                            onValueChange = onApiKeyLoginInputChange,
                            label = { Text("API-ключ / токен") },
                            placeholder = { Text("sk-... или JWT") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            interactionSource = apiKeyFocus,
                            visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { apiKeyVisible = !apiKeyVisible }) {
                                    Icon(imageVector = if (apiKeyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = if (apiKeyVisible) "Скрыть ключ" else "Показать ключ")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (apiKeyFocused) MaterialTheme.colorScheme.outline else Color.Transparent, MaterialTheme.shapes.medium).testTag("api_key_input")
                        )
                    }
                    "oidc" -> {
                        Text("Войдите через браузер на странице сервера. После входа сервер может вернуть токен в приложение по ссылке hostchat://auth/callback. Если редирект не настроен, вставьте токен вручную.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = onOpenOidcLogin, enabled = !authBusy, modifier = Modifier.fillMaxWidth()) { Text("Продолжить в браузере") }
                        var oidcVisible by remember { mutableStateOf(false) }
                        TextField(
                            value = manualOidcTokenInput,
                            onValueChange = onManualOidcTokenInputChange,
                            label = { Text("Токен (ручная вставка)") },
                            placeholder = { Text("Вставьте JWT/API-ключ") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            interactionSource = oidcTokenFocus,
                            visualTransformation = if (oidcVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { oidcVisible = !oidcVisible }) {
                                    Icon(imageVector = if (oidcVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = if (oidcVisible) "Скрыть токен" else "Показать токен")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (oidcTokenFocused) MaterialTheme.colorScheme.outline else Color.Transparent, MaterialTheme.shapes.medium).testTag("oidc_token_input")
                        )
                    }
                    else -> {
                        TextField(
                            value = loginEmail,
                            onValueChange = onLoginEmailChange,
                            label = { Text("Email") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            interactionSource = emailFocus,
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (emailFocused) MaterialTheme.colorScheme.outline else Color.Transparent, MaterialTheme.shapes.medium).testTag("login_input")
                        )
                        TextField(
                            value = password,
                            onValueChange = onPasswordChange,
                            label = { Text("Пароль") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            interactionSource = passFocus,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = if (passwordVisible) "Скрыть пароль" else "Показать пароль")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (passFocused) MaterialTheme.colorScheme.outline else Color.Transparent, MaterialTheme.shapes.medium).testTag("password_input")
                        )
                    }
                }

                if (authError.isNotBlank()) {
                    Text(text = authError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("login_error"))
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        when (loginMode) {
                            "api_key" -> onApiKeyLogin()
                            "oidc" -> onManualTokenLogin()
                            else -> onLogin()
                        }
                    },
                    enabled = !authBusy && when (loginMode) {
                        "api_key" -> apiKeyLoginInput.isNotBlank()
                        "oidc" -> manualOidcTokenInput.isNotBlank()
                        else -> loginEmail.isNotBlank() && password.isNotBlank()
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("login_button")
                ) {
                    Text(
                        when {
                            authBusy -> "\u041F\u043E\u0434\u043A\u043B\u044E\u0447\u0435\u043D\u0438\u0435..."
                            loginMode == "api_key" -> "\u0412\u043E\u0439\u0442\u0438 \u043F\u043E API-\u043A\u043B\u044E\u0447\u0443"
                            loginMode == "oidc" -> "\u0412\u043E\u0439\u0442\u0438 \u043F\u043E \u0442\u043E\u043A\u0435\u043D\u0443"
                            else -> "\u0412\u043E\u0439\u0442\u0438"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Для самоподписанного сертификата потребуется подтверждение отпечатка.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

