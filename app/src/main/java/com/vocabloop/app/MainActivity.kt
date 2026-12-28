package com.vocabloop.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vocabloop.app.domain.model.UserSettings
import com.vocabloop.app.ui.navigation.VocabLoopNavHost
import com.vocabloop.app.ui.theme.VocabLoopTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as VocabLoopApplication).container

        setContent {
            val settings by container.settingsDataStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            VocabLoopTheme(themeMode = settings.themeMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    VocabLoopNavHost(container = container)
                }
            }
        }
    }
}
