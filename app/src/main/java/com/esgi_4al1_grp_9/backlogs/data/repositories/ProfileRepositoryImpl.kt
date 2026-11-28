package com.esgi_4al1_grp_9.backlogs.data.repositories

import com.esgi_4al1_grp_9.backlogs.data.local.dao.GameDao
import com.esgi_4al1_grp_9.backlogs.data.local.dao.ProfileDao
import com.esgi_4al1_grp_9.backlogs.data.local.entities.UserProfileEntity
import com.esgi_4al1_grp_9.backlogs.domain.model.UserProfile
import com.esgi_4al1_grp_9.backlogs.domain.repositories.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.LocalDate

/**
 * Database only. The profile stores genre/platform ids; their names come from the cached
 * genres and platforms tables, so call GameRepository.refreshGenres/refreshPlatforms first.
 * Changes made before the profile exists are ignored.
 */
class ProfileRepositoryImpl(
    private val profileDao: ProfileDao,
    private val gameDao: GameDao,
    private val clock: Clock = Clock.systemDefaultZone()
) : ProfileRepository {

    /** Re-emits when the profile, the genres or the platforms change. */
    override fun observeProfile(): Flow<UserProfile?> =
        combine(
            profileDao.observe(),
            gameDao.observeGenres(),
            gameDao.observePlatforms()
        ) { profile, genres, platforms ->
            profile?.toDomain(allGenres = genres, allPlatforms = platforms)
        }

    /** Throws if a profile already exists (there is only one, id = 1). */
    override suspend fun createProfile(username: String) {
        profileDao.insert(
            UserProfileEntity(username = username, createdAt = LocalDate.now(clock).toEpochDay())
        )
    }

    override suspend fun changeUsername(username: String) {
        profileDao.updateUsername(username)
    }

    override suspend fun addFavoriteGenre(genreId: Int) {
        val ids = profileDao.get()?.favoriteGenreIds ?: return
        if (genreId !in ids) profileDao.updateFavoriteGenreIds(ids + genreId)
    }

    override suspend fun removeFavoriteGenre(genreId: Int) {
        val ids = profileDao.get()?.favoriteGenreIds ?: return
        profileDao.updateFavoriteGenreIds(ids - genreId)
    }

    override suspend fun addPreferredPlatform(platformId: Int) {
        val ids = profileDao.get()?.preferredPlatformIds ?: return
        if (platformId !in ids) profileDao.updatePreferredPlatformIds(ids + platformId)
    }

    override suspend fun removePreferredPlatform(platformId: Int) {
        val ids = profileDao.get()?.preferredPlatformIds ?: return
        profileDao.updatePreferredPlatformIds(ids - platformId)
    }
}
