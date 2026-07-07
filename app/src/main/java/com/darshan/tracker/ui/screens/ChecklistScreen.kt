package com.darshan.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.darshan.tracker.data.Category
import com.darshan.tracker.data.Task
import com.darshan.tracker.ui.ChecklistItem
import com.darshan.tracker.ui.UiState
import com.darshan.tracker.ui.theme.StreakColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(
    state: UiState,
    onToggle: (ChecklistItem) -> Unit,
    onFilterChange: (Category?) -> Unit,
    onAdd: (title: String, notes: String, category: Category, isRecurring: Boolean) -> Unit,
    onUpdate: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onShare: () -> Unit,
    onImport: (String) -> Unit
) {
    var editorTarget by remember { mutableStateOf<Task?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Today's Checklist", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showImport = true }) {
                        Icon(Icons.Filled.Download, contentDescription = "Import checklist")
                    }
                    IconButton(onClick = onShare, enabled = state.items.isNotEmpty()) {
                        Icon(Icons.Filled.Share, contentDescription = "Share checklist")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editorTarget = null
                showEditor = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Add task")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            GamificationHeader(state)
            FilterRow(state.filter, onFilterChange)
            if (state.items.isEmpty()) {
                EmptyState(state.filter)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.items, key = { it.task.id }) { item ->
                        TaskRow(
                            item = item,
                            onToggle = { onToggle(item) },
                            onEdit = {
                                editorTarget = item.task
                                showEditor = true
                            },
                            onDelete = { onDelete(item.task) }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorDialog(
            initial = editorTarget,
            defaultCategory = state.filter ?: Category.HEALTH,
            onSave = { title, notes, category, recurring ->
                val existing = editorTarget
                if (existing == null) {
                    onAdd(title, notes, category, recurring)
                } else {
                    onUpdate(
                        existing.copy(
                            title = title,
                            notes = notes,
                            category = category,
                            isRecurring = recurring
                        )
                    )
                }
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }

    if (showImport) {
        ImportDialog(
            onImport = {
                onImport(it)
                showImport = false
            },
            onDismiss = { showImport = false }
        )
    }
}

@Composable
private fun GamificationHeader(state: UiState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.streak > 0) "🔥 ${state.streak}-day streak" else "🔥 Start a streak today!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = StreakColor
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Level ${state.level} • ${state.xp} XP",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { state.levelProgress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${state.level}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FilterRow(filter: Category?, onFilterChange: (Category?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = filter == null,
            onClick = { onFilterChange(null) },
            label = { Text("All") }
        )
        Category.entries.forEach { category ->
            FilterChip(
                selected = filter == category,
                onClick = { onFilterChange(category) },
                label = { Text("${category.emoji} ${category.label}") }
            )
        }
    }
}

@Composable
private fun TaskRow(
    item: ChecklistItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (item.doneToday)
                MaterialTheme.colorScheme.surfaceVariant
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = item.doneToday, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.task.category.emoji} ${item.task.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.doneToday) TextDecoration.LineThrough else null
                )
                if (item.task.notes.isNotBlank()) {
                    Text(
                        text = item.task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!item.task.isRecurring) {
                    Text(
                        text = "One-time",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Edit task",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete task",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyState(filter: Category?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "📝", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = when (filter) {
                    null -> "No tasks yet. Tap + to add your first health or work task!"
                    else -> "No ${filter.label.lowercase()} tasks yet. Tap + to add one!"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
