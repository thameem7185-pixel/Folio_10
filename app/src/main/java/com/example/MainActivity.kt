package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AiTeacherRepository
import com.example.data.LocalStudyStorage
import com.example.data.StudyRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.resolveFirestoreDatabaseId
import com.example.model.NotificationCategory
import com.example.notifications.StudyNotificationHelper
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FormulasScreen
import com.example.ui.screens.InAppNotificationBanner
import com.example.ui.screens.InAppNotificationCenterSheet
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TeacherScreen
import com.example.ui.screens.TestScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.theme.CbseTutorTheme
import com.example.ui.theme.TutorTheme
import com.example.viewmodel.NotebookAndTestViewModel
import com.example.viewmodel.TeacherViewModel
import com.example.viewmodel.TimetableViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class StudyTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TEACHER("teacher", R.string.nav_teacher, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TIMETABLE("timetable", R.string.nav_timetable, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    FORMULAS("formulas", R.string.nav_formulas, Icons.Rounded.Functions, Icons.Outlined.Functions),
    NOTES("notes", R.string.nav_notes, Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    TESTS("tests", R.string.nav_tests, Icons.Rounded.Quiz, Icons.Outlined.Quiz),
}

private enum class AuxiliaryScreen { NONE, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val storage = remember { LocalStudyStorage(applicationContext) }
            val uiScope = rememberCoroutineScope()
            val darkMode by storage.isDarkModeFlow.collectAsStateWithLifecycle(initialValue = false)
            CbseTutorTheme(darkTheme = darkMode) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CbseTutorAppRoot(
                        storage = storage,
                        isDarkMode = darkMode,
                        onToggleDarkMode = { enabled ->
                            uiScope.launch { storage.setDarkMode(enabled) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CbseTutorAppRoot(
    storage: LocalStudyStorage,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        StudyNotificationHelper.ensureChannel(context)
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedStudyWorkspace(
                currentUser = user,
                storage = storage,
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode,
                onSignOutClick = {
                    signOut()
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedStudyWorkspace(
    currentUser: FirebaseUser,
    storage: LocalStudyStorage,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSignOutClick: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uid = currentUser.uid
    val teacherViewModel: TeacherViewModel = viewModel(
        key = "teacher_$uid",
        factory = viewModelFactory {
            initializer { TeacherViewModel(storage = storage, currentUserId = uid) }
        },
    )
    val studyViewModel: NotebookAndTestViewModel = viewModel(
        key = "study_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = resolveFirestoreDatabaseId(app)
                val db = FirebaseFirestore.getInstance(databaseId)
                NotebookAndTestViewModel(
                    studyRepo = StudyRepository(db),
                    aiRepo = AiTeacherRepository(),
                    currentUserId = uid,
                )
            }
        },
    )
    val timetableViewModel: TimetableViewModel = viewModel(
        key = "timetable_$uid",
        factory = viewModelFactory {
            initializer { TimetableViewModel(storage, uid, context.applicationContext) }
        },
    )

    var selectedTab by rememberSaveable { mutableStateOf(StudyTab.TEACHER) }
    var auxiliaryScreen by rememberSaveable { mutableStateOf(AuxiliaryScreen.NONE) }
    var showNotificationCenter by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val actionMessage by studyViewModel.actionMessage.collectAsStateWithLifecycle()
    val selectedSubject by teacherViewModel.selectedSubject.collectAsStateWithLifecycle()
    val selectedChapter by teacherViewModel.selectedChapter.collectAsStateWithLifecycle()
    val messages by teacherViewModel.messages.collectAsStateWithLifecycle()
    val sessions by teacherViewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by teacherViewModel.activeSessionId.collectAsStateWithLifecycle()
    val pendingAttachment by teacherViewModel.pendingAttachment.collectAsStateWithLifecycle()
    val learningMemory by teacherViewModel.learningMemory.collectAsStateWithLifecycle()
    val notifications by teacherViewModel.notifications.collectAsStateWithLifecycle()
    val activeBannerNotification by teacherViewModel.activeBannerNotification.collectAsStateWithLifecycle()
    val storageBytesUsed by teacherViewModel.storageBytesUsed.collectAsStateWithLifecycle()
    val customAiStyle by teacherViewModel.customAiStyle.collectAsStateWithLifecycle()
    val isStreamingReply by teacherViewModel.isStreamingReply.collectAsStateWithLifecycle()
    val teacherError by teacherViewModel.teacherError.collectAsStateWithLifecycle()
    val formulas by teacherViewModel.formulas.collectAsStateWithLifecycle()
    val activeFormula by teacherViewModel.activeFormula.collectAsStateWithLifecycle()
    val formulaExplanation by teacherViewModel.formulaExplanation.collectAsStateWithLifecycle()
    val isGeneratingFormulas by teacherViewModel.isGeneratingFormulas.collectAsStateWithLifecycle()
    val formulaError by teacherViewModel.formulaError.collectAsStateWithLifecycle()
    val notesState by studyViewModel.notesState.collectAsStateWithLifecycle()
    val isSavingNote by studyViewModel.isSavingNote.collectAsStateWithLifecycle()
    val isEnhancingNote by studyViewModel.isEnhancingNote.collectAsStateWithLifecycle()
    val testSession by studyViewModel.testSession.collectAsStateWithLifecycle()
    val testResultsState by studyViewModel.testResultsState.collectAsStateWithLifecycle()
    val timetableSlots by timetableViewModel.slots.collectAsStateWithLifecycle()
    val notificationsEnabled by storage.notificationsEnabledFlow.collectAsStateWithLifecycle(initialValue = true)
    val unreadNotificationsCount = remember(notifications) { notifications.count { !it.isRead } }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage!!)
            studyViewModel.clearActionMessage()
        }
    }
    LaunchedEffect(timetableSlots, auxiliaryScreen) {
        teacherViewModel.refreshStorageUsage()
    }
    LaunchedEffect(activeBannerNotification?.id) {
        if (activeBannerNotification != null) {
            delay(4500)
            teacherViewModel.dismissBannerNotification()
        }
    }

    val resolvedStudentName = remember(currentUser.displayName, currentUser.email) {
        currentUser.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Scholar"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useLaptopSidebar = maxWidth >= 840.dp && auxiliaryScreen == AuxiliaryScreen.NONE
        val useNavRail = maxWidth in 600.dp..<840.dp && auxiliaryScreen == AuxiliaryScreen.NONE
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useLaptopSidebar && !useNavRail && auxiliaryScreen == AuxiliaryScreen.NONE) {
                    StudyBottomNavigationBar(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                    )
                }
            },
        ) { innerPadding ->
            Row(Modifier.fillMaxSize().padding(innerPadding)) {
                if (useLaptopSidebar) {
                    LaptopStudySidebar(
                        studentName = resolvedStudentName,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onOpenSettings = { auxiliaryScreen = AuxiliaryScreen.SETTINGS },
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = TutorTheme.colors.hairlineBorder,
                    )
                } else if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        StudyTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TutorTheme.colors.amberAccent,
                                    selectedTextColor = TutorTheme.colors.amberAccent,
                                    indicatorColor = TutorTheme.colors.amberSoftBg,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag("nav_rail_${tab.route}"),
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = TutorTheme.colors.hairlineBorder,
                    )
                }
                Box(Modifier.weight(1f).fillMaxSize()) {
                    when (auxiliaryScreen) {
                        AuxiliaryScreen.SETTINGS -> SettingsScreen(
                            studentName = resolvedStudentName,
                            studentEmail = currentUser.email.orEmpty(),
                            isDarkMode = isDarkMode,
                            notificationsEnabled = notificationsEnabled,
                            customAiStyle = customAiStyle,
                            learningMemory = learningMemory,
                            unreadNotificationsCount = unreadNotificationsCount,
                            savedSessionsCount = sessions.size,
                            storageBytesUsed = storageBytesUsed,
                            onToggleDarkMode = onToggleDarkMode,
                            onToggleNotifications = { enabled ->
                                scope.launch { storage.setNotificationsEnabled(enabled) }
                                timetableSlots.forEach { slot ->
                                    if (enabled && slot.reminderHour != null && slot.reminderMinute != null) {
                                        StudyNotificationHelper.scheduleTimetableReminder(context, slot)
                                    } else if (!enabled) {
                                        StudyNotificationHelper.cancelTimetableReminder(context, slot.id)
                                    }
                                }
                            },
                            onUpdateCustomAiStyle = teacherViewModel::setCustomAiStyle,
                            onUpdateStudyGoal = teacherViewModel::updateStudyGoal,
                            onRemoveWeakArea = teacherViewModel::removeWeakArea,
                            onClearAiMemory = teacherViewModel::clearAllMemory,
                            onOpenTimetable = {
                                selectedTab = StudyTab.TIMETABLE
                                auxiliaryScreen = AuxiliaryScreen.NONE
                            },
                            onOpenNotifications = { showNotificationCenter = true },
                            onRecordInAppNotification = { title, msg, category ->
                                teacherViewModel.recordInAppNotification(title, msg, category)
                            },
                            onSignOutClick = onSignOutClick,
                            onShowMessage = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                            onBack = { auxiliaryScreen = AuxiliaryScreen.NONE },
                        )
                        AuxiliaryScreen.NONE -> when (selectedTab) {
                            StudyTab.TEACHER -> TeacherScreen(
                                studentName = resolvedStudentName,
                                selectedSubject = selectedSubject,
                                selectedChapter = selectedChapter,
                                messages = messages,
                                sessions = sessions,
                                activeSessionId = activeSessionId,
                                pendingAttachment = pendingAttachment,
                                learningMemory = learningMemory,
                                unreadNotificationsCount = unreadNotificationsCount,
                                isStreamingReply = isStreamingReply,
                                teacherError = teacherError,
                                onSelectSubject = teacherViewModel::selectSubject,
                                onSelectChapter = teacherViewModel::selectChapter,
                                onToggleChapterCompleted = { chapter ->
                                    teacherViewModel.toggleChapterCompleted(chapter, notificationsEnabled)
                                },
                                onAskTeacher = teacherViewModel::askTeacher,
                                onSetAttachment = teacherViewModel::setAttachment,
                                onNewChat = teacherViewModel::startNewChat,
                                onSelectSession = teacherViewModel::selectSession,
                                onDeleteSession = teacherViewModel::deleteSession,
                                onDismissError = teacherViewModel::dismissTeacherError,
                                onSaveMessageAsNote = { msg ->
                                    studyViewModel.saveNote(
                                        existingNoteId = null,
                                        title = msg.chapter.ifBlank { "${msg.subject} AI Note" },
                                        subject = msg.subject,
                                        chapter = msg.chapter,
                                        formula = "",
                                        content = msg.text,
                                        aiGenerated = true,
                                    )
                                },
                                onOpenNotifications = { showNotificationCenter = true },
                                onOpenSettings = { auxiliaryScreen = AuxiliaryScreen.SETTINGS },
                            )
                            StudyTab.TIMETABLE -> TimetableScreen(
                                slots = timetableSlots,
                                notificationsEnabled = notificationsEnabled,
                                showBackButton = false,
                                onAddSlot = { day, time, subject, topic, hour, minute ->
                                    timetableViewModel.addSlot(day, time, subject, topic, hour, minute, notificationsEnabled)
                                    if (notificationsEnabled && hour != null && minute != null) {
                                        teacherViewModel.recordInAppNotification(
                                            title = "Timetable Reminder Scheduled",
                                            message = "$subject ($day • $time) reminder is set.",
                                            category = NotificationCategory.TIMETABLE,
                                            showBanner = false,
                                        )
                                    }
                                },
                                onUpdateSlot = { id, day, time, subject, topic, hour, minute ->
                                    timetableViewModel.updateSlot(id, day, time, subject, topic, hour, minute, notificationsEnabled)
                                },
                                onToggleCompleted = { slotId ->
                                    timetableViewModel.toggleCompleted(slotId, notificationsEnabled) { completed ->
                                        teacherViewModel.recordInAppNotification(
                                            title = "Study Block Completed!",
                                            message = "Finished ${completed.subject} (${completed.timeRange}).",
                                            category = NotificationCategory.PROGRESS,
                                        )
                                    }
                                },
                                onDeleteSlot = timetableViewModel::deleteSlot,
                                onSendReminderNow = { slot ->
                                    if (!notificationsEnabled) {
                                        false
                                    } else {
                                        val topicPart = if (slot.topic.isNotBlank()) " — ${slot.topic}" else ""
                                        teacherViewModel.recordInAppNotification(
                                            title = "Study Reminder: ${slot.subject}",
                                            message = "Scheduled for ${slot.dayOfWeek} (${slot.timeRange})$topicPart.",
                                            category = NotificationCategory.TIMETABLE,
                                        )
                                        timetableViewModel.sendReminderNow(slot)
                                    }
                                },
                                onShowMessage = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                            )
                            StudyTab.FORMULAS -> FormulasScreen(
                                formulas = formulas,
                                activeFormula = activeFormula,
                                formulaExplanation = formulaExplanation,
                                isGeneratingFormulas = isGeneratingFormulas,
                                formulaError = formulaError,
                                onExplainFormula = teacherViewModel::explainFormula,
                                onCloseExplanation = teacherViewModel::closeFormulaExplanation,
                                onGenerateFormulas = teacherViewModel::generateFormulasForTopic,
                                onSaveFormulaToNotes = { item ->
                                    studyViewModel.saveNote(
                                        existingNoteId = null,
                                        title = item.title,
                                        subject = item.subject,
                                        chapter = item.chapter,
                                        formula = item.expression,
                                        content = "${item.summary}\n\nVariables & Units:\n${item.variableKey}",
                                        aiGenerated = false,
                                    )
                                },
                                onDismissError = teacherViewModel::dismissFormulaError,
                            )
                            StudyTab.NOTES -> NotesScreen(
                                notesState = notesState,
                                isSavingNote = isSavingNote,
                                isEnhancingNote = isEnhancingNote,
                                onSaveNote = studyViewModel::saveNote,
                                onDeleteNote = studyViewModel::deleteNote,
                                onEnhanceNote = studyViewModel::enhanceNoteDraft,
                            )
                            StudyTab.TESTS -> TestScreen(
                                testSession = testSession,
                                testResultsState = testResultsState,
                                onStartQuiz = studyViewModel::startQuiz,
                                onSelectAnswer = studyViewModel::selectAnswer,
                                onGoToQuestion = studyViewModel::goToQuestion,
                                onSubmitQuiz = {
                                    studyViewModel.submitQuiz { subject, topic, percentage ->
                                        teacherViewModel.recordQuizCompletion(
                                            subject = subject,
                                            topic = topic,
                                            percentage = percentage,
                                            notificationsEnabled = notificationsEnabled,
                                        )
                                        if (notificationsEnabled) {
                                            StudyNotificationHelper.sendStudyNotification(
                                                context = context,
                                                title = "Test Completed: $percentage%",
                                                message = "Scored $percentage% in $subject ($topic).",
                                            )
                                        }
                                    }
                                },
                                onResetToSetup = studyViewModel::resetTestToSetup,
                                onDeleteResult = studyViewModel::deleteTestResult,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 640.dp),
                    ) {
                        InAppNotificationBanner(
                            notification = activeBannerNotification,
                            onDismiss = teacherViewModel::dismissBannerNotification,
                            onOpenCenter = { showNotificationCenter = true },
                        )
                    }
                }
            }
        }
    }

    if (showNotificationCenter) {
        InAppNotificationCenterSheet(
            notifications = notifications,
            notificationsEnabled = notificationsEnabled,
            onMarkAllRead = teacherViewModel::markAllNotificationsRead,
            onClearAll = teacherViewModel::clearNotifications,
            onOpenSettings = { auxiliaryScreen = AuxiliaryScreen.SETTINGS },
            onDismiss = { showNotificationCenter = false },
        )
    }
}

