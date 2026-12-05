package com.esgi_4al1_grp_9.backlogs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.esgi_4al1_grp_9.backlogs.navigation.BacklogsNavHost
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BacklogsTheme { BacklogsNavHost() }
        }
    }
}
