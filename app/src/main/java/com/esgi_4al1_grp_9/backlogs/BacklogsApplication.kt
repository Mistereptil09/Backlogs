package com.esgi_4al1_grp_9.backlogs

import android.app.Application
import com.esgi_4al1_grp_9.backlogs.di.AppContainer

/**
 * Created by Android once, before any screen, and lives as long as the app.
 * Declared in AndroidManifest.xml (android:name=".BacklogsApplication").
 */
class BacklogsApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
