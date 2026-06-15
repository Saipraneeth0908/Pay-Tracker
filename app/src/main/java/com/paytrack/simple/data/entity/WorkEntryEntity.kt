package com.paytrack.simple.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_entries")
data class WorkEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val dayOfWeek: String, // e.g. Friday
    val isAlone: Boolean,
    val hourlyRate: Double,
    val notes: String
)
