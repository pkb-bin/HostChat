package com.example.openwebuimobile.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.openwebuimobile.data.ServerUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class AdminFilter(val label: String) {
    ALL("Все"),
    ONLINE("В сети"),
    ADMINS("Админы"),
    PENDING("Ожидают")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminScreen(
    users: List<ServerUser>,
    currentUserId: String,
    currentUserEmail: String,
    busy: Boolean,
    error: String,
    onRefresh: () -> Unit,
    onUpdateRole: (String, String) -> Unit,
    onDeleteUser: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(AdminFilter.ALL) }
    var selectedUserId by remember { mutableStateOf<String?>(null) }
    val selectedUser = users.find { it.id == selectedUserId }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    val usersSignature = users.joinToString("|") { it.id + ":" + it.lastActiveAtMs + ":" + it.role }
    LaunchedEffect(usersSignature) { nowMs = System.currentTimeMillis() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val filtered = remember(users, query, filter, nowMs) {
        users.filter { user ->
            val matchesQuery = query.isBlank() ||
                user.name.contains(query, ignoreCase = true) ||
                user.email.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                AdminFilter.ALL -> true
                AdminFilter.ONLINE -> isOnline(user.lastActiveAtMs, nowMs)
                AdminFilter.ADMINS -> roleEquals(user.role, "admin")
                AdminFilter.PENDING -> roleEquals(user.role, "pending")
            }
            matchesQuery && matchesFilter
        }.sortedWith(
            compareByDescending<ServerUser> { isOnline(it.lastActiveAtMs, nowMs) }
                .thenByDescending { it.lastActiveAtMs }
                .thenBy { it.name.lowercase(Locale.getDefault()) }
        )
    }

    val total = users.size
    val online = users.count { isOnline(it.lastActiveAtMs, nowMs) }
    val pending = users.count { roleEquals(it.role, "pending") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BackHandler(enabled = selectedUserId == null) { onBack() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp).testTag("admin_back")) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Spacer(Modifier.weight(1f))
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(4.dp))
            }
            OutlinedButton(
                onClick = {
                    nowMs = System.currentTimeMillis()
                    onRefresh()
                },
                enabled = !busy,
                shape = MaterialTheme.shapes.extraLarge,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(44.dp).testTag("admin_refresh")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Обновить",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SummaryCard("Всего", total.toString(), Modifier.weight(1f))
            SummaryCard("В сети", online.toString(), Modifier.weight(1f), accentDot = Color(0xFF34C759))
            SummaryCard("Ожидают", pending.toString(), Modifier.weight(1f))
        }

        TextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Поиск по имени или email") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Очистить")
                    }
                }
            },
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminFilter.values().forEach { item ->
                val selected = filter == item
                FilterChip(
                    selected = selected,
                    onClick = { filter = item },
                    label = { Text(item.label, maxLines = 1) },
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

        if (error.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(error, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { nowMs = System.currentTimeMillis(); onRefresh() }) { Text("Повторить") }
                }
            }
        }

        if (filtered.isEmpty() && !busy) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (users.isEmpty()) "Пользователи не найдены" else "Ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id.ifBlank { it.email + it.name } }) { user ->
                    UserRowCard(user = user, now = nowMs, onClick = { selectedUserId = user.id })
                }
            }
        }
    }

    val user = selectedUser
    if (user != null) {
        val isSelf = isSameUser(user, currentUserId, currentUserEmail)
        UserDetailsSheet(
            user = user,
            now = nowMs,
            isSelf = isSelf,
            busy = busy,
            onDismiss = { selectedUserId = null },
            onCopyId = {
                copyText(context, "ID пользователя", user.id)
            },
            onUpdateRole = { role -> onUpdateRole(user.id, role) },
            onDelete = { onDeleteUser(user.id); selectedUserId = null }
        )
    }
}

