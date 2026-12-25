package com.example.openwebuimobile.ui.state

import com.example.openwebuimobile.data.DraftTools
import java.io.ByteArrayOutputStream
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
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
import com.example.openwebuimobile.data.ChatHistoryState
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


internal fun HostChatState.currentDraftKey(): String = SecureStore.draftKey(selectedChatId.ifBlank { "__new__" })
internal fun HostChatState.saveCurrentDraft() {
        val d = ChatDraft(text = draft, attachments = draftAttachments, tools = draftTools)
        val key = currentDraftKey()
        if (d.text.isBlank() && d.attachments.isEmpty() && !d.tools.webSearch && !d.tools.toolsEnabled && !d.tools.knowledgeBases) {
            secureStore.remove(key)
        } else {
            secureStore.putString(key, encodeDraft(d))
        }
    }
internal fun HostChatState.loadDraftFor(chatId: String) {
        val d = decodeDraft(secureStore.getString(SecureStore.draftKey(chatId.ifBlank { "__new__" })))
        draft = d.text
        draftAttachments = d.attachments
        draftTools = d.tools
    }


internal fun HostChatState.updateAttachment(id: String, transform: (DraftAttachment) -> DraftAttachment) {
        draftAttachments = draftAttachments.map { if (it.id == id) transform(it) else it }
        saveCurrentDraft()
    }

internal fun HostChatState.cancelAttachmentUpload(id: String) {
        uploadJobs.remove(id)?.cancel()
        uploadCallKeys.remove(id)
    }

internal suspend fun HostChatState.prepareUploadFile(context: Context, attachment: DraftAttachment): Pair<File, String> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(attachment.uri)
        val mime = attachment.mimeType.ifBlank { context.contentResolver.getType(uri).orEmpty() }.ifBlank { "application/octet-stream" }
        val input = context.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Не удалось открыть файл")
        val ext = when {
            mime.startsWith("image/") -> ".jpg"
            attachment.name.contains('.') -> "." + attachment.name.substringAfterLast('.')
            else -> ""
        }
        val outFile = File(context.cacheDir, "upload_" + attachment.id.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ext)
        if (mime.startsWith("image/")) {
            input.use { ins ->
                val original = BitmapFactory.decodeStream(ins) ?: throw IllegalStateException("Не удалось подготовить изображение")
                val maxSide = maxOf(original.width, original.height)
                val scaled = if (maxSide > 2048) {
                    val ratio = 2048f / maxSide.toFloat()
                    Bitmap.createScaledBitmap(original, (original.width * ratio).toInt().coerceAtLeast(1), (original.height * ratio).toInt().coerceAtLeast(1), true)
                } else original
                ByteArrayOutputStream().use { baos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                    outFile.outputStream().use { it.write(baos.toByteArray()) }
                }
                if (scaled !== original) scaled.recycle()
                original.recycle()
            }
            outFile to "image/jpeg"
        } else {
            input.use { ins -> outFile.outputStream().use { outs -> ins.copyTo(outs) } }
            outFile to mime
        }
    }

internal fun HostChatState.startAttachmentUpload(attachment: DraftAttachment) {
        if (attachment.uri.isBlank() || attachment.source == "server") return
        if (uploadJobs.containsKey(attachment.id)) return
        val key = "upload-${attachment.id}-${System.currentTimeMillis()}"
        uploadCallKeys[attachment.id] = key
        updateAttachment(attachment.id) { it.copy(status = AttachmentStatus.UPLOADING, error = "", progress = 0) }
        val job = scope.launch {
            try {
                val (file, mime) = prepareUploadFile(context, attachment)
                val uploaded = api.uploadFile(authToken, file, mime) { pct ->
                    scope.launch(Dispatchers.Main) {
                        if (uploadCallKeys[attachment.id] == key) {
                            draftAttachments = draftAttachments.map {
                                if (it.id == attachment.id && it.status == AttachmentStatus.UPLOADING) it.copy(progress = pct) else it
                            }
                        }
                    }
                }
                if (uploadCallKeys[attachment.id] != key) return@launch
                file.delete()
                draftAttachments = draftAttachments.map {
                    if (it.id == attachment.id) it.copy(status = AttachmentStatus.READY, serverFileId = uploaded.id, mimeType = mime, error = "", progress = 100) else it
                }
                saveCurrentDraft()
            } catch (_: kotlinx.coroutines.CancellationException) {
                // cancelled by user
            } catch (e: Exception) {
                if (uploadCallKeys[attachment.id] != key) return@launch
                draftAttachments = draftAttachments.map {
                    if (it.id == attachment.id) it.copy(status = AttachmentStatus.ERROR, error = e.message ?: "Ошибка загрузки") else it
                }
                saveCurrentDraft()
            } finally {
                if (uploadCallKeys[attachment.id] == key) {
                    uploadJobs.remove(attachment.id)
                    uploadCallKeys.remove(attachment.id)
                }
            }
        }
                uploadJobs[attachment.id] = job
    }

internal fun HostChatState.retryAttachmentUpload(id: String) {
        val att = draftAttachments.find { it.id == id } ?: return
        if (att.source == "server") {
            updateAttachment(id) { it.copy(status = AttachmentStatus.READY, error = "") }
            return
        }
        cancelAttachmentUpload(id)
        startAttachmentUpload(att.copy(status = AttachmentStatus.QUEUED, error = ""))
    }

internal fun HostChatState.refreshServerFiles(query: String = serverFilesQuery) {
        scope.launch {
            serverFilesLoading = true
            serverFilesError = ""
            try {
                val items = api.listUserFiles(authToken, query)
                serverFiles.clear()
                serverFiles.addAll(items)
            } catch (e: Exception) {
                serverFilesError = e.message ?: "Не удалось загрузить файлы"
            } finally {
                serverFilesLoading = false
            }
        }
    }

internal fun HostChatState.refreshKnowledgeAndTools() {
        scope.launch {
            try {
                val k = api.listKnowledgeBases(authToken)
                knowledgeBases.clear(); knowledgeBases.addAll(k)
            } catch (_: Exception) { }
            try {
                val t = api.listTools(authToken)
                serverTools.clear(); serverTools.addAll(t)
            } catch (_: Exception) { }
        }
    }

