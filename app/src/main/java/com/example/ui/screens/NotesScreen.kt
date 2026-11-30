package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CbseSubject
import com.example.model.StudyNote
import com.example.model.UiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun NotesScreen(
    notesState: UiState<List<StudyNote>>,
    isSavingNote: Boolean,
    isEnhancingNote: Boolean,
    onSaveNote: (
        existingNoteId: String?,
        title: String,
        subject: String,
        chapter: String,
        formula: String,
        content: String,
        aiGenerated: Boolean,
        onComplete: () -> Unit,
    ) -> Unit,
    onDeleteNote: (String) -> Unit,
    onEnhanceNote: (
        subject: String,
        chapter: String,
        title: String,
        formula: String,
        content: String,
        onResult: (String, String, String) -> Unit,
    ) -> Unit,
) {
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var subjectFilter by remember { mutableStateOf("All") }

    if (isCreatingNew || editingNote != null) {
        BackHandler {
            isCreatingNew = false
            editingNote = null
        }
        NoteEditorScreen(
            initialNote = editingNote,
            isSaving = isSavingNote,
            isEnhancing = isEnhancingNote,
            onBack = {
                isCreatingNew = false
                editingNote = null
            },
            onSave = { title, subject, chapter, formula, content, aiGen ->
                onSaveNote(
                    editingNote?.id,
                    title,
                    subject,
                    chapter,
                    formula,
                    content,
                    aiGen,
                ) {
                    isCreatingNew = false
                    editingNote = null
                }
            },
            onEnhance = onEnhanceNote,
        )
        return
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
            Column(modifier = Modifier.padding(fromHeaderPadding())) {
                Text(
                    text = "My Study Notes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your personal Class 10 CBSE revision notebook synced across devices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search notes, chapters, or formulas...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_search_field"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf("All") + CbseSubject.entries.map { it.label }
                    items(tabs) { tab ->
                        FilterChip(
                            selected = subjectFilter == tab,
                            onClick = { subjectFilter = tab },
                            label = { Text(tab) },
                        )
                    }
                }
            }

            when (notesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = notesState.message,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                is UiState.Success -> {
                    val notes = remember(notesState.data, subjectFilter, searchQuery) {
                        notesState.data.filter { note ->
                            val matchesSubject = subjectFilter == "All" || note.subject == subjectFilter
                            val q = searchQuery.trim()
                            val matchesQuery = q.isEmpty() ||
                                note.title.contains(q, ignoreCase = true) ||
                                note.chapter.contains(q, ignoreCase = true) ||
                                note.formula.contains(q, ignoreCase = true) ||
                                note.content.contains(q, ignoreCase = true)
                            matchesSubject && matchesQuery
                        }
                    }

                    if (notes.isEmpty()) {
                        EmptyNotesPlaceholder(
                            hasAnyNotes = notesState.data.isNotEmpty(),
                            onCreateClick = { isCreatingNew = true },
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(notes, key = { it.id }) { note ->
                                StudyNoteCard(
                                    note = note,
                                    onClick = { editingNote = note },
                                    onDelete = { onDeleteNote(note.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { isCreatingNew = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("New Note") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_note_fab"),
        )
    }
}

private fun fromHeaderPadding() = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)

@Composable
private fun EmptyNotesPlaceholder(
    hasAnyNotes: Boolean,
    onCreateClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_notes),
            contentDescription = "Empty study notebook illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(210.dp)
                .height(155.dp)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasAnyNotes) "No matching notes found" else stringResource(R.string.notes_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasAnyNotes) "Try clearing your search or subject filter." else stringResource(R.string.notes_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!hasAnyNotes) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onCreateClick,
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Write First Note")
            }
        }
    }
}

@Composable
private fun StudyNoteCard(
    note: StudyNote,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("note_card_${note.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = note.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (note.aiGenerated) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "AI Assisted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_note_${note.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (note.chapter.isNotBlank()) {
                Text(
                    text = note.chapter,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (note.formula.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = note.formula,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorScreen(
    initialNote: StudyNote?,
    isSaving: Boolean,
    isEnhancing: Boolean,
    onBack: () -> Unit,
    onSave: (title: String, subject: String, chapter: String, formula: String, content: String, aiGenerated: Boolean) -> Unit,
    onEnhance: (subject: String, chapter: String, title: String, formula: String, content: String, onResult: (String, String, String) -> Unit) -> Unit,
) {
    var title by remember(initialNote) { mutableStateOf(initialNote?.title.orEmpty()) }
    var subject by remember(initialNote) { mutableStateOf(initialNote?.subject ?: CbseSubject.SCIENCE.label) }
    var chapter by remember(initialNote) { mutableStateOf(initialNote?.chapter.orEmpty()) }
    var formula by remember(initialNote) { mutableStateOf(initialNote?.formula.orEmpty()) }
    var content by remember(initialNote) { mutableStateOf(initialNote?.content.orEmpty()) }
    var aiAssisted by remember(initialNote) { mutableStateOf(initialNote?.aiGenerated ?: false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = { Text(if (initialNote == null) "Create Study Note" else "Edit Study Note") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to notes")
                }
            },
            actions = {
                Button(
                    onClick = { onSave(title, subject, chapter, formula, content, aiAssisted) },
                    enabled = title.isNotBlank() && content.isNotBlank() && !isSaving,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("save_note_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Save")
                    }
                }
            },
        )

        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CbseSubject.entries) { item ->
                    FilterChip(
                        selected = subject == item.label,
                        onClick = { subject = item.label },
                        label = { Text(item.label) },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Note Title") },
                placeholder = { Text("e.g. Ohm's Law & Circuit Rules") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input"),
            )

            OutlinedTextField(
                value = chapter,
                onValueChange = { chapter = it },
                label = { Text("Chapter / Topic (Optional)") },
                placeholder = { Text("e.g. Electricity") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = formula,
                onValueChange = { formula = it },
                label = { Text("Key Formula / Balanced Equation (Optional)") },
                placeholder = { Text("e.g. V = I * R") },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_formula_input"),
            )

            FilledTonalButton(
                onClick = {
                    onEnhance(subject, chapter, title, formula, content) { newTitle, newFormula, newBody ->
                        title = newTitle
                        formula = newFormula
                        content = newBody
                        aiAssisted = true
                    }
                },
                enabled = !isEnhancing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_enhance_note_button"),
            ) {
                if (isEnhancing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Teacher is structuring your notes...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Polish & Add Formulas with AI Teacher")
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Study Notes & Key Points") },
                placeholder = { Text("Write concepts, definitions, derivations, or board exam reminders...") },
                minLines = 8,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_content_input"),
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