@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier, accentDot: Color? = null) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (accentDot != null) {
                    Box(Modifier.size(8.dp).background(accentDot, CircleShape))
                    Spacer(Modifier.width(6.dp))
                }
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun UserRowCard(user: ServerUser, now: Long, onClick: () -> Unit) {
    val online = isOnline(user.lastActiveAtMs, now)
    val pending = roleEquals(user.role, "pending")
    val statusColor = when {
        pending -> Color(0xFFF59E0B)
        online -> Color(0xFF34C759)
        else -> MaterialTheme.colorScheme.outline
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(42.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.matchParentSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(initials(user), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(2.dp)
                ) {
                    Box(Modifier.fillMaxSize().background(statusColor, CircleShape))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(user.name.ifBlank { user.email.ifBlank { "Пользователь" } }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(user.email.ifBlank { "Email не указан" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(relativeLastActive(user.lastActiveAtMs, now), style = MaterialTheme.typography.labelSmall, color = if (online) Color(0xFF2E9B57) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            RoleBadge(role = user.role)
        }
    }
}

@Composable
private fun RoleBadge(role: String) {
    val (label, container, content) = when (role.lowercase(Locale.getDefault())) {
        "admin" -> Triple("Admin", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        "pending" -> Triple("Pending", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        else -> Triple("User", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserDetailsSheet(
    user: ServerUser,
    now: Long,
    isSelf: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onCopyId: () -> Unit,
    onUpdateRole: (String) -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(user.name.ifBlank { "Пользователь" }, style = MaterialTheme.typography.titleLarge)
                    Text(user.email.ifBlank { "Email не указан" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RoleBadge(role = user.role)
            }

            if (isSelf) {
                Text("Текущий аккаунт", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow("ID пользователя", user.id.ifBlank { "—" }) {
                        if (user.id.isNotBlank()) {
                            IconButton(onClick = onCopyId, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Копировать ID", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    DetailRow("Роль", roleLabel(user.role))
                    DetailRow("Статус активности", relativeLastActive(user.lastActiveAtMs, now))
                    DetailRow("Дата регистрации", formatExact(user.createdAtMs))
                    DetailRow("Последняя активность", formatExact(user.lastActiveAtMs))
                    if (user.oauthSub.isNotBlank()) {
                        DetailRow("OAuth/OIDC", user.oauthSub)
                    }
                }
            }

            Text("Действия", style = MaterialTheme.typography.titleSmall)
            val role = user.role.trim().lowercase(Locale.getDefault())
            if (role == "pending") {
                ActionButton("Одобрить (User)", enabled = !busy && !isSelf) { onUpdateRole("user") }
                ActionButton("Сделать админом", enabled = !busy && !isSelf) { onUpdateRole("admin") }
            } else if (role == "admin") {
                ActionButton("Сделать пользователем", enabled = !busy && !isSelf) { onUpdateRole("user") }
            } else {
                ActionButton("Сделать админом", enabled = !busy && !isSelf) { onUpdateRole("admin") }
            }
            if (isSelf) {
                Text("Нельзя изменить роль или удалить собственный аккаунт.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedButton(
                onClick = { confirmDelete = true },
                enabled = !busy && !isSelf && user.id.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Удалить пользователя")
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить пользователя?") },
            text = { Text("Пользователь " + user.name.ifBlank { user.email }.ifBlank { user.id } + " будет удалён. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }, enabled = !busy) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium)
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun ActionButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp)) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun initials(user: ServerUser): String {
    val source = user.name.ifBlank { user.email.substringBefore('@') }.trim()
    if (source.isBlank()) return "?"
    val parts = source.split(Regex("\\s+")).filter { it.isNotBlank() }
    val first = parts.getOrNull(0)?.take(1).orEmpty()
    val second = parts.getOrNull(1)?.take(1).orEmpty()
    val res = (first + second).ifBlank { source.take(2) }
    return res.uppercase(Locale.getDefault())
}

private fun roleEquals(role: String, expected: String): Boolean =
    role.trim().equals(expected, ignoreCase = true)

private fun isOnline(lastActiveAtMs: Long, nowMs: Long): Boolean {
    if (lastActiveAtMs <= 0L) return false
    return (nowMs - lastActiveAtMs) in 0L..600_000L
}

private fun relativeLastActive(lastActiveAtMs: Long, now: Long): String {
    if (lastActiveAtMs <= 0L) return "не заходил"
    val diff = now - lastActiveAtMs
    if (diff in 0L..600_000L) return "в сети"
    val absDiff = diff.coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(absDiff)
    val hours = TimeUnit.MILLISECONDS.toHours(absDiff)
    val days = TimeUnit.MILLISECONDS.toDays(absDiff)
    return when {
        minutes < 60 -> minutes.toString() + " мин назад"
        hours < 24 -> hours.toString() + " ч назад"
        days == 1L -> "вчера"
        days < 7 -> days.toString() + " дн. назад"
        else -> SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(lastActiveAtMs))
    }
}

private fun formatExact(ms: Long): String {
    if (ms <= 0L) return "—"
    return SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ms))
}

private fun roleLabel(role: String): String = when (role.lowercase(Locale.getDefault())) {
    "admin" -> "Администратор"
    "pending" -> "Ожидает подтверждения"
    else -> "Пользователь"
}

private fun isSameUser(user: ServerUser, currentUserId: String, currentUserEmail: String): Boolean {
    if (currentUserId.isNotBlank() && user.id.isNotBlank()) return currentUserId == user.id
    return currentUserEmail.isNotBlank() && user.email.isNotBlank() && currentUserEmail.equals(user.email, ignoreCase = true)
}

private fun copyText(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
}
