package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CbseCatalog
import com.example.model.CbseSubject
import com.example.model.QuizQuestion
import com.example.model.TestDifficulty
import com.example.model.TestResult
import com.example.model.UiState
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.TutorTheme
import com.example.viewmodel.TestSessionState

@Composable
fun TestScreen(
    testSession: TestSessionState,
    testResultsState: UiState<List<TestResult>>,
    onStartQuiz: (subject: String, topic: String, difficulty: String, questionCount: Int) -> Unit,
    onSelectAnswer: (questionIndex: Int, optionIndex: Int) -> Unit,
    onGoToQuestion: (index: Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onResetToSetup: () -> Unit,
    onDeleteResult: (String) -> Unit,
) {
    if (testSession is TestSessionState.InProgress || testSession is TestSessionState.Submitted || testSession is TestSessionState.Error) {
        BackHandler { onResetToSetup() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (testSession) {
            is TestSessionState.Setup -> {
                TestSetupAndHistoryView(
                    testResultsState = testResultsState,
                    onStartQuiz = onStartQuiz,
                    onDeleteResult = onDeleteResult,
                )
            }
            is TestSessionState.Generating -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Preparing your CBSE ${testSession.subject} Test",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Crafting NCERT-aligned questions on ${testSession.topic}...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            is TestSessionState.Error -> {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Could Not Start Test",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = testSession.message,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(onClick = onResetToSetup, modifier = Modifier.height(48.dp)) {
                        Text("Back to Test Setup")
                    }
                }
            }
            is TestSessionState.InProgress -> {
                ActiveQuizView(
                    state = testSession,
                    onSelectAnswer = onSelectAnswer,
                    onGoToQuestion = onGoToQuestion,
                    onSubmitQuiz = onSubmitQuiz,
                    onExit = onResetToSetup,
                )
            }
            is TestSessionState.Submitted -> {
                QuizScoreReviewView(
                    state = testSession,
                    onTakeAnother = onResetToSetup,
                )
            }
        }
    }
}

