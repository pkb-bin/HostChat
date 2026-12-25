package com.example.openwebuimobile.ui.state

import com.example.openwebuimobile.data.DraftTools
import java.io.ByteArrayOutputStream
import android.app.Application
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.widget.Toast
import com.example.openwebuimobile.data.ApiChatMessage
import com.example.openwebuimobile.data.ApiException
import com.example.openwebuimobile.data.AttachmentStatus
import com.example.openwebuimobile.data.CertificateTrustRequiredException
import com.example.openwebuimobile.data.ChatCompletionOptions
import com.example.openwebuimobile.data.ChatDraft
import com.example.openwebuimobile.data.ChatMessage
import com.example.openwebuimobile.data.ChatThread
import com.example.openwebuimobile.data.DraftAttachment
import com.example.openwebuimobile.data.MessageAttachment
import com.example.openwebuimobile.data.MessageRole
import com.example.openwebuimobile.data.OpenWebApi
import com.example.openwebuimobile.data.RemoteChat
import com.example.openwebuimobile.data.SecureStore
import com.example.openwebuimobile.data.ServerProfile
import com.example.openwebuimobile.data.ServerUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID


internal fun HostChatState.trustedCertFingerprints(): Map<String, String> {
        val hosts = secureStore.getStringSet("trusted_cert_hosts")
        return hosts.mapNotNull { host ->
            val fp = secureStore.getString("certfp::$host")
            if (fp.isBlank()) null else host.lowercase() to fp
        }.toMap()
    }

internal fun HostChatState.rememberTrustedCert(host: String, fingerprint: String) {
        val normalizedHost = host.lowercase()
        val hosts = secureStore.getStringSet("trusted_cert_hosts").toMutableSet()
        hosts.add(normalizedHost)
        secureStore.putStringSet("trusted_cert_hosts", hosts)
        secureStore.putString("certfp::$normalizedHost", fingerprint)
        certTrustVersion += 1
    }

internal fun HostChatState.httpHostWithoutConsent(url: String): String? {
        val normalized = OpenWebApi.normalizeBase(url)
        val uri = runCatching { java.net.URI(normalized) }.getOrNull() ?: return null
        if (!uri.scheme.equals("http", ignoreCase = true)) return null
        val host = uri.host?.lowercase(Locale.getDefault()).orEmpty().ifBlank { return null }
        val consented = prefs.getStringSet("http_consent_hosts", emptySet()).orEmpty()
        return if (host in consented) null else host
    }

internal fun HostChatState.rememberHttpConsent(host: String) {
        val current = prefs.getStringSet("http_consent_hosts", emptySet()).orEmpty().toMutableSet()
        current.add(host.lowercase(Locale.getDefault()))
        prefs.edit().putStringSet("http_consent_hosts", current).apply()
    }

internal fun HostChatState.encodeProfiles(list: List<ServerProfile>): String {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("baseUrl", p.baseUrl)
                    .put("token", p.token)
                    .put("accountName", p.accountName)
                    .put("accountEmail", p.accountEmail)
                    .put("accountRole", p.accountRole)
                    .put("httpConsentHost", p.httpConsentHost)
                    .put("trustedCertFingerprint", p.trustedCertFingerprint)
            )
        }
        return arr.toString()
    }

internal fun HostChatState.decodeProfiles(raw: String): List<ServerProfile> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<ServerProfile>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim()
            val url = OpenWebApi.normalizeBase(o.optString("baseUrl"))
            if (id.isBlank() || url.isBlank()) continue
            out.add(
                ServerProfile(
                    id = id,
                    name = o.optString("name").trim().ifBlank { OpenWebApi.hostOf(url).ifBlank { url } },
                    baseUrl = url,
                    token = o.optString("token"),
                    accountName = o.optString("accountName"),
                    accountEmail = o.optString("accountEmail"),
                    accountRole = o.optString("accountRole", "user"),
                    httpConsentHost = o.optString("httpConsentHost"),
                    trustedCertFingerprint = o.optString("trustedCertFingerprint")
                )
            )
        }
        return out
    }

internal fun HostChatState.upsertProfile(list: MutableList<ServerProfile>, profile: ServerProfile) {
        val idx = list.indexOfFirst { it.id == profile.id }
        if (idx >= 0) list[idx] = profile else list.add(0, profile)
    }

internal fun HostChatState.cacheModels() {
        runCatching {
            val arr = JSONArray()
            availableModels.forEach { arr.put(it) }
            secureStore.putCachedModelsJson(arr.toString())
        }
    }
