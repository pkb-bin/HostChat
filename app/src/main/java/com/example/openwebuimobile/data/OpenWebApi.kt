package com.example.openwebuimobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.buffer
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.X509TrustManager

class ApiException(message: String, val code: Int = 0) : Exception(message)

class CertificateTrustRequiredException(
    val host: String,
    val fingerprintSha256: String,
    message: String = "Сертификат сервера не является доверенным"
) : Exception(message)

data class ServerUser(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "",
    val profileImageUrl: String = "",
    val createdAtMs: Long = 0L,
    val lastActiveAtMs: Long = 0L,
    val oauthSub: String = ""
) {
    val isAdmin: Boolean get() = role.equals("admin", ignoreCase = true)
}

data class LoginResult(
    val token: String,
    val user: ServerUser
)

data class ApiChatMessage(
    val role: String,
    val content: String
)

data class ServerFileItem(
    val id: String,
    val name: String,
    val mimeType: String = ""
)

data class ServerToolItem(
    val id: String,
    val name: String
)

data class ServerKnowledgeItem(
    val id: String,
    val name: String
)

data class ChatCompletionOptions(
    val fileIds: List<String> = emptyList(),
    val imageDataUrls: List<String> = emptyList(),
    val webSearch: Boolean = false,
    val toolsEnabled: Boolean = false,
    val knowledgeBaseIds: List<String> = emptyList(),
    val toolIds: List<String> = emptyList()
)

data class RemoteChat(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val chat: JSONObject,
    val currentMessageId: String = ""
)

object NetworkDiagnostics {
    private val lock = Any()
    private val entries = ArrayDeque<NetworkDiagnosticEntry>(25)
    private val _itemsState = kotlinx.coroutines.flow.MutableStateFlow<List<NetworkDiagnosticEntry>>(emptyList())
    val itemsState: kotlinx.coroutines.flow.StateFlow<List<NetworkDiagnosticEntry>> = _itemsState

    fun record(entry: NetworkDiagnosticEntry) {
        val snapshot = synchronized(lock) {
            if (entries.size >= 25) entries.removeFirst()
            entries.addLast(entry)
            entries.toList()
        }
        _itemsState.value = snapshot
    }

    fun snapshot(): List<NetworkDiagnosticEntry> = _itemsState.value

    fun clear() {
        synchronized(lock) { entries.clear() }
        _itemsState.value = emptyList()
    }

    fun report(baseUrl: String): String {
        val items = snapshot()
        val sb = StringBuilder()
        sb.appendLine("HostChat — диагностика сети")
        sb.appendLine("Адрес сервера: " + OpenWebApi.normalizeBase(baseUrl).ifBlank { "(не задан)" })
        sb.appendLine("Время: " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date()))
        sb.appendLine("Записей: " + items.size + " (последние 25)")
        if (items.isEmpty()) {
            sb.appendLine("Нет записей.")
        } else {
            items.forEachIndexed { i, e ->
                val status = e.statusCode?.toString() ?: "-"
                val err = e.error.ifBlank { "-" }
                val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(e.timestampMs))
                sb.appendLine((i + 1).toString() + ". [" + time + "] " + e.method + " " + e.path + " -> " + status + ", " + e.durationMs + " ms, ошибка: " + err)
            }
        }
        return sb.toString().trimEnd()
    }
}

