package com.paytrack.simple.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val normalHourlyRate: Double = 11.0,
    val aloneHourlyRate: Double = 15.0,
    val defaultCurrencySymbol: String = "$",
    val roundingMethod: String = "exact", // "exact", "2_decimals", "15_minutes"
    val defaultPayPeriodType: String = "weekly" // "weekly", "biweekly", "custom"
)