internal fun HostChatState.cacheChats() {
        runCatching {
            val arr = JSONArray()
            chats.forEach { c ->
                arr.put(JSONObject().put("id", c.id).put("remoteId", c.remoteId).put("title", c.title)
                    .put("updatedAt", c.updatedAt).put("model", c.model).put("updatedAtMs", c.updatedAtMs))
            }
            secureStore.putCachedChatsJson(arr.toString())
        }
    }
internal fun HostChatState.loadCachedModelsAndChats() {
        runCatching {
            val m = JSONArray(secureStore.getCachedModelsJson())
            if (availableModels.isEmpty()) {
                for (i in 0 until m.length()) {
                    val v = m.optString(i).trim()
                    if (v.isNotBlank()) availableModels.add(v)
                }
            }
            val c = JSONArray(secureStore.getCachedChatsJson())
            if (chats.isEmpty()) {
                for (i in 0 until c.length()) {
                    val o = c.optJSONObject(i)
                    if (o != null) {
                        val cid = o.optString("id")
                        if (cid.isNotBlank()) {
                            chats.add(
                                ChatThread(
                                    id = cid,
                                    remoteId = o.optString("remoteId"),
                                    title = o.optString("title").ifBlank { "Чат" },
                                    updatedAt = o.optString("updatedAt"),
                                    model = o.optString("model"),
                                    updatedAtMs = o.optLong("updatedAtMs", 0L)
                                )
                            )
                        }
                    }
                }
            }
        }
    }

internal fun HostChatState.persistProfiles() {
        secureStore.putProfilesJson(encodeProfiles(serverProfiles.toList()))
        secureStore.putActiveProfileId(activeProfileId)
    }

internal fun HostChatState.profileFromCurrent(id: String = activeProfileId.ifBlank { "p-" + System.currentTimeMillis() }, name: String = profileName): ServerProfile {
        val normalized = OpenWebApi.normalizeBase(serverUrl)
        val host = OpenWebApi.hostOf(normalized)
        val cert = trustedCertFingerprints()[host].orEmpty()
        val httpHost = runCatching { java.net.URI(normalized).host?.lowercase(java.util.Locale.getDefault()).orEmpty() }.getOrNull().orEmpty()
        val consented = secureStore.getStringSet("http_consent_hosts").contains(httpHost)
        return ServerProfile(
            id = id,
            name = name.trim().ifBlank { host.ifBlank { "Профиль" } },
            baseUrl = normalized,
            token = authToken,
            accountName = accountName,
            accountEmail = accountEmail,
            accountRole = accountRole.ifBlank { "user" },
            httpConsentHost = if (consented) httpHost else "",
            trustedCertFingerprint = cert
        )
    }

internal fun HostChatState.applyProfile(profile: ServerProfile, load: Boolean = true) {
        activeProfileId = profile.id
        profileName = profile.name
        serverUrl = profile.baseUrl
        authToken = profile.token
        accountName = profile.accountName
        accountEmail = profile.accountEmail
        accountRole = profile.accountRole.ifBlank { "user" }
        loginEmail = profile.accountEmail
        selectedModel = ""
        chats.clear(); messages.clear(); selectedChatId = ""; draft = ""; draftAttachments = emptyList(); draftTools = DraftTools()
        availableModels.clear(); adminUsers.clear(); serverFiles.clear(); knowledgeBases.clear(); serverTools.clear()
        adminError = ""; authError = ""
        secureStore.putString("server_url", serverUrl)
        secureStore.putString("api_key", apiKey.trim())
        secureStore.putString("account_name", accountName)
        secureStore.putString("account_email", accountEmail)
        secureStore.putString("account_role", accountRole)
        secureStore.putString("auth_token", authToken)
        secureStore.putActiveProfileId(activeProfileId)
        if (profile.trustedCertFingerprint.isNotBlank()) {
            val host = OpenWebApi.hostOf(profile.baseUrl)
            if (host.isNotBlank()) rememberTrustedCert(host, profile.trustedCertFingerprint)
        }
        if (profile.httpConsentHost.isNotBlank()) rememberHttpConsent(profile.httpConsentHost)
        persistProfiles()
        if (load && authToken.isNotBlank() && serverUrl.isNotBlank()) {
            scope.launch { loadServerData(OpenWebApi(serverUrl, trustedCertFingerprints())) }
        } else {
            connectionStatus = if (authToken.isNotBlank()) ConnectionStatus.RECONNECTING else ConnectionStatus.OFFLINE
        }
    }

