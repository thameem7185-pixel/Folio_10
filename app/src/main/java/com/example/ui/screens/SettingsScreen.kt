package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.NotificationCategory
import com.example.model.StudentLearningMemory
import com.example.notifications.StudyNotificationHelper
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    studentName: String,
    studentEmail: String,
    isDarkMode: Boolean,
    notificationsEnabled: Boolean,
    customAiStyle: String,
    learningMemory: StudentLearningMemory,
    unreadNotificationsCount: Int,
    savedSessionsCount: Int,
    storageBytesUsed: Long,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onUpdateCustomAiStyle: (String) -> Unit,
    onUpdateStudyGoal: (String) -> Unit,
    onRemoveWeakArea: (String) -> Unit,
    onClearAiMemory: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRecordInAppNotification: (title: String, message: String, category: NotificationCategory) -> Unit,
    onSignOutClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var showLearningMemoryDialog by remember { mutableStateOf(false) }
    var showClearMemoryConfirm by remember { mutableStateOf(false) }
    var showAccountInfoDialog by remember { mutableStateOf(false) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleNotifications(true)
            StudyNotificationHelper.sendStudyNotification(
                context = context,
                title = "CBSE 10 Tutor Notifications Active",
                message = "You will receive study timetable alerts, test results, and progress updates here.",
            )
            onRecordInAppNotification(
                "Notifications Enabled",
                "You will now receive timetable reminders, test score updates, and progress highlights.",
                NotificationCategory.SYSTEM,
            )
            onShowMessage("Notifications turned on!")
        } else {
            onToggleNotifications(false)
            onShowMessage("Permission denied. Enable Notifications in Android Settings when you are ready.")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        onShowMessage(
            if (granted) "Voice input microphone enabled!"
            else "Microphone permission was declined."
        )
    }

    val initials = remember(studentName) {
        studentName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "ST" }
    }

    val storageKb = remember(storageBytesUsed) {
        val kb = storageBytesUsed / 1024.0
        if (kb < 0.1 && storageBytesUsed > 0) "0.1" else String.format(Locale.US, "%.1f", kb)
    }

    val hasAnyMemory = savedSessionsCount > 0 ||
        learningMemory.completedChapters.isNotEmpty() ||
        learningMemory.recentTopicsStudied.isNotEmpty() ||
        learningMemory.weakAreas.isNotEmpty() ||
        learningMemory.studyGoal.isNotBlank()

    val query = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        query.isEmpty() || keywords.any { it.lowercase().contains(query) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 2.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search settings") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .testTag("settings_search_field"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Card 1: Account & Curriculum
                val showAccount = matches("account", studentName, studentEmail)
                val showSwitch = matches("switch account", "sign out", "logout")
                val showClass = matches("cbse", "class 10", "board", "profile")
                if (showAccount || showSwitch || showClass) {
                    item {
                        GroupedSettingsCard {
                            if (showAccount) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showAccountInfoDialog = true }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = "Account",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = studentName.ifBlank { "Student" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 170.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (showAccount && (showSwitch || showClass)) SettingsRowDivider()
                            if (showSwitch) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.SwapHoriz,
                                    title = "Switch account",
                                    onClick = onSignOutClick,
                                    testTag = "settings_switch_account_row",
                                )
                            }
                            if (showSwitch && showClass) SettingsRowDivider()
                            if (showClass) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.School,
                                    title = "CBSE Curriculum",
                                    trailingLabel = "Class 10",
                                    trailingColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onShowMessage("Configured for NCERT Class 10 Board Syllabus.") },
                                )
                            }
                        }
                    }
                }

                // Card 2: Customize AI Teacher & Learning Memory
                val showCustomize = matches("customize", "ai teacher", "personality", "style", "tone", "goal")
                val showMemoryMgr = matches("memory", "progress", "chapters", "history", "weak", "learning")
                if (showCustomize || showMemoryMgr) {
                    item {
                        GroupedSettingsCard {
                            if (showCustomize) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "Customize AI Teacher",
                                    subtitle = buildString {
                                        if (learningMemory.studyGoal.isNotBlank()) {
                                            append("Goal: ${learningMemory.studyGoal}")
                                        } else if (customAiStyle.isNotBlank()) {
                                            append(customAiStyle)
                                        } else {
                                            append("Teaching tone, study goal & plain-text style")
                                        }
                                    },
                                    onClick = { showCustomizeDialog = true },
                                    testTag = "settings_customize_ai_row",
                                )
                            }
                            if (showCustomize && showMemoryMgr) SettingsRowDivider()
                            if (showMemoryMgr) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Psychology,
                                    title = "Learning Memory & Progress",
                                    subtitle = "${learningMemory.completedChapters.size} chapters completed • ${learningMemory.recentTopicsStudied.size} topics studied",
                                    trailingLabel = if (hasAnyMemory) "Manage" else null,
                                    trailingColor = MaterialTheme.colorScheme.primary,
                                    onClick = { showLearningMemoryDialog = true },
                                    testTag = "settings_learning_memory_row",
                                )
                            }
                        }
                    }
                }

                // Card 3: Appearance / Timetable / Notifications / Voice / Storage
                val showDark = matches("general", "dark mode", "light mode", "theme", "appearance")
                val showTimetable = matches("timetable", "schedule", "free time", "planner")
                val showNotify = matches("notifications", "alerts", "reminder", "test notification", "updates")
                val showVoice = matches("voice", "speech", "mic", "microphone")
                val showStorage = matches("storage", "memory", "persistence", "phone", "clear chat")
                if (showDark || showTimetable || showNotify || showVoice || showStorage) {
                    item {
                        GroupedSettingsCard {
                            var renderedBefore = false
                            if (showDark) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleDarkMode(!isDarkMode) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DarkMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Dark Mode",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (isDarkMode) "Dark theme active" else "Light theme active",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = isDarkMode,
                                        onCheckedChange = onToggleDarkMode,
                                        modifier = Modifier.testTag("settings_dark_mode_switch"),
                                    )
                                }
                                renderedBefore = true
                            }

                            if (showTimetable) {
                                if (renderedBefore) SettingsRowDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.CalendarMonth,
                                    title = "Study Timetable",
                                    subtitle = "Open weekly study schedule & reminders",
                                    onClick = onOpenTimetable,
                                    testTag = "settings_timetable_row",
                                )
                                renderedBefore = true
                            }

                            if (showNotify) {
                                if (renderedBefore) SettingsRowDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Notifications",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (notificationsEnabled) "Study, timetable & test alerts on" else "Notifications paused",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = notificationsEnabled,
                                        onCheckedChange = { enable ->
                                            if (enable &&
                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !StudyNotificationHelper.hasNotificationPermission(context)
                                            ) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onToggleNotifications(enable)
                                            }
                                        },
                                        modifier = Modifier.testTag("settings_notifications_switch"),
                                    )
                                }
                                SettingsRowDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = "Study Updates & In-App Alerts",
                                    subtitle = "View recent timetable, test score, and chapter notifications",
                                    trailingLabel = if (unreadNotificationsCount > 0) "$unreadNotificationsCount new" else null,
                                    trailingColor = MaterialTheme.colorScheme.primary,
                                    onClick = onOpenNotifications,
                                    testTag = "settings_notification_center_row",
                                )
                                SettingsRowDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = "Send Test Notification",
                                    subtitle = "Preview phone & in-app study alerts",
                                    onClick = {
                                        if (!notificationsEnabled) {
                                            onShowMessage("Turn on Notifications above first.")
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !StudyNotificationHelper.hasNotificationPermission(context)
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            val title = "CBSE 10 Tutor Reminder"
                                            val body = "Time for a quick 15-minute Class 10 Science or Maths revision!"
                                            val osSent = StudyNotificationHelper.sendStudyNotification(
                                                context = context,
                                                title = title,
                                                message = body,
                                            )
                                            onRecordInAppNotification(title, body, NotificationCategory.SYSTEM)
                                            onShowMessage(
                                                if (osSent) "Notification sent to your device and Study Updates!"
                                                else "Displayed as an in-app notification banner."
                                            )
                                        }
                                    },
                                    testTag = "settings_test_notification_row",
                                )
                                renderedBefore = true
                            }

                            if (showVoice) {
                                if (renderedBefore) SettingsRowDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = "Voice Input",
                                    subtitle = if (hasMicPermission) "Microphone permission ready" else "Tap to allow voice input permission",
                                    trailingLabel = if (hasMicPermission) "Ready" else "Enable",
                                    trailingColor = if (hasMicPermission) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                    onClick = {
                                        if (!hasMicPermission) {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            onShowMessage("Voice input is ready. Tap the mic button inside AI Teacher!")
                                        }
                                    },
                                    testTag = "settings_voice_row",
                                )
                                renderedBefore = true
                            }

                            if (showStorage) {
                                if (renderedBefore) SettingsRowDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Storage,
                                    title = "Local Storage & Saved Data",
                                    subtitle = "$savedSessionsCount saved chats • $storageKb KB used on device",
                                    trailingLabel = if (hasAnyMemory) "Clear" else null,
                                    trailingColor = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        if (hasAnyMemory) {
                                            showClearMemoryConfirm = true
                                        } else {
                                            onShowMessage("Saved AI memory is already empty on this device.")
                                        }
                                    },
                                    testTag = "settings_storage_row",
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAccountInfoDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Student Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = studentName.ifBlank { "Class 10 Student" },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (studentEmail.isNotBlank()) {
                        Text(
                            text = studentEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Notes and test scores sync securely to your account, while AI learning memory, theme, and timetable slots persist locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountInfoDialog = false }) {
                    Text("Done")
                }
            },
        )
    }

    if (showCustomizeDialog) {
        var styleDraft by remember(customAiStyle) { mutableStateOf(customAiStyle) }
        var goalDraft by remember(learningMemory.studyGoal) { mutableStateOf(learningMemory.studyGoal) }
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Customize AI Teacher") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "The AI Teacher remembers your goal, completed chapters, and conversation context across restarts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = goalDraft,
                        onValueChange = { goalDraft = it },
                        label = { Text("Your Study Goal (Optional)") },
                        placeholder = { Text("e.g. Score 95%+ in Science & Maths Boards") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = styleDraft,
                        onValueChange = { styleDraft = it },
                        label = { Text("Teaching style preference") },
                        placeholder = { Text("e.g. Explain simply with NCERT board examples") },
                        minLines = 3,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCustomAiStyle(styleDraft)
                        onUpdateStudyGoal(goalDraft)
                        showCustomizeDialog = false
                        onShowMessage("AI Teacher profile updated!")
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showLearningMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showLearningMemoryDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Saved Learning Memory") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (learningMemory.studyGoal.isNotBlank()) {
                        Text(
                            text = "Study Goal: ${learningMemory.studyGoal}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Text(
                        text = "Completed Chapters (${learningMemory.completedChapters.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (learningMemory.completedChapters.isEmpty()) {
                        Text(
                            text = "None yet — tap 'Mark Complete' on a chapter in AI Teacher.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = learningMemory.completedChapters.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Text(
                        text = "Recently Studied Topics (${learningMemory.recentTopicsStudied.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (learningMemory.recentTopicsStudied.isEmpty()) {
                        Text(
                            text = "No recent topics recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = learningMemory.recentTopicsStudied.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (learningMemory.weakAreas.isNotEmpty()) {
                        Text(
                            text = "Topics for Extra Practice",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            learningMemory.weakAreas.forEach { area ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveWeakArea(area) },
                                    label = { Text(area, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove topic from focus list",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLearningMemoryDialog = false }) {
                    Text("Close")
                }
            },
            dismissButton = {
                if (hasAnyMemory) {
                    TextButton(
                        onClick = {
                            showLearningMemoryDialog = false
                            showClearMemoryConfirm = true
                        },
                    ) {
                        Text("Clear All", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
        )
    }

    if (showClearMemoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearMemoryConfirm = false },
            shape = RoundedCornerShape(26.dp),
            icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
            title = { Text("Clear Saved Learning Data?") },
            text = {
                Text("This clears all $savedSessionsCount saved AI chats, completed chapters, and learning progress stored locally on your device. Your Notes and Test Scores stay safe.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAiMemory()
                        showClearMemoryConfirm = false
                        onShowMessage("Local AI learning memory cleared.")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearMemoryConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun GroupedSettingsCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingLabel: String? = null,
    trailingColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = trailingColor,
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
