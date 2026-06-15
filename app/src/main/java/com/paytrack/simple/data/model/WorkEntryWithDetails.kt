package com.paytrack.simple.data.model

import androidx.room.Embedded
import androidx.room.Relation
import com.paytrack.simple.data.entity.MiscellaneousEntity
import com.paytrack.simple.data.entity.ShiftEntity
import com.paytrack.simple.data.entity.WorkEntryEntity

data class WorkEntryWithDetails(
    @Embedded val entry: WorkEntryEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "workEntryId"
    )
    val shifts: List<ShiftEntity>,

    @Relation(
        parentColumn = "id",
        entityColumn = "workEntryId"
    )
    val miscellaneous: List<MiscellaneousEntity>
)
