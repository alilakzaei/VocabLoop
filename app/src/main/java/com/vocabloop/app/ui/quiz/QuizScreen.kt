package com.vocabloop.app.ui.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vocabloop.app.domain.model.QuizType
import com.vocabloop.app.ui.components.BadgeChip
import com.vocabloop.app.ui.components.EmptyStateCard
import com.vocabloop.app.ui.components.LtrContainer
import com.vocabloop.app.ui.components.LtrText
import com.vocabloop.app.ui.components.PronunciationButton
import com.vocabloop.app.ui.theme.DangerRed
import com.vocabloop.app.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onBack: () -> Unit,
    onOpenImport: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("آزمون و تمرین فعال") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Mode selector chips across all 6 quiz types + Mixed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedFilterType == null,
                    onClick = { viewModel.startQuiz(null) },
                    label = { Text("ترکیبی هوشمند") }
                )
                QuizType.entries.forEach { type ->
                    FilterChip(
                        selected = state.selectedFilterType == type,
                        onClick = { viewModel.startQuiz(type) },
                        label = { Text(type.labelFa) }
                    )
                }
            }

            when {
                state.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.questions.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Download,
                            title = "واژه‌ای برای شروع آزمون وجود ندارد",
                            description = "ابتدا یک بسته واژگان JSON وارد کنید تا آزمون‌های یادآوری فعال و جمله‌سازی ساخته شوند.",
                            actionLabel = "ورود بسته واژگان JSON",
                            onAction = onOpenImport
                        )
                    }
                }

                state.isFinished -> {
                    val percent = if (state.questions.isEmpty()) 0 else (state.correctCount * 100) / state.questions.size
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Rounded.CheckCircle,
                            title = "آزمون به پایان رسید! ($percent٪)",
                            description = "شما به ${state.correctCount} سوال از ${state.questions.size} سوال پاسخ درست دادید و نتایج در تاریخچه یادگیری شما ثبت شد.",
                            actionLabel = "شروع آزمون جدید",
                            onAction = { viewModel.startQuiz(state.selectedFilterType) }
                        )
                    }
                }

                else -> {
                    val question = state.currentQuestion ?: return@Column
                    val evaluation = state.currentEvaluation
                    val progress = (state.currentIndex + 1).toFloat() / state.questions.size.toFloat()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سوال ${state.currentIndex + 1} از ${state.questions.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BadgeChip(text = question.type.labelFa)
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            strokeCap = StrokeCap.Round
                        )

                        // Question Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isPromptEnglish = question.type == QuizType.EN_TO_FA_MCQ ||
                                    question.type == QuizType.FILL_IN_BLANK ||
                                    question.type == QuizType.CHOOSE_CORRECT_SENTENCE ||
                                    question.type == QuizType.PRODUCE_SENTENCE

                                if (isPromptEnglish) {
                                    LtrText(
                                        text = question.promptPrimary,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = question.promptPrimary,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                if (!question.promptSecondary.isNullOrBlank()) {
                                    Text(
                                        text = question.promptSecondary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                if (question.type == QuizType.LISTENING_IDENTIFY || question.type == QuizType.EN_TO_FA_MCQ) {
                                    PronunciationButton(
                                        label = "شنیدن تلفظ",
                                        onClick = { viewModel.speakCurrentWord() }
                                    )
                                }
                            }
                        }

                        // Answer Area: Multiple Choice vs Active Recall Input
                        if (question.options.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                question.options.forEach { option ->
                                    val isLtrOption = question.type == QuizType.CHOOSE_CORRECT_SENTENCE
                                    OutlinedButton(
                                        onClick = { viewModel.submitAnswer(option) },
                                        enabled = evaluation == null,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        if (isLtrOption) {
                                            LtrText(
                                                text = option,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 6.dp)
                                            )
                                        } else {
                                            Text(
                                                text = option,
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Active Recall text entry (FA->EN, Fill-in-blank, Listening, Produce Sentence)
                            LtrContainer(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = state.userInputText,
                                    onValueChange = { viewModel.onInputChanged(it) },
                                    enabled = evaluation == null,
                                    label = {
                                        Text(
                                            if (question.type == QuizType.PRODUCE_SENTENCE)
                                                "Write an English sentence using '${question.vocabulary.word}'"
                                            else
                                                "Type the English word"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = if (question.type == QuizType.PRODUCE_SENTENCE) 2 else 1,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                            if (evaluation == null) {
                                Button(
                                    onClick = { viewModel.submitAnswer(state.userInputText) },
                                    enabled = state.userInputText.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("بررسی پاسخ")
                                }
                            }
                        }

                        // Corrective Feedback Card
                        if (evaluation != null) {
                            val accent = if (evaluation.isCorrect) SuccessGreen else DangerRed
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (evaluation.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = accent
                                        )
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Text(
                                            text = evaluation.feedbackFa,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = accent
                                        )
                                    }
                                    Text(
                                        text = "توضیح کاربردی: ${evaluation.explanationFa}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    HorizontalDivider()
                                    LtrText(
                                        text = evaluation.exampleEn,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = evaluation.exampleFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = { viewModel.nextQuestion() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    if (state.currentIndex + 1 >= state.questions.size) "مشاهده نتیجه نهایی"
                                    else "سوال بعدی"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
