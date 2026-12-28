package com.vocabloop.app.ui.settings

import android.Manifest
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vocabloop.app.domain.model.Dialect
import com.vocabloop.app.domain.model.ThemeMode
import com.vocabloop.app.ui.theme.DangerRed
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateReminder(true, settings.reminderHour, settings.reminderMinute)
        }
    }

    val createBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingBackupJson
        if (uri != null && content != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(content)
                }
            } catch (_: Exception) {
                // Handled gracefully
            }
        }
        pendingBackupJson = null
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            snackbarHostState.showSnackbar(statusMessage!!)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنظیمات") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Daily New Word Target
            SettingsSectionCard(title = "هدف روزانه واژگان جدید") {
                Text(
                    text = "${settings.dailyNewWordTarget} واژه جدید در روز (پیش‌فرض: ۵ واژه)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = settings.dailyNewWordTarget.toFloat(),
                    onValueChange = { viewModel.updateDailyTarget(it.roundToInt()) },
                    valueRange = 1f..20f,
                    steps = 18
                )
            }

            // 2. Preferred Pronunciation Dialect
            SettingsSectionCard(title = "لهجه تلفظ صوتی (TTS)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Dialect.entries.forEach { dialect ->
                        FilterChip(
                            selected = settings.preferredDialect == dialect,
                            onClick = { viewModel.updateDialect(dialect) },
                            label = { Text(dialect.labelFa) }
                        )
                    }
                }
            }

            // 3. Daily Local Reminder
            SettingsSectionCard(title = "یادآور یادگیری روزانه") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("فعال‌سازی اعلان روزانه", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "ساعت فعلی: %02d:%02d".format(settings.reminderHour, settings.reminderMinute),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.reminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.updateReminder(enable, settings.reminderHour, settings.reminderMinute)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("انتخاب ساعت یادآور:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(9 to 0, 14 to 0, 19 to 0, 21 to 0).forEach { (h, m) ->
                        FilterChip(
                            selected = settings.reminderHour == h && settings.reminderMinute == m,
                            onClick = { viewModel.updateReminder(settings.reminderEnabled, h, m) },
                            label = { Text("%02d:%02d".format(h, m)) }
                        )
                    }
                }
            }

            // 4. Theme Mode
            SettingsSectionCard(title = "پوسته ظاهری (تم)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.updateThemeMode(mode) },
                            label = { Text(mode.labelFa) }
                        )
                    }
                }
            }

            // 5. Interface Language & Offline Info
            SettingsSectionCard(title = "زبان رابط کاربری و حریم خصوصی") {
                Text(
                    text = "زبان رابط: فارسی (راست‌به‌چپ) با نمایش استاندارد چپ‌به‌راست برای متون انگلیسی.\nعملکرد کاملاً آفلاین بدون نیاز به حساب کاربری یا سرور خارجی.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 6. Backup & Export + Reset Progress
            SettingsSectionCard(title = "پشتیبان‌گیری و مدیریت داده‌ها") {
                OutlinedButton(
                    onClick = {
                        viewModel.generateBackupJson { json ->
                            pendingBackupJson = json
                            createBackupFileLauncher.launch("vocabloop_backup.json")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("خروجی و پشتیبان‌گیری کامل (JSON)")
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = { showResetConfirmDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed.copy(alpha = 0.14f),
                        contentColor = DangerRed
                    )
                ) {
                    Text("بازنشانی پیشرفت یادگیری")
                }
            }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("بازنشانی پیشرفت یادگیری") },
            text = {
                Text("آیا مطمئن هستید که می‌خواهید تمام تاریخچه مرورها، زنجیره روزانه و وضعیت FSRS را پاک کنید؟ این عمل قابل بازگشت نیست، اما واژگان واردشده در کتابخانه باقی می‌مانند.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmDialog = false
                        viewModel.resetLearningProgress()
                    }
                ) {
                    Text("بله، بازنشانی شود", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