@Composable
private fun StudyBottomNavigationBar(
    selectedTab: StudyTab,
    onSelectTab: (StudyTab) -> Unit,
) {
    val extended = TutorTheme.colors
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = extended.hairlineBorder,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(66.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudyTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val label = stringResource(tab.labelRes)
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.98f else 1f,
                        animationSpec = tween(durationMillis = 150),
                        label = "navScale_${tab.route}",
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) extended.amberSoftBg else Color.Transparent,
                        animationSpec = tween(durationMillis = 180),
                        label = "navPill_${tab.route}",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) extended.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 180),
                        label = "navContent_${tab.route}",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .scale(scale)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = extended.amberAccent),
                                role = Role.Tab,
                                onClick = { onSelectTab(tab) },
                            )
                            .padding(horizontal = 2.dp, vertical = 6.dp)
                            .testTag("nav_tab_${tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillColor)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = extended.amberBorder.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaptopStudySidebar(
    studentName: String,
    selectedTab: StudyTab,
    onSelectTab: (StudyTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val extended = TutorTheme.colors
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier
            .width(224.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_teacher_avatar),
                        contentDescription = "CBSE 10 Tutor",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(1.dp, extended.hairlineBorder, CircleShape),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Class 10 Studio",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 1.dp, color = extended.hairlineBorder)
                Spacer(modifier = Modifier.height(6.dp))

                StudyTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val label = stringResource(tab.labelRes)
                    SidebarNavRow(
                        label = label,
                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        testTag = "nav_rail_${tab.route}",
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(thickness = 1.dp, color = extended.hairlineBorder)
                SidebarNavRow(
                    label = "Settings",
                    icon = Icons.Rounded.Settings,
                    selected = false,
                    onClick = onOpenSettings,
                    testTag = "sidebar_settings_button",
                )
                Surface(
                    color = extended.elevatedSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, extended.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = studentName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Enter to send • Shift+Enter newline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val extended = TutorTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "sidebarScale_$testTag",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> extended.amberSoftBg
            isHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 160),
        label = "sidebarBg_$testTag",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) extended.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 160),
        label = "sidebarFg_$testTag",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.dp,
                        color = extended.amberBorder.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                    )
                } else {
                    Modifier
                }
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = extended.amberAccent),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fgColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
