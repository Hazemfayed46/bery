package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [SavedThreadEntity::class, PinnedBoardEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class VoidBoardDatabase : RoomDatabase() {
  abstract fun voidBoardDao(): VoidBoardDao

  companion object {
    @Volatile private var instance: VoidBoardDatabase? = null

    fun getInstance(context: Context): VoidBoardDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                VoidBoardDatabase::class.java,
                "voidboard_db",
              )
              .build()
              .also { instance = it }
        }
  }
}
