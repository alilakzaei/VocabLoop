package com.vocabloop.app

import android.app.Application
import com.vocabloop.app.di.AppContainer

class VocabLoopApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.pronunciationManager.shutdown()
    }
}
