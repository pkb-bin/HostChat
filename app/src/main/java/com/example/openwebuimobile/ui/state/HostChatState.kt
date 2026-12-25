package com.example.openwebuimobile.ui.state

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.openwebuimobile.data.ChatMessage
import com.example.openwebuimobile.data.ChatHistoryState
import com.example.openwebuimobile.data.ChatThread
import com.example.openwebuimobile.data.DraftAttachment
import com.example.openwebuimobile.data.DraftTools
import com.example.openwebuimobile.data.OpenWebApi
import com.example.openwebuimobile.data.SecureStore
import com.example.openwebuimobile.data.ServerFileItem
import com.example.openwebuimobile.data.ServerKnowledgeItem
import com.example.openwebuimobile.data.ServerProfile
import com.example.openwebuimobile.data.ServerToolItem
import com.example.openwebuimobile.data.ServerUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

internal class HostChatState(
    val context: Context,
    val prefs: SharedPreferences,
    val secureStore: SecureStore,
    val scope: CoroutineScope,
    val snackbarHostState: SnackbarHostState,
    val drawerState: DrawerState,
) {
    var screen by mutableStateOf(
        if (secureStore.getString("auth_token").isBlank()) AppScreen.ACCOUNT else AppScreen.CHAT
    )

    val chats = mutableStateListOf<ChatThread>()
    val messages = mutableStateMapOf<String, List<ChatMessage>>()
    val chatHistories = mutableStateMapOf<String, ChatHistoryState>()
    val availableModels = mutableStateListOf<String>()
    val adminUsers = mutableStateListOf<ServerUser>()

    var selectedChatId by mutableStateOf("")
    var selectedModel by mutableStateOf("")
    var draft by mutableStateOf("")
    var draftAttachments by mutableStateOf<List<DraftAttachment>>(emptyList())
    var draftTools by mutableStateOf(DraftTools())
    var isSending by mutableStateOf(false)
    var sendJob by mutableStateOf<Job?>(null)
    var search by mutableStateOf("")

    var serverUrl by mutableStateOf(secureStore.getString("server_url"))
    var apiKey by mutableStateOf(secureStore.getString("api_key"))

    var authToken by mutableStateOf(secureStore.getString("auth_token"))
    var loginMode by mutableStateOf(prefs.getString("login_mode", "password") ?: "password")
    var apiKeyLoginInput by mutableStateOf("")
    var manualOidcTokenInput by mutableStateOf("")

    var pendingSharePayload by mutableStateOf<IncomingSharePayload?>(null)
    var accountId by mutableStateOf(secureStore.getString("account_id"))
    var accountName by mutableStateOf(secureStore.getString("account_name"))
    var accountEmail by mutableStateOf(secureStore.getString("account_email"))
    var accountRole by mutableStateOf(secureStore.getString("account_role"))

    var loginEmail by mutableStateOf(accountEmail)
    var password by mutableStateOf("")
    var authError by mutableStateOf("")
    var authBusy by mutableStateOf(false)
    var showHttpWarning by mutableStateOf(false)
    var pendingHttpHost by mutableStateOf("")
    var isTemporaryChat by mutableStateOf(false)
    var showShareDialog by mutableStateOf(false)
    var shareLinkUrl by mutableStateOf("")
    var shareBusy by mutableStateOf(false)
    var shareError by mutableStateOf("")

    var showCertWarning by mutableStateOf(false)
    var pendingCertHost by mutableStateOf("")
    var pendingCertFingerprint by mutableStateOf("")
    var certTrustVersion by mutableStateOf(0)
    var diagnosticsVersion by mutableStateOf(0)

    val memories = mutableStateListOf<com.example.openwebuimobile.data.OpenWebApi.MemoryItem>()
    var memoriesLoading by mutableStateOf(false)
    var memoriesError by mutableStateOf("")
    var memoryDraft by mutableStateOf("")
    var adminError by mutableStateOf("")
    var adminBusy by mutableStateOf(false)
    var connectionStatus by mutableStateOf(if (authToken.isNotBlank()) ConnectionStatus.RECONNECTING else ConnectionStatus.OFFLINE)
    var chatsLoadError by mutableStateOf("")

    val serverFiles = mutableStateListOf<ServerFileItem>()
    val knowledgeBases = mutableStateListOf<ServerKnowledgeItem>()
    val serverTools = mutableStateListOf<ServerToolItem>()
    var serverFilesQuery by mutableStateOf("")
    var serverFilesLoading by mutableStateOf(false)
    var serverFilesError by mutableStateOf("")
    val uploadJobs = mutableStateMapOf<String, Job>()
    val uploadCallKeys = mutableStateMapOf<String, String>()

    val serverProfiles = mutableStateListOf<ServerProfile>()
    var activeProfileId by mutableStateOf("")
    var profileName by mutableStateOf("")

    val isAdmin: Boolean get() = accountRole.equals("admin", ignoreCase = true)
    val selectedChat: ChatThread? get() = chats.find { it.id == selectedChatId }

    val api: OpenWebApi get() = OpenWebApi(serverUrl, trustedCertFingerprints())
}

@Composable
internal fun rememberHostChatState(): HostChatState {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("openwebui_prefs", Context.MODE_PRIVATE) }
    val secureStore = remember { SecureStore(context) }
    remember {
        val keys = listOf("server_url", "api_key", "auth_token", "account_id", "account_name", "account_email", "account_role")
        val toMigrate = keys.filter { key ->
            val old = prefs.getString(key, null)
            !old.isNullOrEmpty() && secureStore.getString(key).isBlank()
        }
        if (toMigrate.isNotEmpty()) {
            val editor = prefs.edit()
            toMigrate.forEach { key ->
                secureStore.putString(key, prefs.getString(key, "") ?: "")
                editor.remove(key)
            }
            editor.apply()
        }
        true
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    return remember { HostChatState(context, prefs, secureStore, scope, snackbarHostState, drawerState) }
}
