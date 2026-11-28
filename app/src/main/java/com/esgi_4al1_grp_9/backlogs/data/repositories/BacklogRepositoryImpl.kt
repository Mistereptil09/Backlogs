package com.esgi_4al1_grp_9.backlogs.data.repositories

import com.esgi_4al1_grp_9.backlogs.data.local.dao.BacklogDao
import com.esgi_4al1_grp_9.backlogs.data.local.entities.BacklogEntryEntity
import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogEntry
import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogItem
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.domain.repositories.BacklogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

/** Database only: the backlog never comes from the API. */
class BacklogRepositoryImpl(
    private val backlogDao: BacklogDao,
    private val clock: Clock = Clock.systemDefaultZone()   // tests pass a fixed clock to choose "today"
) : BacklogRepository {

    override fun observeBacklog(): Flow<List<BacklogItem>> =
        backlogDao.observeAll().map { entries -> entries.map { it.toDomain() } }

    override fun observeBacklogByStatus(status: GameStatus): Flow<List<BacklogItem>> =
        backlogDao.observeByStatus(status.name).map { entries -> entries.map { it.toDomain() } }

    override fun observeEntry(gameId: Int): Flow<BacklogEntry?> =
        backlogDao.observeEntry(gameId).map { it?.toDomain() }

    override suspend fun addToBacklog(gameId: Int, status: GameStatus) {
        val today = today()
        backlogDao.insert(
            BacklogEntryEntity(
                gameId = gameId,
                status = status.name,
                personalRating = null,
                comment = null,
                addedAt = today,
                finishedAt = finishedAt(status, today)
            )
        )
    }

    override suspend fun updateStatus(gameId: Int, status: GameStatus) {
        backlogDao.updateStatus(gameId, status.name, finishedAt(status, today()))
    }

    override suspend fun updateReview(gameId: Int, rating: Int?, comment: String?) {
        backlogDao.updateReview(gameId, rating, comment)
    }

    override suspend fun removeFromBacklog(gameId: Int) {
        backlogDao.delete(gameId)
    }

    private fun today(): Long = LocalDate.now(clock).toEpochDay()

    /** Only finished games have a finish date. */
    private fun finishedAt(status: GameStatus, today: Long): Long? =
        if (status == GameStatus.DONE) today else null
}
