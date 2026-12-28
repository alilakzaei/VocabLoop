package com.vocabloop.app.di

import android.content.Context
import com.vocabloop.app.data.backup.BackupManager
import com.vocabloop.app.data.local.VocabLoopDatabase
import com.vocabloop.app.data.preferences.SettingsDataStore
import com.vocabloop.app.data.repository.ReviewRepository
import com.vocabloop.app.data.repository.SettingsRepository
import com.vocabloop.app.data.repository.StatsRepository
import com.vocabloop.app.data.repository.VocabularyRepository
import com.vocabloop.app.data.tts.PronunciationManager
import com.vocabloop.app.domain.fsrs.FsrsScheduler
import com.vocabloop.app.domain.importer.VocabularyJsonParser
import com.vocabloop.app.domain.quiz.QuizGeneratorAndEvaluator

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: VocabLoopDatabase by lazy {
        VocabLoopDatabase.build(appContext)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val pronunciationManager: PronunciationManager by lazy {
        PronunciationManager(appContext)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(database)
    }

    val fsrsScheduler: FsrsScheduler by lazy {
        FsrsScheduler()
    }

    val jsonParser: VocabularyJsonParser by lazy {
        VocabularyJsonParser()
    }

    val quizEngine: QuizGeneratorAndEvaluator by lazy {
        QuizGeneratorAndEvaluator()
    }

    val vocabularyRepository: VocabularyRepository by lazy {
        VocabularyRepository(database, jsonParser)
    }

    val reviewRepository: ReviewRepository by lazy {
        ReviewRepository(database, vocabularyRepository, fsrsScheduler)
    }

    val statsRepository: StatsRepository by lazy {
        StatsRepository(database, settingsDataStore)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(
            context = appContext,
            dataStore = settingsDataStore,
            database = database,
            pronunciationManager = pronunciationManager,
            backupManager = backupManager
        )
    }
}
