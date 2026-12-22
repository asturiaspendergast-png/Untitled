package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.terminal.QazCommandRegistry
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface

@Composable
fun TerminalCommandPaletteDialog(
    onInsertCommand: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var filterQuery by remember { mutableStateOf("") }
    val categories = remember { QazCommandRegistry.paletteCategories() }
    val entries = remember { QazCommandRegistry.toPaletteEntries() }

    val filtered = remember(selectedCategory, filterQuery, entries) {
        val q = filterQuery.trim()
        entries.filter { entry ->
            (selectedCategory == "All" || entry.category == selectedCategory) &&
                (q.isEmpty() || entry.command.contains(q, ignoreCase = true) || entry.description.contains(q, ignoreCase = true))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("terminal_palette_dialog"),
        title = { Text("QAZ Command Palette (${entries.size} Builtins)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Search builtins & pipelines...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("terminal_palette_search"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("terminal_palette_cat_${cat.lowercase().replace(" ", "_")}"),
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { "${it.category}:${it.command}" }) { item ->
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.command,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = QazCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (item.acceptsStdin) {
                                            Text(
                                                text = "PIPE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = QazAmber,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                            )
                                        }
                                        Text(
                                            text = "Insert",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QazEmerald,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clickable {
                                                    onInsertCommand(item.command)
                                                    onDismiss()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                        Text(
                                            text = "Run",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clickable {
                                                    onRunCommand(item.command)
                                                    onDismiss()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("terminal_palette_close"),
            ) { Text("Close") }
        },
    )
}

@Composable
fun TerminalRenameTabDialog(
    initialTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var titleText by remember(initialTitle) { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("terminal_rename_tab_dialog"),
        title = { Text("Rename Terminal Tab") },
        text = {
            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = { Text("Tab label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("terminal_rename_tab_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = titleText.trim()
                    if (clean.isNotEmpty()) onConfirm(clean)
                    onDismiss()
                },
                modifier = Modifier.testTag("terminal_rename_tab_save"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