internal fun HostChatState.ensureChatSelected() {
        if (chats.isEmpty()) {
            val id = "local-${System.currentTimeMillis()}"
            chats.add(ChatThread(id, "Новый чат", "Только что", selectedModel, updatedAtMs = System.currentTimeMillis()))
            messages[id] = emptyList()
        chatHistories[id] = ChatHistoryState()
            selectedChatId = id
        } else if (selectedChatId.isBlank() || chats.none { it.id == selectedChatId }) {
            selectedChatId = chats.first().id
        }
    }

internal fun HostChatState.currentTimestamp(): Long = System.currentTimeMillis()

internal fun HostChatState.formatTime(timestamp: Long): String {
        val ts = normalizeMessageTimestamp(timestamp)
        return if (ts <= 0L) {
            "Только что"
        } else {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
        }
    }

internal fun HostChatState.messageAttachmentsToJson(list: List<MessageAttachment>): JSONArray {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject()
                    .put("name", a.name)
                    .put("type", a.mimeType)
                    .put("content_type", a.mimeType)
                    .put("url", a.url)
                    .put("uri", a.uri)
                    .put("id", a.serverFileId)
            )
        }
        return arr
    }

internal fun HostChatState.messageAttachmentsFromAny(value: Any?): List<MessageAttachment> {
        val out = mutableListOf<MessageAttachment>()
        fun addObj(obj: JSONObject) {
            val name = firstJsonString(obj, "name", "filename", "file_name", "title").ifBlank { "Файл" }
            val mime = firstJsonString(obj, "type", "mime_type", "content_type")
            val rawUrl = firstJsonString(obj, "url", "data", "src", "image_url")
            val uri = firstJsonString(obj, "uri")
            val id = firstJsonString(obj, "id", "file_id")
            val nestedUrl = when (val u = obj.opt("image_url")) {
                is JSONObject -> firstJsonString(u, "url")
                is String -> u
                else -> ""
            }.ifBlank {
                when (val u = obj.opt("url")) {
                    is JSONObject -> firstJsonString(u, "url")
                    else -> ""
                }
            }
            val finalUrl = rawUrl.ifBlank { nestedUrl }
            val finalMime = mime.ifBlank {
                when {
                    finalUrl.startsWith("data:image") -> "image/*"
                    name.matches(Regex(".*\\.(png|jpe?g|webp|gif|bmp)$", RegexOption.IGNORE_CASE)) -> "image/*"
                    else -> ""
                }
            }
            if (name.isNotBlank() || finalUrl.isNotBlank() || id.isNotBlank() || uri.isNotBlank()) {
                out.add(MessageAttachment(name = name, mimeType = finalMime, uri = uri, serverFileId = id, url = finalUrl))
            }
        }
        ChatRuntime.sendJob = sendJob
        when (value) {
            is JSONArray -> for (i in 0 until value.length()) {
                val item = value.opt(i)
                when (item) {
                    is JSONObject -> {
                        if (item.optString("type") == "image_url") {
                            val u = item.optJSONObject("image_url")?.optString("url").orEmpty()
                            if (u.isNotBlank()) out.add(MessageAttachment(name = "image", mimeType = "image/*", url = u))
                        } else {
                            addObj(item)
                        }
                    }
                    is String -> if (item.startsWith("data:image") || item.startsWith("http")) {
                        out.add(MessageAttachment(name = "image", mimeType = "image/*", url = item))
                    }
                }
            }
            is JSONObject -> addObj(value)
        }
        return out.distinctBy { it.serverFileId.ifBlank { it.url.ifBlank { it.uri + "|" + it.name } } }
    }

internal fun HostChatState.messagesToChatObject(title: String, list: List<ChatMessage>, model: String): JSONObject {
        // Backward-compatible builder from linear list (used as fallback).
        val history = historyFromLinear(list, model)
        return chatObjectFromHistory(title, model, history)
    }

internal fun HostChatState.chatObjectFromHistory(title: String, model: String, history: ChatHistoryState): JSONObject {
        val msgMap = JSONObject()
        val msgArray = JSONArray()
        val orderedIds = history.messagesById.keys.toList()
        orderedIds.forEach { id ->
            val msg = history.messagesById[id] ?: return@forEach
            val obj = messageToJson(msg, model)
            msgMap.put(id, obj)
            msgArray.put(obj)
        }
        val currentId = history.currentId ?: orderedIds.lastOrNull()
        return JSONObject()
            .put("title", title)
            .put("model", model)
            .put("models", JSONArray().put(model))
            .put("messages", msgArray)
            .put("params", JSONObject())
            .put("tags", JSONArray())
            .put("files", JSONArray())
            .put("currentId", currentId ?: JSONObject.NULL)
            .put("rootId", rootIdOf(history) ?: JSONObject.NULL)
            .put("history", JSONObject().put("messages", msgMap).put("currentId", currentId ?: JSONObject.NULL).put("rootId", rootIdOf(history) ?: JSONObject.NULL))
    }

internal fun HostChatState.messageToJson(msg: ChatMessage, fallbackModel: String): JSONObject {
    val obj = JSONObject()
        .put("id", msg.id)
        .put("parentId", msg.parentId ?: JSONObject.NULL)
        .put("childrenIds", JSONArray().also { arr -> msg.childrenIds.forEach { arr.put(it) } })
        .put("role", when (msg.role) { MessageRole.USER -> "user"; MessageRole.ASSISTANT -> "assistant"; MessageRole.SYSTEM -> "system" })
        .put("content", msg.text)
        .put("model", msg.model.ifBlank { fallbackModel })
        .put("done", msg.done)
        .put("timestamp", if (msg.timestampMs > 0) msg.timestampMs / 1000 else currentTimestamp())
    if (msg.attachments.isNotEmpty()) obj.put("files", messageAttachmentsToJson(msg.attachments))
    return obj
}

internal fun HostChatState.rootIdOf(history: ChatHistoryState): String? {
    return history.messagesById.values.firstOrNull { it.parentId == null }?.id
        ?: history.messagesById.keys.firstOrNull()
}

internal fun HostChatState.historyFromLinear(list: List<ChatMessage>, model: String): ChatHistoryState {
    val ids = list.map { it.id }
    val map = linkedMapOf<String, ChatMessage>()
    list.forEachIndexed { index, msg ->
        map[msg.id] = msg.copy(
            parentId = if (index == 0) null else ids[index - 1],
            childrenIds = if (index + 1 < ids.size) listOf(ids[index + 1]) else emptyList(),
            timestampMs = if (msg.timestampMs > 0) msg.timestampMs else System.currentTimeMillis(),
            model = msg.model.ifBlank { model }
        )
    }
    return ChatHistoryState(messagesById = map, currentId = ids.lastOrNull())
}

