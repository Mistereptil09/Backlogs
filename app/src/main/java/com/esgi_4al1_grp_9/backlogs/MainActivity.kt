package com.esgi_4al1_grp_9.backlogs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esgi_4al1_grp_9.backlogs.domain.model.ThemeMode
import com.esgi_4al1_grp_9.backlogs.navigation.BacklogsNavHost
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as BacklogsApplication).container.settingsRepository
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            BacklogsTheme(darkTheme = darkTheme) { BacklogsNavHost() }
        }
    }
}
