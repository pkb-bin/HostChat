package com.example.openwebuimobile.ui.state

data class IncomingSharePayload(
    val text: String = "",
    val streamUris: List<String> = emptyList()
) {
    val isEmpty: Boolean get() = text.isBlank() && streamUris.isEmpty()
}