internal fun HostChatState.saveOrUpdateProfile() {
        val normalized = OpenWebApi.normalizeBase(serverUrl)
        if (normalized.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("Профиль сохранён") }
            return
        }
        val id = activeProfileId.ifBlank { "p-" + System.currentTimeMillis() }
        val p = profileFromCurrent(id = id, name = profileName)
        val idx = serverProfiles.indexOfFirst { it.id == id }
        if (idx >= 0) serverProfiles[idx] = p else serverProfiles.add(0, p)
        activeProfileId = p.id
        profileName = p.name
        persistProfiles()
        scope.launch { snackbarHostState.showSnackbar("Профиль обновлён") }
    }

internal fun HostChatState.deleteProfile(id: String) {
        val wasActive = id == activeProfileId
        serverProfiles.removeAll { it.id == id }
        if (wasActive) {
            val next = serverProfiles.firstOrNull()
            activeProfileId = next?.id.orEmpty()
            persistProfiles()
            if (next != null) {
                applyProfile(next, load = true)
            } else {
                clearSession(notify = false)
                serverUrl = ""; profileName = ""; activeProfileId = ""
                secureStore.putString("server_url", "")
                secureStore.putActiveProfileId("")
            }
        } else {
            persistProfiles()
        }
    }




internal fun HostChatState.performLogin(allowHttp: Boolean = false) {
        scope.launch {
            val normalized = OpenWebApi.normalizeBase(serverUrl)
            if (normalized.isEmpty()) {
                authError = "Профиль удалён"
                return@launch
            }
            if (loginEmail.isBlank() || password.isBlank()) {
                authError = "Профиль удалён"
                return@launch
            }

            val httpHost = if (allowHttp) null else httpHostWithoutConsent(normalized)
            if (httpHost != null) {
                pendingHttpHost = httpHost
                showHttpWarning = true
                return@launch
            }

            authBusy = true
            authError = ""
            connectionStatus = ConnectionStatus.RECONNECTING
            try {
                val client = OpenWebApi(normalized)
                val availabilityError = client.checkServerAvailable()
                if (availabilityError != null) {
                    authError = availabilityError
                    return@launch
                }

                val result = client.signIn(loginEmail.trim(), password)

                serverUrl = normalized
                authToken = result.token
                accountId = result.user.id
                accountName = result.user.name.ifBlank { result.user.email }
                accountEmail = result.user.email.ifBlank { loginEmail.trim() }
                accountRole = result.user.role.ifBlank { "user" }
                password = ""

                secureStore.putString("server_url", normalized)
                secureStore.putString("account_id", accountId)
                secureStore.putString("account_name", accountName)
                secureStore.putString("account_email", accountEmail)
                secureStore.putString("account_role", accountRole)
                secureStore.putString("auth_token", authToken)

                val pid = activeProfileId.ifBlank { "p-" + System.currentTimeMillis() }
                val prof = profileFromCurrent(id = pid, name = profileName)
                val idxP = serverProfiles.indexOfFirst { it.id == prof.id }
                if (idxP >= 0) serverProfiles[idxP] = prof else serverProfiles.add(0, prof)
                activeProfileId = prof.id
                profileName = prof.name
                persistProfiles()

                screen = AppScreen.CHAT
                loadServerData(client)
            } catch (e: CertificateTrustRequiredException) {
                pendingCertHost = e.host
                pendingCertFingerprint = e.fingerprintSha256
                showCertWarning = true
                authError = "Введите email и пароль"
                connectionStatus = ConnectionStatus.OFFLINE
            } catch (e: ApiException) {
                authError = e.message ?: "Вход..."
                connectionStatus = ConnectionStatus.OFFLINE
            } catch (e: Exception) {
                authError = e.message ?: "Проверка сессии..."
                connectionStatus = ConnectionStatus.OFFLINE
            } finally {
                authBusy = false
            }
        }
    }

internal fun HostChatState.performLogout() {
        scope.launch {
            val token = authToken
            if (token.isNotBlank() && OpenWebApi.normalizeBase(serverUrl).isNotEmpty()) {
                try {
                    OpenWebApi(serverUrl).signOut(token)
                } catch (_: Exception) {
                    //
                }
            }
            clearSession(notify = false)
            screen = AppScreen.ACCOUNT
            snackbarHostState.showSnackbar("Сессия не подтверждена")
        }
    }

