package com.paytrack.simple.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paymentDate: String, // YYYY-MM-DD
    val payPeriodStartDate: String, // YYYY-MM-DD
    val payPeriodEndDate: String, // YYYY-MM-DD
    val amountPaid: Double,
    val notes: String
)
