package com.vocabloop.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vocabloop.app.data.local.entity.DailyProgressEntity
import com.vocabloop.app.data.local.entity.StudySessionEntity
import com.vocabloop.app.data.local.entity.UserSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    @Query("SELECT * FROM daily_progress WHERE date_iso = :dateIso LIMIT 1")
    suspend fun getDailyProgress(dateIso: String): DailyProgressEntity?

    @Query("SELECT * FROM daily_progress WHERE date_iso = :dateIso LIMIT 1")
    fun observeDailyProgress(dateIso: String): Flow<DailyProgressEntity?>

    @Query("SELECT * FROM daily_progress ORDER BY date_iso ASC")
    fun observeAllDailyProgress(): Flow<List<DailyProgressEntity>>

    @Query("SELECT * FROM daily_progress ORDER BY date_iso ASC")
    suspend fun getAllDailyProgressOnce(): List<DailyProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyProgress(progress: DailyProgressEntity)

    @Insert
    suspend fun insertStudySession(session: StudySessionEntity): Long

    @Update
    suspend fun updateStudySession(session: StudySessionEntity)

    @Query("SELECT * FROM study_sessions ORDER BY started_at_epoch_ms DESC")
    suspend fun getAllStudySessionsOnce(): List<StudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserSettings(settings: UserSettingsEntity)

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    suspend fun getUserSettingsOnce(): UserSettingsEntity?

    @Query("DELETE FROM daily_progress")
    suspend fun deleteAllDailyProgress()

    @Query("DELETE FROM study_sessions")
    suspend fun deleteAllStudySessions()
}
