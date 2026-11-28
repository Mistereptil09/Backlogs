package com.esgi_4al1_grp_9.backlogs.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.esgi_4al1_grp_9.backlogs.data.local.dao.BacklogDao
import com.esgi_4al1_grp_9.backlogs.data.local.dao.GameDao
import com.esgi_4al1_grp_9.backlogs.data.local.dao.ProfileDao
import com.esgi_4al1_grp_9.backlogs.data.local.entities.BacklogEntryEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.DeveloperEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameDeveloperEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameGenreEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GamePlatformEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GenreEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.PlatformEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.UserProfileEntity

@Database(
    entities = [
        GameEntity::class,
        GenreEntity::class,
        PlatformEntity::class,
        DeveloperEntity::class,
        GameGenreEntity::class,
        GamePlatformEntity::class,
        GameDeveloperEntity::class,
        BacklogEntryEntity::class,
        UserProfileEntity::class
    ],
    version = 1
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun backlogDao(): BacklogDao
    abstract fun profileDao(): ProfileDao
}
