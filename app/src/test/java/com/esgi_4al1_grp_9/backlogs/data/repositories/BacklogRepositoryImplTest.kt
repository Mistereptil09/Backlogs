package com.esgi_4al1_grp_9.backlogs.data.repositories

import com.esgi_4al1_grp_9.backlogs.data.local.AppDatabase
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.testutil.FIXED_CLOCK
import com.esgi_4al1_grp_9.backlogs.testutil.TODAY
import com.esgi_4al1_grp_9.backlogs.testutil.cacheList
import com.esgi_4al1_grp_9.backlogs.testutil.gameDto
import com.esgi_4al1_grp_9.backlogs.testutil.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BacklogRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: BacklogRepositoryImpl

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        repository = BacklogRepositoryImpl(db.backlogDao(), FIXED_CLOCK)
        // The backlog can only hold cached games
        db.gameDao().cacheList(gameDto(1, name = "The Witcher 3"), gameDto(2, name = "Portal 2"))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun onlyDoneGamesHaveAFinishDate() = runTest {
        repository.addToBacklog(1, GameStatus.TODO)
        val added = repository.observeEntry(1).first()!!
        assertEquals(TODAY, added.addedAt)
        assertNull(added.finishedAt)

        repository.updateStatus(1, GameStatus.DONE)
        assertEquals(TODAY, repository.observeEntry(1).first()!!.finishedAt)

        repository.updateStatus(1, GameStatus.IN_PROGRESS)
        assertNull(repository.observeEntry(1).first()!!.finishedAt)
    }

    @Test
    fun addingAsDoneSetsTheFinishDate() = runTest {
        repository.addToBacklog(1, GameStatus.DONE)

        assertEquals(TODAY, repository.observeEntry(1).first()!!.finishedAt)
    }

    @Test
    fun backlogComesWithItsGamesAndFiltersByStatus() = runTest {
        repository.addToBacklog(1, GameStatus.TODO)
        repository.addToBacklog(2, GameStatus.DONE)

        assertEquals(setOf("The Witcher 3", "Portal 2"), repository.observeBacklog().first().map { it.game.name }.toSet())
        assertEquals(listOf(2), repository.observeBacklogByStatus(GameStatus.DONE).first().map { it.game.id })
    }

    @Test
    fun reviewAndRemove() = runTest {
        repository.addToBacklog(1, GameStatus.DONE)

        repository.updateReview(1, rating = 9, comment = "Great")
        val entry = repository.observeEntry(1).first()!!
        assertEquals(9, entry.personalRating)
        assertEquals("Great", entry.comment)

        repository.removeFromBacklog(1)
        assertNull(repository.observeEntry(1).first())
    }
}
