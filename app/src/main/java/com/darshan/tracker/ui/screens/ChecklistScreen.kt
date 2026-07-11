package com.darshan.tracker.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.darshan.tracker.data.Category
import com.darshan.tracker.data.Task
import com.darshan.tracker.ui.ChecklistItem
import com.darshan.tracker.ui.UiState
import com.darshan.tracker.ui.theme.GoldColor
import com.darshan.tracker.ui.theme.GradientEnd
import com.darshan.tracker.ui.theme.GradientStart
import com.darshan.tracker.ui.theme.categoryColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(
    state: UiState,
    onBack: () -> Unit,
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

    val selectedDate = LocalDate.ofEpochDay(state.selectedDay)
    val title = when (state.selectedDay) {
        state.todayDay -> "Today"
        state.todayDay - 1 -> "Yesterday"
        state.todayDay + 1 -> "Tomorrow"
        else -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to calendar"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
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
            if (state.selectedDay == state.todayDay) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editorTarget = null
                        showEditor = true
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add task") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "hero") { HeroHeader(state) }
            item(key = "filters") { FilterRow(state.filter, onFilterChange) }

            if (state.items.isEmpty()) {
                item(key = "empty") { EmptyState(state.filter) }
            } else {
                val groups: List<Pair<Category, List<ChecklistItem>>> =
                    if (state.filter == null) {
                        Category.entries
                            .map { cat -> cat to state.items.filter { it.task.category == cat } }
                            .filter { it.second.isNotEmpty() }
                    } else {
                        listOf(state.filter to state.items)
                    }
                groups.forEach { (category, items) ->
                    item(key = "header_${category.name}") {
                        SectionHeader(category, items.count { it.doneToday }, items.size)
                    }
                    items(items, key = { it.task.id }) { item ->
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
private fun HeroHeader(state: UiState) {
    val done = state.items.count { it.doneToday }
    val total = state.items.size
    val isToday = state.selectedDay == state.todayDay
    val isFuture = state.selectedDay > state.todayDay
    val dayProgress by animateFloatAsState(
        targetValue = if (total == 0) 0f else done.toFloat() / total,
        animationSpec = tween(600),
        label = "dayProgress"
    )
    val xpProgress by animateFloatAsState(
        targetValue = state.levelProgress,
        animationSpec = tween(600),
        label = "xpProgress"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(GradientStart, GradientEnd)))
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = LocalDate.ofEpochDay(state.selectedDay).format(
                                DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                isFuture -> "Planning ahead 📅"
                                total > 0 && done == total && isToday -> "All done — perfect day! 🎉"
                                total > 0 && done == total -> "This day was fully done ✅"
                                done > 0 -> "Keep it going! 💪"
                                isToday -> "Let's make today count"
                                else -> "Catch up on this day"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { dayProgress },
                            modifier = Modifier.size(64.dp),
                            color = GoldColor,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeWidth = 6.dp
                        )
                        Text(
                            text = "$done/$total",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroChip(
                        text = if (state.streak > 0) "🔥 ${state.streak}-day streak"
                        else "🔥 Start a streak"
                    )
                    HeroChip(text = "⭐ Level ${state.level}")
                }
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { xpProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = GoldColor,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${state.xp} XP • ${100 - state.xp % 100} XP to level ${state.level + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FilterRow(filter: Category?, onFilterChange: (Category?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = filter == null,
            onClick = { onFilterChange(null) },
            label = { Text("All") },
            shape = RoundedCornerShape(50)
        )
        Category.entries.forEach { category ->
            FilterChip(
                selected = filter == category,
                onClick = { onFilterChange(category) },
                label = { Text("${category.emoji} ${category.label}") },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = categoryColor(category).copy(alpha = 0.18f),
                    selectedLabelColor = categoryColor(category)
                )
            )
        }
    }
}

@Composable
private fun SectionHeader(category: Category, done: Int, total: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(categoryColor(category), CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = category.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "$done/$total done",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TaskRow(
    item: ChecklistItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = categoryColor(item.task.category)
    val containerColor by animateColorAsState(
        targetValue = if (item.doneToday)
            MaterialTheme.colorScheme.surfaceVariant
        else
            MaterialTheme.colorScheme.surface,
        label = "rowColor"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (item.doneToday) 0.dp else 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(64.dp)
                    .background(if (item.doneToday) accent.copy(alpha = 0.35f) else accent)
            )
            Spacer(Modifier.width(12.dp))
            RoundCheckbox(checked = item.doneToday, accent = accent, onClick = onToggle)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggle)
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = item.task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (item.doneToday) TextDecoration.LineThrough else null,
                    color = if (item.doneToday)
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else
                        MaterialTheme.colorScheme.onSurface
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
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Task options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundCheckbox(checked: Boolean, accent: Color, onClick: () -> Unit) {
    val fill by animateColorAsState(
        targetValue = if (checked) accent else Color.Transparent,
        label = "checkFill"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(200),
        label = "checkScale"
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(fill)
            .border(
                width = 2.dp,
                color = if (checked) accent else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.Check,
            contentDescription = if (checked) "Mark incomplete" else "Mark complete",
            tint = Color.White,
            modifier = Modifier
                .size(18.dp)
                .scale(checkScale)
        )
    }
}

@Composable
private fun EmptyState(filter: Category?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "📝", style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.height(12.dp))
        Text(
            text = when (filter) {
                null -> "Your checklist is empty"
                else -> "No ${filter.label.lowercase()} tasks yet"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Tap “Add task” to start building your daily routine.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
