package com.vocabloop.app.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vocabloop.app.ui.components.MetricCard
import com.vocabloop.app.ui.components.SectionHeader
import com.vocabloop.app.ui.components.VocabularyGrowthLineChart
import com.vocabloop.app.ui.components.WeeklyActivityBarChart
import com.vocabloop.app.ui.theme.DangerRed
import com.vocabloop.app.ui.theme.SuccessGreen
import com.vocabloop.app.ui.theme.WarningAmber

@Composable
fun StatsScreen(
    viewModel: StatsViewModel
) {
    val stats by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "آمار و پیشرفت یادگیری",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "آمار تسلط تنها بر اساس عملکرد واقعی در مرور FSRS (حداقل پایداری ۲۱ روز در ۲ جهت از جمله یادآوری فعال) محاسبه می‌شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "کل واژگان واردشده",
                    value = "${stats.totalImportedWords}",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "در حال یادگیری",
                    value = "${stats.learningWords}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "تسلط کامل",
                    value = "${stats.masteredWords}",
                    accentColor = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "در انتظار مرور",
                    value = "${stats.dueReviewCount}",
                    accentColor = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = "دقت مرورها",
                    value = "${stats.reviewAccuracyPercent}٪",
                    subtitle = "از ${stats.totalReviewsCompleted} مرور ثبت‌شده",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "واژه‌های فراموش‌شده",
                    value = "${stats.forgottenWordsCount}",
                    subtitle = "نیازمند تکرار بیشتر",
                    accentColor = DangerRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(title = "فعالیت ۷ روز گذشته", trailing = "واژه جدید + مرور + آزمون")
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    WeeklyActivityBarChart(points = stats.weeklyActivity)
                }
            }
        }

        item {
            SectionHeader(title = "رشد تجمعی واژگان یادگرفته‌شده")
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    VocabularyGrowthLineChart(points = stats.growthHistory)
                }
            }
        }
    }
}
