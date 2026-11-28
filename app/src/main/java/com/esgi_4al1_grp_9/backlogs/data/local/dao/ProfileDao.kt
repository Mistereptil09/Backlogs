package com.esgi_4al1_grp_9.backlogs.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.esgi_4al1_grp_9.backlogs.data.local.entities.UserProfileEntity
import kotlinx.coroutines.flow.Flow

/** The profile is a single row with id = 1. */
@Dao
interface ProfileDao {

    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observe(): Flow<UserProfileEntity?>

    /** One-shot read, for read-then-write changes (add/remove a favorite). */
    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun get(): UserProfileEntity?

    @Insert
    suspend fun insert(profile: UserProfileEntity)

    @Query("UPDATE user_profile SET username = :username WHERE id = 1")
    suspend fun updateUsername(username: String)

    // Lists are stored as "1,4,7" through Converters
    @Query("UPDATE user_profile SET favoriteGenreIds = :ids WHERE id = 1")
    suspend fun updateFavoriteGenreIds(ids: List<Int>)

    @Query("UPDATE user_profile SET preferredPlatformIds = :ids WHERE id = 1")
    suspend fun updatePreferredPlatformIds(ids: List<Int>)
}