internal fun HostChatState.messagesFromChatObject(chatObj: JSONObject, currentId: String = ""): List<ChatMessage> {
    val history = parseHistoryState(chatObj, currentId)
    return activeBranchMessages(history)
}

internal fun HostChatState.parseHistoryState(chatObj: JSONObject, currentIdHint: String = ""): ChatHistoryState {
    val objects = LinkedHashMap<String, JSONObject>()
    val history = chatObj.optJSONObject("history")
    val historyMessages = history?.optJSONObject("messages")
    if (historyMessages != null) {
        for (key in historyMessages.keys()) {
            val obj = historyMessages.optJSONObject(key) ?: continue
            val id = firstJsonString(obj, "id").ifBlank { key }
            objects[id] = obj
        }
    } else {
        val array = chatObj.optJSONArray("messages") ?: JSONArray()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = firstJsonString(obj, "id").ifBlank { "m-" + i + "-" + System.currentTimeMillis() }
            objects[id] = obj
        }
    }
    if (objects.isEmpty()) return ChatHistoryState()

    val map = linkedMapOf<String, ChatMessage>()
    objects.forEach { (id, obj) ->
        val role = messageRole(firstJsonString(obj, "role")) ?: MessageRole.ASSISTANT
        val tsRaw = obj.optLong("timestamp", 0L).takeIf { it > 0 } ?: obj.optLong("created_at", 0L)
        val tsMs = normalizeMessageTimestamp(tsRaw)
        val children = mutableListOf<String>()
        val childrenArr = obj.optJSONArray("childrenIds")
        if (childrenArr != null) {
            for (i in 0 until childrenArr.length()) {
                val cid = childrenArr.optString(i)
                if (cid.isNotBlank()) children.add(cid)
            }
        }
        val parentRaw = obj.opt("parentId")
        val parentId = when (parentRaw) {
            is String -> parentRaw.takeIf { it.isNotBlank() && it != "null" }
            else -> null
        }
        map[id] = ChatMessage(
            id = id,
            role = role,
            text = jsonText(obj.opt("content")),
            time = formatMessageTime(tsMs),
            attachments = messageAttachmentsFromAny(obj.opt("files") ?: obj.opt("images")),
            parentId = parentId,
            childrenIds = children,
            timestampMs = tsMs,
            model = firstJsonString(obj, "model", "modelName"),
            done = obj.optBoolean("done", true)
        )
    }

    val hasChildren = map.values.any { it.childrenIds.isNotEmpty() }
    val normalized = if (hasChildren) map else {
        val order = objects.keys.toList()
        val byParent = linkedMapOf<String?, MutableList<String>>()
        order.forEach { id ->
            val p = map[id]?.parentId
            byParent.getOrPut(p) { mutableListOf() }.add(id)
        }
        val noParents = map.values.all { it.parentId == null }
        if (noParents && order.size > 1) {
            val linked = map.toMutableMap()
            order.forEachIndexed { idx, id ->
                val prev = order.getOrNull(idx - 1)
                val next = order.getOrNull(idx + 1)
                val cur = linked[id] ?: return@forEachIndexed
                linked[id] = cur.copy(parentId = prev, childrenIds = listOfNotNull(next))
            }
            linked
        } else {
            val linked = map.toMutableMap()
            linked.keys.toList().forEach { id ->
                val cur = linked[id] ?: return@forEach
                linked[id] = cur.copy(childrenIds = byParent[id].orEmpty())
            }
            linked
        }
    }

    val targetId = currentIdHint.ifBlank { firstJsonStringOrEmpty(history, "currentId") }
        .ifBlank { firstJsonString(chatObj, "currentId") }
        .ifBlank { normalized.keys.lastOrNull().orEmpty() }

    return ChatHistoryState(messagesById = normalized, currentId = targetId.takeIf { it.isNotBlank() })
}

internal fun HostChatState.activeBranchMessages(history: ChatHistoryState): List<ChatMessage> {
    if (history.messagesById.isEmpty()) return emptyList()
    val currentId = history.currentId?.takeIf { history.messagesById.containsKey(it) }
        ?: history.messagesById.keys.last()
    val up = ArrayList<String>()
    val visited = HashSet<String>()
    var cursor: String? = currentId
    while (cursor != null && visited.add(cursor)) {
        up.add(cursor)
        cursor = history.messagesById[cursor]?.parentId
    }
    up.reverse()
    val down = ArrayList<String>()
    var tail = currentId
    val visitedDown = HashSet<String>(up)
    while (true) {
        val node = history.messagesById[tail] ?: break
        val next = node.childrenIds.lastOrNull { it in history.messagesById } ?: break
        if (!visitedDown.add(next)) break
        down.add(next)
        tail = next
    }
    val ids = up + down
    return ids.mapNotNull { id ->
        val node = history.messagesById[id] ?: return@mapNotNull null
        val parent = node.parentId?.let { history.messagesById[it] }
        val siblings = parent?.childrenIds?.filter { history.messagesById.containsKey(it) } ?: listOf(id)
        val sibIndex = siblings.indexOf(id).let { if (it >= 0) it else 0 }
        node.copy(
            siblingIndex = sibIndex,
            siblingCount = siblings.size.coerceAtLeast(1),
            time = formatMessageTime(node.timestampMs)
        )
    }
}

internal fun HostChatState.setChatHistory(chatId: String, history: ChatHistoryState) {
    chatHistories[chatId] = history
    messages[chatId] = activeBranchMessages(history)
}

internal fun HostChatState.currentHistory(chatId: String): ChatHistoryState {
    return chatHistories[chatId] ?: historyFromLinear(messages[chatId].orEmpty(), selectedModel)
}

