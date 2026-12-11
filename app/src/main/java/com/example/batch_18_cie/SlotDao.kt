package com.example.batch_18_cie

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

// All database operations. suspend = runs in a coroutine, off the main thread
@Dao
interface SlotDao {

    @Insert
    suspend fun insert(slot: Slot)

    @Update
    suspend fun update(slot: Slot)

    @Delete
    suspend fun delete(slot: Slot)

    @Query("SELECT * FROM slot_table WHERE date = :date ORDER BY time ASC")
    suspend fun getSlotsForDate(date: String): List<Slot>

    // High first, then Medium, then Low; same priority -> earlier time first
    @Query("SELECT * FROM slot_table WHERE date = :date ORDER BY CASE priority WHEN 'High' THEN 1 WHEN 'Medium' THEN 2 ELSE 3 END, time ASC")
    suspend fun getSlotsForDateByPriority(date: String): List<Slot>

    @Query("SELECT * FROM slot_table WHERE id = :id")
    suspend fun getSlotById(id: Long): Slot?
}
