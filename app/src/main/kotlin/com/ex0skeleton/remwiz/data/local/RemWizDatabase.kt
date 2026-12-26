package com.ex0skeleton.remwiz.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ex0skeleton.remwiz.data.model.ReminderEntity

@Database(entities = [ReminderEntity::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class RemWizDatabase : RoomDatabase() {
  abstract fun reminderDao(): ReminderDao

  companion object {
    @Volatile
    private var instance: RemWizDatabase? = null

    fun getInstance(context: Context): RemWizDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          RemWizDatabase::class.java,
          "remwiz.db"
        )
          .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
          .build()
          .also { instance = it }
      }
    }
  }
}