internal fun HostChatState.applyRemoteChatList(remoteChats: List<RemoteChat>) {
        val selectedRemoteId = chats.find { it.id == selectedChatId }?.remoteId.orEmpty()

        remoteChats.forEach { remote ->
            val index = chats.indexOfFirst { it.remoteId == remote.id }
            val updatedAtMs = normalizeMessageTimestamp(remote.updatedAt)
            val updated = ChatThread(
                id = if (index >= 0) chats[index].id else "remote-${remote.id}",
                title = remote.title.ifBlank { "Чат" },
                updatedAt = formatTime(updatedAtMs),
                model = if (index >= 0) chats[index].model else selectedModel,
                remoteId = remote.id,
                updatedAtMs = updatedAtMs
            )
            if (index >= 0) chats[index] = updated else chats.add(updated)
        }

        val serverIds = remoteChats.map { it.id }.toSet()
        val toRemove = chats.filter { it.remoteId.isNotBlank() && it.remoteId !in serverIds }
        toRemove.forEach { chat ->
            messages.remove(chat.id)
            chats.remove(chat)
        }
        if (remoteChats.isEmpty()) {
            val localPlaceholders = chats.filter { it.remoteId.isBlank() && it.title == "Новый чат" && messages[it.id].isNullOrEmpty() }
            localPlaceholders.forEach { chat ->
                messages.remove(chat.id)
                chats.remove(chat)
            }
        }

        if (selectedRemoteId.isNotBlank() && chats.none { it.remoteId == selectedRemoteId }) {
            selectedChatId = chats.firstOrNull()?.id.orEmpty()
        }
        ensureChatSelected()
    }

internal suspend fun HostChatState.loadRemoteChat(thread: ChatThread) {
        val remoteId = thread.remoteId
        if (authToken.isBlank() || remoteId.isBlank()) return
        if (OpenWebApi.normalizeBase(serverUrl).isEmpty()) return

        adminBusy = true
        try {
            val remote = OpenWebApi(serverUrl, trustedCertFingerprints()).getChat(authToken, remoteId)
            val history = if (remote.chat.length() > 0) parseHistoryState(remote.chat, remote.currentMessageId) else ChatHistoryState()
            setChatHistory(thread.id, history)
            val index = chats.indexOfFirst { it.id == thread.id }
            val model = firstModelFromChat(remote.chat).ifBlank { thread.model }
            val remoteUpdatedAtMs = normalizeMessageTimestamp(remote.updatedAt)
            if (index >= 0) {
                chats[index] = chats[index].copy(
                    title = remote.title.ifBlank { thread.title },
                    updatedAt = formatTime(remoteUpdatedAtMs),
                    updatedAtMs = remoteUpdatedAtMs,
                    model = model
                )
            }
            if (model.isNotBlank()) selectedModel = model
            selectedChatId = thread.id
            cacheChats()
        } catch (_: Exception) {
            // keep local cached chat
        } finally {
            adminBusy = false
        }
    }

internal suspend fun HostChatState.loadRemoteChats(client: OpenWebApi, selectFirst: Boolean = false) {
        val remote = client.listChats(authToken)
        applyRemoteChatList(remote)
        chatsLoadError = ""
        if (selectFirst && remote.isNotEmpty()) {
            val target = chats.find { it.remoteId == remote.first().id }
            if (target != null) {
                selectedChatId = target.id
                loadRemoteChat(target)
            }
        }
    }

internal suspend fun HostChatState.saveRemoteChat(thread: ChatThread, list: List<ChatMessage>) {
        if (isTemporaryChat) return
        if (authToken.isBlank() || OpenWebApi.normalizeBase(serverUrl).isEmpty()) return
        val remoteId = thread.remoteId
        val model = thread.model.ifBlank { selectedModel }
        val history = chatHistories[thread.id] ?: historyFromLinear(list, model)
        val chatObj = chatObjectFromHistory(thread.title, model, history)
        val client = OpenWebApi(serverUrl, trustedCertFingerprints())

        if (remoteId.isBlank()) {
            val remote = client.createChat(authToken, thread.title, chatObj)
            if (remote.id.isBlank()) throw ApiException("Сервер не вернул id чата")
            val index = chats.indexOfFirst { it.id == thread.id }
            if (index >= 0) {
                chats[index] = chats[index].copy(
                    remoteId = remote.id,
                    title = remote.title.ifBlank { thread.title },
                    updatedAt = formatTime(normalizeMessageTimestamp(remote.updatedAt)),
                    updatedAtMs = normalizeMessageTimestamp(remote.updatedAt)
                )
            }
        } else {
            val remote = client.updateChat(authToken, remoteId, chatObj)
            val index = chats.indexOfFirst { it.id == thread.id }
            if (index >= 0) {
                chats[index] = chats[index].copy(
                    title = remote.title.ifBlank { thread.title },
                    updatedAt = formatTime(normalizeMessageTimestamp(remote.updatedAt)),
                    updatedAtMs = normalizeMessageTimestamp(remote.updatedAt)
                )
            }
        }
        cacheChats()
    }

internal fun HostChatState.deleteChat(thread: ChatThread) {
        scope.launch {
            if (thread.remoteId.isNotBlank()) {
                try {
                    OpenWebApi(serverUrl).deleteChat(authToken, thread.remoteId)
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Не удалось удалить чат на сервере")
                    return@launch
                }
            }
            messages.remove(thread.id)
            chats.removeAll { it.id == thread.id }
            if (selectedChatId == thread.id) {
                selectedChatId = ""
                ensureChatSelected()
            }
            snackbarHostState.showSnackbar("Не удалось загрузить чаты")
        }
    }


internal fun HostChatState.clearSession(notify: Boolean = true) {
        authToken = ""
        accountId = ""
        accountName = ""
        accountEmail = ""
        accountRole = ""
        loginEmail = ""
        password = ""
        authError = ""
        chats.clear()
        messages.clear()
        availableModels.clear()
        adminUsers.clear()
        selectedChatId = ""
        selectedModel = ""
        draft = ""
        connectionStatus = ConnectionStatus.OFFLINE
        prefs.edit()
            .remove("auth_token")
            .remove("account_id")
            .remove("account_name")
            .remove("account_email")
            .remove("account_role")
            .apply()
        if (notify) {
            scope.launch { snackbarHostState.showSnackbar("Не удалось загрузить чат") }
        }
    }

