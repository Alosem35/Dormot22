package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.QuizScore
import com.example.data.QuizSessionMode
import com.example.data.QuizSessionState
import com.example.data.TocTopic
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAccent

@Composable
fun QuizSimulatorTab(
    topics: List<TocTopic>,
    quizScores: Map<String, QuizScore>,
    missedCount: Int,
    totalMcqCount: Int,
    timedEnabled: Boolean,
    instantFeedback: Boolean,
    activeSession: QuizSessionState?,
    onToggleTimed: (Boolean) -> Unit,
    onToggleInstantFeedback: (Boolean) -> Unit,
    onStartQuiz: (QuizSessionMode, String?) -> Unit,
    onSelectAnswer: (String, String) -> Unit,
    onStepQuestion: (Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onRetryMissed: () -> Unit,
    onExitQuiz: () -> Unit,
    onJumpToNotes: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeSession != null) {
        ActiveQuizRunnerView(
            session = activeSession,
            topics = topics,
            onSelectAnswer = onSelectAnswer,
            onStepQuestion = onStepQuestion,
            onSubmit = onSubmitQuiz,
            onRetryMissed = onRetryMissed,
            onExit = onExitQuiz,
            onJumpToNotes = { secId ->
                onExitQuiz()
                onJumpToNotes(secId)
            },
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            LuxuryGradientHeader(
                eyebrow = "Clinical Exam Suite",
                title = stringResource(R.string.quizzes_title),
                subtitle = "$totalMcqCount clinical MCQs • 100% offline exam practice"
            )
        }

        // Practice Modes
        item(key = "modes") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuizModeLaunchCard(
                    title = stringResource(R.string.quiz_quick_drill),
                    subtitle = stringResource(R.string.quiz_quick_drill_desc),
                    badge = "10 Qs",
                    icon = Icons.Filled.Bolt,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onStartQuiz(QuizSessionMode.QUICK_DRILL, null) },
                    modifier = Modifier.testTag("start_quick_drill_card")
                )

                QuizModeLaunchCard(
                    title = stringResource(R.string.quiz_full_mock, totalMcqCount),
                    subtitle = stringResource(R.string.quiz_full_mock_desc),
                    badge = "$totalMcqCount Qs",
                    icon = Icons.Filled.Quiz,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = { onStartQuiz(QuizSessionMode.FULL_MOCK, null) },
                    modifier = Modifier.testTag("start_full_mock_card")
                )

                QuizModeLaunchCard(
                    title = stringResource(R.string.quiz_mistake_bank),
                    subtitle = if (missedCount > 0) {
                        "Targeted review of your $missedCount previously missed questions"
                    } else {
                        stringResource(R.string.quiz_mistake_bank_empty)
                    },
                    badge = if (missedCount > 0) "$missedCount due" else "Clean",
                    icon = if (missedCount > 0) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                    accentColor = if (missedCount > 0) RoseAccent else EmeraldAccent,
                    enabled = missedCount > 0,
                    onClick = { onStartQuiz(QuizSessionMode.MISTAKE_BANK, null) },
                    modifier = Modifier.testTag("start_mistake_bank_card")
                )
            }
        }

        // Exam Settings
        item(key = "settings") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.quiz_timed_mode),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = timedEnabled,
                            onCheckedChange = onToggleTimed,
                            modifier = Modifier.testTag("quiz_timed_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.quiz_instant_feedback),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = instantFeedback,
                            onCheckedChange = onToggleInstantFeedback,
                            modifier = Modifier.testTag("quiz_instant_switch")
                        )
                    }
                }
            }
        }

        // By Topic Section
        item(key = "topics_header") {
            Text(
                text = stringResource(R.string.quiz_by_topic_header).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 18.dp, top = 4.dp)
            )
        }

        items(topics, key = { it.id }) { topic ->
            val best = quizScores[topic.id]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onStartQuiz(QuizSessionMode.TOPIC, topic.id) }
                    .testTag("start_topic_quiz_${topic.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topic.shortTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (best != null) {
                                "${topic.mcqCount} MCQs • Best ${best.correct}/${best.total} (${best.percentage}%)"
                            } else {
                                "${topic.mcqCount} MCQs • ${stringResource(R.string.quiz_not_attempted)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { onStartQuiz(QuizSessionMode.TOPIC, topic.id) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(if (best != null) R.string.quiz_retake_action else R.string.quiz_jump_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizModeLaunchCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) accentColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = accentColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveQuizRunnerView(
    session: QuizSessionState,
    topics: List<TocTopic>,
    onSelectAnswer: (String, String) -> Unit,
    onStepQuestion: (Int) -> Unit,
    onSubmit: () -> Unit,
    onRetryMissed: () -> Unit,
    onExit: () -> Unit,
    onJumpToNotes: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val topicMap = remember(topics) { topics.associate { it.id to it.shortTitle } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Runner Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("exit_quiz_runner_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Exit Exam"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (session.isSubmitted) {
                        "Final Score: ${session.correctCount} / ${session.questions.size}"
                    } else {
                        "Question ${session.currentIndex + 1} of ${session.questions.size} • ${session.answeredCount} answered"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (session.isTimed && !session.isSubmitted) {
                val mins = session.remainingSeconds / 60
                val secs = session.remainingSeconds % 60
                Surface(
                    color = if (session.remainingSeconds <= 60) RoseAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (session.remainingSeconds <= 60) RoseAccent else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        val progress = if (session.questions.isNotEmpty()) {
            (session.answeredCount.toFloat() / session.questions.size).coerceIn(0f, 1f)
        } else 1f
        LinearProgressIndicator(
            progress = { if (session.isSubmitted) 1f else progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            strokeCap = StrokeCap.Round
        )

        if (session.isSubmitted) {
            // Summary & Review List
            val total = session.questions.size
            val correct = session.correctCount
            val pct = if (total > 0) ((correct * 100f) / total).toInt() else 0
            val missedCount = total - correct

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "summary_hero") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, if (pct >= 80) EmeraldAccent else AmberAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (pct >= 80) EmeraldAccent else AmberAccent
                            )
                            Text(
                                text = "$correct of $total correct • $missedCount added to Mistake Bank",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onExit,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.quiz_finish_review),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (missedCount > 0) {
                                    Button(
                                        onClick = onRetryMissed,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${stringResource(R.string.quiz_retry_missed)} ($missedCount)",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(session.questions, key = { it.id }) { q ->
                    val picked = session.selectedAnswers[q.id]
                    val isRight = picked == q.correctAnswer
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isRight) EmeraldAccent.copy(alpha = 0.5f) else RoseAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = topicMap[q.topicId] ?: q.topicId.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (isRight) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                    contentDescription = null,
                                    tint = if (isRight) EmeraldAccent else RoseAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = q.question,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isRight && picked != null) {
                                Text(
                                    text = "Your answer: $picked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoseAccent
                                )
                            }
                            Text(
                                text = "Correct: ${q.correctAnswer}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldAccent
                            )
                            FilledTonalButton(
                                onClick = { onJumpToNotes(q.sectionId) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Review in Notes", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        } else {
            val question = session.currentQuestion ?: return
            val selected = session.selectedAnswers[question.id]
            val revealNow = session.instantFeedback && selected != null

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = topicMap[question.topicId] ?: question.topicId.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = question.question,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                question.options.forEachIndexed { idx, opt ->
                    val isSelected = selected == opt
                    val isCorrectOpt = opt == question.correctAnswer
                    val borderColor = when {
                        revealNow && isCorrectOpt -> EmeraldAccent
                        revealNow && isSelected && !isCorrectOpt -> RoseAccent
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    val bgColor = when {
                        revealNow && isCorrectOpt -> EmeraldAccent.copy(alpha = 0.14f)
                        revealNow && isSelected && !isCorrectOpt -> RoseAccent.copy(alpha = 0.14f)
                        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.surface
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        border = BorderStroke(if (isSelected || (revealNow && isCorrectOpt)) 2.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAnswer(question.id, opt) }
                            .testTag("mcq_option_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val letter = ('A' + idx).toString()
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (revealNow && isCorrectOpt) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Correct", tint = EmeraldAccent, modifier = Modifier.size(20.dp))
                            } else if (revealNow && isSelected) {
                                Icon(Icons.Filled.Cancel, contentDescription = "Incorrect", tint = RoseAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Bottom Stepper & Submit Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onStepQuestion(-1) },
                        enabled = session.currentIndex > 0
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.nav_prev_section),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    val isLast = session.currentIndex >= session.questions.lastIndex
                    if (isLast) {
                        Button(
                            onClick = onSubmit,
                            modifier = Modifier.testTag("submit_exam_button")
                        ) {
                            Text(
                                text = stringResource(R.string.quiz_submit_exam),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Button(
                            onClick = { onStepQuestion(1) },
                            modifier = Modifier.testTag("next_question_button")
                        ) {
                            Text(
                                text = stringResource(R.string.nav_next_section),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