class OpenWebApi(
    baseUrl: String,
    trustedHostFingerprints: Map<String, String> = emptyMap()
) {

    private val base = normalizeBase(baseUrl)
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val trustedHost = hostOf(base)
    private val trustedFingerprint = trustedHostFingerprints[trustedHost]?.uppercase()

    // Быстрый клиент для обычных запросов (проверки, списки, CRUD).
    private val client: OkHttpClient = buildClient(trustedHost, trustedFingerprint, readTimeoutSeconds = 30)
    // Клиент для генерации: модель может долго "прогреваться" до первого токена.
    private val completionClient: OkHttpClient = buildClient(
        pinnedHost = trustedHost,
        fingerprint = trustedFingerprint,
        readTimeoutSeconds = 600,
        writeTimeoutSeconds = 60,
        callTimeoutSeconds = 0
    )

    companion object {
        fun normalizeBase(input: String): String {
            var value = input.trim().trimEnd('/')
            if (value.isEmpty()) return ""
            if (!value.contains("://")) value = "http://$value"
            return value
        }

        fun hostOf(url: String): String {
            return try {
                java.net.URI(normalizeBase(url)).host?.lowercase().orEmpty()
            } catch (_: Exception) {
                ""
            }
        }

        fun sha256Fingerprint(cert: X509Certificate): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            return digest.joinToString(":") { "%02X".format(it) }
        }
    }

    suspend fun signIn(email: String, password: String): LoginResult = withContext(Dispatchers.IO) {
        if (base.isEmpty()) throw ApiException("Укажите адрес сервера")

        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .toString()

        val text = withFallback(
            listOf("/api/v1/auths/signin", "/api/auths/auth")
        ) { path -> executeText(post(path, body)) }

        val obj = JSONObject(text)
        val token = firstString(obj, "token", "access_token", "jwt")
        if (token.isEmpty()) {
            val nextStep = firstString(obj, "next_step")
            if (nextStep.isNotEmpty()) {
                throw ApiException("Требуется дополнительный шаг входа ($nextStep). Войдите через веб-интерфейс.")
            }
            throw ApiException("Сервер не вернул токен авторизации")
        }

        val userObject = obj.optJSONObject("user") ?: obj
        LoginResult(token, parseUser(userObject, fallbackEmail = email))
    }

    suspend fun signOut(token: String) = withContext(Dispatchers.IO) {
        if (base.isEmpty() || token.isEmpty()) return@withContext
        try {
            withFallback(
                listOf("/api/v1/auths/signout", "/api/auths/signout")
            ) { path -> executeText(post(path, "{}", token)) }
        } catch (_: Exception) {
            // Выход локально выполняем в любом случае.
        }
    }

    suspend fun currentUser(token: String): ServerUser = withContext(Dispatchers.IO) {
        val text = withFallback(
            listOf("/api/v1/auths/", "/api/auths/")
        ) { path -> executeText(get(path, token)) }
        parseUser(asJsonObject(text))
    }

    suspend fun listUsers(token: String): List<ServerUser> = withContext(Dispatchers.IO) {
        // Open WebUI /api/v1/users/all returns the complete list without pagination.
        val all = try {
            val text = executeText(get("/api/v1/users/all", token, noCache = true))
            val (users, allTotal) = parseUsersPayload(text)
            if (allTotal != null && users.size < allTotal) null else users
        } catch (e: ApiException) {
            if (e.code == 401 || e.code == 403) throw e
            null
        } catch (e: CertificateTrustRequiredException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (all != null && all.isNotEmpty()) return@withContext all

        // Fallback: paginate /api/v1/users/?page=N using the server's "total" field.
        val unique = LinkedHashMap<String, ServerUser>()
        var total: Int? = null
        for (page in 1..50) {
            val text = executeText(get("/api/v1/users/?page=$page", token, noCache = true))
            val (users, pageTotal) = parseUsersPayload(text)
            if (total == null && pageTotal != null) total = pageTotal
            var added = 0
            for (user in users) {
                val key = user.id.ifBlank { user.email.ifBlank { user.name } }
                if (key.isNotBlank() && !unique.containsKey(key)) {
                    unique[key] = user
                    added++
                }
            }
            if (users.isEmpty() || added == 0) break
            val expected = total
            if (expected != null && unique.size >= expected) break
            if (expected == null && users.size < 30) break
        }
        unique.values.toList()
    }

    private fun parseUsersPayload(text: String): Pair<List<ServerUser>, Int?> {
        val trimmed = text.trimStart()
        if (trimmed.startsWith("[")) {
            val array = runCatching { JSONArray(text) }.getOrDefault(JSONArray())
            val list = (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { parseUser(it) }
            }
            return list to list.size
        }
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: return emptyList<ServerUser>() to null
        val array = obj.optJSONArray("users")
            ?: obj.optJSONArray("data")
            ?: obj.optJSONArray("items")
            ?: JSONArray()
        val total = obj.optInt("total", -1).takeIf { it > 0 }
        val list = (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let { parseUser(it) }
        }
        return list to total
    }

    suspend fun updateUserRole(token: String, userId: String, role: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("id", userId).put("role", role).toString()
        executeText(post("/api/v1/users/update/role", body, token))
        Unit
    }

    suspend fun listModels(token: String): List<String> = withContext(Dispatchers.IO) {
        val result = LinkedHashSet<String>()

        fun addFromJson(text: String) {
            val array = when {
                text.trimStart().startsWith("[") -> JSONArray(text)
                else -> {
                    val obj = asJsonObject(text)
                    obj.optJSONArray("items")
                        ?: obj.optJSONArray("models")
                        ?: obj.optJSONArray("data")
                        ?: JSONArray()
                }
            }
            for (index in 0 until array.length()) {
                val item = array.opt(index)
                val id = when (item) {
                    is JSONObject -> firstString(item, "id", "name", "model")
                    is String -> item
                    else -> ""
                }
                // Не изменяем и не обрезаем id модели: внешние провайдеры могут использовать составные id.
                if (id.isNotEmpty()) result.add(id)
            }
        }

        // Workspace/основной список моделей (наиболее полный для Open WebUI).
        try {
            var page = 1
            while (page <= 20) {
                val text = executeText(get("/api/v1/models/list?page=$page", token))
                val before = result.size
                addFromJson(text)

                val total = try {
                    val obj = asJsonObject(text)
                    obj.optInt("total", -1)
                } catch (_: Exception) {
                    -1
                }

                val itemsCount = try {
                    val obj = asJsonObject(text)
                    (obj.optJSONArray("items") ?: obj.optJSONArray("data"))?.length() ?: 0
                } catch (_: Exception) {
                    0
                }

                if (itemsCount == 0) break
                if (total > 0 && result.size >= total) break
                if (result.size == before) break
                page += 1
            }
        } catch (_: Exception) {
            // Fallback ниже.
        }

        // Дополнительные эндпоинты для чата.
        val fallbacks = listOf("/api/models", "/api/v1/models")
        for (path in fallbacks) {
            try {
                addFromJson(executeText(get(path, token)))
            } catch (_: Exception) {
                // Пробуем следующий источник.
            }
        }

        result.toList()
    }

    suspend fun addUser(
        token: String,
        name: String,
        email: String,
        password: String,
        role: String
    ) = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("name", name)
            .put("email", email)
            .put("password", password)
            .put("role", role.ifBlank { "pending" })
            .toString()

        withFallback(
            listOf("/api/v1/auths/add", "/api/auths/add")
        ) { path -> executeText(post(path, body, token)) }
        Unit
    }

    suspend fun deleteUser(token: String, userId: String) = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(userId, "UTF-8")
        withFallback(
            listOf("/api/v1/users/$encoded", "/api/users/$encoded", "/api/auths/$encoded")
        ) { path ->
            val request = Request.Builder()
                .url(base + path)
                .delete()
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .build()
            executeText(request)
        }
        Unit
    }

    suspend fun addModel(token: String, id: String, name: String) = withContext(Dispatchers.IO) {
        val trimmedId = id.trim()
        val body = JSONObject()
            .put("id", trimmedId)
            .put("name", name.ifBlank { trimmedId })
            .put("meta", JSONObject())
            .put("params", JSONObject())
            .put("is_active", true)
            .toString()

        withFallback(
            listOf(
                "/api/v1/models/create",
                "/api/v1/models/add",
                "/api/models/add",
                "/api/models/create"
            )
        ) { path -> executeText(post(path, body, token)) }
        Unit
    }

    suspend fun deleteModel(token: String, id: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("id", id).toString()
        withFallback(
            listOf("/api/v1/models/delete", "/api/models/delete")
        ) { path -> executeText(post(path, body, token)) }
        Unit
    }

    suspend fun listChats(token: String): List<RemoteChat> = withContext(Dispatchers.IO) {
        val endpoints = listOf("/api/v1/chats/list?page=1", "/api/v1/chats/")
        var lastError: Exception? = null
        for (endpoint in endpoints) {
            try {
                val text = executeText(get(endpoint, token))
                val array = when {
                    text.trimStart().startsWith("[") -> JSONArray(text)
                    else -> {
                        val root = asJsonObject(text)
                        root.optJSONArray("chats")
                            ?: root.optJSONArray("items")
                            ?: root.optJSONArray("data")
                            ?: JSONArray()
                    }
                }

                val result = ArrayList<RemoteChat>()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = firstString(obj, "id", "_id")
                    if (id.isBlank()) continue
                    val updatedAtRaw = when {
                        obj.has("updated_at") -> obj.optLong("updated_at", 0L)
                        obj.has("created_at") -> obj.optLong("created_at", 0L)
                        obj.has("updatedAt") -> obj.optLong("updatedAt", 0L)
                        else -> 0L
                    }
                    result.add(
                        RemoteChat(
                            id = id,
                            title = firstString(obj, "title", "name").ifBlank { "Чат" },
                            updatedAt = updatedAtRaw,
                            chat = obj.optJSONObject("chat") ?: JSONObject()
                        )
                    )
                }
                return@withContext result
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: ApiException("Не удалось загрузить чаты")
    }

    suspend fun getChat(token: String, id: String): RemoteChat = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(id, "UTF-8")
        val text = executeText(get("/api/v1/chats/$encoded", token))
        returnChat(text, id, chatFallback = null)
    }



    data class MemoryItem(val id: String, val content: String, val updatedAt: Long = 0L)

    suspend fun listMemories(token: String): List<MemoryItem> = withContext(Dispatchers.IO) {
        val text = executeText(get("/api/v1/memories/", token))
        val arr = when {
            text.trimStart().startsWith("[") -> JSONArray(text)
            else -> {
                val obj = runCatching { JSONObject(text) }.getOrNull() ?: JSONObject()
                obj.optJSONArray("memories") ?: obj.optJSONArray("data") ?: obj.optJSONArray("items") ?: JSONArray()
            }
        }
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = firstString(obj, "id", "_id", "memory_id")
            val content = firstString(obj, "content", "memory", "text")
            if (id.isBlank() && content.isBlank()) null else MemoryItem(id = id, content = content, updatedAt = obj.optLong("updated_at", obj.optLong("created_at", 0L)))
        }
    }

    suspend fun addMemory(token: String, content: String): MemoryItem = withContext(Dispatchers.IO) {
        val body = JSONObject().put("content", content).toString()
        val text = executeText(post("/api/v1/memories/add", body, token))
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: JSONObject()
        val item = obj.optJSONObject("memory") ?: obj
        MemoryItem(
            id = firstString(item, "id", "_id", "memory_id"),
            content = firstString(item, "content", "memory", "text").ifBlank { content },
            updatedAt = item.optLong("updated_at", item.optLong("created_at", 0L))
        )
    }

    suspend fun deleteMemory(token: String, id: String) = withContext(Dispatchers.IO) {
        val encoded = java.net.URLEncoder.encode(id, "UTF-8")
        val request = Request.Builder()
            .url(base + "/api/v1/memories/$encoded")
            .delete()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeText(request)
        Unit
    }
    suspend fun shareChat(token: String, id: String): String = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(id, "UTF-8")
        val text = executeText(post("/api/v1/chats/$encoded/share", "{}", token))
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: JSONObject()
        val shareId = obj.optString("share_id").ifBlank {
            obj.optJSONObject("chat")?.optString("share_id").orEmpty()
        }.ifBlank {
            // some versions may return plain string id
            text.trim().trim('"').takeIf { it.isNotBlank() && !it.startsWith("{") }.orEmpty()
        }
        if (shareId.isBlank()) throw ApiException("Сервер не вернул share_id")
        shareId
    }

    suspend fun revokeChatShare(token: String, id: String) = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(id, "UTF-8")
        val request = Request.Builder()
            .url(base + "/api/v1/chats/$encoded/share")
            .delete()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeText(request)
        Unit
    }
