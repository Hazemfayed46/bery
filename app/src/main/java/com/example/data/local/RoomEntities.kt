package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_threads")
data class SavedThreadEntity(
  @PrimaryKey val id: String,
  val boardCode: String,
  val threadNo: Long,
  val subject: String,
  val previewText: String,
  val thumbnailUrl: String?,
  val knownReplies: Int,
  val newRepliesCount: Int = 0,
  val savedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "pinned_boards")
data class PinnedBoardEntity(
  @PrimaryKey val boardCode: String,
  val title: String,
  val pinnedAtMillis: Long = System.currentTimeMillis(),
)
