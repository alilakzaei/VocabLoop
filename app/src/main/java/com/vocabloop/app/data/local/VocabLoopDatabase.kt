package com.vocabloop.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import com.vocabloop.app.data.local.dao.ProgressDao
import com.vocabloop.app.data.local.dao.ReviewDao
import com.vocabloop.app.data.local.dao.VocabularyDao
import com.vocabloop.app.data.local.entity.DailyProgressEntity
import com.vocabloop.app.data.local.entity.ReviewHistoryEntity
import com.vocabloop.app.data.local.entity.ReviewStateEntity
import com.vocabloop.app.data.local.entity.StudySessionEntity
import com.vocabloop.app.data.local.entity.UserSettingsEntity
import com.vocabloop.app.data.local.entity.VocabularyEntity
import com.vocabloop.app.data.local.entity.VocabularyPackEntity

@Database(
    entities = [
        VocabularyPackEntity::class,
        VocabularyEntity::class,
        ReviewStateEntity::class,
        ReviewHistoryEntity::class,
        StudySessionEntity::class,
        UserSettingsEntity::class,
        DailyProgressEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class VocabLoopDatabase : RoomDatabase() {
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun reviewDao(): ReviewDao
    abstract fun progressDao(): ProgressDao

    companion object {
        const val DATABASE_NAME = "vocabloop_database.db"

        /**
         * Explicit migration registry. Add Migration(1, 2) etc. here when schema evolves
         * so user vocabulary and FSRS review history are never wiped by destructive migration.
         */
        val MIGRATIONS: Array<Migration> = emptyArray()

        fun build(context: Context): VocabLoopDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                VocabLoopDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*MIGRATIONS)
                .build()
        }
    }
}
