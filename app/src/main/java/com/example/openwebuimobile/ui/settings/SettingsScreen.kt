package com.example.openwebuimobile.ui.settings

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.openwebuimobile.data.OpenWebApi as DataOpenWebApi
import com.example.openwebuimobile.data.NetworkDiagnosticEntry
import com.example.openwebuimobile.data.ServerProfile
import com.example.openwebuimobile.data.ServerUser

import com.example.openwebuimobile.ui.theme.AccentPresets
import com.example.openwebuimobile.ui.theme.AccentSettings

import com.example.openwebuimobile.ui.theme.ReadingSettings
import com.example.openwebuimobile.ui.theme.parseHexColorOrNull
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen(
    serverUrl: String,
    apiKey: String,
    profileName: String,
    profiles: List<ServerProfile>,
    activeProfileId: String,
    darkTheme: Boolean,
    readingSettings: ReadingSettings,
    accentSettings: AccentSettings,
    memories: List<DataOpenWebApi.MemoryItem>,
    memoriesLoading: Boolean,
    memoriesError: String,
    memoryDraft: String,
    onServerUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onProfileNameChange: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenWeb: () -> Unit,
    onSave: () -> Unit,
    onSaveProfile: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onReadingSettingsChange: (ReadingSettings) -> Unit,
    onAccentSettingsChange: (AccentSettings) -> Unit,
    onResetAppearance: () -> Unit,
    onMemoryDraftChange: (String) -> Unit,
    onLoadMemories: () -> Unit,
    onAddMemory: () -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf("Профили", "Сеть", "Оформление")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = tab == index,
                    onClick = { tab = index },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (tab) {
                0 -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Профили серверов", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Сохраняйте несколько подключений и переключайтесь между ними.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (profiles.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(profiles, key = { it.id }) { profile ->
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
                            } else {
                                Text("Пока нет сохранённых профилей.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedTextField(
                                value = profileName,
                                onValueChange = onProfileNameChange,
                                label = { Text("Название профиля") },
                                placeholder = { Text("Например: Рабочий сервер") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onSaveProfile,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Text(
                                        if (activeProfileId.isBlank()) "Сохранить профиль" else "Обновить профиль",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { if (activeProfileId.isNotBlank()) onDeleteProfile(activeProfileId) },
                                    enabled = activeProfileId.isNotBlank(),
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Text("Удалить профиль", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Подключение к серверу", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Укажите адрес вашего Open WebUI и API-ключ (если нужен).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = serverUrl,
                                onValueChange = onServerUrlChange,
                                label = { Text("Адрес сервера") },
                                placeholder = { Text("http://192.168.0.10:3000") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("server_url_input")
                            )
                            OutlinedTextField(
                                value = apiKey,
                                onValueChange = onApiKeyChange,
                                label = { Text("API key") },
                                placeholder = { Text("sk-...") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth().testTag("api_key_input")
                            )
                            Button(onClick = onSave, modifier = Modifier.fillMaxWidth().testTag("save_settings")) {
                                Text("Сохранить")
                            }
                        }
                    }
                }

                1 -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Сеть", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Последние 25 запросов к серверу для диагностики.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.fillMaxWidth()) {
                                Text("Открыть диагностику сети")
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Память модели", style = MaterialTheme.typography.titleMedium)
                                    Text("Сохранённые факты из Open WebUI Memories.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = onLoadMemories, enabled = !memoriesLoading) { Text("Обновить") }
                            }
                            OutlinedTextField(
                                value = memoryDraft,
                                onValueChange = onMemoryDraftChange,
                                label = { Text("Новый факт") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            Button(onClick = onAddMemory, enabled = !memoriesLoading && memoryDraft.isNotBlank()) { Text("Добавить") }
                            if (memoriesLoading) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Загрузка...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (memoriesError.isNotBlank()) {
                                Text(memoriesError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            if (memories.isEmpty() && !memoriesLoading) {
                                Text("Записей пока нет.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            memories.forEach { mem ->
                                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(mem.content, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                        TextButton(onClick = { onDeleteMemory(mem.id) }, enabled = !memoriesLoading) { Text("Удалить") }
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Веб-интерфейс", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text("Открыть полный веб-интерфейс Open WebUI.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = onOpenWeb, modifier = Modifier.fillMaxWidth().testTag("open_web_from_settings")) {
                                Text("Открыть в веб-интерфейсе")
                            }
                        }
                    }
                }

                else -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Оформление", style = MaterialTheme.typography.titleMedium)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Тёмная тема", style = MaterialTheme.typography.bodyLarge)
                                    Text("Нейтральная тёмная палитра HostChat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = darkTheme, onCheckedChange = { onToggleTheme() })
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Акцент и цвет", style = MaterialTheme.typography.titleMedium)
                            Text("Нейтральные поверхности сохраняются. Акцент влияет на кнопки, выбор и активные элементы.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            val modes = listOf("mono" to "Моно", "dynamic" to "Dynamic Color", "preset" to "Пресеты", "custom" to "Свой цвет")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                modes.forEach { (mode, label) ->
                                    val selected = accentSettings.mode == mode
                                    val enabled = mode != "dynamic" || android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
                                    FilterChip(
                                        selected = selected,
                                        enabled = enabled,
                                        onClick = { onAccentSettingsChange(accentSettings.copy(mode = mode)) },
                                        label = { Text(label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            labelColor = MaterialTheme.colorScheme.onSurface,
                                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = enabled,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                                            selectedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                        )
                                    )
                                }
                            }

                            if (accentSettings.mode == "preset") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AccentPresets.forEach { preset ->
                                        val selected = accentSettings.presetId == preset.id
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onAccentSettingsChange(accentSettings.copy(mode = "preset", presetId = preset.id)) },
                                            label = { Text(preset.name, maxLines = 1) },
                                            leadingIcon = { Box(Modifier.size(14.dp).background(preset.color, CircleShape)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                labelColor = MaterialTheme.colorScheme.onSurface,
                                                selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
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

                            if (accentSettings.mode == "custom") {
                                val parsed = parseHexColorOrNull(accentSettings.customHex)
                                OutlinedTextField(
                                    value = accentSettings.customHex,
                                    onValueChange = { onAccentSettingsChange(accentSettings.copy(mode = "custom", customHex = it)) },
                                    label = { Text("HEX цвет") },
                                    placeholder = { Text("#4F8BFF") },
                                    singleLine = true,
                                    isError = parsed == null,
                                    supportingText = { Text(if (parsed == null) "Введите цвет в формате #RRGGBB" else "Применится после проверки формата") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            TextButton(onClick = onResetAppearance) { Text("Сбросить оформление") }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Чтение", style = MaterialTheme.typography.titleMedium)
                            Text("Размер шрифта: " + (readingSettings.fontScale * 100).toInt() + "%", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = readingSettings.fontScale,
                                onValueChange = { onReadingSettingsChange(readingSettings.copy(fontScale = ((it * 20).toInt() / 20f).coerceIn(0.85f, 1.4f))) },
                                valueRange = 0.85f..1.4f,
                                steps = 10
                            )
                            Text("Межстрочный интервал: " + String.format(java.util.Locale.US, "%.2f", readingSettings.lineHeightMultiplier), style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = readingSettings.lineHeightMultiplier,
                                onValueChange = { onReadingSettingsChange(readingSettings.copy(lineHeightMultiplier = ((it * 20).toInt() / 20f).coerceIn(1.0f, 1.5f))) },
                                valueRange = 1.0f..1.5f,
                                steps = 9
                            )

                            Text("Гарнитура", style = MaterialTheme.typography.bodyMedium)
                            val fonts = listOf("system" to "Системный", "sans" to "Без засечек", "serif" to "С засечками", "mono" to "Моноширинный")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                fonts.forEach { (id, label) ->
                                    val selected = readingSettings.fontFamily == id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onReadingSettingsChange(readingSettings.copy(fontFamily = id)) },
                                        label = { Text(label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            labelColor = MaterialTheme.colorScheme.onSurface,
                                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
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

                            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Предпросмотр", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Сейчас видно, как будет выглядеть ответ ассистента в чате.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize * readingSettings.fontScale, lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * readingSettings.lineHeightMultiplier))
                                    Text("Короткая строка. 12345, проверка читаемости.", style = MaterialTheme.typography.bodySmall.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize * readingSettings.fontScale, lineHeight = MaterialTheme.typography.bodySmall.lineHeight * readingSettings.lineHeightMultiplier), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DiagnosticsScreen(
    baseUrl: String,
    entries: List<NetworkDiagnosticEntry>,
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onCopy: () -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Назад") }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text("Диагностика сети", style = MaterialTheme.typography.titleLarge)
                Text(DataOpenWebApi.normalizeBase(baseUrl).ifBlank { "Адрес не задан" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onCheck, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                Text("Проверить подключение", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                Text("Копировать отчёт", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth().height(44.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
            Text("Очистить", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        Text("Показываются последние 25 запросов (без токенов).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (entries.isEmpty()) {
            Text("Запросов пока нет.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entries.asReversed(), key = { it.id }) { e ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(e.method + " " + e.path, style = MaterialTheme.typography.bodyMedium)
                            Text("Статус: " + (e.statusCode?.toString() ?: "-") + " • " + e.durationMs + " мс", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (e.error.isNotBlank()) {
                                Text("Ошибка: " + e.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebScreen(url: String, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Веб-интерфейс Open WebUI",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.url != url && url.isNotBlank()) webView.loadUrl(url)
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
