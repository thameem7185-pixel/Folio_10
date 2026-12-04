package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CbseCatalog
import com.example.model.CbseSubject
import com.example.model.ChatAttachment
import com.example.model.ChatSession
import com.example.model.StudentLearningMemory
import com.example.model.TeacherMessage
import com.example.ui.theme.TutorTheme
import java.util.Locale

@Composable
fun TeacherScreen(
    studentName: String,
    selectedSubject: String,
    selectedChapter: String,
    messages: List<TeacherMessage>,
    sessions: List<ChatSession>,
    activeSessionId: String,
    pendingAttachment: ChatAttachment?,
    learningMemory: StudentLearningMemory,
    unreadNotificationsCount: Int,
    isStreamingReply: Boolean,
    teacherError: String?,
    onSelectSubject: (String) -> Unit,
    onSelectChapter: (String) -> Unit,
    onToggleChapterCompleted: (String) -> Unit,
    onAskTeacher: (String) -> Unit,
    onSetAttachment: (ChatAttachment?) -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onDismissError: () -> Unit,
    onSaveMessageAsNote: (TeacherMessage) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var inputPrompt by remember { mutableStateOf("") }
    var showMemorySheet by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var isVoiceListening by remember { mutableStateOf(false) }
    var voiceLevel by remember { mutableFloatStateOf(0f) }
    var partialSpeech by remember { mutableStateOf("") }
    var activeRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var localVoiceNotice by remember { mutableStateOf<String?>(null) }

    fun beginListening() {
        localVoiceNotice = null
        partialSpeech = ""
        activeRecognizer?.destroy()
        activeRecognizer = startVoiceRecognition(
            context = context,
            onListening = { listening ->
                isVoiceListening = listening
                if (!listening) voiceLevel = 0f
            },
            onRms = { level -> voiceLevel = level },
            onPartial = { partial ->
                partialSpeech = partial
                if (partial.isNotBlank()) inputPrompt = partial
            },
            onFinal = { spoken ->
                partialSpeech = ""
                if (spoken.isNotBlank()) inputPrompt = spoken
            },
            onFailure = { errorMsg ->
                localVoiceNotice = errorMsg
            },
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            beginListening()
        } else {
            localVoiceNotice = "Microphone permission is required for voice input."
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val attachment = readChatAttachment(context, uri)
            if (attachment != null) {
                onSetAttachment(attachment)
                localVoiceNotice = if (attachment.extractedText.isBlank()) {
                    "Attached ${attachment.fileName}. Describe what you want help with or paste text from it."
                } else {
                    "Attached ${attachment.fileName} and read its text for AI analysis."
                }
            } else {
                localVoiceNotice = "Could not open that file. Please try another document."
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val attachment = readChatAttachment(context, uri)
            if (attachment != null) {
                onSetAttachment(attachment)
                localVoiceNotice = "Attached ${attachment.fileName}. Add your question about this image before sending."
            } else {
                localVoiceNotice = "Could not load the selected image."
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { activeRecognizer?.destroy() }
    }

    val listState = rememberLazyListState()
    val subjectListState = rememberLazyListState()
    val chapterListState = rememberLazyListState()
    val quickPromptListState = rememberLazyListState()
    val subjectSnapFling = rememberSnapFlingBehavior(lazyListState = subjectListState)
    val chapterSnapFling = rememberSnapFlingBehavior(lazyListState = chapterListState)
    val quickPromptSnapFling = rememberSnapFlingBehavior(lazyListState = quickPromptListState)
    val canScrollSubjects by remember { derivedStateOf { subjectListState.canScrollForward } }
    val canScrollChapters by remember { derivedStateOf { chapterListState.canScrollForward } }
    val canScrollPrompts by remember { derivedStateOf { quickPromptListState.canScrollForward } }

    var isInputFocused by remember { mutableStateOf(false) }
    val extended = TutorTheme.colors

    val subjects = remember {
        listOf(
            CbseSubject.SCIENCE.label,
            CbseSubject.MATHEMATICS.label,
            CbseSubject.SOCIAL_SCIENCE.label,
            CbseSubject.ENGLISH.label,
        )
    }
    val chapters = CbseCatalog.chaptersBySubject[selectedSubject].orEmpty()
    val isCurrentChapterCompleted = learningMemory.completedChapters.contains(selectedChapter)

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWideScreen = maxWidth >= 600.dp
        Column(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
        ) {
            // Top Academic Studio Header
            val headerShape = if (isWideScreen) {
                RoundedCornerShape(22.dp)
            } else {
                RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = headerShape,
                border = BorderStroke(1.dp, extended.hairlineBorder),
                tonalElevation = 0.dp,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isWideScreen) {
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
                        } else {
                            Modifier
                        }
                    ),
            ) {
                Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_teacher_avatar),
                            contentDescription = "AI Teacher avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.dp, extended.hairlineBorder, CircleShape),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Class 10 AI Teacher",
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Hi ${studentName.ifBlank { "Scholar" }} • ${learningMemory.completedChapters.size} chapters done",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeaderActionIcon(
                                icon = Icons.Rounded.Notifications,
                                contentDescription = "Study notifications",
                                badgeCount = unreadNotificationsCount,
                                onClick = onOpenNotifications,
                                testTag = "teacher_notifications_button",
                            )
                            HeaderActionIcon(
                                icon = Icons.Rounded.History,
                                contentDescription = "Saved AI memory",
                                onClick = { showMemorySheet = true },
                                testTag = "teacher_memory_button",
                            )
                            HeaderActionIcon(
                                icon = Icons.Rounded.AddComment,
                                contentDescription = "New chat",
                                onClick = onNewChat,
                                testTag = "teacher_new_chat_button",
                            )
                            HeaderActionIcon(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                onClick = onOpenSettings,
                                testTag = "teacher_settings_button",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Subject Filter Chips with scroll-snap + right edge fade mask
                    LazyRow(
                        state = subjectListState,
                        flingBehavior = subjectSnapFling,
                        contentPadding = PaddingValues(start = 14.dp, end = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalRightFadeEdge(enabled = canScrollSubjects),
                    ) {
                        items(subjects) { subject ->
                            val selected = subject == selectedSubject
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSubject(subject) },
                                label = {
                                    Text(
                                        text = subject,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = extended.hairlineBorder,
                                    selectedBorderColor = Color.Transparent,
                                    borderWidth = 1.dp,
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = extended.elevatedSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("subject_chip_$subject"),
                            )
                        }
                    }

                    if (chapters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(
                            state = chapterListState,
                            flingBehavior = chapterSnapFling,
                            contentPadding = PaddingValues(start = 14.dp, end = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalRightFadeEdge(enabled = canScrollChapters),
                        ) {
                            items(chapters) { chapter ->
                                val selected = chapter == selectedChapter
                                val completed = learningMemory.completedChapters.contains(chapter)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectChapter(chapter) },
                                    shape = RoundedCornerShape(50),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = chapter,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = extended.hairlineBorder,
                                        selectedBorderColor = extended.amberBorder,
                                        borderWidth = 1.dp,
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = extended.elevatedSurface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        iconColor = if (completed) extended.statusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedContainerColor = extended.amberSoftBg,
                                        selectedLabelColor = extended.amberAccent,
                                        selectedLeadingIconColor = if (completed) extended.statusSuccess else extended.amberAccent,
                                    ),
                                )
                            }
                        }
                    }

                    if (selectedChapter.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Selected: $selectedChapter",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            PressableScaleButton(
                                onClick = { onToggleChapterCompleted(selectedChapter) },
                                testTag = "mark_chapter_complete_button",
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentChapterCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isCurrentChapterCompleted) extended.statusSuccess else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isCurrentChapterCompleted) "Completed" else "Mark Complete",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCurrentChapterCompleted) extended.statusSuccess else MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (teacherError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, extended.statusError.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = teacherError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismissError) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            // Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(messages, key = { it.id }) { msg ->
                    TeacherChatBubble(
                        message = msg,
                        onSaveAsNote = { onSaveMessageAsNote(msg) },
                    )
                }
            }

            // Quick Study Prompts with snap + right fade
            LazyRow(
                state = quickPromptListState,
                flingBehavior = quickPromptSnapFling,
                contentPadding = PaddingValues(start = 14.dp, end = 28.dp, top = 4.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalRightFadeEdge(enabled = canScrollPrompts),
            ) {
                val quickPrompts = listOf(
                    "Explain this chapter" to "Explain this chapter ($selectedChapter) clearly from the basics with an everyday example.",
                    "Key formulas" to "List and explain all important formulas in $selectedChapter with SI units.",
                    "Important equations" to "Show all important equations or balanced reactions in $selectedChapter.",
                    "Board exam tips" to "What are the top 3 CBSE Board exam questions and common mistakes in $selectedChapter?"
                )
                items(quickPrompts) { (label, promptText) ->
                    AssistChip(
                        onClick = { onAskTeacher(promptText) },
                        enabled = !isStreamingReply,
                        shape = RoundedCornerShape(50),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = extended.hairlineBorder,
                            borderWidth = 1.dp,
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = extended.amberAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = extended.elevatedSurface,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }

            // Curved Floating Input Composer (sleek pill container on phones & laptops)
            val canSend = (inputPrompt.isNotBlank() || pendingAttachment != null) && !isStreamingReply
            fun submitComposerPrompt() {
                if (!canSend) return
                if (isVoiceListening) {
                    activeRecognizer?.stopListening()
                    isVoiceListening = false
                    voiceLevel = 0f
                }
                val text = inputPrompt
                inputPrompt = ""
                localVoiceNotice = null
                partialSpeech = ""
                onAskTeacher(text)
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, extended.hairlineBorder),
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isWideScreen) 16.dp else 10.dp,
                        end = if (isWideScreen) 16.dp else 10.dp,
                        top = 4.dp,
                        bottom = if (isWideScreen) 14.dp else 10.dp,
                    ),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    if (pendingAttachment != null) {
                        AttachmentPreviewChip(
                            attachment = pendingAttachment,
                            onRemove = { onSetAttachment(null) },
                        )
                    }

                    AnimatedVisibility(visible = isVoiceListening) {
                        VoiceListeningBanner(
                            voiceLevel = voiceLevel,
                            partialTranscript = partialSpeech,
                            onStopClick = {
                                activeRecognizer?.stopListening()
                                isVoiceListening = false
                                voiceLevel = 0f
                            },
                        )
                    }

                    if (localVoiceNotice != null) {
                        Text(
                            text = localVoiceNotice.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            IconButton(
                                onClick = { showAttachMenu = true },
                                enabled = !isStreamingReply,
                                modifier = Modifier
                                    .size(42.dp)
                                    .minimumInteractiveComponentSize()
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag("teacher_attach_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = "Attach study file or image",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = showAttachMenu,
                                onDismissRequest = { showAttachMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("PDF or Document (.pdf, .docx, .txt)") },
                                    leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                    onClick = {
                                        showAttachMenu = false
                                        documentPicker.launch(
                                            arrayOf(
                                                "application/pdf",
                                                "text/*",
                                                "application/json",
                                                "application/msword",
                                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                            )
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Photo / Textbook Image") },
                                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                    onClick = {
                                        showAttachMenu = false
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                )
                            }
                        }

                        val micScale by animateFloatAsState(
                            targetValue = if (isVoiceListening) 1.15f else 1f,
                            animationSpec = tween(durationMillis = 160),
                            label = "micPulse",
                        )
                        IconButton(
                            onClick = {
                                if (isVoiceListening) {
                                    activeRecognizer?.stopListening()
                                    isVoiceListening = false
                                    voiceLevel = 0f
                                } else if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                                    localVoiceNotice = "Speech recognition is not available on this device."
                                } else if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {
                                    beginListening()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !isStreamingReply,
                            modifier = Modifier
                                .size(42.dp)
                                .minimumInteractiveComponentSize()
                                .pointerHoverIcon(PointerIcon.Hand)
                                .scale(micScale)
                                .testTag("teacher_voice_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = if (isVoiceListening) "Stop voice input" else "Start voice input",
                                tint = if (isVoiceListening) extended.statusError else MaterialTheme.colorScheme.primary,
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        val inputGlowElevation by animateDpAsState(
                            targetValue = if (isInputFocused) 10.dp else 0.dp,
                            animationSpec = tween(durationMillis = 180),
                            label = "inputGlowElevation",
                        )
                        val inputBorderColor by animateColorAsState(
                            targetValue = if (isInputFocused) extended.focusGlow.copy(alpha = 0.7f) else extended.hairlineBorder,
                            animationSpec = tween(durationMillis = 180),
                            label = "inputBorderColor",
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(
                                    elevation = inputGlowElevation,
                                    shape = RoundedCornerShape(20.dp),
                                    ambientColor = extended.focusGlow.copy(alpha = 0.45f),
                                    spotColor = extended.focusGlow.copy(alpha = 0.45f),
                                )
                                .clip(RoundedCornerShape(20.dp))
                                .background(extended.elevatedSurface)
                                .border(
                                    width = if (isInputFocused) 1.5.dp else 1.dp,
                                    color = inputBorderColor,
                                    shape = RoundedCornerShape(20.dp),
                                ),
                        ) {
                            TextField(
                                value = inputPrompt,
                                onValueChange = { inputPrompt = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.teacher_prompt_hint),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                ),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    disabledIndicatorColor = Color.Transparent,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isInputFocused = it.isFocused }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (
                                            keyEvent.type == KeyEventType.KeyDown &&
                                            (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) &&
                                            !keyEvent.isShiftPressed &&
                                            !keyEvent.isCtrlPressed &&
                                            !keyEvent.isAltPressed
                                        ) {
                                            submitComposerPrompt()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .testTag("teacher_input_field"),
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        val sendInteraction = remember { MutableInteractionSource() }
                        val sendPressed by sendInteraction.collectIsPressedAsState()
                        val sendScale by animateFloatAsState(
                            targetValue = if (sendPressed) 0.96f else 1f,
                            animationSpec = tween(durationMillis = 150),
                            label = "sendScale",
                        )
                        Surface(
                            color = if (canSend) MaterialTheme.colorScheme.primary else extended.elevatedSurface,
                            shape = CircleShape,
                            border = if (canSend) null else BorderStroke(1.dp, extended.hairlineBorder),
                            modifier = Modifier
                                .scale(sendScale)
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            IconButton(
                                onClick = ::submitComposerPrompt,
                                enabled = canSend,
                                interactionSource = sendInteraction,
                                modifier = Modifier
                                    .size(46.dp)
                                    .testTag("teacher_send_button"),
                            ) {
                                if (isStreamingReply) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Ask AI Teacher",
                                        tint = if (canSend) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMemorySheet) {
        TeacherMemorySheet(
            sessions = sessions,
            activeSessionId = activeSessionId,
            learningMemory = learningMemory,
            onSelectSession = onSelectSession,
            onDeleteSession = onDeleteSession,
            onNewChat = onNewChat,
            onDismiss = { showMemorySheet = false },
        )
    }
}

@Composable
private fun HeaderActionIcon(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    testTag: String,
) {
    val extended = TutorTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "headerIconScale",
    )
    Box(
        modifier = Modifier
            .width(38.dp)
            .height(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 20.dp),
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = extended.amberAccent,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ) {
                        Text(badgeCount.coerceAtMost(9).toString())
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun PressableScaleButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "pressScale",
    )
    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(testTag),
    ) {
        content()
    }
}

private fun Modifier.horizontalRightFadeEdge(
    enabled: Boolean,
    fadeWidth: Dp = 28.dp,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        if (enabled && size.width > 0f) {
            val fadePx = fadeWidth.toPx().coerceAtMost(size.width * 0.35f)
            val startRatio = ((size.width - fadePx) / size.width).coerceIn(0f, 1f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to Color.Black,
                        startRatio to Color.Black,
                        1f to Color.Transparent,
                    ),
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }

@Composable
private fun TeacherChatBubble(
    message: TeacherMessage,
    onSaveAsNote: () -> Unit,
) {
    val isTeacher = message.isFromTeacher
    val extended = TutorTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isTeacher) Arrangement.Start else Arrangement.End,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isTeacher) {
                    extended.elevatedSurface
                } else {
                    MaterialTheme.colorScheme.primary
                },
            ),
            shape = RoundedCornerShape(20.dp),
            border = if (isTeacher) BorderStroke(1.dp, extended.hairlineBorder) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = if (isTeacher) 2.dp else 1.dp),
            modifier = Modifier.widthIn(max = 600.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (isTeacher) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = extended.amberAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${message.subject} • ${message.chapter.ifBlank { "CBSE Tutor" }}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else if (message.attachmentName.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = message.attachmentName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (message.text.isBlank() && message.isStreaming) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Preparing explanation...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isTeacher) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                    )
                }

                if (isTeacher && !message.isStreaming && message.id != "welcome" && message.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onSaveAsNote,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("save_ai_message_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to Notes")
                        }
                    }
                }
            }
        }
    }
}

