package com.darshan.tracker

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.darshan.tracker.ui.MainViewModel
import com.darshan.tracker.ui.screens.AchievementsScreen
import com.darshan.tracker.ui.screens.CalendarScreen
import com.darshan.tracker.ui.screens.ChecklistScreen
import com.darshan.tracker.ui.screens.SettingsScreen
import com.darshan.tracker.ui.theme.TrackerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        handleShareIntent(intent)

        setContent {
            TrackerTheme {
                AppRoot(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDay()
    }

    /** Text shared to us from another app: try to import it as a checklist. */
    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { viewModel.importFromText(it) }
        }
    }
}

private enum class Tab(val label: String) {
    CALENDAR("Calendar"),
    ACHIEVEMENTS("Achievements"),
    SETTINGS("Settings")
}

@Composable
fun AppRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val reminder by viewModel.reminderState.collectAsState()
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showChecklist by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    if (showChecklist) {
        BackHandler { showChecklist = false }
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            Box(Modifier.padding(padding)) {
                ChecklistScreen(
                    state = state,
                    onBack = { showChecklist = false },
                    onToggle = viewModel::toggle,
                    onFilterChange = { viewModel.filter.value = it },
                    onAdd = viewModel::addTask,
                    onUpdate = viewModel::updateTask,
                    onDelete = viewModel::deleteTask,
                    onShare = {
                        val text = viewModel.buildShareText()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(
                            Intent.createChooser(sendIntent, "Share checklist")
                        )
                        viewModel.onShared()
                    },
                    onImport = viewModel::importFromText
                )
            }
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = tabIndex == index,
                        onClick = { tabIndex = index },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    Tab.CALENDAR -> Icons.Filled.CalendarMonth
                                    Tab.ACHIEVEMENTS -> Icons.Filled.EmojiEvents
                                    Tab.SETTINGS -> Icons.Filled.Settings
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (Tab.entries[tabIndex]) {
                Tab.CALENDAR -> CalendarScreen(
                    state = state,
                    onFilterChange = { viewModel.filter.value = it },
                    onDayClick = { day ->
                        viewModel.selectDay(day)
                        showChecklist = true
                    }
                )
                Tab.ACHIEVEMENTS -> AchievementsScreen(state)
                Tab.SETTINGS -> SettingsScreen(
                    reminder = reminder,
                    onReminderEnabled = viewModel::setReminderEnabled,
                    onReminderTime = viewModel::setReminderTime
                )
            }
        }
    }
}
