package com.esgi_4al1_grp_9.backlogs.di

import android.content.Context
import androidx.room.Room
import com.esgi_4al1_grp_9.backlogs.BuildConfig
import com.esgi_4al1_grp_9.backlogs.data.local.AppDatabase
import com.esgi_4al1_grp_9.backlogs.data.remote.RawgApiFactory
import com.esgi_4al1_grp_9.backlogs.data.repositories.BacklogRepositoryImpl
import com.esgi_4al1_grp_9.backlogs.data.repositories.GameRepositoryImpl
import com.esgi_4al1_grp_9.backlogs.data.repositories.ProfileRepositoryImpl
import com.esgi_4al1_grp_9.backlogs.data.repositories.SettingsRepositoryImpl
import com.esgi_4al1_grp_9.backlogs.domain.repositories.BacklogRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.GameRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.ProfileRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.SettingsRepository

/**
 * Creates the app's shared objects.
 */
class AppContainer(context: Context) {

    // One database and one HTTP client for the whole app
    private val database: AppDatabase =
        Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "backlogs.db").build()

    private val api = RawgApiFactory.create(apiKey = BuildConfig.RAWG_API_KEY)

    val gameRepository: GameRepository =
        GameRepositoryImpl(api, database.gameDao())

    val backlogRepository: BacklogRepository =
        BacklogRepositoryImpl(database.backlogDao())

    val profileRepository: ProfileRepository =
        ProfileRepositoryImpl(database.profileDao(), database.gameDao())

    val settingsRepository: SettingsRepository =
        SettingsRepositoryImpl(context)
}
