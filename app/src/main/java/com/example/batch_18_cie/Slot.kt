package com.example.batch_18_cie

import androidx.room.Entity
import androidx.room.PrimaryKey

// Room table "slot_table": one row = one study slot.
// date = "yyyy-MM-dd", time = "HH:mm" (zero-padded text, so ORDER BY time gives time order)
@Entity(tableName = "slot_table")
data class Slot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val topic: String,
    val priority: String,
    val date: String,
    val time: String,
    val done: Boolean = false
)
