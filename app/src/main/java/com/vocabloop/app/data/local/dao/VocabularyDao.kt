package com.vocabloop.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.vocabloop.app.data.local.entity.VocabularyEntity
import com.vocabloop.app.data.local.entity.VocabularyPackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabularyDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPackIgnore(pack: VocabularyPackEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWordsIgnore(words: List<VocabularyEntity>): List<Long>

    @Transaction
    suspend fun importPackTransactionally(
        pack: VocabularyPackEntity,
        words: List<VocabularyEntity>
    ): Int {
        insertPackIgnore(pack)
        val results = insertWordsIgnore(words)
        return results.count { it != -1L }
    }

    @Query("SELECT id FROM vocabulary WHERE id IN (:ids)")
    suspend fun findExistingWordIds(ids: List<String>): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM vocabulary_packs WHERE pack_id = :packId)")
    suspend fun packExists(packId: String): Boolean

    @Query("SELECT * FROM vocabulary ORDER BY created_at_epoch_ms DESC")
    fun observeAllWords(): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary ORDER BY created_at_epoch_ms DESC")
    suspend fun getAllWordsOnce(): List<VocabularyEntity>

    @Query("SELECT * FROM vocabulary WHERE id = :wordId")
    suspend fun getWordById(wordId: String): VocabularyEntity?

    @Query("SELECT * FROM vocabulary WHERE is_learned = 0 ORDER BY created_at_epoch_ms ASC LIMIT :limit")
    suspend fun getUnlearnedWords(limit: Int): List<VocabularyEntity>

    @Query("SELECT * FROM vocabulary WHERE is_learned = 0 ORDER BY created_at_epoch_ms ASC")
    fun observeUnlearnedWords(): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary WHERE is_learned = 1 ORDER BY created_at_epoch_ms DESC")
    suspend fun getLearnedWordsOnce(): List<VocabularyEntity>

    @Query("SELECT * FROM vocabulary_packs ORDER BY imported_at_epoch_ms DESC")
    fun observeAllPacks(): Flow<List<VocabularyPackEntity>>

    @Query("SELECT * FROM vocabulary_packs ORDER BY imported_at_epoch_ms DESC")
    suspend fun getAllPacksOnce(): List<VocabularyPackEntity>

    @Query("SELECT COUNT(*) FROM vocabulary WHERE pack_id = :packId")
    suspend fun countWordsInPack(packId: String): Int

    @Query("UPDATE vocabulary SET is_favorite = :isFavorite WHERE id = :wordId")
    suspend fun setFavorite(wordId: String, isFavorite: Boolean)

    @Query("UPDATE vocabulary SET is_learned = :isLearned WHERE id = :wordId")
    suspend fun setLearned(wordId: String, isLearned: Boolean)

    @Query("UPDATE vocabulary SET is_learned = 0")
    suspend fun resetAllLearnedFlags()

    @Query("SELECT COUNT(*) FROM vocabulary")
    fun observeTotalWordCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM vocabulary WHERE is_learned = 1")
    fun observeLearnedWordCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM vocabulary WHERE is_learned = 0")
    fun observeUnlearnedWordCount(): Flow<Int>
}
