package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CbseSubject
import com.example.model.TimetableSlot
import com.example.notifications.StudyNotificationHelper
import java.util.Calendar
import java.util.Locale

private enum class TimetableViewMode(val label: String) {
    WEEKLY("Weekly View"),
    ALL_SLOTS("All Slots"),
}

@Composable
fun TimetableScreen(
    slots: List<TimetableSlot>,
    notificationsEnabled: Boolean,
    showBackButton: Boolean = false,
    onAddSlot: (
        dayOfWeek: String,
        timeRange: String,
        subject: String,
        topic: String,
        reminderHour: Int?,
        reminderMinute: Int?,
    ) -> Unit,
    onUpdateSlot: (String, String, String, String, String, Int?, Int?) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onSendReminderNow: (TimetableSlot) -> Boolean,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val days = remember { listOf("Daily", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") }
    val weekDays = remember { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") }
    val todayShortName = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            Calendar.SUNDAY -> "Sun"
            else -> "Mon"
        }
    }
    val subjects = remember {
        listOf(
            CbseSubject.SCIENCE.label,
            CbseSubject.MATHEMATICS.label,
            CbseSubject.SOCIAL_SCIENCE.label,
            CbseSubject.ENGLISH.label,
        )
    }
    val quickTimes = remember {
        listOf(
            "7:00 AM - 8:00 AM",
            "4:00 PM - 5:00 PM",
            "6:00 PM - 7:30 PM",
            "8:00 PM - 9:00 PM",
        )
    }

    var selectedDay by remember { mutableStateOf("Daily") }
    var timeRangeInput by remember { mutableStateOf("6:00 PM - 7:00 PM") }
    var selectedSubject by remember { mutableStateOf(CbseSubject.SCIENCE.label) }
    var topicInput by remember { mutableStateOf("") }
    var enableReminder by remember { mutableStateOf(true) }
    var reminderHour by remember { mutableIntStateOf(18) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    var filterDay by remember { mutableStateOf("All") }
    var editingSlotId by remember { mutableStateOf<String?>(null) }
    var viewMode by remember { mutableStateOf(TimetableViewMode.WEEKLY) }
    var isComposerExpanded by remember { mutableStateOf(true) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onShowMessage("Notifications enabled for study reminders!")
        } else {
            onShowMessage("Notification permission denied. Enable it in Android settings to receive reminders.")
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !StudyNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun beginEdit(slot: TimetableSlot) {
        editingSlotId = slot.id
        selectedDay = slot.dayOfWeek
        timeRangeInput = slot.timeRange
        selectedSubject = slot.subject
        topicInput = slot.topic
        enableReminder = slot.reminderHour != null && slot.reminderMinute != null
        reminderHour = slot.reminderHour ?: 18
        reminderMinute = slot.reminderMinute ?: 0
        isComposerExpanded = true
        onShowMessage("Edit the selected study slot above, then tap Update Study Slot.")
    }

    fun handleSendNow(slot: TimetableSlot) {
        requestNotificationPermissionIfNeeded()
        val sent = onSendReminderNow(slot)
        onShowMessage(
            when {
                sent -> "Study reminder sent!"
                !notificationsEnabled -> "Turn on Notifications in Settings to send study alerts."
                else -> "Reminder recorded in Study Updates. Grant OS permission in Settings for lockscreen alerts."
            }
        )
    }

    val filteredSlots = remember(slots, filterDay) {
        if (filterDay == "All") slots else slots.filter { it.dayOfWeek == filterDay }
    }

    val upcomingSlot = remember(slots, todayShortName) {
        slots.firstOrNull { !it.completedToday && it.dayOfWeek.equals(todayShortName, ignoreCase = true) }
            ?: slots.firstOrNull { !it.completedToday && it.dayOfWeek.equals("Daily", ignoreCase = true) }
            ?: slots.firstOrNull { !it.completedToday }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    if (showBackButton) {
                        TextButton(onClick = onBack) {
                            Text("← Back to Settings")
                        }
                    }
                    Text(
                        text = "Study Timetable",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Plan your study days, free-time periods, subjects, and optional reminders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (upcomingSlot != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        ),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Upcoming Session • ${upcomingSlot.dayOfWeek}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${upcomingSlot.subject} (${upcomingSlot.timeRange})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                if (upcomingSlot.topic.isNotBlank()) {
                                    Text(
                                        text = upcomingSlot.topic,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { handleSendNow(upcomingSlot) },
                                enabled = notificationsEnabled,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("upcoming_remind_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Send study reminder now",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (editingSlotId == null) "Add Free-Time Study Block" else "Edit Study Block",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            TextButton(
                                onClick = { isComposerExpanded = !isComposerExpanded },
                                modifier = Modifier.testTag("toggle_timetable_form_button"),
                            ) {
                                Text(if (isComposerExpanded) "Hide" else "Add Slot")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isComposerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                )
                            }
                        }

                        AnimatedVisibility(visible = isComposerExpanded || editingSlotId != null) {
                            Column {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "1. Choose Study Day",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(days) { day ->
                                        FilterChip(
                                            selected = selectedDay == day,
                                            onClick = { selectedDay = day },
                                            shape = RoundedCornerShape(50),
                                            label = { Text(day) },
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "2. Enter Free-Time Period",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = timeRangeInput,
                                    onValueChange = { timeRangeInput = it },
                                    placeholder = { Text("e.g. 5:30 PM - 6:45 PM") },
                                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("timetable_time_input"),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(quickTimes) { preset ->
                                        SuggestionChip(
                                            onClick = { timeRangeInput = preset },
                                            shape = RoundedCornerShape(50),
                                            label = { Text(preset) },
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "3. Pick Subject & Focus",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(subjects) { subject ->
                                        FilterChip(
                                            selected = selectedSubject == subject,
                                            onClick = { selectedSubject = subject },
                                            shape = RoundedCornerShape(50),
                                            label = { Text(subject) },
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = topicInput,
                                    onValueChange = { topicInput = it },
                                    placeholder = { Text("Optional: e.g. Trigonometry & NCERT Exercise 8.4") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("timetable_topic_input"),
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Alarm,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = "Study Session Reminder",
                                                        style = MaterialTheme.typography.titleSmall,
                                                    )
                                                    Text(
                                                        text = if (enableReminder) {
                                                            "Alert at ${formatTime12h(reminderHour, reminderMinute)}"
                                                        } else {
                                                            "No scheduled alert for this slot"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = enableReminder,
                                                onCheckedChange = { checked ->
                                                    enableReminder = checked
                                                    if (checked && notificationsEnabled) {
                                                        requestNotificationPermissionIfNeeded()
                                                    } else if (checked) {
                                                        onShowMessage("Turn on Notifications in Settings to receive study reminders.")
                                                    }
                                                },
                                                modifier = Modifier.testTag("timetable_reminder_switch"),
                                            )
                                        }

                                        if (enableReminder) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                OutlinedButton(
                                                    onClick = { reminderHour = (reminderHour + 23) % 24 },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text("-1 hr")
                                                }
                                                OutlinedButton(
                                                    onClick = { reminderHour = (reminderHour + 1) % 24 },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text("+1 hr")
                                                }
                                                OutlinedButton(
                                                    onClick = { reminderMinute = (reminderMinute + 15) % 60 },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text("+15 min")
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (editingSlotId != null) {
                                        OutlinedButton(
                                            onClick = {
                                                editingSlotId = null
                                                topicInput = ""
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("cancel_edit_timetable_button"),
                                        ) {
                                            Text("Cancel")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (enableReminder && notificationsEnabled) {
                                                requestNotificationPermissionIfNeeded()
                                            } else if (enableReminder) {
                                                onShowMessage("Reminder saved. Turn on Notifications in Settings to receive alerts.")
                                            }
                                            val hour = if (enableReminder) reminderHour else null
                                            val minute = if (enableReminder) reminderMinute else null
                                            val editingId = editingSlotId
                                            if (editingId == null) {
                                                onAddSlot(selectedDay, timeRangeInput, selectedSubject, topicInput, hour, minute)
                                                onShowMessage("Added $selectedSubject ($timeRangeInput) to $selectedDay.")
                                            } else {
                                                onUpdateSlot(editingId, selectedDay, timeRangeInput, selectedSubject, topicInput, hour, minute)
                                                onShowMessage("Updated $selectedSubject ($timeRangeInput).")
                                            }
                                            editingSlotId = null
                                            topicInput = ""
                                        },
                                        enabled = timeRangeInput.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .height(50.dp)
                                            .testTag("add_timetable_slot_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (editingSlotId == null) Icons.Rounded.Add else Icons.Rounded.Edit,
                                            contentDescription = null,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (editingSlotId == null) "Save Study Slot" else "Update Slot")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Weekly Schedule (${slots.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        TimetableViewMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = viewMode == mode,
                                onClick = { viewMode = mode },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = TimetableViewMode.entries.size,
                                ),
                                modifier = Modifier.testTag("timetable_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(mode.label)
                            }
                        }
                    }

                    if (viewMode == TimetableViewMode.ALL_SLOTS) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("All") + days) { dayFilter ->
                                FilterChip(
                                    selected = filterDay == dayFilter,
                                    onClick = { filterDay = dayFilter },
                                    shape = RoundedCornerShape(50),
                                    label = { Text(dayFilter) },
                                )
                            }
                        }
                    }
                }
            }

            if (viewMode == TimetableViewMode.WEEKLY) {
                val dailySlots = slots.filter { it.dayOfWeek.equals("Daily", ignoreCase = true) }
                if (dailySlots.isNotEmpty()) {
                    item {
                        WeeklyDayCard(
                            dayTitle = "Daily Routine",
                            isToday = false,
                            slots = dailySlots,
                            notificationsEnabled = notificationsEnabled,
                            onAddForDay = {
                                selectedDay = "Daily"
                                isComposerExpanded = true
                            },
                            onToggleCompleted = onToggleCompleted,
                            onSendNow = ::handleSendNow,
                            onEdit = ::beginEdit,
                            onDelete = onDeleteSlot,
                        )
                    }
                }

                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val twoColumn = maxWidth >= 640.dp
                        if (twoColumn) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                weekDays.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        pair.forEach { day ->
                                            val daySlots = slots.filter {
                                                it.dayOfWeek.equals(day, ignoreCase = true)
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                WeeklyDayCard(
                                                    dayTitle = fullDayName(day),
                                                    isToday = day.equals(todayShortName, ignoreCase = true),
                                                    slots = daySlots,
                                                    notificationsEnabled = notificationsEnabled,
                                                    onAddForDay = {
                                                        selectedDay = day
                                                        isComposerExpanded = true
                                                    },
                                                    onToggleCompleted = onToggleCompleted,
                                                    onSendNow = ::handleSendNow,
                                                    onEdit = ::beginEdit,
                                                    onDelete = onDeleteSlot,
                                                )
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                weekDays.forEach { day ->
                                    val daySlots = slots.filter {
                                        it.dayOfWeek.equals(day, ignoreCase = true)
                                    }
                                    WeeklyDayCard(
                                        dayTitle = fullDayName(day),
                                        isToday = day.equals(todayShortName, ignoreCase = true),
                                        slots = daySlots,
                                        notificationsEnabled = notificationsEnabled,
                                        onAddForDay = {
                                            selectedDay = day
                                            isComposerExpanded = true
                                        },
                                        onToggleCompleted = onToggleCompleted,
                                        onSendNow = ::handleSendNow,
                                        onEdit = ::beginEdit,
                                        onDelete = onDeleteSlot,
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (filteredSlots.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "No study blocks saved for this filter yet. Add your free time above to build your weekly routine.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filteredSlots, key = { it.id }) { slot ->
                    TimetableSlotCard(
                        slot = slot,
                        notificationsEnabled = notificationsEnabled,
                        onToggleCompleted = { onToggleCompleted(slot.id) },
                        onSendNow = { handleSendNow(slot) },
                        onDelete = { onDeleteSlot(slot.id) },
                        onEdit = { beginEdit(slot) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyDayCard(
    dayTitle: String,
    isToday: Boolean,
    slots: List<TimetableSlot>,
    notificationsEnabled: Boolean,
    onAddForDay: () -> Unit,
    onToggleCompleted: (String) -> Unit,
    onSendNow: (TimetableSlot) -> Unit,
    onEdit: (TimetableSlot) -> Unit,
    onDelete: (String) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (isToday) 1.5.dp else 1.dp,
            color = if (isToday) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = dayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (isToday) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onAddForDay,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }

            if (slots.isEmpty()) {
                Text(
                    text = "Free day — tap + Add to assign a study period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                slots.forEachIndexed { idx, slot ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { onToggleCompleted(slot.id) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = if (slot.completedToday) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = if (slot.completedToday) "Completed" else "Mark completed",
                                tint = if (slot.completedToday) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${slot.subject} • ${slot.timeRange}",
                                style = MaterialTheme.typography.labelLarge,
                                textDecoration = if (slot.completedToday) TextDecoration.LineThrough else TextDecoration.None,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (slot.topic.isNotBlank()) {
                                Text(
                                    text = slot.topic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (slot.reminderHour != null && slot.reminderMinute != null) {
                                Text(
                                    text = if (notificationsEnabled) {
                                        "Reminder ${formatTime12h(slot.reminderHour, slot.reminderMinute)}"
                                    } else {
                                        "Reminder paused"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSendNow(slot) },
                            enabled = notificationsEnabled,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Send study reminder",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { onEdit(slot) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit study block",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { onDelete(slot.id) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete study block",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableSlotCard(
    slot: TimetableSlot,
    notificationsEnabled: Boolean,
    onToggleCompleted: () -> Unit,
    onSendNow: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (slot.completedToday) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleCompleted,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_slot_${slot.id}"),
            ) {
                Icon(
                    imageVector = if (slot.completedToday) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = if (slot.completedToday) "Completed" else "Mark completed",
                    tint = if (slot.completedToday) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = slot.dayOfWeek,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = slot.timeRange,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = slot.subject,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (slot.completedToday) TextDecoration.LineThrough else TextDecoration.None,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (slot.topic.isNotBlank()) {
                    Text(
                        text = slot.topic,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (slot.reminderHour != null && slot.reminderMinute != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (notificationsEnabled) {
                            "Reminder set for ${formatTime12h(slot.reminderHour, slot.reminderMinute)}"
                        } else {
                            "Reminder paused (notifications off)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            IconButton(
                onClick = onSendNow,
                enabled = notificationsEnabled,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = "Send study reminder notification",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit timetable slot",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete timetable slot",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun fullDayName(shortDay: String): String = when (shortDay.lowercase(Locale.US)) {
    "mon" -> "Monday"
    "tue" -> "Tuesday"
    "wed" -> "Wednesday"
    "thu" -> "Thursday"
    "fri" -> "Friday"
    "sat" -> "Saturday"
    "sun" -> "Sunday"
    else -> shortDay
}

private fun formatTime12h(hour24: Int, minute: Int): String {
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
}
