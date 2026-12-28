package com.vocabloop.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vocabloop.app.data.local.entity.ReviewHistoryEntity
import com.vocabloop.app.data.local.entity.ReviewStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReviewStatesIgnore(states: List<ReviewStateEntity>)

    @Update
    suspend fun updateReviewState(state: ReviewStateEntity)

    @Insert
    suspend fun insertReviewHistory(history: ReviewHistoryEntity)

    /**
     * Prioritizes forgotten/relearning items first, then cards with higher lapses, then earliest due time.
     */
    @Query(
        """
        SELECT * FROM review_states
        WHERE due_at_epoch_ms <= :nowEpochMs
        ORDER BY
            CASE WHEN state = 'RELEARNING' THEN 0 WHEN lapses > 0 THEN 1 ELSE 2 END ASC,
            lapses DESC,
            due_at_epoch_ms ASC
        LIMIT :limit
        """
    )
    suspend fun getDueReviewStates(nowEpochMs: Long, limit: Int = 50): List<ReviewStateEntity>

    @Query("SELECT COUNT(*) FROM review_states WHERE due_at_epoch_ms <= :nowEpochMs")
    fun observeDueCount(nowEpochMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM review_states WHERE due_at_epoch_ms <= :nowEpochMs")
    suspend fun getDueCountOnce(nowEpochMs: Long): Int

    @Query("SELECT * FROM review_states WHERE vocabulary_id = :vocabularyId")
    suspend fun getReviewStatesForWord(vocabularyId: String): List<ReviewStateEntity>

    @Query("SELECT * FROM review_states WHERE vocabulary_id = :vocabularyId AND direction = :direction LIMIT 1")
    suspend fun getReviewState(vocabularyId: String, direction: String): ReviewStateEntity?

    @Query("SELECT * FROM review_states")
    fun observeAllReviewStates(): Flow<List<ReviewStateEntity>>

    @Query("SELECT * FROM review_states")
    suspend fun getAllReviewStatesOnce(): List<ReviewStateEntity>

    @Query("SELECT DISTINCT vocabulary_id FROM review_states WHERE difficulty >= 7.0 OR lapses >= 2 OR state = 'RELEARNING'")
    fun observeDifficultWordIds(): Flow<List<String>>

    @Query("SELECT COUNT(DISTINCT vocabulary_id) FROM review_states WHERE lapses > 0 OR state = 'RELEARNING'")
    fun observeForgottenWordCount(): Flow<Int>

    @Query("SELECT * FROM review_history ORDER BY reviewed_at_epoch_ms DESC")
    fun observeAllReviewHistory(): Flow<List<ReviewHistoryEntity>>

    @Query("SELECT * FROM review_history ORDER BY reviewed_at_epoch_ms DESC")
    suspend fun getAllReviewHistoryOnce(): List<ReviewHistoryEntity>

    @Query("SELECT COUNT(*) FROM review_history")
    fun observeTotalReviewCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM review_history WHERE is_correct = 1")
    fun observeCorrectReviewCount(): Flow<Int>

    @Query("DELETE FROM review_states")
    suspend fun deleteAllReviewStates()

    @Query("DELETE FROM review_history")
    suspend fun deleteAllReviewHistory()
}
