package com.example.openwebuimobile.data

data class ChatThread(
    val id: String,
    val title: String,
    val updatedAt: String,
    val model: String = "",
    val remoteId: String = "",
    val updatedAtMs: Long = 0L
)

data class MessageAttachment(
    val name: String,
    val mimeType: String = "",
    val uri: String = "",
    val serverFileId: String = "",
    val url: String = ""
)

data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val text: String,
    val time: String,
    val attachments: List<MessageAttachment> = emptyList(),
    val parentId: String? = null,
    val childrenIds: List<String> = emptyList(),
    val siblingIndex: Int = 0,
    val siblingCount: Int = 1,
    val timestampMs: Long = 0L,
    val model: String = "",
    val done: Boolean = true
)

data class ChatHistoryState(
    val messagesById: Map<String, ChatMessage> = emptyMap(),
    val currentId: String? = null
)

enum class MessageRole { USER, ASSISTANT, SYSTEM }

enum class AttachmentStatus { QUEUED, UPLOADING, READY, ERROR }

data class DraftAttachment(
    val id: String,
    val name: String,
    val uri: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val status: AttachmentStatus = AttachmentStatus.QUEUED,
    val source: String = "local",
    val error: String = "",
    val progress: Int = 0,
    val serverFileId: String = ""
)

data class DraftTools(
    val webSearch: Boolean = false,
    val toolsEnabled: Boolean = false,
    val knowledgeBases: Boolean = false
)

data class ChatDraft(
    val text: String = "",
    val attachments: List<DraftAttachment> = emptyList(),
    val tools: DraftTools = DraftTools()
)
data class ServerProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val token: String = "",
    val accountName: String = "",
    val accountEmail: String = "",
    val accountRole: String = "user",
    val httpConsentHost: String = "",
    val trustedCertFingerprint: String = ""
)

data class NetworkDiagnosticEntry(
    val id: String,
    val method: String,
    val path: String,
    val statusCode: Int? = null,
    val durationMs: Long = 0L,
    val error: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)
