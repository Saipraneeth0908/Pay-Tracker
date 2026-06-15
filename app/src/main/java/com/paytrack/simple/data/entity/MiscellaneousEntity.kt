package com.paytrack.simple.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "miscellaneous",
    foreignKeys = [
        ForeignKey(
            entity = WorkEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["workEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["workEntryId"])]
)
data class MiscellaneousEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workEntryId: Long,
    val description: String,
    val amount: Double
)