internal suspend fun HostChatState.loadServerData(client: OpenWebApi) {
        if (authToken.isBlank()) {
            connectionStatus = ConnectionStatus.OFFLINE
            return
        }
        if (OpenWebApi.normalizeBase(serverUrl).isEmpty()) {
            clearSession(notify = false)
            screen = AppScreen.ACCOUNT
            return
        }

        adminBusy = true
        adminError = ""
        connectionStatus = ConnectionStatus.RECONNECTING
        try {
            val user = try {
                client.currentUser(authToken)
            } catch (e: ApiException) {
                if (e.code == 401) {
                    clearSession(notify = false)
                    authError = "Не удалось обновить чат"
                    screen = AppScreen.ACCOUNT
                    return
                }
                throw e
            }

            val resolvedRole = user.role.ifBlank { "user" }
            accountId = user.id.ifBlank { accountId }
            accountName = user.name.ifBlank { accountName }
            accountEmail = user.email.ifBlank { accountEmail }
            accountRole = resolvedRole
            secureStore.putString("account_id", accountId)
            secureStore.putString("account_name", accountName)
            secureStore.putString("account_email", accountEmail)
            secureStore.putString("account_role", accountRole)

            val models = client.listModels(authToken)
            availableModels.clear()
            availableModels.addAll(models)
            if (selectedModel.isEmpty() || selectedModel !in models) {
                selectedModel = models.firstOrNull().orEmpty()
            }

            if (resolvedRole.equals("admin", ignoreCase = true)) {
                val users = client.listUsers(authToken)
                adminUsers.clear()
                adminUsers.addAll(users)
            } else {
                adminUsers.clear()
            }

            //
            //
            val selected = chats.find { it.id == selectedChatId }
            val selectFirst = selected == null ||
                (selected.remoteId.isBlank() && messages[selected.id].orEmpty().isEmpty())
            try {
                loadRemoteChats(client, selectFirst = selectFirst)
            } catch (_: Exception) {
                //
            }
            connectionStatus = ConnectionStatus.ONLINE
        } catch (e: CertificateTrustRequiredException) {
            pendingCertHost = e.host
            pendingCertFingerprint = e.fingerprintSha256
            showCertWarning = true
            adminError = "Чат"
            connectionStatus = ConnectionStatus.OFFLINE
        } catch (e: ApiException) {
            adminError = e.message ?: "Чат"
            connectionStatus = ConnectionStatus.OFFLINE
        } catch (e: Exception) {
            adminError = e.message ?: "Чат удалён"
            connectionStatus = ConnectionStatus.OFFLINE
        } finally {
            adminBusy = false
        }
    }



internal fun HostChatState.newChat() {
        val id = "local-${System.currentTimeMillis()}"
        chats.add(0, ChatThread(id, "Новый чат", "Только что", selectedModel, updatedAtMs = System.currentTimeMillis()))
        messages[id] = emptyList()
        selectedChatId = id
        draft = ""
        draftAttachments = emptyList()
        draftTools = DraftTools()
        adminError = ""
        authError = ""
        ChatRuntime.lastFailedChatId = null
        ChatRuntime.lastFailedUserText = null
        isSending = false
        ChatRuntime.isSending.value = false
        ChatRuntime.sendingStatus.value = null
        screen = AppScreen.CHAT
        scope.launch { drawerState.close() }
    }

internal fun HostChatState.stopSending() {
        sendJob?.cancel()
        ChatRuntime.sendJob?.cancel()
        sendJob = null
        ChatRuntime.sendJob = null
        ChatRuntime.sendingChatId = null
        ChatRuntime.isSending.value = false
        ChatRuntime.sendingStatus.value = null
        isSending = false
    }

internal fun HostChatState.appendNode(chatId: String, node: ChatMessage, makeCurrent: Boolean = true): ChatHistoryState {
    val current = currentHistory(chatId)
    val map = current.messagesById.toMutableMap()
    val parentId = node.parentId
    if (parentId != null) {
        val parent = map[parentId]
        if (parent != null) {
            val children = parent.childrenIds.toMutableList()
            if (!children.contains(node.id)) children.add(node.id)
            map[parentId] = parent.copy(childrenIds = children)
        }
    }
    map[node.id] = node
    val next = ChatHistoryState(messagesById = map, currentId = if (makeCurrent) node.id else current.currentId)
    setChatHistory(chatId, next)
    return next
}

internal fun HostChatState.updateNode(chatId: String, nodeId: String, transform: (ChatMessage) -> ChatMessage) {
    val current = currentHistory(chatId)
    val existing = current.messagesById[nodeId] ?: return
    val map = current.messagesById.toMutableMap()
    map[nodeId] = transform(existing)
    setChatHistory(chatId, current.copy(messagesById = map))
}

internal fun HostChatState.removeNode(chatId: String, nodeId: String) {
    val current = currentHistory(chatId)
    val node = current.messagesById[nodeId] ?: return
    val map = current.messagesById.toMutableMap()
    fun collectDescendants(id: String, out: MutableSet<String>) {
        val n = map[id] ?: return
        n.childrenIds.forEach { cid -> if (out.add(cid)) collectDescendants(cid, out) }
    }
    val toRemove = linkedSetOf<String>()
    toRemove.add(nodeId)
    collectDescendants(nodeId, toRemove)
    val parentId = node.parentId
    if (parentId != null) {
        val parent = map[parentId]
        if (parent != null) {
            map[parentId] = parent.copy(childrenIds = parent.childrenIds.filterNot { it in toRemove })
        }
    }
    toRemove.forEach { map.remove(it) }
    var newCurrent = current.currentId
    if (newCurrent == null || newCurrent in toRemove) {
        newCurrent = parentId?.takeIf { map.containsKey(it) } ?: map.keys.lastOrNull()
    }
    setChatHistory(chatId, ChatHistoryState(messagesById = map, currentId = newCurrent))
}

internal fun HostChatState.switchBranch(messageId: String, delta: Int) {
    val chatId = selectedChatId
    if (chatId.isBlank()) return
    val history = currentHistory(chatId)
    val node = history.messagesById[messageId] ?: return
    val parentId = node.parentId ?: return
    val parent = history.messagesById[parentId] ?: return
    val siblings = parent.childrenIds.filter { history.messagesById.containsKey(it) }
    if (siblings.size <= 1) return
    val idx = siblings.indexOf(messageId)
    if (idx < 0) return
    val nextIdx = (idx + delta).coerceIn(0, siblings.lastIndex)
    if (nextIdx == idx) return
    var target = siblings[nextIdx]
    // descend to leaf following last child
    val visited = HashSet<String>()
    while (visited.add(target)) {
        val next = history.messagesById[target]?.childrenIds?.lastOrNull { history.messagesById.containsKey(it) } ?: break
        target = next
    }
    setChatHistory(chatId, history.copy(currentId = target))
    val thread = chats.find { it.id == chatId } ?: return
    scope.launch { runCatching { saveRemoteChat(thread, messages[chatId].orEmpty()) } }
}