internal fun HostChatState.saveServerSettings() {
        val normalized = OpenWebApi.normalizeBase(serverUrl)
        val previous = secureStore.getString("server_url")
        serverUrl = normalized
        secureStore.putString("server_url", normalized)
        secureStore.putString("api_key", apiKey.trim())

        // Keep active profile in sync with edited server settings.
        if (activeProfileId.isNotBlank()) {
            val idx = serverProfiles.indexOfFirst { it.id == activeProfileId }
            if (idx >= 0) {
                val updated = serverProfiles[idx].copy(
                    baseUrl = normalized,
                    name = profileName.trim().ifBlank { serverProfiles[idx].name },
                    trustedCertFingerprint = trustedCertFingerprints()[OpenWebApi.hostOf(normalized)].orEmpty(),
                    httpConsentHost = runCatching { java.net.URI(normalized).host?.lowercase(java.util.Locale.getDefault()).orEmpty() }.getOrNull().orEmpty()
                        .let { h -> if (h.isNotBlank() && secureStore.getStringSet("http_consent_hosts").contains(h)) h else serverProfiles[idx].httpConsentHost }
                )
                serverProfiles[idx] = updated
                profileName = updated.name
                persistProfiles()
            }
        }

        scope.launch {
            if (previous != normalized && authToken.isNotBlank()) {
                clearSession(notify = false)
                screen = AppScreen.ACCOUNT
                snackbarHostState.showSnackbar("Вход выполнен")
            } else {
                snackbarHostState.showSnackbar("Вход выполнен, но сессия не подтверждена")
            }
            // Refresh lists for active profile/base URL without restart.
            if (authToken.isNotBlank() && OpenWebApi.normalizeBase(serverUrl).isNotEmpty()) {
                loadServerData(OpenWebApi(serverUrl, trustedCertFingerprints()))
            }
        }
    }

internal fun HostChatState.runAdminAction(
        successMessage: String,
        block: suspend (OpenWebApi, String) -> Unit
    ) {
        scope.launch {
            if (authToken.isBlank()) {
                adminError = "Сначала войдите в аккаунт"
                return@launch
            }
            adminBusy = true
            adminError = ""
            try {
                block(api, authToken)
                loadServerData(api)
                snackbarHostState.showSnackbar(successMessage)
            } catch (e: com.example.openwebuimobile.data.CertificateTrustRequiredException) {
                pendingCertHost = e.host
                pendingCertFingerprint = e.fingerprintSha256
                showCertWarning = true
                adminError = "Проверьте сертификат сервера"
            } catch (e: ApiException) {
                adminError = when (e.code) {
                    401, 403 -> "Недостаточно прав или сессия устарела"
                    else -> e.message ?: "Ошибка запроса к серверу"
                }
            } catch (e: java.net.SocketTimeoutException) {
                adminError = "Таймаут соединения. Проверьте сеть и повторите."
            } catch (e: java.io.IOException) {
                adminError = "Ошибка сети: " + (e.message ?: "нет связи с сервером") + ". Повторите."
            } catch (e: Exception) {
                val msg = e.message ?: "Ошибка сети"
                adminError = if (msg.contains("timeout", true) || msg.contains("timed out", true)) "Таймаут соединения. Проверьте сеть и повторите." else msg
            } finally {
                adminBusy = false
            }
        }
    }

internal fun HostChatState.setLoginMode(mode: String) {
    loginMode = mode
    prefs.edit().putString("login_mode", mode).apply()
}

internal fun HostChatState.performApiKeyLogin(allowHttp: Boolean = false) {
    scope.launch {
        val normalized = OpenWebApi.normalizeBase(serverUrl)
        if (normalized.isEmpty()) { authError = "Укажите адрес сервера"; return@launch }
        val token = apiKeyLoginInput.trim()
        if (token.isBlank()) { authError = "Введите API-ключ или токен"; return@launch }

        val httpHost = if (allowHttp) null else httpHostWithoutConsent(normalized)
        if (httpHost != null) { pendingHttpHost = httpHost; showHttpWarning = true; return@launch }

        authBusy = true
        authError = ""
        connectionStatus = ConnectionStatus.RECONNECTING
        try {
            val client = OpenWebApi(normalized, trustedCertFingerprints())
            val availabilityError = client.checkServerAvailable()
            if (availabilityError != null) { authError = availabilityError; connectionStatus = ConnectionStatus.OFFLINE; return@launch }

            val user = client.currentUser(token)
            serverUrl = normalized
            authToken = token
            accountId = user.id
            accountName = user.name.ifBlank { user.email.ifBlank { "Пользователь" } }
            accountEmail = user.email
            accountRole = user.role.ifBlank { "user" }
            apiKey = token
            apiKeyLoginInput = ""
            secureStore.putString("server_url", normalized)
            secureStore.putString("account_id", accountId)
            secureStore.putString("account_name", accountName)
            secureStore.putString("account_email", accountEmail)
            secureStore.putString("account_role", accountRole)
            secureStore.putString("auth_token", authToken)
            secureStore.putString("api_key", apiKey)

            val pid = activeProfileId.ifBlank { "p-" + System.currentTimeMillis() }
            val prof = profileFromCurrent(id = pid, name = profileName)
            val idxP = serverProfiles.indexOfFirst { it.id == prof.id }
            if (idxP >= 0) serverProfiles[idxP] = prof else serverProfiles.add(0, prof)
            activeProfileId = prof.id
            profileName = prof.name
            persistProfiles()

            screen = AppScreen.CHAT
            loadServerData(client)
        } catch (e: CertificateTrustRequiredException) {
            pendingCertHost = e.host
            pendingCertFingerprint = e.fingerprintSha256
            showCertWarning = true
            authError = "Проверьте сертификат сервера"
            connectionStatus = ConnectionStatus.OFFLINE
        } catch (e: ApiException) {
            authError = e.message ?: "Не удалось войти по API-ключу"
            connectionStatus = ConnectionStatus.OFFLINE
        } catch (e: Exception) {
            authError = e.message ?: "Не удалось войти по API-ключу"
            connectionStatus = ConnectionStatus.OFFLINE
        } finally {
            authBusy = false
        }
    }
}

