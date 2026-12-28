package com.vocabloop.app.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vocabloop.app.domain.model.StudyDirection
import com.vocabloop.app.domain.model.VocabularyWord
import com.vocabloop.app.ui.components.BadgeChip
import com.vocabloop.app.ui.components.EmptyStateCard
import com.vocabloop.app.ui.components.LtrText
import com.vocabloop.app.ui.components.PronunciationButton
import com.vocabloop.app.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenImport: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "کتابخانه واژگان",
                style = MaterialTheme.typography.headlineMedium
            )
            IconButton(onClick = onOpenImport) {
                Icon(Icons.Rounded.Download, contentDescription = "ورود بسته JSON")
            }
        }

        // Bilingual search field
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { viewModel.onSearchChanged(it) },
            placeholder = { Text("جست‌وجوی واژه انگلیسی یا معنی فارسی...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchChanged("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        // Main filter tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryTabFilter.entries.forEach { tab ->
                FilterChip(
                    selected = state.activeFilter == tab,
                    onClick = { viewModel.onFilterSelected(tab) },
                    label = { Text(tab.labelFa) }
                )
            }
        }

        // Secondary filters: CEFR Levels & Topic Tags
        if (state.activeFilter != LibraryTabFilter.PACKS && (state.allLevels.isNotEmpty() || state.allTags.isNotEmpty() || state.selectedPackId != null)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.selectedPackId != null) {
                    FilterChip(
                        selected = true,
                        onClick = { viewModel.clearPackFilter() },
                        label = { Text("حذف فیلتر بسته ×") }
                    )
                }
                state.allLevels.forEach { level ->
                    FilterChip(
                        selected = state.selectedLevel == level,
                        onClick = { viewModel.onLevelSelected(level) },
                        label = { Text("سطح $level") }
                    )
                }
                state.allTags.forEach { tag ->
                    FilterChip(
                        selected = state.selectedTag == tag,
                        onClick = { viewModel.onTagSelected(tag) },
                        label = { Text("#$tag") }
                    )
                }
            }
        }

        // Content List
        if (state.activeFilter == LibraryTabFilter.PACKS) {
            if (state.packs.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Folder,
                    title = "هنوز بسته‌ای وارد نشده است",
                    description = "بسته‌های روزانه JSON را از صفحه ورود بسته اضافه کنید تا اینجا نمایش داده شوند.",
                    actionLabel = "ورود بسته JSON",
                    onAction = onOpenImport
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.packs, key = { it.packId }) { pack ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openPackWords(pack.packId) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LtrText(
                                    text = pack.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BadgeChip(text = pack.level)
                                    BadgeChip(text = "${pack.wordCount} واژه")
                                    BadgeChip(text = pack.date)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (state.words.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Search,
                    title = "واژه‌ای یافت نشد",
                    description = if (state.packs.isEmpty()) {
                        "هنوز هیچ بسته واژگانی وارد نکرده‌اید."
                    } else {
                        "فیلترها یا عبارت جست‌وجو را تغییر دهید."
                    },
                    actionLabel = if (state.packs.isEmpty()) "ورود بسته JSON" else null,
                    onAction = if (state.packs.isEmpty()) onOpenImport else null
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.words, key = { it.id }) { word ->
                        WordLibraryRow(
                            word = word,
                            isDifficult = word.id in state.difficultWordIds,
                            onClick = { viewModel.openWordDetail(word) },
                            onToggleFavorite = { viewModel.toggleFavorite(word) }
                        )
                    }
                }
            }
        }
    }

    // Word Details Bottom Sheet
    val selected = state.selectedWord
    if (selected != null) {
        ModalBottomSheet(onDismissRequest = { viewModel.dismissWordDetail() }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LtrText(
                        text = selected.word,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { viewModel.toggleFavorite(selected) }) {
                        Icon(
                            imageVector = if (selected.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "علاقه‌مندی",
                            tint = if (selected.isFavorite) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LtrText(
                    text = "${selected.partOfSpeech}  •  ${selected.ipa}  •  ${selected.level}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${selected.meaningFa}  (تلفظ: ${selected.pronunciationFa})",
                    style = MaterialTheme.typography.titleLarge
                )

                PronunciationButton(
                    label = "شنیدن تلفظ واژه",
                    onClick = { viewModel.speak(selected.ttsText) }
                )

                HorizontalDivider()

                Text("مثال:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LtrText(text = selected.exampleEn, style = MaterialTheme.typography.bodyLarge)
                Text(text = selected.exampleFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text("عبارت رایج:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LtrText(text = selected.commonPhrase, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                Text("نکته کاربردی:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = selected.usageNoteFa, style = MaterialTheme.typography.bodyMedium)

                if (state.selectedWordReviewStates.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "وضعیت حافظه در جهت‌های یادگیری (FSRS)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    state.selectedWordReviewStates.forEach { st ->
                        val dir = StudyDirection.fromName(st.direction)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = dir.labelFa, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "پایداری: %.1f روز • سختی: %.1f • تکرار: %d",
                                    st.stability,
                                    st.difficulty,
                                    st.reps
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun WordLibraryRow(
    word: VocabularyWord,
    isDifficult: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LtrText(
                        text = word.word,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    BadgeChip(text = word.level)
                    if (isDifficult) {
                        BadgeChip(
                            text = "دشوار",
                            containerColor = WarningAmber.copy(alpha = 0.16f),
                            contentColor = WarningAmber
                        )
                    }
                }
                Text(
                    text = word.meaningFa,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (word.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "نشان‌گذاری",
                    tint = if (word.isFavorite) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