internal fun HostChatState.regenerateResponse(assistantMessageId: String) {
    val chatId = selectedChatId
    if (chatId.isBlank() || isSending) return
    val history = currentHistory(chatId)
    val assistant = history.messagesById[assistantMessageId] ?: return
    if (assistant.role != MessageRole.ASSISTANT) return
    val userId = assistant.parentId ?: return
    val user = history.messagesById[userId] ?: return
    if (user.role != MessageRole.USER) return
    // build request messages up to user
    val branch = branchUpTo(history, userId)
    launchCompletion(chatId = chatId, requestBranch = branch, parentForAssistant = userId, draftForRestore = null, attachmentsForRestore = null, toolsForRestore = null)
}

internal fun HostChatState.editUserMessage(userMessageId: String, newContent: String) {
    val chatId = selectedChatId
    if (chatId.isBlank() || isSending) return
    val text = newContent.trim()
    if (text.isBlank()) return
    val history = currentHistory(chatId)
    val original = history.messagesById[userMessageId] ?: return
    if (original.role != MessageRole.USER) return
    val newUser = original.copy(
        id = "u-" + System.currentTimeMillis(),
        text = text,
        time = currentTime(),
        timestampMs = System.currentTimeMillis(),
        childrenIds = emptyList(),
        done = true
    )
    val next = appendNode(chatId, newUser, makeCurrent = true)
    val branch = branchUpTo(next, newUser.id)
    launchCompletion(chatId = chatId, requestBranch = branch, parentForAssistant = newUser.id, draftForRestore = null, attachmentsForRestore = null, toolsForRestore = null)
}

internal fun HostChatState.continueResponse(assistantMessageId: String) {
    val chatId = selectedChatId
    if (chatId.isBlank() || isSending) return
    val history = currentHistory(chatId)
    val assistant = history.messagesById[assistantMessageId] ?: return
    if (assistant.role != MessageRole.ASSISTANT) return
    val branch = branchUpTo(history, assistantMessageId)
    // append a synthetic user instruction is not needed; ask model to continue by sending same context
    val continueBranch = branch + ChatMessage(id = "__continue__", role = MessageRole.USER, text = "Продолжи ответ с того места, где остановился. Не повторяй уже написанное.", time = currentTime(), timestampMs = System.currentTimeMillis())
    launchCompletion(chatId = chatId, requestBranch = continueBranch, parentForAssistant = assistant.parentId ?: assistantMessageId, draftForRestore = null, attachmentsForRestore = null, toolsForRestore = null, appendToAssistantId = assistantMessageId)
}

internal fun HostChatState.deleteMessage(messageId: String) {
    val chatId = selectedChatId
    if (chatId.isBlank() || isSending) return
    removeNode(chatId, messageId)
    val thread = chats.find { it.id == chatId } ?: return
    scope.launch { runCatching { saveRemoteChat(thread, messages[chatId].orEmpty()) } }
}

internal fun HostChatState.branchUpTo(history: ChatHistoryState, nodeId: String): List<ChatMessage> {
    val out = ArrayList<ChatMessage>()
    var cursor: String? = nodeId
    val visited = HashSet<String>()
    while (cursor != null && visited.add(cursor)) {
        val node = history.messagesById[cursor] ?: break
        out.add(node)
        cursor = node.parentId
    }
    out.reverse()
    return out
}