private fun startVoiceRecognition(
    context: Context,
    onListening: (Boolean) -> Unit,
    onRms: (Float) -> Unit,
    onPartial: (String) -> Unit,
    onFinal: (String) -> Unit,
    onFailure: (String) -> Unit,
): SpeechRecognizer? {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        onListening(false)
        onFailure("Speech recognition is not available on this device.")
        return null
    }
    val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { onListening(true) }
        override fun onBeginningOfSpeech() { onListening(true) }
        override fun onRmsChanged(rmsdB: Float) {
            // Normalize typical [-2, 10] dB RMS range into 0f..1f for equalizer animation
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            onRms(normalized)
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { onListening(false) }
        override fun onError(error: Int) {
            onListening(false)
            val msg = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the mic and try speaking clearly."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the mic to try again."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Please try again."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice recognition."
                else -> "Voice input stopped. Please try again."
            }
            onFailure(msg)
            recognizer.destroy()
        }
        override fun onResults(results: Bundle?) {
            val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) onFinal(spoken)
            onListening(false)
            recognizer.destroy()
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (partial.isNotBlank()) onPartial(partial)
        }
        override fun onEvent(eventType: Int, params: Bundle?) {}
    })
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    }
    recognizer.startListening(intent)
    return recognizer
}