@Composable
private fun TestSetupAndHistoryView(
    testResultsState: UiState<List<TestResult>>,
    onStartQuiz: (subject: String, topic: String, difficulty: String, questionCount: Int) -> Unit,
    onDeleteResult: (String) -> Unit,
) {
    val subjects = remember {
        listOf(
            CbseSubject.SCIENCE.label,
            CbseSubject.MATHEMATICS.label,
            CbseSubject.SOCIAL_SCIENCE.label,
            CbseSubject.ENGLISH.label,
        )
    }
    var selectedSubject by remember { mutableStateOf(CbseSubject.SCIENCE.label) }
    val chapters = CbseCatalog.chaptersBySubject[selectedSubject].orEmpty()
    var customTopic by remember(selectedSubject) {
        mutableStateOf(chapters.firstOrNull().orEmpty())
    }
    var selectedDifficulty by remember { mutableStateOf(TestDifficulty.BOARD_STANDARD.label) }
    var questionCount by remember { mutableIntStateOf(5) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 820.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Practice Test & Score Center",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Test your Class 10 CBSE concepts, formulas, and equations with instant scoring.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "1. Select Subject",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subjects) { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = { Text(subj) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "2. Choose Chapter or Topic",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customTopic,
                        onValueChange = { customTopic = it },
                        placeholder = { Text("Enter chapter or topic") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_topic_input"),
                    )
                    if (chapters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(chapters) { ch ->
                                FilterChip(
                                    selected = customTopic == ch,
                                    onClick = { customTopic = ch },
                                    label = { Text(ch) },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "3. Difficulty & Length",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TestDifficulty.entries) { diff ->
                            FilterChip(
                                selected = selectedDifficulty == diff.label,
                                onClick = { selectedDifficulty = diff.label },
                                label = { Text(diff.label) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(5, 10).forEach { count ->
                            FilterChip(
                                selected = questionCount == count,
                                onClick = { questionCount = count },
                                label = { Text("$count Questions") },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onStartQuiz(selectedSubject, customTopic, selectedDifficulty, questionCount)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_test_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.test_start_action),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Recent Score History",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        when (testResultsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = testResultsState.message,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            is UiState.Success -> {
                val results = testResultsState.data
                if (results.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = "Complete your first practice test above to track your CBSE Class 10 scores here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    val avgPercent = (results.sumOf { it.percentage } / results.size.coerceAtLeast(1)).toInt()
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Overall Average",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                        Text(
                                            text = "${results.size} tests completed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                                        )
                                    }
                                }
                                Text(
                                    text = "$avgPercent%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }

                    items(results, key = { it.id }) { res ->
                        ScoreHistoryCard(
                            result = res,
                            onDelete = { onDeleteResult(res.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreHistoryCard(
    result: TestResult,
    onDelete: () -> Unit,
) {
    val extended = TutorTheme.colors
    val highScore = result.percentage >= 75
    val badgeBg = if (highScore) extended.statusSuccess.copy(alpha = if (extended.isDark) 0.18f else 0.12f) else extended.amberSoftBg
    val badgeFg = if (highScore) extended.statusSuccess else extended.amberAccent
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, extended.hairlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = badgeBg,
                shape = CircleShape,
                border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.28f)),
                modifier = Modifier.size(50.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${result.percentage}%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.topic,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${result.subject} • ${result.difficulty} • ${result.score}/${result.totalQuestions} correct",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete test score",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ActiveQuizView(
    state: TestSessionState.InProgress,
    onSelectAnswer: (Int, Int) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onExit: () -> Unit,
) {
    val questions = state.quiz.questions
    val current = questions[state.currentQuestionIndex]
    val answeredCount = state.selectedAnswers.size

    Column(
        modifier = Modifier
            .widthIn(max = 780.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.quiz.subject} • ${state.quiz.difficulty}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = state.quiz.topic,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            OutlinedButton(onClick = onExit) {
                Text("Quit")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (state.currentQuestionIndex + 1).toFloat() / questions.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Question ${state.currentQuestionIndex + 1} of ${questions.size} • $answeredCount answered",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = current.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(16.dp))

                val chosenIndex = state.selectedAnswers[current.index]
                current.options.forEachIndexed { idx, optionText ->
                    val isSelected = chosenIndex == idx
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable { onSelectAnswer(current.index, idx) }
                            .testTag("quiz_option_$idx"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                shape = CircleShape,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ('A' + idx).toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { onGoToQuestion(state.currentQuestionIndex - 1) },
                enabled = state.currentQuestionIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Text("Previous")
            }

            if (state.currentQuestionIndex < questions.lastIndex) {
                Button(
                    onClick = { onGoToQuestion(state.currentQuestionIndex + 1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("next_question_button"),
                ) {
                    Text("Next")
                }
            } else {
                Button(
                    onClick = onSubmitQuiz,
                    enabled = answeredCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("submit_test_button"),
                ) {
                    Text("Submit Test")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizScoreReviewView(
    state: TestSessionState.Submitted,
    onTakeAnother: () -> Unit,
) {
    val extended = TutorTheme.colors
    val total = state.quiz.questions.size
    val remark = when {
        state.percentage >= 90 -> "Outstanding! Board Distinction Ready!"
        state.percentage >= 75 -> "Great Job! Solid NCERT Concept Mastery."
        state.percentage >= 50 -> "Good Effort! Review the cards below."
        else -> "Keep Practicing! Ask the AI Teacher to revise basics."
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 980.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                border = BorderStroke(1.dp, extended.hairlineBorder),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${state.score} / $total",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${state.percentage}% Score • ${state.quiz.subject}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = remark,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onTakeAnother,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("take_another_test_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Take Another Test")
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Answer Key & Explanations",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Tap Details on any question to expand the full explanation",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 680.dp
                val cardWidth = if (twoColumns) (maxWidth - 14.dp) / 2f else maxWidth
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    state.quiz.questions.forEach { q ->
                        val selected = state.selectedAnswers[q.index]
                        QuizReviewCard(
                            question = q,
                            selectedOptionIndex = selected,
                            modifier = Modifier.width(cardWidth),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizReviewCard(
    question: QuizQuestion,
    selectedOptionIndex: Int?,
    modifier: Modifier = Modifier,
) {
    val extended = TutorTheme.colors
    val isCorrect = selectedOptionIndex == question.correctOptionIndex
    val statusColor = if (isCorrect) extended.statusSuccess else extended.statusError
    val surfaceBase = if (extended.isDark) extended.elevatedSurface else MaterialTheme.colorScheme.surface
    val gradientStart = statusColor.copy(alpha = if (extended.isDark) 0.11f else 0.08f)
    val cardShape = RoundedCornerShape(18.dp)

    var isExpanded by remember(question.index) { mutableStateOf(false) }

    val cardInteraction = remember { MutableInteractionSource() }
    val cardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (cardPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "reviewCardScale_${question.index}",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "chevronRotate_${question.index}",
    )

    val selectedText = if (selectedOptionIndex != null && selectedOptionIndex in question.options.indices) {
        formatChemistryText(question.options[selectedOptionIndex])
    } else {
        "Not answered"
    }
    val correctText = formatChemistryText(question.options.getOrElse(question.correctOptionIndex) { "" })
    val formattedQuestion = remember(question.question) { formatChemistryText(question.question) }
    val formattedExplanation = remember(question.explanation) { formatChemistryText(question.explanation) }
    val formattedFormula = remember(question.formulaUsed) { formatChemistryText(question.formulaUsed) }
    val hasFormula = question.formulaUsed.isNotBlank() && !question.formulaUsed.equals("Concept", ignoreCase = true)

    Box(
        modifier = modifier
            .scale(cardScale)
            .shadow(
                elevation = if (extended.isDark) 10.dp else 4.dp,
                shape = cardShape,
                ambientColor = statusColor.copy(alpha = if (extended.isDark) 0.28f else 0.16f),
                spotColor = statusColor.copy(alpha = if (extended.isDark) 0.24f else 0.14f),
            )
            .clip(cardShape)
            .background(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to gradientStart,
                        0.62f to surfaceBase,
                        1f to surfaceBase,
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = statusColor.copy(alpha = 0.35f),
                shape = cardShape,
            )
            .drawBehind {
                drawRect(
                    color = statusColor,
                    topLeft = Offset.Zero,
                    size = Size(width = 4.dp.toPx(), height = size.height),
                )
            }
            .clickable(
                interactionSource = cardInteraction,
                indication = ripple(bounded = true, color = statusColor),
                onClick = { isExpanded = !isExpanded },
            )
            .animateContentSize(animationSpec = tween(durationMillis = 180))
            .testTag("result_square_${question.index}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Status Row: Solid Tinted Status Pill + Tappable Details Ghost Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = statusColor.copy(alpha = if (extended.isDark) 0.20f else 0.13f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.32f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = if (isCorrect) "Correct" else "Incorrect",
                            tint = statusColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Q${question.index + 1} • ${if (isCorrect) "Correct" else "Incorrect"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                        )
                    }
                }

                // Tappable Ghost Details Button with Animated Chevron
                val detailsInteraction = remember { MutableInteractionSource() }
                val detailsPressed by detailsInteraction.collectIsPressedAsState()
                val detailsScale by animateFloatAsState(
                    targetValue = if (detailsPressed) 0.96f else 1f,
                    animationSpec = tween(durationMillis = 150),
                    label = "detailsBtnScale_${question.index}",
                )
                Surface(
                    color = if (isExpanded) {
                        statusColor.copy(alpha = if (extended.isDark) 0.14f else 0.10f)
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isExpanded) statusColor.copy(alpha = 0.25f) else extended.hairlineBorder,
                    ),
                    modifier = Modifier
                        .scale(detailsScale)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = detailsInteraction,
                            indication = ripple(bounded = true),
                            role = Role.Button,
                            onClick = { isExpanded = !isExpanded },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isExpanded) "Hide" else "Details",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isExpanded) statusColor else MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse details" else "Expand details",
                            tint = if (isExpanded) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(chevronRotation),
                        )
                    }
                }
            }

            // Question Text (full when expanded, clean 3-line summary when collapsed)
            Text(
                text = formattedQuestion,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                overflow = if (isExpanded) TextOverflow.Clip else TextOverflow.Ellipsis,
            )

            // Slim Answer Chips with Colored Dot & Small Label
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReviewAnswerChip(
                    label = "Your answer",
                    value = selectedText,
                    accentColor = statusColor,
                    strikethroughValue = !isCorrect && selectedOptionIndex != null,
                )
                if (!isCorrect) {
                    ReviewAnswerChip(
                        label = "Correct answer",
                        value = correctText,
                        accentColor = extended.statusSuccess,
                        strikethroughValue = false,
                    )
                }
            }

            // Chemistry / Formula Box (clean font, proper subscripts, no ugly ellipsis cutoff, expand/collapse)
            if (hasFormula) {
                val isLongFormula = formattedFormula.length > 68
                val formulaParts = remember(formattedFormula) {
                    val colonIdx = formattedFormula.indexOf(':')
                    if (colonIdx in 1..28) {
                        formattedFormula.substring(0, colonIdx).trim() to formattedFormula.substring(colonIdx + 1).trim()
                    } else {
                        "Key Formula / Reaction" to formattedFormula
                    }
                }
                var showFormulaBody by remember(question.index) { mutableStateOf(true) }

                Surface(
                    color = if (extended.isDark) {
                        MaterialTheme.colorScheme.background.copy(alpha = 0.68f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extended.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = tween(durationMillis = 160))
                        .then(
                            if (isLongFormula || !showFormulaBody) {
                                Modifier.clickable { showFormulaBody = !showFormulaBody }
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = extended.amberAccent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formulaParts.first,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extended.amberAccent,
                                )
                            }
                            if (isLongFormula || !showFormulaBody) {
                                Text(
                                    text = if (showFormulaBody) "Collapse" else "Expand",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showFormulaBody || isExpanded,
                            enter = fadeIn(tween(150)) + expandVertically(tween(150)),
                            exit = fadeOut(tween(130)) + shrinkVertically(tween(130)),
                        ) {
                            Text(
                                text = formulaParts.second,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Smooth Expandable Explanation Section
            HorizontalDivider(
                thickness = 1.dp,
                color = extended.hairlineBorder,
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Explanation",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = formattedExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (!isExpanded) {
                Text(
                    text = formattedExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ReviewAnswerChip(
    label: String,
    value: String,
    accentColor: Color,
    strikethroughValue: Boolean,
) {
    val extended = TutorTheme.colors
    Surface(
        color = accentColor.copy(alpha = if (extended.isDark) 0.11f else 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$label:",
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                textDecoration = if (strikethroughValue) TextDecoration.LineThrough else TextDecoration.None,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Formats ASCII chemical formulas and reaction arrows into clean Unicode subscripts and arrows,
 * while preserving leading stoichiometric coefficients (e.g., 2H2O -> 2H₂O, CaCO3 -> CaCO₃).
 */
private fun formatChemistryText(raw: String): String {
    if (raw.isBlank()) return raw
    val withArrows = raw
        .replace("<->", "⇌")
        .replace("-->", "→")
        .replace("->", "→")
    val subscriptDigits = mapOf(
        '0' to '₀',
        '1' to '₁',
        '2' to '₂',
        '3' to '₃',
        '4' to '₄',
        '5' to '₅',
        '6' to '₆',
        '7' to '₇',
        '8' to '₈',
        '9' to '₉',
    )
    val sb = StringBuilder(withArrows.length)
    for (i in withArrows.indices) {
        val ch = withArrows[i]
        val prev = if (i > 0) withArrows[i - 1] else '\u0000'
        val isSubscriptCandidate = ch in '0'..'9' && (prev.isLetter() || prev == ')' || prev == ']' || (prev in '₀'..'₉'))
        sb.append(if (isSubscriptCandidate) subscriptDigits[ch] ?: ch else ch)
    }
    return sb.toString()
}
