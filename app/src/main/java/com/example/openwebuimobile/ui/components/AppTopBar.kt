package com.example.openwebuimobile.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppTopBar(
    title: String,
    subtitle: String,
    selectedModel: String,
    availableModels: List<String>,
    isAdmin: Boolean,
    accountName: String,
    isChatScreen: Boolean = false,
    canShareChat: Boolean = false,
    onModelsChange: (String) -> Unit,
    onMenuClick: () -> Unit,
    onAccountClick: () -> Unit,
    onAdminClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onWebClick: () -> Unit,
    onExportMarkdown: () -> Unit = {},
    onExportText: () -> Unit = {},
    onShareLink: () -> Unit = {}
) {
    var modelSheetOpen by remember { mutableStateOf(false) }
    var modelSearch by remember { mutableStateOf("") }
    var moreExpanded by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (isChatScreen && modelSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { modelSheetOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "Выбрать модель",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = modelSearch,
                    onValueChange = { modelSearch = it },
                    placeholder = { Text("Поиск модели") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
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
                Spacer(Modifier.height(12.dp))

                val filteredModels = availableModels.filter {
                    it.contains(modelSearch.trim(), ignoreCase = true)
                }

                if (filteredModels.isEmpty()) {
                    Text(
                        text = if (availableModels.isEmpty()) "Модели не загружены" else "Ничего не найдено",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(filteredModels, key = { it }) { model ->
                            val selected = model == selectedModel
                            NavigationDrawerItem(
                                selected = selected,
                                onClick = {
                                    onModelsChange(model)
                                    modelSheetOpen = false
                                    modelSearch = ""
                                },
                                label = { Text(model, maxLines = 1) },
                                icon = {
                                    if (selected) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    } else {
                                        Spacer(Modifier.size(24.dp))
                                    }
                                },
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    TopAppBar(
        windowInsets = TopAppBarDefaults.windowInsets,
        title = {
            Column {
                Text(title, maxLines = 1, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick, modifier = Modifier.testTag("open_drawer")) {
                Icon(Icons.Default.Menu, contentDescription = "Меню")
            }
        },
        actions = {
            if (isChatScreen) {
                TextButton(
                    onClick = {
                        modelSearch = ""
                        modelSheetOpen = true
                    },
                    modifier = Modifier.testTag("model_selector")
                ) {
                    Text(selectedModel.ifBlank { "Модель" }, maxLines = 1)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }

                Box {
                    IconButton(
                        onClick = { moreExpanded = true },
                        modifier = Modifier.testTag("more_menu")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Дополнительно")
                    }
                    DropdownMenu(
                        expanded = moreExpanded,
                        onDismissRequest = { moreExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (accountName.isBlank()) "Аккаунт" else accountName
                                )
                            },
                            onClick = {
                                moreExpanded = false
                                onAccountClick()
                            }
                        )
                        if (isAdmin) {
                            DropdownMenuItem(
                                text = { Text("Админ-панель") },
                                onClick = {
                                    moreExpanded = false
                                    onAdminClick()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Экспорт в Markdown (.md)") },
                            onClick = { moreExpanded = false; onExportMarkdown() }
                        )
                        DropdownMenuItem(
                            text = { Text("Экспорт в текст (.txt)") },
                            onClick = { moreExpanded = false; onExportText() }
                        )
                        if (canShareChat) {
                            DropdownMenuItem(
                                text = { Text("Поделиться ссылкой") },
                                onClick = { moreExpanded = false; onShareLink() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Настройки") },
                            onClick = {
                                moreExpanded = false
                                onSettingsClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Веб-интерфейс") },
                            onClick = {
                                moreExpanded = false
                                onWebClick()
                            }
                        )
                    }
                }
            }
        }
    )
}
