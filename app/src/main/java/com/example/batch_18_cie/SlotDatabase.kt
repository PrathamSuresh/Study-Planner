package com.example.batch_18_cie

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Slot::class], version = 1, exportSchema = false)
abstract class SlotDatabase : RoomDatabase() {

    abstract fun slotDao(): SlotDao

    // Singleton: only one database object for the whole app
    companion object {
        @Volatile
        private var INSTANCE: SlotDatabase? = null

        fun getDatabase(context: Context): SlotDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SlotDatabase::class.java,
                    "slot_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
