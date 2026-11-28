package com.esgi_4al1_grp_9.backlogs.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.esgi_4al1_grp_9.backlogs.data.local.BacklogEntryWithGame
import com.esgi_4al1_grp_9.backlogs.data.local.entities.BacklogEntryEntity
import kotlinx.coroutines.flow.Flow

/** `status` parameters take GameStatus.name, like the column. */
@Dao
interface BacklogDao {

    @Transaction
    @Query("SELECT * FROM backlog_entries ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<BacklogEntryWithGame>>

    @Transaction
    @Query("SELECT * FROM backlog_entries WHERE status = :status ORDER BY addedAt DESC")
    fun observeByStatus(status: String): Flow<List<BacklogEntryWithGame>>

    @Query("SELECT * FROM backlog_entries WHERE gameId = :gameId")
    fun observeEntry(gameId: Int): Flow<BacklogEntryEntity?>

    /** The game must already be in `games` (foreign key). Throws if it's already in the backlog. */
    @Insert
    suspend fun insert(entry: BacklogEntryEntity)

    @Query("UPDATE backlog_entries SET status = :status, finishedAt = :finishedAt WHERE gameId = :gameId")
    suspend fun updateStatus(gameId: Int, status: String, finishedAt: Long?)

    @Query("UPDATE backlog_entries SET personalRating = :rating, comment = :comment WHERE gameId = :gameId")
    suspend fun updateReview(gameId: Int, rating: Int?, comment: String?)

    @Query("DELETE FROM backlog_entries WHERE gameId = :gameId")
    suspend fun delete(gameId: Int)
}