internal fun HostChatState.launchCompletion(
    chatId: String,
    requestBranch: List<ChatMessage>,
    parentForAssistant: String?,
    draftForRestore: String?,
    attachmentsForRestore: List<DraftAttachment>?,
    toolsForRestore: DraftTools?,
    appendToAssistantId: String? = null
) {
    val model = selectedModel.trim()
    if (model.isEmpty()) {
        scope.launch { snackbarHostState.showSnackbar("Выберите модель") }
        return
    }
    if (authToken.isBlank()) {
        scope.launch { snackbarHostState.showSnackbar("Сначала войдите в аккаунт") }
        return
    }
    if (OpenWebApi.normalizeBase(serverUrl).isEmpty()) {
        scope.launch { snackbarHostState.showSnackbar("Укажите адрес сервера в настройках") }
        return
    }

    val assistantId = appendToAssistantId ?: ("a-" + System.currentTimeMillis())
    val existingAssistant = appendToAssistantId?.let { currentHistory(chatId).messagesById[it] }
    val assistantNode = existingAssistant ?: ChatMessage(
        id = assistantId,
        role = MessageRole.ASSISTANT,
        text = "",
        time = currentTime(),
        parentId = parentForAssistant,
        timestampMs = System.currentTimeMillis(),
        model = model,
        done = false
    )
    if (existingAssistant == null) {
        appendNode(chatId, assistantNode, makeCurrent = true)
    } else {
        updateNode(chatId, assistantId) { it.copy(done = false) }
        setChatHistory(chatId, currentHistory(chatId).copy(currentId = assistantId))
    }

    val job = scope.launch {
        isSending = true
        ChatRuntime.isSending.value = true
        ChatRuntime.sendingStatus.value = "Модель готовит ответ..."
        ChatRuntime.sendingChatId = chatId
        ChatRuntime.lastFailedChatId = null
        ChatRuntime.lastFailedUserText = null
        try {
            val requestMessages = requestBranch.filter { it.id != "__continue__" || it.role == MessageRole.USER }.map { msg ->
                ApiChatMessage(role = when (msg.role) { MessageRole.USER -> "user"; MessageRole.ASSISTANT -> "assistant"; MessageRole.SYSTEM -> "system" }, content = msg.text)
            }
            val options = ChatCompletionOptions()
            val answer = api.chatCompletion(authToken, model, requestMessages, options) { status ->
                ChatRuntime.sendingStatus.value = status.takeIf { it.isNotBlank() }
            }
            val finalText = if (existingAssistant != null) {
                val sep = if (existingAssistant.text.isBlank() || answer.isBlank()) "" else "\n"
                existingAssistant.text + sep + answer
            } else answer
            updateNode(chatId, assistantId) { it.copy(text = finalText, done = true, model = model, timestampMs = System.currentTimeMillis(), time = currentTime()) }
            setChatHistory(chatId, currentHistory(chatId).copy(currentId = assistantId))

            val i = chats.indexOfFirst { it.id == chatId }
            if (i >= 0) {
                chats[i] = chats[i].copy(updatedAt = "Только что", model = model, updatedAtMs = System.currentTimeMillis())
            }
            chats.find { it.id == chatId }?.let { thread -> runCatching { saveRemoteChat(thread, messages[chatId].orEmpty()) } }
            secureStore.remove(SecureStore.draftKey(chatId))
        } catch (_: kotlinx.coroutines.CancellationException) {
            updateNode(chatId, assistantId) { it.copy(done = true) }
            if (draftForRestore != null && selectedChatId == chatId && draft.isBlank()) {
                draft = draftForRestore
                if (attachmentsForRestore != null) draftAttachments = attachmentsForRestore
                if (toolsForRestore != null) draftTools = toolsForRestore
                saveCurrentDraft()
            }
        } catch (e: CertificateTrustRequiredException) {
            pendingCertHost = e.host
            pendingCertFingerprint = e.fingerprintSha256
            showCertWarning = true
            if (existingAssistant == null) removeNode(chatId, assistantId)
            if (draftForRestore != null && selectedChatId == chatId && draft.isBlank() && draftAttachments.isEmpty()) {
                draft = draftForRestore
                draftAttachments = attachmentsForRestore ?: emptyList()
                draftTools = toolsForRestore ?: DraftTools()
                saveCurrentDraft()
            }
            scope.launch { snackbarHostState.showSnackbar("Нужно подтвердить сертификат сервера") }
        } catch (e: ApiException) {
            val errText = e.message ?: "Ошибка отправки"
            if (existingAssistant == null) {
                updateNode(chatId, assistantId) { it.copy(text = errText, done = true) }
            } else {
                scope.launch { snackbarHostState.showSnackbar(errText) }
            }
            if (draftForRestore != null && selectedChatId == chatId && draft.isBlank() && draftAttachments.isEmpty()) {
                draft = draftForRestore
                draftAttachments = attachmentsForRestore ?: emptyList()
                draftTools = toolsForRestore ?: DraftTools()
                saveCurrentDraft()
            }
            ChatRuntime.lastFailedChatId = chatId
            ChatRuntime.lastFailedUserText = draftForRestore
        } catch (e: Exception) {
            val errText = "Ошибка подключения: " + (e.message ?: "неизвестная ошибка")
            if (existingAssistant == null) {
                updateNode(chatId, assistantId) { it.copy(text = errText, done = true) }
            } else {
                scope.launch { snackbarHostState.showSnackbar(errText) }
            }
            if (draftForRestore != null && selectedChatId == chatId && draft.isBlank() && draftAttachments.isEmpty()) {
                draft = draftForRestore
                draftAttachments = attachmentsForRestore ?: emptyList()
                draftTools = toolsForRestore ?: DraftTools()
                saveCurrentDraft()
            }
        } finally {
            if (ChatRuntime.sendingChatId == chatId) {
                isSending = false
                ChatRuntime.isSending.value = false
                ChatRuntime.sendingStatus.value = null
                sendJob = null
                ChatRuntime.sendJob = null
                ChatRuntime.sendingChatId = null
            }
        }
    }
    sendJob = job
    ChatRuntime.sendJob = job
}

internal fun HostChatState.sendMessage() {
        val text = draft.trim()
        if (text.isBlank() || ChatRuntime.isSending.value) return
        if (draftAttachments.any { it.status == AttachmentStatus.UPLOADING || it.status == AttachmentStatus.QUEUED }) {
            scope.launch { snackbarHostState.showSnackbar("Дождитесь загрузки вложений") }
            return
        }
        if (draftAttachments.any { it.status == AttachmentStatus.ERROR }) {
            scope.launch { snackbarHostState.showSnackbar("Исправьте ошибки во вложениях или удалите их") }
            return
        }

        if (authToken.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar("Сначала войдите в аккаунт") }
            return
        }
        if (OpenWebApi.normalizeBase(serverUrl).isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("Укажите адрес сервера в настройках") }
            return
        }
        val model = selectedModel.trim()
        if (model.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("Выберите модель") }
            return
        }

        ensureChatSelected()
        val chatId = selectedChatId
        val draftForSend = draft
        val attachmentsForSend = draftAttachments
        val toolsForSend = draftTools
        val now = System.currentTimeMillis()
        val history = currentHistory(chatId)
        val parentId = history.currentId
        val userMessage = ChatMessage(
            id = "u-" + now,
            role = MessageRole.USER,
            text = text,
            time = currentTime(),
            timestampMs = now,
            parentId = parentId,
            attachments = attachmentsForSend.map { att ->
                MessageAttachment(name = att.name, mimeType = att.mimeType, uri = att.uri, serverFileId = att.serverFileId, url = if (att.serverFileId.isBlank()) att.uri else "")
            }
        )
        appendNode(chatId, userMessage, makeCurrent = true)
        draft = ""
        draftAttachments = emptyList()
        draftTools = DraftTools()

        val title = chats.find { it.id == chatId }?.title.orEmpty()
        val index = chats.indexOfFirst { it.id == chatId }
        if (index >= 0 && (title.isBlank() || title == "Новый чат")) {
            val shortTitle = text.replace('\n', ' ').trim().take(40).ifBlank { "Новый чат" }
            chats[index] = chats[index].copy(title = shortTitle, updatedAt = "Только что", model = model, updatedAtMs = now)
        } else if (index >= 0) {
            chats[index] = chats[index].copy(updatedAt = "Только что", model = model, updatedAtMs = now)
        }

        val branch = branchUpTo(currentHistory(chatId), userMessage.id)
        launchCompletion(chatId = chatId, requestBranch = branch, parentForAssistant = userMessage.id, draftForRestore = draftForSend, attachmentsForRestore = attachmentsForSend, toolsForRestore = toolsForSend)
    }

