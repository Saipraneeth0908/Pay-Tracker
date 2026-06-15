package com.paytrack.simple.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paytrack.simple.data.database.PayTrackDatabase
import com.paytrack.simple.data.entity.*
import com.paytrack.simple.data.model.WorkEntryWithDetails
import com.paytrack.simple.data.repository.PayTrackRepository
import com.paytrack.simple.util.DateTimeUtils
import com.paytrack.simple.util.ParsedWorkDay
import com.paytrack.simple.util.SmartParser
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class PayTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PayTrackRepository

    // Base flows from Repository
    val allWorkEntries: StateFlow<List<WorkEntryWithDetails>>
    val allPayments: StateFlow<List<PaymentEntity>>
    val settings: StateFlow<SettingsEntity>

    // Filtering & Searching flows
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedMonthFilter = MutableStateFlow<String?> (null) // Format: "yyyy-MM" or null for all
    val selectedMonthFilter = _selectedMonthFilter.asStateFlow()

    private val _customPeriodStart = MutableStateFlow("")
    val customPeriodStart = _customPeriodStart.asStateFlow()

    private val _customPeriodEnd = MutableStateFlow("")
    val customPeriodEnd = _customPeriodEnd.asStateFlow()

    // Smart Import previews
    private val _parsedImportPreviews = MutableStateFlow<List<ParsedWorkDay>>(emptyList())
    val parsedImportPreviews = _parsedImportPreviews.asStateFlow()

    // Currently selected WorkEntry for edit/detail
    private val _editingWorkEntry = MutableStateFlow<WorkEntryWithDetails?>(null)
    val editingWorkEntry = _editingWorkEntry.asStateFlow()

    init {
        val database = PayTrackDatabase.getDatabase(application)
        repository = PayTrackRepository(database.dao())

        // Initializing states
        allWorkEntries = repository.allWorkEntriesFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allPayments = repository.allPaymentsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Initialize default settings database entry if missing
        val defaultSettings = SettingsEntity()
        settings = repository.settingsFlow
            .filterNotNull()
            .onStart {
                // Ensure settings is initialized in database
                viewModelScope.launch {
                    repository.getSettings()
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = defaultSettings
            )
    }

    // Settings
    fun updateSettings(updatedSettings: SettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(updatedSettings)
        }
    }

    // Work Entries addition/editing
    fun setEditingEntry(entry: WorkEntryWithDetails?) {
        _editingWorkEntry.value = entry
    }

    fun saveWorkEntry(
        date: String,
        dayOfWeek: String,
        isAlone: Boolean,
        hourlyRate: Double,
        notes: String,
        shifts: List<ShiftEntity>,
        miscellaneous: List<MiscellaneousEntity>
    ) {
        viewModelScope.launch {
            val entryId = _editingWorkEntry.value?.entry?.id ?: 0L
            val entry = WorkEntryEntity(
                id = entryId,
                date = date,
                dayOfWeek = dayOfWeek,
                isAlone = isAlone,
                hourlyRate = hourlyRate,
                notes = notes
            )
            repository.insertOrUpdateWorkEntry(entry, shifts, miscellaneous)
            _editingWorkEntry.value = null
        }
    }

    fun deleteWorkEntry(entry: WorkEntryEntity) {
        viewModelScope.launch {
            repository.deleteWorkEntry(entry)
        }
    }

    // Core Metrics Calculations based on StateFlow inputs
    val dashboardMetrics = combine(allWorkEntries, allPayments, settings) { entries, payments, settingsObj ->
        var totalMinutes = 0
        var totalNormalMinutes = 0
        var totalAloneMinutes = 0
        var grossPay = 0.0
        var totalMisc = 0.0

        // Weekly / Pay Period filtering
        val calendar = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        
        // This Week Limits (Monday to Sunday)
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        val weekStart = sdf.format(calendar.time)
        calendar.add(Calendar.DAY_OF_WEEK, 6)
        val weekEnd = sdf.format(calendar.time)

        var thisWeekGross = 0.0
        var thisWeekHours = 0.0

        // Determine Pay Period Limits
        val currentPeriodStart: String
        val currentPeriodEnd: String
        calendar.time = Date() // Reset to now

        when (settingsObj.defaultPayPeriodType) {
            "weekly" -> {
                calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                currentPeriodStart = sdf.format(calendar.time)
                calendar.add(Calendar.DAY_OF_WEEK, 6)
                currentPeriodEnd = sdf.format(calendar.time)
            }
            "biweekly" -> {
                // Biweekly standard relative pay periods
                val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
                if (dayOfMonth <= 15) {
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    currentPeriodStart = sdf.format(calendar.time)
                    calendar.set(Calendar.DAY_OF_MONTH, 15)
                    currentPeriodEnd = sdf.format(calendar.time)
                } else {
                    calendar.set(Calendar.DAY_OF_MONTH, 16)
                    currentPeriodStart = sdf.format(calendar.time)
                    val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    calendar.set(Calendar.DAY_OF_MONTH, maxDay)
                    currentPeriodEnd = sdf.format(calendar.time)
                }
            }
            else -> {
                // Default custom period can use current month
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                currentPeriodStart = sdf.format(calendar.time)
                val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                calendar.set(Calendar.DAY_OF_MONTH, maxDay)
                currentPeriodEnd = sdf.format(calendar.time)
            }
        }

        var payPeriodGross = 0.0
        var payPeriodHours = 0.0

        for (item in entries) {
            var dayMinutes = 0
            for (sh in item.shifts) {
                val sm = DateTimeUtils.parseTimeToMinutes(sh.startTime)
                val em = DateTimeUtils.parseTimeToMinutes(sh.endTime)
                dayMinutes += DateTimeUtils.calculateDurationMinutes(sm, em)
            }

            totalMinutes += dayMinutes
            if (item.entry.isAlone) {
                totalAloneMinutes += dayMinutes
            } else {
                totalNormalMinutes += dayMinutes
            }

            val dec = DateTimeUtils.calculateDecimalHours(dayMinutes, settingsObj.roundingMethod)
            val baseDayPay = dec * item.entry.hourlyRate
            grossPay += baseDayPay
            totalMisc += item.miscellaneous.sumOf { it.amount }

            // Check if in "this week"
            if (item.entry.date in weekStart..weekEnd) {
                thisWeekGross += baseDayPay + item.miscellaneous.sumOf { it.amount }
                thisWeekHours += dec
            }

            // Check if in "current pay period"
            if (item.entry.date in currentPeriodStart..currentPeriodEnd) {
                payPeriodGross += baseDayPay + item.miscellaneous.sumOf { it.amount }
                payPeriodHours += dec
            }
        }

        val totalAmountPaid = payments.sumOf { it.amountPaid }
        val grandTotalEarnings = grossPay + totalMisc
        val remainingDue = grandTotalEarnings - totalAmountPaid

        DashboardMetrics(
            totalHours = DateTimeUtils.calculateDecimalHours(totalMinutes, settingsObj.roundingMethod),
            normalHours = DateTimeUtils.calculateDecimalHours(totalNormalMinutes, settingsObj.roundingMethod),
            aloneHours = DateTimeUtils.calculateDecimalHours(totalAloneMinutes, settingsObj.roundingMethod),
            grossPay = grossPay,
            miscellaneousAmount = totalMisc,
            totalPaid = totalAmountPaid,
            remainingDue = remainingDue,
            weekTotal = thisWeekGross,
            weekHours = thisWeekHours,
            payPeriodTotal = payPeriodGross,
            payPeriodHours = payPeriodHours,
            payPeriodLabel = "${DateTimeUtils.formatDisplayDate(currentPeriodStart).split(",")[1].trim()} - ${DateTimeUtils.formatDisplayDate(currentPeriodEnd).split(",")[1].trim()}"
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardMetrics()
    )

    // Payments
    fun addPayment(paymentDate: String, start: String, end: String, amount: Double, notes: String) {
        viewModelScope.launch {
            val payment = PaymentEntity(
                paymentDate = paymentDate,
                payPeriodStartDate = start,
                payPeriodEndDate = end,
                amountPaid = amount,
                notes = notes
            )
            repository.insertPayment(payment)
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
        }
    }

    // Filters and search logic
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setMonthFilter(month: String?) {
        _selectedMonthFilter.value = month
    }

    fun setCustomPeriodRange(start: String, end: String) {
        _customPeriodStart.value = start
        _customPeriodEnd.value = end
    }

    /**
     * Filtered work entries matching current searches, month filters, and custom active periods.
     */
    val filteredWorkEntries = combine(
        allWorkEntries,
        _searchQuery,
        _selectedMonthFilter,
        _customPeriodStart,
        _customPeriodEnd
    ) { entries, query, month, start, end ->
        var list = entries

        if (query.isNotEmpty()) {
            list = list.filter {
                it.entry.notes.contains(query, ignoreCase = true) ||
                it.entry.dayOfWeek.contains(query, ignoreCase = true) ||
                it.entry.date.contains(query) ||
                it.miscellaneous.any { m -> m.description.contains(query, ignoreCase = true) }
            }
        }

        if (month != null) {
            list = list.filter { it.entry.date.startsWith(month) }
        } else if (start.isNotEmpty() && end.isNotEmpty()) {
            list = list.filter { it.entry.date in start..end }
        }

        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Smart Raw Import parsing
    fun parseRawTextImport(text: String) {
        viewModelScope.launch {
            val previews = SmartParser.parseRawText(text)
            _parsedImportPreviews.value = previews
        }
    }

    fun saveImportedPreviews(previews: List<ParsedWorkDay>) {
        viewModelScope.launch {
            val settingsObj = repository.getSettings()
            for (p in previews) {
                if (p.isUncertain) continue // skip save on uncertain ones, must keep or edit

                val hourlyRate = if (p.isAlone) settingsObj.aloneHourlyRate else settingsObj.normalHourlyRate
                val entry = WorkEntryEntity(
                    date = p.date,
                    dayOfWeek = p.dayOfWeek,
                    isAlone = p.isAlone,
                    hourlyRate = hourlyRate,
                    notes = p.notes
                )

                // Map parsed shifts
                val shiftEntities = p.shifts.map {
                    ShiftEntity(
                        workEntryId = 0L, // inserted by repo
                        startTime = it.startTime,
                        endTime = it.endTime
                    )
                }

                repository.insertOrUpdateWorkEntry(entry, shiftEntities, emptyList())
            }
            // Clear previews after importing
            _parsedImportPreviews.value = emptyList()
        }
    }

    fun clearImportPreviews() {
        _parsedImportPreviews.value = emptyList()
    }
}

// Data Classes for holding states cleanly
data class DashboardMetrics(
    val totalHours: Double = 0.0,
    val normalHours: Double = 0.0,
    val aloneHours: Double = 0.0,
    val grossPay: Double = 0.0,
    val miscellaneousAmount: Double = 0.0,
    val totalPaid: Double = 0.0,
    val remainingDue: Double = 0.0,
    val weekTotal: Double = 0.0,
    val weekHours: Double = 0.0,
    val payPeriodTotal: Double = 0.0,
    val payPeriodHours: Double = 0.0,
    val payPeriodLabel: String = ""
)

@Suppress("UNCHECKED_CAST")
class PayTrackViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PayTrackViewModel::class.java)) {
            return PayTrackViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
