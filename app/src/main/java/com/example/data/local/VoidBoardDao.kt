package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoidBoardDao {
  @Query("SELECT * FROM saved_threads ORDER BY savedAtMillis DESC")
  fun observeSavedThreads(): Flow<List<SavedThreadEntity>>

  @Query("SELECT EXISTS(SELECT 1 FROM saved_threads WHERE id = :id)")
  fun observeIsThreadSaved(id: String): Flow<Boolean>

  @Query("SELECT * FROM saved_threads WHERE id = :id LIMIT 1")
  suspend fun getSavedThreadById(id: String): SavedThreadEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavedThread(thread: SavedThreadEntity)

  @Query("DELETE FROM saved_threads WHERE id = :id")
  suspend fun deleteSavedThread(id: String)

  @Query("SELECT * FROM pinned_boards ORDER BY pinnedAtMillis ASC")
  fun observePinnedBoards(): Flow<List<PinnedBoardEntity>>

  @Query("SELECT COUNT(*) FROM pinned_boards")
  suspend fun getPinnedBoardsCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPinnedBoard(board: PinnedBoardEntity)

  @Query("DELETE FROM pinned_boards WHERE boardCode = :boardCode")
  suspend fun deletePinnedBoard(boardCode: String)
}