internal fun HostChatState.exportActiveChatMarkdown(): String {
    val chatId = selectedChatId
    val thread = chats.find { it.id == chatId }
    val title = thread?.title?.ifBlank { "Чат" } ?: "Чат"
    val model = thread?.model?.ifBlank { selectedModel }.orEmpty()
    val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
    val sb = StringBuilder()
    sb.appendLine("# " + title)
    sb.appendLine()
    sb.appendLine("- Дата экспорта: " + date)
    if (model.isNotBlank()) sb.appendLine("- Модель: " + model)
    sb.appendLine()
    val list = messages[chatId].orEmpty()
    list.forEach { msg ->
        val roleLabel = when (msg.role) {
            MessageRole.USER -> "Пользователь"
            MessageRole.ASSISTANT -> if (msg.model.isNotBlank()) "Ассистент (${msg.model})" else "Ассистент"
            MessageRole.SYSTEM -> "Система"
        }
        sb.appendLine("## " + roleLabel)
        sb.appendLine()
        sb.appendLine(msg.text.trim())
        if (msg.attachments.isNotEmpty()) {
            sb.appendLine()
            msg.attachments.forEach { att -> sb.appendLine("- Вложение: " + att.name) }
        }
        sb.appendLine()
    }
    return sb.toString().trim() + "\n"
}

internal fun HostChatState.exportActiveChatText(): String {
    val chatId = selectedChatId
    val thread = chats.find { it.id == chatId }
    val title = thread?.title?.ifBlank { "Чат" } ?: "Чат"
    val model = thread?.model?.ifBlank { selectedModel }.orEmpty()
    val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
    val sb = StringBuilder()
    sb.appendLine(title)
    sb.appendLine("Дата экспорта: " + date)
    if (model.isNotBlank()) sb.appendLine("Модель: " + model)
    sb.appendLine("".padEnd(32, '-'))
    val list = messages[chatId].orEmpty()
    list.forEach { msg ->
        val roleLabel = when (msg.role) {
            MessageRole.USER -> "Пользователь"
            MessageRole.ASSISTANT -> if (msg.model.isNotBlank()) "Ассистент (${msg.model})" else "Ассистент"
            MessageRole.SYSTEM -> "Система"
        }
        sb.appendLine()
        sb.appendLine("[" + roleLabel + "]")
        sb.appendLine(msg.text.trim())
        if (msg.attachments.isNotEmpty()) {
            msg.attachments.forEach { att -> sb.appendLine("[Вложение: " + att.name + "]") }
        }
    }
    return sb.toString().trim() + "\n"
}

internal fun HostChatState.openShareDialog() {
    val chatId = selectedChatId
    val thread = chats.find { it.id == chatId } ?: return
    if (isTemporaryChat || thread.remoteId.isBlank()) {
        scope.launch { snackbarHostState.showSnackbar("Сначала сохраните чат на сервере") }
        return
    }
    shareError = ""
    shareLinkUrl = ""
    showShareDialog = true
    refreshShareLink()
}

internal fun HostChatState.refreshShareLink() {
    val chatId = selectedChatId
    val thread = chats.find { it.id == chatId } ?: return
    val remoteId = thread.remoteId
    if (remoteId.isBlank() || authToken.isBlank()) {
        shareError = "Чат не сохранён на сервере"
        return
    }
    scope.launch {
        shareBusy = true
        shareError = ""
        try {
            val shareId = OpenWebApi(serverUrl, trustedCertFingerprints()).shareChat(authToken, remoteId)
            val base = OpenWebApi.normalizeBase(serverUrl).trimEnd('/')
            shareLinkUrl = base + "/s/" + shareId
        } catch (e: ApiException) {
            val msg = e.message ?: "Не удалось создать ссылку"
            shareError = if (e.code == 404 || e.code == 405 || e.code == 501) {
                "Шаринг не поддерживается этой версией сервера"
            } else msg
        } catch (e: Exception) {
            shareError = e.message ?: "Не удалось создать ссылку"
        } finally {
            shareBusy = false
        }
    }
}

internal fun HostChatState.revokeShareLink() {
    val chatId = selectedChatId
    val thread = chats.find { it.id == chatId } ?: return
    val remoteId = thread.remoteId
    if (remoteId.isBlank() || authToken.isBlank()) return
    scope.launch {
        shareBusy = true
        shareError = ""
        try {
            OpenWebApi(serverUrl, trustedCertFingerprints()).revokeChatShare(authToken, remoteId)
            shareLinkUrl = ""
            snackbarHostState.showSnackbar("Доступ по ссылке отозван")
        } catch (e: ApiException) {
            val msg = e.message ?: "Не удалось отозвать ссылку"
            shareError = if (e.code == 404 || e.code == 405 || e.code == 501) {
                "Шаринг не поддерживается этой версией сервера"
            } else msg
        } catch (e: Exception) {
            shareError = e.message ?: "Не удалось отозвать ссылку"
        } finally {
            shareBusy = false
        }
    }
}

internal fun HostChatState.consumeIncomingShare(payload: IncomingSharePayload) {
    if (payload.isEmpty) return
    if (authToken.isBlank()) {
        pendingSharePayload = payload
        screen = AppScreen.ACCOUNT
        scope.launch { snackbarHostState.showSnackbar("Войдите, чтобы использовать переданный контент") }
        return
    }
    applySharePayload(payload)
}

internal fun HostChatState.applyPendingShareIfAuthorized() {
    val payload = pendingSharePayload ?: return
    if (authToken.isBlank()) return
    pendingSharePayload = null
    applySharePayload(payload)
}

internal fun HostChatState.applySharePayload(payload: IncomingSharePayload) {
    ensureChatSelected()
    newChat()
    val chatId = selectedChatId
    if (chatId.isBlank()) return

    draft = payload.text
    val newAttachments = payload.streamUris.mapNotNull { uriString ->
        runCatching {
            val uri = android.net.Uri.parse(uriString)
            val resolver = context.contentResolver
            var name = "shared_file"
            var size = 0L
            resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameIdx >= 0) name = c.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = c.getLong(sizeIdx)
                }
            }
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            DraftAttachment(
                id = "share-" + java.util.UUID.randomUUID().toString(),
                name = name,
                uri = uriString,
                mimeType = mime,
                sizeBytes = size,
                status = AttachmentStatus.QUEUED,
                source = "share",
                progress = 0
            )
        }.getOrNull()
    }
    if (newAttachments.isNotEmpty()) {
        draftAttachments = draftAttachments + newAttachments
        newAttachments.forEach { startAttachmentUpload(it) }
    }
    saveCurrentDraft()
    screen = AppScreen.CHAT
}
