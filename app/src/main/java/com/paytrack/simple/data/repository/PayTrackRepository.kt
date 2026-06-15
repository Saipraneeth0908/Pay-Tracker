package com.paytrack.simple.data.repository

import com.paytrack.simple.data.dao.PayTrackDao
import com.paytrack.simple.data.entity.*
import com.paytrack.simple.data.model.WorkEntryWithDetails
import kotlinx.coroutines.flow.Flow

class PayTrackRepository(private val dao: PayTrackDao) {

    val allWorkEntriesFlow: Flow<List<WorkEntryWithDetails>> = dao.getAllWorkEntriesWithDetailsFlow()
    val allPaymentsFlow: Flow<List<PaymentEntity>> = dao.getAllPaymentsFlow()
    val settingsFlow: Flow<SettingsEntity?> = dao.getSettingsFlow()

    suspend fun getSettings(): SettingsEntity {
        var settings = dao.getSettings()
        if (settings == null) {
            settings = SettingsEntity()
            dao.insertSettings(settings)
        }
        return settings
    }

    suspend fun saveSettings(settings: SettingsEntity) {
        dao.insertSettings(settings)
    }

    suspend fun getWorkEntryById(id: Long): WorkEntryWithDetails? {
        return dao.getWorkEntryWithDetailsById(id)
    }

    suspend fun insertOrUpdateWorkEntry(
        entry: WorkEntryEntity,
        shifts: List<ShiftEntity>,
        miscellaneous: List<MiscellaneousEntity>
    ): Long {
        val entryId = dao.insertWorkEntry(entry)

        // Delete existing relationships before inserting new ones to support updates cleanly
        dao.deleteShiftsByWorkEntryId(entryId)
        if (shifts.isNotEmpty()) {
            val shiftsWithId = shifts.map { it.copy(workEntryId = entryId) }
            dao.insertShifts(shiftsWithId)
        }

        dao.deleteMiscellaneousByWorkEntryId(entryId)
        if (miscellaneous.isNotEmpty()) {
            val miscWithId = miscellaneous.map { it.copy(workEntryId = entryId) }
            dao.insertMiscellaneous(miscWithId)
        }

        return entryId
    }

    suspend fun deleteWorkEntry(entry: WorkEntryEntity) {
        // Foreign key cascades handle deleting child shifts and miscellaneous items
        dao.deleteWorkEntry(entry)
    }

    suspend fun insertPayment(payment: PaymentEntity): Long {
        return dao.insertPayment(payment)
    }

    suspend fun updatePayment(payment: PaymentEntity) {
        dao.updatePayment(payment)
    }

    suspend fun deletePayment(payment: PaymentEntity) {
        dao.deletePayment(payment)
    }
}