internal fun HostChatState.performManualTokenLogin(allowHttp: Boolean = false) {
    val token = manualOidcTokenInput.trim()
    if (token.isBlank()) { authError = "Вставьте токен"; return }
    apiKeyLoginInput = token
    performApiKeyLogin(allowHttp)
}

internal fun HostChatState.openOidcLogin() {
    val normalized = OpenWebApi.normalizeBase(serverUrl)
    if (normalized.isEmpty()) { authError = "Укажите адрес сервера"; return }
    val httpHost = httpHostWithoutConsent(normalized)
    if (httpHost != null) { pendingHttpHost = httpHost; showHttpWarning = true; return }
    val url = normalized.trimEnd('/') + "/oauth/oidc/login"
    runCatching {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure {
        authError = "Не удалось открыть браузер"
    }
}

internal fun HostChatState.consumeAuthCallbackToken(token: String) {
    if (token.isBlank()) return
    manualOidcTokenInput = token
    setLoginMode("oidc")
    // Auto-validate token for convenience; token is not logged.
    apiKeyLoginInput = token
    performApiKeyLogin(allowHttp = false)
}

internal fun HostChatState.loadMemories() {
    val token = authToken
    if (token.isBlank()) { memoriesError = "Сначала войдите в аккаунт"; return }
    scope.launch {
        memoriesLoading = true
        memoriesError = ""
        try {
            val list = OpenWebApi(serverUrl, trustedCertFingerprints()).listMemories(token)
            memories.clear()
            memories.addAll(list)
        } catch (e: ApiException) {
            val msg = e.message ?: "Не удалось загрузить память"
            memoriesError = if (e.code == 404 || e.code == 405 || e.code == 501) "Память отключена или не поддерживается на сервере" else msg
        } catch (e: Exception) {
            memoriesError = e.message ?: "Не удалось загрузить память"
        } finally {
            memoriesLoading = false
        }
    }
}

internal fun HostChatState.addMemory() {
    val token = authToken
    val content = memoryDraft.trim()
    if (token.isBlank()) { memoriesError = "Сначала войдите в аккаунт"; return }
    if (content.isBlank()) return
    scope.launch {
        memoriesLoading = true
        memoriesError = ""
        try {
            val item = OpenWebApi(serverUrl, trustedCertFingerprints()).addMemory(token, content)
            if (memories.none { it.id == item.id && item.id.isNotBlank() }) memories.add(0, item)
            memoryDraft = ""
        } catch (e: ApiException) {
            val msg = e.message ?: "Не удалось добавить память"
            memoriesError = if (e.code == 404 || e.code == 405 || e.code == 501) "Память отключена или не поддерживается на сервере" else msg
        } catch (e: Exception) {
            memoriesError = e.message ?: "Не удалось добавить память"
        } finally {
            memoriesLoading = false
        }
    }
}

internal fun HostChatState.deleteMemory(id: String) {
    val token = authToken
    if (token.isBlank() || id.isBlank()) return
    scope.launch {
        memoriesLoading = true
        memoriesError = ""
        try {
            OpenWebApi(serverUrl, trustedCertFingerprints()).deleteMemory(token, id)
            memories.removeAll { it.id == id }
        } catch (e: ApiException) {
            val msg = e.message ?: "Не удалось удалить память"
            memoriesError = if (e.code == 404 || e.code == 405 || e.code == 501) "Память отключена или не поддерживается на сервере" else msg
        } catch (e: Exception) {
            memoriesError = e.message ?: "Не удалось удалить память"
        } finally {
            memoriesLoading = false
        }
    }
}
