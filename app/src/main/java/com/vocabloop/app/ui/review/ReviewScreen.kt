package com.vocabloop.app.ui.review

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vocabloop.app.domain.model.ReviewRating
import com.vocabloop.app.domain.model.StudyDirection
import com.vocabloop.app.ui.components.BadgeChip
import com.vocabloop.app.ui.components.EmptyStateCard
import com.vocabloop.app.ui.components.LtrText
import com.vocabloop.app.ui.components.PronunciationButton
import com.vocabloop.app.ui.theme.DangerRed
import com.vocabloop.app.ui.theme.EasyBlue
import com.vocabloop.app.ui.theme.SuccessGreen
import com.vocabloop.app.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    viewModel: ReviewViewModel,
    onBack: () -> Unit,
    onGoToLearn: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مرور هوشمند (FSRS)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                }
            }

            state.queue.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.DoneAll,
                        title = "همه مرورهای سررسید انجام شده‌اند!",
                        description = "در حال حاضر کارتی در صف مرور هوشمند نیست. می‌توانید واژه‌های جدید یاد بگیرید یا آزمون تمرین بدهید.",
                        actionLabel = "یادگیری واژه‌های جدید",
                        onAction = onGoToLearn
                    )
                }
            }

            state.isSessionFinished -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = "جلسه مرور با موفقیت تمام شد!",
                        description = "تعداد ${state.completedCount} مرور ثبت شد و زمان مرور بعدی هر کارت بر اساس پایداری حافظه (FSRS-4.5) به‌روزرسانی گردید.",
                        actionLabel = "بازگشت به خانه",
                        onAction = onBack
                    )
                }
            }

            else -> {
                val card = state.currentCard ?: return@Scaffold
                val vocab = card.vocabulary
                val progress = (state.currentIndex + 1).toFloat() / state.queue.size.toFloat()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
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
                            text = "کارت ${state.currentIndex + 1} از ${state.queue.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BadgeChip(text = card.direction.labelFa)
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        strokeCap = StrokeCap.Round
                    )

                    // Review Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Front prompt varies by independent study direction
                            when (card.direction) {
                                StudyDirection.EN_TO_FA -> {
                                    Text(
                                        text = "معنی فارسی این واژه چیست؟",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LtrText(
                                        text = vocab.word,
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                    LtrText(
                                        text = "${vocab.partOfSpeech} • ${vocab.ipa}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    PronunciationButton(onClick = { viewModel.speakCurrentWord() })
                                }

                                StudyDirection.FA_TO_EN -> {
                                    Text(
                                        text = "معادل انگلیسی این معنی را به یاد بیاورید:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = vocab.meaningFa,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "نقش دستوری: ${vocab.partOfSpeech}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                StudyDirection.CLOZE -> {
                                    Text(
                                        text = "جای خالی جمله زیر را در ذهن تکمیل کنید:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LtrText(
                                        text = vocab.clozeEn,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = vocab.exampleFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                StudyDirection.LISTENING -> {
                                    Text(
                                        text = "به تلفظ گوش دهید و واژه و معنی آن را به یاد بیاورید:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    PronunciationButton(
                                        label = "پخش دوباره تلفظ",
                                        onClick = { viewModel.speakCurrentWord() }
                                    )
                                }
                            }

                            // Back answer
                            AnimatedVisibility(visible = state.isAnswerRevealed) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    LtrText(
                                        text = "${vocab.word}  ${vocab.ipa}",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${vocab.meaningFa} (${vocab.pronunciationFa})",
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                    LtrText(
                                        text = vocab.exampleEn,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = vocab.exampleFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = vocab.usageNoteFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (card.direction != StudyDirection.EN_TO_FA) {
                                        PronunciationButton(
                                            label = "شنیدن تلفظ واژه",
                                            onClick = { viewModel.speakCurrentWord() }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Reveal button or 4 FSRS rating buttons
                    if (!state.isAnswerRevealed) {
                        Button(
                            onClick = { viewModel.revealAnswer() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("نمایش پاسخ")
                        }
                    } else {
                        Text(
                            text = "چقدر خوب به یاد آوردید؟",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FsrsRatingButton(
                                rating = ReviewRating.AGAIN,
                                intervalLabel = state.intervalPreviews[ReviewRating.AGAIN].orEmpty(),
                                color = DangerRed,
                                onClick = { viewModel.submitRating(ReviewRating.AGAIN) },
                                modifier = Modifier.weight(1f)
                            )
                            FsrsRatingButton(
                                rating = ReviewRating.HARD,
                                intervalLabel = state.intervalPreviews[ReviewRating.HARD].orEmpty(),
                                color = WarningAmber,
                                onClick = { viewModel.submitRating(ReviewRating.HARD) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FsrsRatingButton(
                                rating = ReviewRating.GOOD,
                                intervalLabel = state.intervalPreviews[ReviewRating.GOOD].orEmpty(),
                                color = SuccessGreen,
                                onClick = { viewModel.submitRating(ReviewRating.GOOD) },
                                modifier = Modifier.weight(1f)
                            )
                            FsrsRatingButton(
                                rating = ReviewRating.EASY,
                                intervalLabel = state.intervalPreviews[ReviewRating.EASY].orEmpty(),
                                color = EasyBlue,
                                onClick = { viewModel.submitRating(ReviewRating.EASY) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FsrsRatingButton(
    rating: ReviewRating,
    intervalLabel: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color.copy(alpha = 0.14f),
            contentColor = color
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = rating.labelFa,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            if (intervalLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = intervalLabel,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
