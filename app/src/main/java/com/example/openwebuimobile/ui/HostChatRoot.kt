package com.example.openwebuimobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.openwebuimobile.data.OpenWebApi
import com.example.openwebuimobile.ui.auth.AccountScreen
import com.example.openwebuimobile.ui.chat.ChatScreen
import com.example.openwebuimobile.ui.components.AppTopBar
import com.example.openwebuimobile.ui.drawer.DrawerContent
import com.example.openwebuimobile.ui.settings.WebScreen
import com.example.openwebuimobile.ui.settings.SettingsScreen
import com.example.openwebuimobile.ui.settings.DiagnosticsScreen
import com.example.openwebuimobile.ui.admin.AdminScreen
import com.example.openwebuimobile.ui.state.AppScreen
import com.example.openwebuimobile.ui.state.ConnectionStatus
import com.example.openwebuimobile.ui.state.applyProfile
import com.example.openwebuimobile.ui.state.decodeProfiles
import com.example.openwebuimobile.ui.state.cancelAttachmentUpload
import com.example.openwebuimobile.ui.state.deleteChat
import com.example.openwebuimobile.ui.state.deleteProfile
import com.example.openwebuimobile.ui.state.loadCachedModelsAndChats
import com.example.openwebuimobile.ui.state.loadDraftFor
import com.example.openwebuimobile.ui.state.loadRemoteChat
import com.example.openwebuimobile.ui.state.loadRemoteChats
import com.example.openwebuimobile.ui.state.loadServerData
import com.example.openwebuimobile.ui.state.newChat
import com.example.openwebuimobile.ui.state.performLogin
import com.example.openwebuimobile.ui.state.performLogout
import com.example.openwebuimobile.ui.state.refreshKnowledgeAndTools
import com.example.openwebuimobile.ui.state.refreshServerFiles
import com.example.openwebuimobile.ui.state.rememberHostChatState
import com.example.openwebuimobile.ui.state.rememberTrustedCert
import com.example.openwebuimobile.ui.state.retryAttachmentUpload
import com.example.openwebuimobile.ui.state.runAdminAction
import com.example.openwebuimobile.ui.state.saveCurrentDraft
import com.example.openwebuimobile.ui.state.saveOrUpdateProfile
import com.example.openwebuimobile.ui.state.saveServerSettings
import com.example.openwebuimobile.ui.state.sendMessage
import com.example.openwebuimobile.ui.state.startAttachmentUpload
import com.example.openwebuimobile.ui.state.stopSending
import com.example.openwebuimobile.ui.state.switchBranch
import com.example.openwebuimobile.ui.state.regenerateResponse
import com.example.openwebuimobile.ui.state.continueResponse
import com.example.openwebuimobile.ui.state.editUserMessage
import com.example.openwebuimobile.ui.state.deleteMessage
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.openwebuimobile.ui.state.exportActiveChatMarkdown
import com.example.openwebuimobile.ui.state.exportActiveChatText
import com.example.openwebuimobile.ui.state.openShareDialog
import com.example.openwebuimobile.ui.state.refreshShareLink
import com.example.openwebuimobile.ui.state.revokeShareLink
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import com.example.openwebuimobile.ui.state.performApiKeyLogin
import com.example.openwebuimobile.ui.state.performManualTokenLogin
import com.example.openwebuimobile.ui.state.openOidcLogin
import com.example.openwebuimobile.ui.state.setLoginMode
import com.example.openwebuimobile.ui.state.consumeAuthCallbackToken
import com.example.openwebuimobile.ui.state.loadMemories
import com.example.openwebuimobile.ui.state.addMemory
import com.example.openwebuimobile.ui.state.deleteMemory
import com.example.openwebuimobile.ui.state.consumeIncomingShare
import com.example.openwebuimobile.ui.state.applyPendingShareIfAuthorized
import com.example.openwebuimobile.ui.state.applySharePayload
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HostChatRoot(
    darkTheme: Boolean,
    readingSettings: com.example.openwebuimobile.ui.theme.ReadingSettings,
    accentSettings: com.example.openwebuimobile.ui.theme.AccentSettings,
    pendingAuthCallbackToken: String = "",
    onAuthCallbackConsumed: () -> Unit = {},
    pendingSharePayload: com.example.openwebuimobile.ui.state.IncomingSharePayload? = null,
    onSharePayloadConsumed: () -> Unit = {},
    onToggleTheme: () -> Unit,
    onReadingSettingsChange: (com.example.openwebuimobile.ui.theme.ReadingSettings) -> Unit,
    onAccentSettingsChange: (com.example.openwebuimobile.ui.theme.AccentSettings) -> Unit,
    onResetAppearance: () -> Unit
) {
    val s = rememberHostChatState()
    val scope = s.scope

    LaunchedEffect(pendingAuthCallbackToken) {
        if (pendingAuthCallbackToken.isNotBlank()) {
            s.consumeAuthCallbackToken(pendingAuthCallbackToken)
            onAuthCallbackConsumed()
        }
    }

    LaunchedEffect(pendingSharePayload) {
        val payload = pendingSharePayload ?: return@LaunchedEffect
        if (s.authToken.isBlank()) {
            s.pendingSharePayload = payload
            s.screen = com.example.openwebuimobile.ui.state.AppScreen.ACCOUNT
            s.snackbarHostState.showSnackbar("Войдите, чтобы использовать переданный контент")
        } else {
            s.applySharePayload(payload)
        }
        onSharePayloadConsumed()
    }

    LaunchedEffect(s.authToken) {
        if (s.authToken.isNotBlank() && s.pendingSharePayload != null) {
            val payload = s.pendingSharePayload
            s.pendingSharePayload = null
            if (payload != null) s.applySharePayload(payload)
        }
    }
    val pendingExportText = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val exportMdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) {
            runCatching {
                s.context.contentResolver.openOutputStream(uri)?.use { it.write(pendingExportText.value.toByteArray(Charsets.UTF_8)) }
            }.onSuccess { scope.launch { s.snackbarHostState.showSnackbar("Экспорт сохранён") } }
             .onFailure { scope.launch { s.snackbarHostState.showSnackbar("Не удалось сохранить файл") } }
        }
    }
    val exportTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                s.context.contentResolver.openOutputStream(uri)?.use { it.write(pendingExportText.value.toByteArray(Charsets.UTF_8)) }
            }.onSuccess { scope.launch { s.snackbarHostState.showSnackbar("Экспорт сохранён") } }
             .onFailure { scope.launch { s.snackbarHostState.showSnackbar("Не удалось сохранить файл") } }
        }
    }

    LaunchedEffect(Unit) {
        s.loadCachedModelsAndChats()
        val raw = s.secureStore.getString("server_profiles")
        val parsed = s.decodeProfiles(raw)
        if (parsed.isNotEmpty()) {
            s.serverProfiles.clear(); s.serverProfiles.addAll(parsed)
            val active = s.secureStore.getString("active_profile_id")
            val pick = s.serverProfiles.find { it.id == active } ?: s.serverProfiles.firstOrNull()
            if (pick != null) s.applyProfile(pick, load = false)
        }
        if (s.selectedChatId.isBlank() && s.chats.isNotEmpty()) s.selectedChatId = s.chats.first().id
        s.loadDraftFor(s.selectedChatId)
    }

    LaunchedEffect(s.authToken, s.serverUrl) {
        if (s.authToken.isNotBlank()) {
            s.connectionStatus = ConnectionStatus.RECONNECTING
            s.loadServerData(s.api)
        }
    }

    LaunchedEffect(s.drawerState.isOpen, s.authToken, s.serverUrl) {
        if (s.drawerState.isOpen && s.authToken.isNotBlank()) {
            try { s.loadRemoteChats(s.api) } catch (e: Exception) { s.chatsLoadError = e.message ?: "Не удалось загрузить чаты" }
        }
    }

    val showLoginWelcome = s.screen == AppScreen.ACCOUNT && s.accountName.isBlank()

    if (s.showCertWarning) {
        AlertDialog(
            onDismissRequest = { s.showCertWarning = false },
            title = { Text("Проверка сертификата") },
            text = { Text("Сервер использует самоподписанный сертификат. Подтвердите отпечаток перед подключением.\n\nХост: ${s.pendingCertHost}\nSHA-256: ${s.pendingCertFingerprint}") },
            confirmButton = { TextButton(onClick = { if (s.pendingCertHost.isNotBlank() && s.pendingCertFingerprint.isNotBlank()) s.rememberTrustedCert(s.pendingCertHost, s.pendingCertFingerprint); s.showCertWarning = false }) { Text("Доверять сертификату") } },
            dismissButton = { TextButton(onClick = { s.showCertWarning = false }) { Text("Отмена") } }
        )
    }

    if (s.showShareDialog) {
        AlertDialog(
            onDismissRequest = { s.showShareDialog = false },
            title = { Text("Поделиться ссылкой") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (s.shareBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Создание ссылки...")
                        }
                    }
                    if (s.shareError.isNotBlank()) {
                        Text(s.shareError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (s.shareLinkUrl.isNotBlank()) {
                        OutlinedTextField(
                            value = s.shareLinkUrl,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    if (!s.shareBusy && s.shareLinkUrl.isBlank() && s.shareError.isBlank()) {
                        Text("Ссылка не создана.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (s.shareLinkUrl.isNotBlank()) {
                        TextButton(onClick = {
                            val cm = s.context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("HostChat link", s.shareLinkUrl))
                            scope.launch { s.snackbarHostState.showSnackbar("Ссылка скопирована") }
                        }) { Text("Копировать") }
                        TextButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, s.shareLinkUrl)
                            }
                            s.context.startActivity(Intent.createChooser(intent, "Поделиться ссылкой"))
                        }) { Text("Поделиться") }
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { s.refreshShareLink() }, enabled = !s.shareBusy) { Text("Обновить ссылку") }
                    TextButton(onClick = { s.revokeShareLink() }, enabled = !s.shareBusy) { Text("Отозвать доступ") }
                }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = s.drawerState,
        gesturesEnabled = !showLoginWelcome,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp), drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)) {
                DrawerContent(
                    chats = s.chats,
                    selectedChatId = s.selectedChatId,
                    search = s.search,
                    darkTheme = darkTheme,
                    accountName = s.accountName,
                    accountRole = s.accountRole,
                    connectionStatus = s.connectionStatus,
                    isSessionActive = s.authToken.isNotBlank(),
                    chatsLoadError = s.chatsLoadError,
                    serverProfiles = s.serverProfiles,
                    activeProfileId = s.activeProfileId,
                    isTemporaryChat = s.isTemporaryChat,
                    onSearchChange = { s.search = it },
                    onSelectChat = { id ->
                        s.selectedChatId = id
                        s.selectedModel = s.chats.find { it.id == id }?.model.orEmpty()
                        s.screen = AppScreen.CHAT
                        scope.launch { s.chats.find { it.id == id }?.let { s.loadRemoteChat(it) }; s.drawerState.close() }
                    },
                    onSelectProfile = { id -> s.serverProfiles.find { it.id == id }?.let { s.applyProfile(it, load = true); scope.launch { s.drawerState.close() } } },
                    onNewChat = { s.newChat() },
                    onToggleTemporaryChat = { s.isTemporaryChat = !s.isTemporaryChat },
                    onRefreshChats = { scope.launch { try { s.connectionStatus = ConnectionStatus.RECONNECTING; s.loadRemoteChats(s.api) } catch (e: Exception) { s.chatsLoadError = e.message ?: "Не удалось загрузить чаты" } } },
                    onDeleteChat = { id -> s.chats.find { it.id == id }?.let { s.deleteChat(it) } },
                    onAccount = { s.screen = AppScreen.ACCOUNT; scope.launch { s.drawerState.close() } },
                    onSettings = { s.screen = AppScreen.SETTINGS; scope.launch { s.drawerState.close() } },
                    onWeb = { s.screen = AppScreen.WEB; scope.launch { s.drawerState.close() } },
                    onToggleTheme = onToggleTheme
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = s.snackbarHostState, modifier = Modifier.navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp).padding(bottom = if (s.screen == AppScreen.CHAT && !showLoginWelcome) 88.dp else 0.dp)) { data ->
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(modifier = Modifier.widthIn(max = 340.dp).wrapContentWidth(), shape = RoundedCornerShape(24.dp), color = Color(0xFF18181B), contentColor = Color(0xFFF4F4F5), tonalElevation = 0.dp, shadowElevation = 4.dp, border = BorderStroke(1.dp, Color(0x1FFFFFFF))) {
                            Text(text = data.visuals.message, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFF4F4F5), modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0.dp)
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (!showLoginWelcome) {
                    val topBarTitle = when (s.screen) {
                        AppScreen.CHAT -> s.selectedChat?.title?.takeIf { it.isNotBlank() } ?: "Чат"
                        AppScreen.SETTINGS -> "Настройки"
                        AppScreen.ACCOUNT -> "Аккаунт"
                        AppScreen.ADMIN -> "Админ-панель"
                        AppScreen.WEB -> "Веб-интерфейс"
                        AppScreen.DIAGNOSTICS -> "Диагностика сети"
                    }
                    val topBarSubtitle = when (s.screen) {
                        AppScreen.CHAT -> {
                            val model = s.selectedModel.ifBlank { "Модель не выбрана" }
                            if (s.isTemporaryChat) "Временный чат · $model" else model
                        }
                        AppScreen.SETTINGS -> s.serverProfiles.find { it.id == s.activeProfileId }?.name ?: "Профили и подключение"
                        AppScreen.ACCOUNT -> if (s.authToken.isNotBlank()) (s.accountName.ifBlank { "Профиль" }) else "Вход в аккаунт"
                        AppScreen.ADMIN -> "Управление сервером"
                        AppScreen.WEB -> OpenWebApi.normalizeBase(s.serverUrl).ifBlank { "Веб-интерфейс" }
                        AppScreen.DIAGNOSTICS -> OpenWebApi.normalizeBase(s.serverUrl).ifBlank { "Нет адреса" }
                    }
                    AppTopBar(
                        title = topBarTitle,
                        subtitle = topBarSubtitle,
                        selectedModel = s.selectedModel,
                        availableModels = s.availableModels,
                        isAdmin = s.isAdmin,
                        accountName = s.accountName,
                        isChatScreen = s.screen == AppScreen.CHAT,
                        canShareChat = s.screen == AppScreen.CHAT && !s.isTemporaryChat && s.selectedChat?.remoteId?.isNotBlank() == true,
                        onModelsChange = { s.selectedModel = it },
                        onMenuClick = { scope.launch { s.drawerState.open() } },
                        onAccountClick = { s.screen = AppScreen.ACCOUNT },
                        onAdminClick = { s.screen = AppScreen.ADMIN },
                        onSettingsClick = { s.screen = AppScreen.SETTINGS },
                        onWebClick = { s.screen = AppScreen.WEB },
                        onExportMarkdown = {
                            val name = (s.selectedChat?.title?.ifBlank { "chat" } ?: "chat") + ".md"
                            pendingExportText.value = s.exportActiveChatMarkdown()
                            exportMdLauncher.launch(name)
                        },
                        onExportText = {
                            val name = (s.selectedChat?.title?.ifBlank { "chat" } ?: "chat") + ".txt"
                            pendingExportText.value = s.exportActiveChatText()
                            exportTxtLauncher.launch(name)
                        },
                        onShareLink = { s.openShareDialog() }
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (s.screen) {
                        AppScreen.CHAT -> {
                            val currentMessages = s.messages[s.selectedChatId].orEmpty()
                            ChatScreen(
                                messages = currentMessages,
                                draft = s.draft,
                                attachments = s.draftAttachments,
                                tools = s.draftTools,
                                isSending = s.isSending,
                                serverFiles = s.serverFiles,
                                serverFilesQuery = s.serverFilesQuery,
                                serverFilesLoading = s.serverFilesLoading,
                                serverFilesError = s.serverFilesError,
                                knowledgeBases = s.knowledgeBases,
                                serverTools = s.serverTools,
                                onDraftChange = { s.draft = it; s.saveCurrentDraft() },
                                onToolsChange = { s.draftTools = it; s.saveCurrentDraft() },
                                onAddAttachments = { items ->
                                    val existing = s.draftAttachments.map { it.uri + "|" + it.name }.toSet()
                                    val toAdd = items.filter { (it.uri + "|" + it.name) !in existing }
                                    s.draftAttachments = s.draftAttachments + toAdd
                                    s.saveCurrentDraft()
                                    toAdd.forEach { s.startAttachmentUpload(it) }
                                },
                                onRemoveAttachment = { id -> s.cancelAttachmentUpload(id); s.draftAttachments = s.draftAttachments.filterNot { it.id == id }; s.saveCurrentDraft() },
                                onRetryAttachment = { id -> s.retryAttachmentUpload(id) },
                                onPickServerFile = { f ->
                                    val att = com.example.openwebuimobile.data.DraftAttachment(id = "srv-" + f.id, name = f.name, uri = f.id, mimeType = f.mimeType, status = com.example.openwebuimobile.data.AttachmentStatus.READY, source = "server", progress = 100, serverFileId = f.id)
                                    if (s.draftAttachments.none { it.serverFileId == f.id }) { s.draftAttachments = s.draftAttachments + att; s.saveCurrentDraft() }
                                },
                                onOpenServerFiles = { s.refreshServerFiles("") },
                                onServerFilesQueryChange = { s.serverFilesQuery = it; s.refreshServerFiles(it) },
                                onOpenTools = { s.refreshKnowledgeAndTools() },
                                onVoiceTranscribed = { text -> val cur = s.draft.trim(); s.draft = if (cur.isBlank()) text.trim() else cur + "\n" + text.trim(); s.saveCurrentDraft() },
                                api = s.api,
                                authToken = s.authToken,
                                onSend = { s.sendMessage() },
                                onStop = { s.stopSending() },
                                readingSettings = readingSettings,
                                onSwitchBranch = { messageId, delta -> s.switchBranch(messageId, delta) },
                                onRegenerate = { messageId -> s.regenerateResponse(messageId) },
                                onContinue = { messageId -> s.continueResponse(messageId) },
                                onEditUserMessage = { messageId, newContent -> s.editUserMessage(messageId, newContent) },
                                onDeleteMessage = { messageId -> s.deleteMessage(messageId) }
                            )
                        }
                        AppScreen.ACCOUNT -> AccountScreen(
                            accountName = s.accountName,
                            accountEmail = s.accountEmail,
                            accountRole = s.accountRole,
                            serverUrl = s.serverUrl,
                            loginEmail = s.loginEmail,
                            password = s.password,
                            authError = s.authError,
                            authBusy = s.authBusy,
                            showHttpWarning = s.showHttpWarning,
                            pendingHttpHost = s.pendingHttpHost,
                            serverProfiles = s.serverProfiles,
                            activeProfileId = s.activeProfileId,
                            loginMode = s.loginMode,
                            apiKeyLoginInput = s.apiKeyLoginInput,
                            manualOidcTokenInput = s.manualOidcTokenInput,
                            onSelectProfile = { id -> s.serverProfiles.find { it.id == id }?.let { s.applyProfile(it, load = true) } },
                            onServerUrlChange = { s.serverUrl = it },
                            onLoginEmailChange = { s.loginEmail = it },
                            onPasswordChange = { s.password = it },
                            onLogin = { s.performLogin(allowHttp = false) },
                            onConfirmHttp = {
                                when (s.loginMode) {
                                    "api_key" -> s.performApiKeyLogin(allowHttp = true)
                                    "oidc" -> if (s.manualOidcTokenInput.isNotBlank()) s.performManualTokenLogin(allowHttp = true) else s.openOidcLogin()
                                    else -> s.performLogin(allowHttp = true)
                                }
                            },
                            onDismissHttpWarning = { s.showHttpWarning = false; s.pendingHttpHost = "" },
                            onLogout = { s.performLogout() },
                            isAdmin = s.isAdmin,
                            onOpenAdmin = { s.screen = AppScreen.ADMIN },
                            onLoginModeChange = { s.setLoginMode(it) },
                            onApiKeyLoginInputChange = { s.apiKeyLoginInput = it },
                            onManualOidcTokenInputChange = { s.manualOidcTokenInput = it },
                            onApiKeyLogin = { s.performApiKeyLogin(allowHttp = false) },
                            onManualTokenLogin = { s.performManualTokenLogin(allowHttp = false) },
                            onOpenOidcLogin = { s.openOidcLogin() }
                        )
                        AppScreen.ADMIN -> AdminScreen(
                            users = s.adminUsers,
                            currentUserId = s.accountId,
                            currentUserEmail = s.accountEmail,
                            busy = s.adminBusy,
                            error = s.adminError,
                            onRefresh = { s.runAdminAction("Список пользователей обновлён") { client, _ -> s.loadServerData(client) } },
                            onUpdateRole = { userId, role -> s.runAdminAction("Роль пользователя обновлена") { client, token -> client.updateUserRole(token, userId, role) } },
                            onDeleteUser = { userId -> s.runAdminAction("Пользователь удалён") { client, token -> client.deleteUser(token, userId) } },
                            onBack = { s.screen = if (s.authToken.isNotBlank()) AppScreen.ACCOUNT else AppScreen.CHAT }
                        )
                        AppScreen.SETTINGS -> SettingsScreen(
                            serverUrl = s.serverUrl,
                            apiKey = s.apiKey,
                            profileName = s.profileName,
                            profiles = s.serverProfiles,
                            activeProfileId = s.activeProfileId,
                            darkTheme = darkTheme,
                            readingSettings = readingSettings,
                            accentSettings = accentSettings,
                            memories = s.memories,
                            memoriesLoading = s.memoriesLoading,
                            memoriesError = s.memoriesError,
                            memoryDraft = s.memoryDraft,
                            onServerUrlChange = { s.serverUrl = it },
                            onApiKeyChange = { s.apiKey = it },
                            onProfileNameChange = { s.profileName = it },
                            onToggleTheme = onToggleTheme,
                            onOpenWeb = { s.screen = AppScreen.WEB },
                            onSave = { s.saveServerSettings() },
                            onSaveProfile = { s.saveOrUpdateProfile() },
                            onSelectProfile = { id -> s.serverProfiles.find { it.id == id }?.let { s.applyProfile(it, load = true) } },
                            onDeleteProfile = { s.deleteProfile(it) },
                            onOpenDiagnostics = { s.screen = AppScreen.DIAGNOSTICS },
                            onReadingSettingsChange = onReadingSettingsChange,
                            onAccentSettingsChange = onAccentSettingsChange,
                            onResetAppearance = onResetAppearance,
                            onMemoryDraftChange = { s.memoryDraft = it },
                            onLoadMemories = { s.loadMemories() },
                            onAddMemory = { s.addMemory() },
                            onDeleteMemory = { s.deleteMemory(it) }
                        )
                        AppScreen.DIAGNOSTICS -> {
                            val diagEntries by com.example.openwebuimobile.data.NetworkDiagnostics.itemsState.collectAsState()
                            DiagnosticsScreen(
                                baseUrl = s.serverUrl,
                                entries = diagEntries,
                                onBack = { s.screen = AppScreen.SETTINGS },
                                onCheck = { s.runAdminAction("Проверка подключения") { client, _ -> val err = client.checkServerAvailable(); if (err != null) throw com.example.openwebuimobile.data.ApiException(err) } },
                                onCopy = {
                                    val report = com.example.openwebuimobile.data.NetworkDiagnostics.report(s.serverUrl)
                                    val cm = s.context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("HostChat diagnostics", report))
                                    android.widget.Toast.makeText(s.context, "Отчёт скопирован", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                onClear = { com.example.openwebuimobile.data.NetworkDiagnostics.clear() }
                            )
                        }
                        AppScreen.WEB -> WebScreen(url = OpenWebApi.normalizeBase(s.serverUrl), onBack = { s.screen = AppScreen.CHAT })
                    }
                }
            }
        }
    }
}
