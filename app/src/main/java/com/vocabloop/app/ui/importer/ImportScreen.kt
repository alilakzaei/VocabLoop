package com.vocabloop.app.ui.importer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vocabloop.app.ui.components.BadgeChip
import com.vocabloop.app.ui.components.LtrContainer
import com.vocabloop.app.ui.components.LtrText
import com.vocabloop.app.ui.theme.DangerRed
import com.vocabloop.app.ui.theme.SuccessGreen
import com.vocabloop.app.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    viewModel: ImportViewModel,
    onBack: () -> Unit,
    onGoToLearn: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null) {
                    viewModel.onFileLoaded(text)
                }
            } catch (_: Exception) {
                viewModel.onJsonTextChanged("")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ورود بسته واژگان (JSON)") },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "بسته روزانه JSON تولیدشده توسط هوش مصنوعی را جای‌گذاری کنید یا فایل .json را از حافظه انتخاب نمایید. تاریخچه مرور واژه‌های تکراری کاملاً حفظ می‌شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Pick file button
            OutlinedButton(
                onClick = { filePickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("انتخاب فایل JSON از دستگاه")
            }

            // Paste JSON input (LTR for valid JSON readability)
            LtrContainer(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = state.rawJsonText,
                    onValueChange = { viewModel.onJsonTextChanged(it) },
                    label = { Text("متن JSON بسته واژگان") },
                    placeholder = { Text("""{ "schema_version": 1, "pack_id": "...", "words": [...] }""") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Validate & Preview Button
            Button(
                onClick = { viewModel.validateAndPreview() },
                enabled = state.rawJsonText.isNotBlank() && !state.isValidating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (state.isValidating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Preview, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("بررسی و پیش‌نمایش بسته")
                }
            }

            // Error display in Persian
            if (state.errorMessageFa != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = DangerRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "خطا در ساختار JSON",
                                style = MaterialTheme.typography.titleMedium,
                                color = DangerRed
                            )
                        }
                        Text(
                            text = state.errorMessageFa.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Preview card before committing
            val preview = state.preview
            if (preview != null) {
                val totalDupes = preview.duplicateInDbIds.size + preview.duplicateInJsonIds.size
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "پیش‌نمایش بسته آماده ورود",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LtrText(
                            text = "${preview.pack.title} (${preview.pack.level} • ${preview.pack.date})",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BadgeChip(
                                text = "واژه‌های جدید معتبر: ${preview.newWords.size}",
                                containerColor = SuccessGreen.copy(alpha = 0.14f),
                                contentColor = SuccessGreen
                            )
                            if (totalDupes > 0) {
                                BadgeChip(
                                    text = "تکراری (رد می‌شود): $totalDupes",
                                    containerColor = WarningAmber.copy(alpha = 0.16f),
                                    contentColor = WarningAmber
                                )
                            }
                        }

                        if (preview.duplicateInDbIds.isNotEmpty()) {
                            Text(
                                text = "تعداد ${preview.duplicateInDbIds.size} واژه از قبل در دیتابیس وجود دارند و برای حفظ تاریخچه مرور شما دوباره وارد نمی‌شوند.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (preview.newWords.isNotEmpty()) {
                            HorizontalDivider()
                            preview.newWords.take(8).forEach { w ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = w.meaningFa, style = MaterialTheme.typography.bodyMedium)
                                    LtrText(
                                        text = "${w.word} (${w.partOfSpeech})",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                            if (preview.newWords.size > 8) {
                                Text(
                                    text = "و ${preview.newWords.size - 8} واژه دیگر...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.confirmImport() },
                            enabled = preview.newWords.isNotEmpty() && !state.isImporting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.isImporting) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text(
                                    if (preview.newWords.isEmpty()) "همه واژه‌ها تکراری هستند"
                                    else "تأیید و ورود ${preview.newWords.size} واژه جدید"
                                )
                            }
                        }
                    }
                }
            }

            // Success summary card
            val summary = state.summary
            if (summary != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.1f)),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ورود بسته با موفقیت انجام شد!",
                                style = MaterialTheme.typography.titleMedium,
                                color = SuccessGreen
                            )
                        }
                        Text(
                            text = "بسته: ${summary.packTitle}\n• واژه‌های جدید اضافه‌شده: ${summary.importedCount}\n• واژه‌های تکراری ردشده: ${summary.skippedDuplicateCount}\n• تاریخچه‌های مرور حفظ‌شده: ${summary.preservedHistoryCount}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = onGoToLearn,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("شروع یادگیری واژه‌های جدید")
                        }
                    }
                }
            }
        }
    }
}