suspend fun deleteChat(token: String, id: String) = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(id, "UTF-8")
        val request = Request.Builder()
            .url(base + "/api/v1/chats/$encoded")
            .delete()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeText(request)
        Unit
    }

    suspend fun createChat(token: String, title: String, chat: JSONObject): RemoteChat = withContext(Dispatchers.IO) {
        val body = JSONObject().put("chat", chat).toString()
        val text = executeText(post("/api/v1/chats/new", body, token))
        returnChat(text, "", chatFallback = chat, titleFallback = title)
    }

    suspend fun updateChat(token: String, id: String, chat: JSONObject): RemoteChat = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(id, "UTF-8")
        val body = JSONObject().put("chat", chat).toString()
        val text = executeText(post("/api/v1/chats/$encoded", body, token))
        returnChat(text, id, chatFallback = chat)
    }

    private fun returnChat(
        text: String,
        fallbackId: String,
        chatFallback: JSONObject?,
        titleFallback: String = "Чат"
    ): RemoteChat {
        val obj = asJsonObject(text)
        val chatObj = obj.optJSONObject("chat") ?: chatFallback ?: JSONObject()
        val history = chatObj.optJSONObject("history")
        val currentId = firstString(obj, "current_message_id")
            .ifBlank { history?.let { firstString(it, "currentId") }.orEmpty() }
            .ifBlank { firstString(chatObj, "currentId") }

        return RemoteChat(
            id = firstString(obj, "id").ifBlank { fallbackId },
            title = firstString(obj, "title").ifBlank { titleFallback },
            updatedAt = obj.optLong("updated_at", 0L),
            chat = chatObj,
            currentMessageId = currentId
        )
    }

    suspend fun chatCompletion(
        token: String,
        model: String,
        messages: List<ApiChatMessage>,
        options: ChatCompletionOptions = ChatCompletionOptions(),
        onStatus: ((String) -> Unit)? = null
    ): String = withContext(Dispatchers.IO) {
        if (base.isEmpty()) throw ApiException("Укажите адрес сервера")
        if (model.isBlank()) throw ApiException("Выберите модель")

        val messagesArray = JSONArray()
        messages.forEachIndexed { index, msg ->
            val isLastUser = index == messages.lastIndex && msg.role == "user"
            val content: Any = if (isLastUser && options.imageDataUrls.isNotEmpty()) {
                val parts = JSONArray()
                parts.put(JSONObject().put("type", "text").put("text", msg.content))
                options.imageDataUrls.forEach { dataUrl ->
                    parts.put(
                        JSONObject()
                            .put("type", "image_url")
                            .put("image_url", JSONObject().put("url", dataUrl))
                    )
                }
                parts
            } else {
                msg.content
            }
            messagesArray.put(JSONObject().put("role", msg.role).put("content", content))
        }

        val payload = JSONObject()
            .put("model", model) // используем точный id модели с сервера
            .put("messages", messagesArray)
            .put("stream", true)

        if (options.fileIds.isNotEmpty() || options.imageDataUrls.isNotEmpty()) {
            val filesArr = JSONArray()
            options.fileIds.forEach { id ->
                filesArr.put(JSONObject().put("type", "file").put("id", id))
            }
            options.imageDataUrls.forEach { dataUrl ->
                filesArr.put(JSONObject().put("type", "image").put("url", dataUrl))
            }
            payload.put("files", filesArr)
        }

        if (options.webSearch || options.toolsEnabled) {
            val features = JSONObject()
            if (options.webSearch) features.put("web_search", true)
            if (options.toolsEnabled) features.put("tools", true)
            payload.put("features", features)
        }
        if (options.webSearch) payload.put("web_search", true)
        if (options.toolIds.isNotEmpty()) {
            val arr = JSONArray()
            options.toolIds.forEach { arr.put(it) }
            payload.put("tool_ids", arr)
        }
        if (options.knowledgeBaseIds.isNotEmpty()) {
            val arr = JSONArray()
            options.knowledgeBaseIds.forEach { arr.put(it) }
            payload.put("collection_ids", arr)
            payload.put("knowledge_ids", arr)
        }

        val body = payload.toString()
        // Генерация строго через единый шлюз Open WebUI (как в вебе).
        val request = post("/api/chat/completions", body, token)
        onStatus?.invoke("Модель готовит ответ...")
        executeCompletion(request, onStatus)
    }

    private fun executeCompletion(request: Request, onStatus: ((String) -> Unit)? = null): String {
        val started = System.currentTimeMillis()
        try {
            completionClient.newCall(request).execute().use { resp ->
                val contentType = (resp.header("Content-Type") ?: "").lowercase()
                if (!resp.isSuccessful) {
                    val text = resp.body?.string().orEmpty()
                    val err = parseErrorMessage(text)
                    val suffix = err.ifBlank { "HTTP ${resp.code}" }
                    recordDiag(request, resp.code, System.currentTimeMillis() - started, suffix)
                    val message = when (resp.code) {
                        401 -> if (err.isBlank()) "Сессия истекла. Войдите заново." else "Сессия истекла или доступ запрещён: $err"
                        403 -> if (err.isBlank()) "Доступ запрещён." else "Доступ запрещён: $err"
                        400, 404, 500, 502, 503, 504 -> if (err.isBlank()) "Ошибка сервера (${resp.code})" else "Ошибка сервера (${resp.code}): $err"
                        else -> if (err.isBlank()) "Ошибка сервера (${resp.code})" else "Ошибка сервера (${resp.code}): $err"
                    }
                    throw ApiException(message, resp.code)
                }

                val body = resp.body ?: throw ApiException("Пустой ответ сервера", resp.code)
                val isSse = contentType.contains("text/event-stream")
                if (!isSse) {
                    val text = body.string()
                    recordDiag(request, resp.code, System.currentTimeMillis() - started)
                    val trimmed = text.trimStart()
                    // Некоторые прокси отдают SSE-текст без корректного content-type.
                    if (trimmed.startsWith("data:") || trimmed.startsWith("event:")) {
                        return parseSseText(trimmed)
                    }
                    return parseCompletionText(text)
                }

                onStatus?.invoke("Модель готовит ответ...")
                val source = body.source()
                val sb = StringBuilder()
                var lastDataJson: JSONObject? = null
                var sawDone = false
                var dataLines = ArrayList<String>()

                fun flushEvent() {
                    if (dataLines.isEmpty()) return
                    val payload = dataLines.joinToString("\n").trim()
                    dataLines.clear()
                    if (payload.isEmpty()) return
                    if (payload == "[DONE]") {
                        sawDone = true
                        return
                    }
                    val obj = try { JSONObject(payload) } catch (_: Exception) { null } ?: return
                    lastDataJson = obj

                    val errObj = obj.optJSONObject("error")
                    if (errObj != null) {
                        val msg = firstString(errObj, "message", "detail", "error").ifBlank { "Ошибка генерации" }
                        throw ApiException(msg, resp.code)
                    }
                    val errText = obj.optString("error", "")
                    if (errText.isNotBlank() && errText != "null" && !obj.has("choices") && !obj.has("message")) {
                        throw ApiException(errText, resp.code)
                    }

                    val choices = obj.optJSONArray("choices")
                    if (choices != null && choices.length() > 0) {
                        val choice = choices.optJSONObject(0)
                        val delta = choice?.optJSONObject("delta")
                        val deltaContent = extractContent(delta?.opt("content"))
                        if (deltaContent.isNotEmpty()) {
                            sb.append(deltaContent)
                            // Статус не очищаем: UI показывает плейсхолдер до полного ответа.
                        }
                        val messageObj = choice?.optJSONObject("message")
                        val msgContent = extractContent(messageObj?.opt("content"))
                        if (msgContent.isNotEmpty() && sb.isEmpty()) {
                            sb.append(msgContent)
                            // Статус не очищаем: UI показывает плейсхолдер до полного ответа.
                        }
                    } else {
                        val msg = obj.optJSONObject("message")
                        val c = extractContent(msg?.opt("content"))
                        if (c.isNotEmpty() && sb.isEmpty()) {
                            sb.append(c)
                            // Статус не очищаем: UI показывает плейсхолдер до полного ответа.
                        }
                        val direct = firstString(obj, "response", "content", "text")
                        if (direct.isNotEmpty() && sb.isEmpty()) {
                            sb.append(direct)
                            // Статус не очищаем: UI показывает плейсхолдер до полного ответа.
                        }
                    }
                }

                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (line.isEmpty()) {
                        flushEvent()
                        if (sawDone) break
                        continue
                    }
                    if (line.startsWith(":")) continue // SSE comment / keepalive
                    if (line.startsWith("data:")) {
                        dataLines.add(line.removePrefix("data:").trimStart())
                    }
                    // ignore other SSE fields (event/id/retry)
                }
                flushEvent()

                recordDiag(request, resp.code, System.currentTimeMillis() - started)
                val result = sb.toString().trim()
                if (result.isNotEmpty()) return result

                if (lastDataJson != null) {
                    val parsed = parseCompletionText(lastDataJson.toString())
                    if (parsed.isNotBlank()) return parsed
                }
                if (sawDone) throw ApiException("Сервер завершил ответ без текста")
                throw ApiException("Пустой ответ модели")
            }
        } catch (e: CertificateTrustRequiredException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "CERT_TRUST_REQUIRED")
            throw e
        } catch (e: ApiException) {
            throw e
        } catch (e: SSLHandshakeException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "SSL_HANDSHAKE")
            handleTlsError(e)
        } catch (e: SSLPeerUnverifiedException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "SSL_PEER_UNVERIFIED")
            handleTlsError(e)
        } catch (e: SocketTimeoutException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "TIMEOUT")
            throw ApiException("Превышено время ожидания ответа от сервера. Модель может загружаться в память — попробуйте ещё раз через минуту или проверьте сервер.")
        } catch (e: UnknownHostException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "UNKNOWN_HOST")
            throw ApiException("Сервер не найден. Проверьте адрес сервера.")
        } catch (e: ConnectException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "CONNECT")
            throw ApiException("Не удалось подключиться к серверу. Проверьте адрес, порт и доступность сети.")
        } catch (e: IOException) {
            if (e.message?.contains("Canceled", ignoreCase = true) == true) throw e
            recordDiag(request, null, System.currentTimeMillis() - started, "IO: " + (e.message ?: "unknown"))
            throw ApiException("Ошибка сети: " + (e.message ?: "неизвестная ошибка"))
        }
    }

    private fun parseSseText(text: String): String {
        val sb = StringBuilder()
        var lastObj: JSONObject? = null
        val dataLines = ArrayList<String>()
        fun flush() {
            if (dataLines.isEmpty()) return
            val payload = dataLines.joinToString("\n").trim()
            dataLines.clear()
            if (payload.isEmpty() || payload == "[DONE]") return
            val obj = try { JSONObject(payload) } catch (_: Exception) { null } ?: return
            lastObj = obj
            val errObj = obj.optJSONObject("error")
            if (errObj != null) {
                val msg = firstString(errObj, "message", "detail", "error").ifBlank { "Ошибка генерации" }
                throw ApiException(msg)
            }
            val choices = obj.optJSONArray("choices")
            val choice = choices?.optJSONObject(0)
            val delta = choice?.optJSONObject("delta")
            val deltaContent = extractContent(delta?.opt("content"))
            if (deltaContent.isNotEmpty()) sb.append(deltaContent)
            val msgContent = extractContent(choice?.optJSONObject("message")?.opt("content"))
            if (msgContent.isNotEmpty() && sb.isEmpty()) sb.append(msgContent)
        }
        text.lineSequence().forEach { line ->
            if (line.isEmpty()) { flush(); return@forEach }
            if (line.startsWith("data:")) dataLines.add(line.removePrefix("data:").trimStart())
        }
        flush()
        val result = sb.toString().trim()
        if (result.isNotEmpty()) return result
        if (lastObj != null) return parseCompletionText(lastObj.toString())
        throw ApiException("Пустой ответ модели")
    }

    suspend fun uploadFile(
        token: String,
        file: File,
        mimeType: String,
        onProgress: ((Int) -> Unit)? = null
    ): ServerFileItem = withContext(Dispatchers.IO) {
        if (base.isEmpty()) throw ApiException("Укажите адрес сервера")
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                file.name,
                ProgressRequestBody(file.asRequestBody(mimeType.toMediaType()), onProgress)
            )
            .build()

        val request = Request.Builder()
            .url(base + "/api/v1/files/")
            .post(body)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()

        val text = executeText(request)
        val obj = asJsonObject(text)
        val id = firstString(obj, "id", "_id")
        val name = firstString(obj, "filename", "name", "file_name").ifBlank { file.name }
        if (id.isBlank()) throw ApiException("Сервер не вернул ID загруженного файла")
        ServerFileItem(id = id, name = name, mimeType = mimeType)
    }

    suspend fun listUserFiles(token: String, query: String = ""): List<ServerFileItem> = withContext(Dispatchers.IO) {
        if (base.isEmpty()) return@withContext emptyList()
        val q = query.trim()
        val encoded = URLEncoder.encode(q, "UTF-8")
        val paths = if (q.isBlank()) {
            listOf("/api/v1/files/", "/api/v1/files/list")
        } else {
            listOf(
                "/api/v1/files/search?query=$encoded",
                "/api/v1/files/?query=$encoded",
                "/api/v1/files/?search=$encoded",
                "/api/v1/files/"
            )
        }
        for (path in paths) {
            try {
                val text = executeText(get(path, token))
                val arr = when {
                    text.trimStart().startsWith("[") -> JSONArray(text)
                    else -> {
                        val obj = asJsonObject(text)
                        obj.optJSONArray("files")
                            ?: obj.optJSONArray("items")
                            ?: obj.optJSONArray("data")
                            ?: JSONArray()
                    }
                }
                val items = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = firstString(o, "id", "_id")
                    val name = firstString(o, "filename", "name", "file_name", "title")
                    if (id.isBlank() && name.isBlank()) null
                    else ServerFileItem(
                        id = id,
                        name = name.ifBlank { id },
                        mimeType = firstString(o, "mime_type", "content_type", "type")
                    )
                }
                val filtered = if (q.isBlank()) items else items.filter { it.name.contains(q, ignoreCase = true) }
                return@withContext filtered
            } catch (_: Exception) {
                // try next path
            }
        }
        emptyList()
    }

    suspend fun listKnowledgeBases(token: String): List<ServerKnowledgeItem> = withContext(Dispatchers.IO) {
        val paths = listOf("/api/v1/knowledge/", "/api/v1/knowledge/list")
        for (path in paths) {
            try {
                val text = executeText(get(path, token))
                val arr = when {
                    text.trimStart().startsWith("[") -> JSONArray(text)
                    else -> asJsonObject(text).optJSONArray("items")
                        ?: asJsonObject(text).optJSONArray("data")
                        ?: asJsonObject(text).optJSONArray("knowledge")
                        ?: JSONArray()
                }
                return@withContext (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = firstString(o, "id", "_id")
                    val name = firstString(o, "name", "title")
                    if (id.isBlank() && name.isBlank()) null else ServerKnowledgeItem(id, name.ifBlank { id })
                }
            } catch (_: Exception) {
            }
        }
        emptyList()
    }

    suspend fun transcribeAudio(
        token: String,
        file: File,
        mimeType: String = "audio/mp4"
    ): String = withContext(Dispatchers.IO) {
        if (base.isEmpty()) throw ApiException("Укажите адрес сервера")
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody(mimeType.toMediaType()))
            .build()
        val request = Request.Builder()
            .url(base + "/api/v1/audio/transcriptions")
            .post(body)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        val text = executeText(request)
        val obj = try { asJsonObject(text) } catch (_: Exception) { JSONObject() }
        val transcript = firstString(obj, "text", "transcript", "transcription")
        if (transcript.isNotBlank()) transcript else text.trim().trim('"')
    }

    suspend fun listTools(token: String): List<ServerToolItem> = withContext(Dispatchers.IO) {
        val paths = listOf("/api/v1/tools/", "/api/v1/tools/list")
        for (path in paths) {
            try {
                val text = executeText(get(path, token))
                val arr = when {
                    text.trimStart().startsWith("[") -> JSONArray(text)
                    else -> asJsonObject(text).optJSONArray("items")
                        ?: asJsonObject(text).optJSONArray("data")
                        ?: asJsonObject(text).optJSONArray("tools")
                        ?: JSONArray()
                }
                return@withContext (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = firstString(o, "id", "_id")
                    val name = firstString(o, "name", "title")
                    if (id.isBlank() && name.isBlank()) null else ServerToolItem(id, name.ifBlank { id })
                }
            } catch (_: Exception) {
            }
        }
        emptyList()
    }

    private class ProgressRequestBody(
        private val delegate: RequestBody,
        private val onProgress: ((Int) -> Unit)?
    ) : RequestBody() {
        override fun contentType() = delegate.contentType()
        override fun contentLength(): Long = delegate.contentLength()
        override fun writeTo(sink: BufferedSink) {
            val total = contentLength().let { if (it > 0) it else -1L }
            var uploaded = 0L
            val forwarding = object : ForwardingSink(sink) {
                override fun write(source: Buffer, byteCount: Long) {
                    super.write(source, byteCount)
                    uploaded += byteCount
                    if (total > 0) {
                        val pct = ((uploaded * 100) / total).toInt().coerceIn(0, 100)
                        onProgress?.invoke(pct)
                    }
                }
            }
            val buffered = forwarding.buffer()
            delegate.writeTo(buffered)
            buffered.flush()
            if (total <= 0) onProgress?.invoke(100)
        }
    }

    private fun get(path: String, token: String, noCache: Boolean = false): Request = Request.Builder()
        .url(base + path)
        .get()
        .header("Authorization", "Bearer $token")
        .header("Accept", "application/json")
        .apply {
            if (noCache) {
                header("Cache-Control", "no-cache")
                header("Pragma", "no-cache")
            }
        }
        .build()

    private fun post(path: String, body: String, token: String? = null): Request {
        val builder = Request.Builder()
            .url(base + path)
            .post(body.toRequestBody(jsonMedia))
            .header("Accept", "application/json")
        if (!token.isNullOrEmpty()) {
            builder.header("Authorization", "Bearer $token")
        }
        return builder.build()
    }

    private fun sanitizePath(request: Request): String {
        val raw = request.url.encodedPath + (request.url.encodedQuery?.let { "?" + it } ?: "")
        return raw.replace(Regex("([?&])(token|key|api_key|password)=([^&]*)", RegexOption.IGNORE_CASE), "$1$2=***")
    }

    private fun recordDiag(request: Request, code: Int?, durationMs: Long, error: String = "") {
        NetworkDiagnostics.record(
            NetworkDiagnosticEntry(
                id = "net-" + System.currentTimeMillis() + "-" + kotlin.random.Random.nextInt(1000, 9999),
                method = request.method,
                path = sanitizePath(request),
                statusCode = code,
                durationMs = durationMs,
                error = error.take(300)
            )
        )
    }

    private fun executeText(request: Request): String {
        val started = System.currentTimeMillis()
        try {
            val response = client.newCall(request).execute()
            response.use { resp ->
                val text = resp.body?.string().orEmpty()
                val ms = System.currentTimeMillis() - started
                if (!resp.isSuccessful) {
                    val err = parseErrorMessage(text)
                    val suffix = err.ifBlank { "HTTP ${resp.code}" }
                    recordDiag(request, resp.code, ms, suffix)
                    val message = when (resp.code) {
                        401 -> if (err.isBlank()) "Сессия истекла. Войдите заново." else "Сессия истекла или доступ запрещён: $err"
                        403 -> if (err.isBlank()) "Доступ запрещён. Проверьте роль и права доступа." else "Доступ запрещён: $err"
                        400, 404, 500, 502, 503, 504 -> if (err.isBlank()) "Ошибка сервера (${resp.code})" else "Ошибка сервера (${resp.code}): $err"
                        else -> if (err.isBlank()) "Ошибка сервера (${resp.code})" else "Ошибка сервера (${resp.code}): $err"
                    }
                    throw ApiException(message, resp.code)
                }
                recordDiag(request, resp.code, ms)
                return text
            }
        } catch (e: CertificateTrustRequiredException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "CERT_TRUST_REQUIRED")
            throw e
        } catch (e: ApiException) {
            throw e
        } catch (e: SSLHandshakeException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "SSL_HANDSHAKE")
            handleTlsError(e)
        } catch (e: SSLPeerUnverifiedException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "SSL_PEER_UNVERIFIED")
            handleTlsError(e)
        } catch (e: SocketTimeoutException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "TIMEOUT")
            throw ApiException("Превышено время ожидания ответа от сервера. Проверьте адрес и доступность сервера.")
        } catch (e: UnknownHostException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "UNKNOWN_HOST")
            throw ApiException("Сервер не найден. Проверьте адрес сервера.")
        } catch (e: ConnectException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "CONNECT")
            throw ApiException("Не удалось подключиться к серверу. Проверьте адрес, порт и доступность сети.")
        } catch (e: IOException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "IO: " + (e.message ?: "unknown"))
            throw ApiException("Ошибка сети: " + (e.message ?: "неизвестная ошибка"))
        }
    }

    private fun handleTlsError(cause: Exception): Nothing {
        val host = trustedHost
        val fingerprint = if (host.isNotBlank()) probeCertificateFingerprint(host) else null
        if (host.isNotBlank() && fingerprint != null) {
            throw CertificateTrustRequiredException(host, fingerprint)
        }
        val msg = cause.message ?: "проверьте сертификат сервера"
        throw ApiException("Ошибка TLS/сертификата: $msg")
    }

    private fun <T> withFallback(paths: List<String>, action: (String) -> T): T {
        var lastError: ApiException? = null
        for (path in paths) {
            try {
                return action(path)
            } catch (e: ApiException) {
                if (e.code == 404 || e.code == 405) {
                    lastError = e
                    continue
                }
                throw e
            }
        }
        throw lastError ?: ApiException("Эндпоинт не найден")
    }

    private fun parseCompletionText(text: String): String {
        val obj = try {
            asJsonObject(text)
        } catch (_: Exception) {
            // Некоторые серверы могут вернуть plain text
            val plain = text.trim()
            if (plain.isNotEmpty() && !plain.startsWith("{") && !plain.startsWith("[")) return plain
            throw ApiException("Некорректный ответ сервера")
        }

        val errObj = obj.optJSONObject("error")
        if (errObj != null) {
            val msg = firstString(errObj, "message", "detail", "error")
            if (msg.isNotBlank()) throw ApiException(msg)
        }
        val errText = obj.optString("error", "")
        if (errText.isNotBlank() && errText != "null" && !obj.has("choices") && !obj.has("message")) {
            throw ApiException(errText)
        }

        val choices = obj.optJSONArray("choices")
        if (choices != null && choices.length() > 0) {
            val choice = choices.optJSONObject(0) ?: JSONObject()
            val message = choice.optJSONObject("message")
            val content = when {
                message != null -> extractContent(message.opt("content"))
                else -> extractContent(choice.opt("text"))
            }
            if (content.isNotBlank()) return content

            val delta = choice.optJSONObject("delta")
            val deltaContent = extractContent(delta?.opt("content"))
            if (deltaContent.isNotBlank()) return deltaContent
        }

        val message = obj.optJSONObject("message")
        if (message != null) {
            val content = extractContent(message.opt("content"))
            if (content.isNotBlank()) return content
        }

        val direct = firstString(obj, "response", "content", "text")
        if (direct.isNotBlank()) return direct

        val data = obj.optJSONArray("data")
        if (data != null && data.length() > 0) {
            val first = data.optJSONObject(0)
            val content = extractContent(first?.opt("text") ?: first?.opt("content"))
            if (content.isNotBlank()) return content
        }

        throw ApiException("Пустой ответ модели")
    }

    private fun extractContent(value: Any?): String {
        return when (value) {
            null -> ""
            is String -> value.trim()
            is JSONArray -> {
                val parts = ArrayList<String>()
                for (i in 0 until value.length()) {
                    val item = value.opt(i)
                    when (item) {
                        is String -> if (item.isNotBlank()) parts.add(item)
                        is JSONObject -> {
                            val text = firstString(item, "text", "content", "value", "output_text")
                            if (text.isNotBlank()) {
                                parts.add(text)
                            } else {
                                val nested = item.optJSONObject("text")
                                val nestedText = nested?.let { firstString(it, "value", "content", "text") }.orEmpty()
                                if (nestedText.isNotBlank()) parts.add(nestedText)
                            }
                        }
                    }
                }
                parts.joinToString("\n").trim()
            }
            is JSONObject -> firstString(value, "text", "content", "value", "output_text").trim()
            else -> value.toString().takeIf { it != "null" }?.trim().orEmpty()
        }
    }

    private fun parseErrorMessage(text: String): String {
        if (text.isBlank()) return ""
        return try {
            val obj = JSONObject(text)
            val detail = obj.opt("detail")
            val detailText = when (detail) {
                is String -> detail
                is JSONObject -> firstString(detail, "message", "error", "detail", "msg")
                is JSONArray -> {
                    val parts = (0 until detail.length()).mapNotNull { i ->
                        val it = detail.opt(i)
                        when (it) {
                            is String -> it
                            is JSONObject -> firstString(it, "msg", "message", "error", "detail").ifBlank { it.toString() }
                            else -> it?.toString()
                        }?.takeIf { s -> s.isNotBlank() && s != "null" }
                    }
                    parts.joinToString("; ")
                }
                else -> ""
            }
            val top = firstString(obj, "message", "error")
            val nestedError = obj.optJSONObject("error")?.let { firstString(it, "message", "detail", "error") }.orEmpty()
            listOf(detailText, top, nestedError).firstOrNull { it.isNotBlank() } ?: text.take(300)
        } catch (_: Exception) {
            text.take(300)
        }
    }

    private fun asJsonObject(text: String): JSONObject =
        if (text.trimStart().startsWith("{")) JSONObject(text) else JSONObject()

    suspend fun checkServerAvailable(): String? = withContext(Dispatchers.IO) {
        if (base.isEmpty()) return@withContext "Укажите адрес сервера"
        val request = Request.Builder().url(base).get().header("Accept", "application/json").build()
        val started = System.currentTimeMillis()
        try {
            client.newCall(request).execute().use { response ->
                val ms = System.currentTimeMillis() - started
                recordDiag(request, response.code, ms, if (response.isSuccessful || response.code in 200..499) "" else "HTTP " + response.code)
                if (response.code <= 0) "Сервер недоступен. Проверьте адрес." else null
            }
        } catch (e: CertificateTrustRequiredException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "CERT_TRUST_REQUIRED")
            throw e
        } catch (e: SocketTimeoutException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "TIMEOUT")
            "Превышено время ожидания. Проверьте адрес и доступность сети."
        } catch (e: UnknownHostException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "UNKNOWN_HOST")
            "Сервер не найден. Проверьте IP-адрес или DNS."
        } catch (e: ConnectException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "CONNECT")
            "Не удалось подключиться. Проверьте IP/порт и доступность сервера."
        } catch (e: SSLHandshakeException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "SSL_HANDSHAKE")
            handleTlsError(e)
        } catch (e: SSLPeerUnverifiedException) {
            recordDiag(request, null, System.currentTimeMillis() - started, "SSL_PEER_UNVERIFIED")
            handleTlsError(e)
        } catch (_: Exception) {
            recordDiag(request, null, System.currentTimeMillis() - started, "ERROR")
            "Сервер недоступен. Проверьте адрес и подключение к сети."
        }
    }

    private fun buildClient(
        pinnedHost: String,
        fingerprint: String?,
        readTimeoutSeconds: Long = 30,
        writeTimeoutSeconds: Long = 30,
        callTimeoutSeconds: Long = 0
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(writeTimeoutSeconds, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)

        if (!fingerprint.isNullOrBlank() && pinnedHost.isNotBlank()) {
            val trustManager = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {
                    throw CertificateException("Client certificates are not supported")
                }

                override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                    if (chain.isEmpty()) throw CertificateException("Пустая цепочка сертификатов")
                    val actual = sha256Fingerprint(chain[0])
                    if (!actual.equals(fingerprint, ignoreCase = true)) {
                        throw CertificateException("Отпечаток сертификата не совпадает")
                    }
                }

                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, arrayOf(trustManager), null)
            builder.sslSocketFactory(sslContext.socketFactory, trustManager)
            builder.hostnameVerifier(HostnameVerifier { hostname, _ ->
                hostname.equals(pinnedHost, ignoreCase = true)
            })
        }

        return builder.build()
    }

    private fun probeCertificateFingerprint(host: String): String? {
        var captured: String? = null
        val capturingTrustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                if (chain.isNotEmpty()) captured = sha256Fingerprint(chain[0])
                throw CertificateException("Untrusted certificate")
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return try {
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, arrayOf(capturingTrustManager), null)
            val probeClient = OkHttpClient.Builder()
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .sslSocketFactory(sslContext.socketFactory, capturingTrustManager)
                .hostnameVerifier(HostnameVerifier { _, _ -> true })
                .build()
            val request = Request.Builder().url(base).get().build()
            probeClient.newCall(request).execute().close()
            captured
        } catch (_: Exception) {
            captured
        }
    }

    private fun parseUser(obj: JSONObject, fallbackEmail: String = ""): ServerUser {
        val email = firstString(obj, "email").ifEmpty { fallbackEmail }
        val name = firstString(obj, "name", "display_name", "username", "full_name", "nickname")
            .ifEmpty { email.substringBefore('@').ifEmpty { "????????????" } }
        val roleObj = obj.optJSONObject("role")
        val roleFromObject = roleObj?.let { firstString(it, "name", "id", "role") }.orEmpty()
        val isAdminFlag = obj.optBoolean("is_admin", false) ||
            obj.optBoolean("admin", false) ||
            roleObj?.optBoolean("is_admin", false) == true ||
            roleObj?.optBoolean("admin", false) == true
        val rawRole = roleFromObject.ifEmpty { firstString(obj, "role") }
        val role = when {
            isAdminFlag -> "admin"
            else -> rawRole.trim().lowercase(java.util.Locale.getDefault()).ifEmpty { "user" }
        }
        val createdAt = parseTimestampMs(firstString(obj, "created_at", "createdAt", "created"))
        val lastActive = parseTimestampMs(
            firstString(obj, "last_active_at", "lastActiveAt", "last_active", "updated_at", "updatedAt")
        )
        return ServerUser(
            id = firstString(obj, "id", "user_id", "sub", "_id"),
            name = name,
            email = email,
            role = role,
            profileImageUrl = firstString(obj, "profile_image_url", "profileImageUrl", "profile_image", "avatar"),
            createdAtMs = createdAt,
            lastActiveAtMs = lastActive,
            oauthSub = firstString(obj, "oauth_sub", "oauthSub", "oauth")
        )
    }

    private fun parseTimestampMs(value: String): Long {
        val raw = value.trim()
        if (raw.isEmpty() || raw == "null") return 0L
        val numeric = raw.toDoubleOrNull()
        if (numeric != null && numeric > 0.0) {
            val longVal = numeric.toLong()
            return if (longVal < 10_000_000_000L) longVal * 1000L else longVal
        }
        return parseIsoTimestampMs(raw)
    }

    private fun parseIsoTimestampMs(raw: String): Long {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            return runCatching {
                try {
                    java.time.Instant.parse(raw).toEpochMilli()
                } catch (_: java.time.format.DateTimeParseException) {
                    java.time.OffsetDateTime.parse(raw).toInstant().toEpochMilli()
                }
            }.getOrDefault(0L)
        }
        // API 24/25 fallback for ISO-8601 (no java.time on these devices).
        val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})[T ](\\d{2}):(\\d{2}):(\\d{2})(?:\\.(\\d{1,9}))?(Z|[+-]\\d{2}:?\\d{2})?$")
            .matchEntire(raw) ?: return 0L
        val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        calendar.clear()
        calendar.set(
            match.groupValues[1].toInt(),
            match.groupValues[2].toInt() - 1,
            match.groupValues[3].toInt(),
            match.groupValues[4].toInt(),
            match.groupValues[5].toInt(),
            match.groupValues[6].toInt()
        )
        val fractionMs = match.groupValues[7].padEnd(3, '0').take(3).toIntOrNull() ?: 0
        val offsetMinutes = when (val tz = match.groupValues[8]) {
            "Z", "" -> 0
            else -> {
                val sign = if (tz.startsWith("-")) -1 else 1
                val digits = tz.drop(1).replace(":", "")
                sign * ((digits.take(2).toIntOrNull() ?: 0) * 60 + (digits.drop(2).toIntOrNull() ?: 0))
            }
        }
        return calendar.timeInMillis + fractionMs - offsetMinutes * 60_000L
    }

private fun firstString(obj: JSONObject, vararg keys: String): String {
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
}
