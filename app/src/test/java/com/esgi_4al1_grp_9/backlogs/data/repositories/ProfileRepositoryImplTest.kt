package com.esgi_4al1_grp_9.backlogs.data.repositories

import android.database.sqlite.SQLiteConstraintException
import com.esgi_4al1_grp_9.backlogs.data.local.AppDatabase
import com.esgi_4al1_grp_9.backlogs.testutil.ACTION
import com.esgi_4al1_grp_9.backlogs.testutil.FIXED_CLOCK
import com.esgi_4al1_grp_9.backlogs.testutil.PC
import com.esgi_4al1_grp_9.backlogs.testutil.RPG
import com.esgi_4al1_grp_9.backlogs.testutil.TODAY
import com.esgi_4al1_grp_9.backlogs.testutil.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: ProfileRepositoryImpl

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        repository = ProfileRepositoryImpl(db.profileDao(), db.gameDao(), FIXED_CLOCK)
        db.gameDao().upsertGenres(listOf(ACTION.toEntity(), RPG.toEntity()))
        db.gameDao().upsertPlatforms(listOf(PC.toEntity()))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun noProfileUntilCreated() = runTest {
        assertNull(repository.observeProfile().first())

        repository.createProfile("player")

        val profile = repository.observeProfile().first()!!
        assertEquals("player", profile.username)
        assertEquals(TODAY, profile.createdAt)
    }

    @Test
    fun favoritesResolveToNamesWithoutDuplicates() = runTest {
        repository.createProfile("player")

        repository.addFavoriteGenre(ACTION.id)
        repository.addFavoriteGenre(ACTION.id)     // twice: stored once
        repository.addFavoriteGenre(RPG.id)
        repository.addPreferredPlatform(PC.id)

        val profile = repository.observeProfile().first()!!
        assertEquals(setOf("Action", "RPG"), profile.favoriteGenres.map { it.name }.toSet())
        assertEquals(2, profile.favoriteGenres.size)
        assertEquals(listOf("PC"), profile.preferredPlatforms.map { it.name })

        repository.removeFavoriteGenre(ACTION.id)
        repository.removePreferredPlatform(PC.id)
        val updated = repository.observeProfile().first()!!
        assertEquals(listOf("RPG"), updated.favoriteGenres.map { it.name })
        assertTrue(updated.preferredPlatforms.isEmpty())
    }

    @Test
    fun changeUsername() = runTest {
        repository.createProfile("player")

        repository.changeUsername("new name")

        assertEquals("new name", repository.observeProfile().first()!!.username)
    }

    @Test
    fun changesBeforeTheProfileExistsAreIgnored() = runTest {
        repository.addFavoriteGenre(ACTION.id)
        repository.changeUsername("nobody")

        assertNull(repository.observeProfile().first())
    }

    @Test
    fun creatingASecondProfileFails() = runTest {
        repository.createProfile("player")

        val result = runCatching { repository.createProfile("other") }

        assertTrue(result.exceptionOrNull() is SQLiteConstraintException)
    }
}
