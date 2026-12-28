package com.vocabloop.app.data.repository

import com.vocabloop.app.data.local.entity.DailyProgressEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayIso(nowEpochMs: Long = System.currentTimeMillis()): String =
        isoFormat.format(Date(nowEpochMs))

    fun isoDaysAgo(daysAgo: Int, nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return isoFormat.format(cal.time)
    }

    fun shortWeekdayFa(dateIso: String): String {
        val parsed = try {
            isoFormat.parse(dateIso)
        } catch (_: Exception) {
            null
        } ?: return dateIso.takeLast(5)
        val cal = Calendar.getInstance().apply { time = parsed }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "ش"
            Calendar.SUNDAY -> "ی"
            Calendar.MONDAY -> "د"
            Calendar.TUESDAY -> "س"
            Calendar.WEDNESDAY -> "چ"
            Calendar.THURSDAY -> "پ"
            Calendar.FRIDAY -> "ج"
            else -> dateIso.takeLast(2)
        }
    }

    fun todayGreetingFa(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
        return when (cal.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "صبح بخیر"
            in 12..15 -> "ظهر بخیر"
            in 16..19 -> "عصر بخیر"
            else -> "شب بخیر"
        }
    }

    fun todayReadableLabelFa(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
        val weekday = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "شنبه"
            Calendar.SUNDAY -> "یکشنبه"
            Calendar.MONDAY -> "دوشنبه"
            Calendar.TUESDAY -> "سه‌شنبه"
            Calendar.WEDNESDAY -> "چهارشنبه"
            Calendar.THURSDAY -> "پنج‌شنبه"
            Calendar.FRIDAY -> "جمعه"
            else -> ""
        }
        val iso = todayIso(nowEpochMs)
        return "$weekday • $iso"
    }

    fun calculateStreakDays(
        allProgress: List<DailyProgressEntity>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Int {
        val activeDates = allProgress
            .filter { it.newWordsLearned > 0 || it.reviewsCompleted > 0 || it.quizzesCompleted > 0 }
            .map { it.dateIso }
            .toSet()

        if (activeDates.isEmpty()) return 0

        var streak = 0
        var offset = 0
        // If user hasn't studied yet today, streak can still continue from yesterday
        if (isoDaysAgo(0, nowEpochMs) !in activeDates) {
            if (isoDaysAgo(1, nowEpochMs) !in activeDates) return 0
            offset = 1
        }
        while (isoDaysAgo(offset, nowEpochMs) in activeDates) {
            streak++
            offset++
        }
        return streak
    }
}
