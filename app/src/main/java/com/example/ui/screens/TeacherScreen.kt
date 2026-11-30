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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CbseCatalog
import com.example.model.CbseSubject
import com.example.model.ChatAttachment
import com.example.model.ChatSession
import com.example.model.StudentLearningMemory
import com.example.model.TeacherMessage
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
        ) {
            // Top Academic Studio Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_teacher_avatar),
                            contentDescription = "AI Teacher avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Class 10 AI Teacher",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Hi ${studentName.ifBlank { "Scholar" }} • ${learningMemory.completedChapters.size} chapters done",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("teacher_notifications_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge {
                                            Text(unreadNotificationsCount.coerceAtMost(9).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Study notifications",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { showMemorySheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("teacher_memory_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Saved AI memory",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("teacher_new_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddComment,
                                contentDescription = "New chat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("teacher_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Subject Filter Chips
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(subjects) { subject ->
                            val selected = subject == selectedSubject
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSubject(subject) },
                                label = { Text(subject) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("subject_chip_$subject"),
                            )
                        }
                    }

                    if (chapters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedLeadingIconColor = if (completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                )
                            }
                        }
                    }

                    if (selectedChapter.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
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
                            TextButton(
                                onClick = { onToggleChapterCompleted(selectedChapter) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("mark_chapter_complete_button"),
                            ) {
                                Icon(
                                    imageVector = if (isCurrentChapterCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isCurrentChapterCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isCurrentChapterCompleted) "Completed" else "Mark Complete",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrentChapterCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            if (teacherError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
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

            // Quick Study Prompts
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(label) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    )
                }
            }

            // Input Composer
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    .minimumInteractiveComponentSize()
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
                                .minimumInteractiveComponentSize()
                                .scale(micScale)
                                .testTag("teacher_voice_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = if (isVoiceListening) "Stop voice input" else "Start voice input",
                                tint = if (isVoiceListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }

                        OutlinedTextField(
                            value = inputPrompt,
                            onValueChange = { inputPrompt = it },
                            placeholder = { Text(stringResource(R.string.teacher_prompt_hint)) },
                            maxLines = 4,
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_input_field"),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = if ((inputPrompt.isNotBlank() || pendingAttachment != null) && !isStreamingReply) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = CircleShape,
                        ) {
                            IconButton(
                                onClick = {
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
                                },
                                enabled = (inputPrompt.isNotBlank() || pendingAttachment != null) && !isStreamingReply,
                                modifier = Modifier
                                    .size(48.dp)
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
                                        tint = if (inputPrompt.isNotBlank() || pendingAttachment != null) {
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
private fun TeacherChatBubble(
    message: TeacherMessage,
    onSaveAsNote: () -> Unit,
) {
    val isTeacher = message.isFromTeacher
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isTeacher) Arrangement.Start else Arrangement.End,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isTeacher) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.primary
                },
            ),
            shape = RoundedCornerShape(
                topStart = if (isTeacher) 6.dp else 22.dp,
                topEnd = if (isTeacher) 22.dp else 6.dp,
                bottomStart = 22.dp,
                bottomEnd = 22.dp,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isTeacher) 1.dp else 0.dp),
            modifier = Modifier.widthIn(max = 600.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (isTeacher) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${message.subject} • ${message.chapter.ifBlank { "CBSE Tutor" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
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
