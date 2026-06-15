package com.paytrack.simple.data.dao

import androidx.room.*
import com.paytrack.simple.data.entity.*
import com.paytrack.simple.data.model.WorkEntryWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface PayTrackDao {
    // WorkEntry
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkEntry(entry: WorkEntryEntity): Long

    @Update
    suspend fun updateWorkEntry(entry: WorkEntryEntity)

    @Delete
    suspend fun deleteWorkEntry(entry: WorkEntryEntity)

    @Transaction
    @Query("SELECT * FROM work_entries ORDER BY date DESC")
    fun getAllWorkEntriesWithDetailsFlow(): Flow<List<WorkEntryWithDetails>>

    @Transaction
    @Query("SELECT * FROM work_entries ORDER BY date DESC")
    suspend fun getAllWorkEntriesWithDetails(): List<WorkEntryWithDetails>

    @Transaction
    @Query("SELECT * FROM work_entries WHERE id = :id")
    suspend fun getWorkEntryWithDetailsById(id: Long): WorkEntryWithDetails?

    @Transaction
    @Query("SELECT * FROM work_entries WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getWorkEntriesWithDetailsInPeriodFlow(startDate: String, endDate: String): Flow<List<WorkEntryWithDetails>>

    // Shift
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShifts(shifts: List<ShiftEntity>)

    @Query("DELETE FROM shifts WHERE workEntryId = :workEntryId")
    suspend fun deleteShiftsByWorkEntryId(workEntryId: Long)

    // Miscellaneous
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMiscellaneous(misc: List<MiscellaneousEntity>)

    @Query("DELETE FROM miscellaneous WHERE workEntryId = :workEntryId")
    suspend fun deleteMiscellaneousByWorkEntryId(workEntryId: Long)

    // Payments
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
    fun getAllPaymentsFlow(): Flow<List<PaymentEntity>>

    // Settings
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: SettingsEntity)

    @Query("SELECT * FROM settings WHERE id = 1")
    fun getSettingsFlow(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettings(): SettingsEntity?
}
