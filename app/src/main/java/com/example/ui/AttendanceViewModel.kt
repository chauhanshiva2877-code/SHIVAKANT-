package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AppRepository

    // Central state fields
    val attendanceRecords: StateFlow<List<AttendanceRecord>>
    val userProfile: StateFlow<UserProfile>
    val advancePayments: StateFlow<List<AdvancePayment>>
    val hrConnection: StateFlow<HrConnection>

    // Navigation and UX state
    private val _currentTab = MutableStateFlow("home") // "home", "profile", "analytics", "hr"
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    private val _currentRole = MutableStateFlow("Employee") // "Employee", "HR Manager"
    val currentRole: StateFlow<String> = _currentRole.asStateFlow()

    private val _selectedDate = MutableStateFlow("") // "YYYY-MM-DD"
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _currentMonthYear = MutableStateFlow("") // "yyyy-MM" e.g., "2026-07"
    val currentMonthYear: StateFlow<String> = _currentMonthYear.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(database.appDao())

        // Set initial selected date to today
        val todayCalendar = Calendar.getInstance()
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val sdfMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        _selectedDate.value = sdfDate.format(todayCalendar.time)
        _currentMonthYear.value = sdfMonth.format(todayCalendar.time)

        // Flows from database
        attendanceRecords = repository.allAttendanceRecords.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        userProfile = repository.userProfile.map { it ?: UserProfile() }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserProfile()
        )

        advancePayments = repository.allAdvancePayments.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        hrConnection = repository.hrConnection.map { it ?: HrConnection() }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HrConnection()
        )

        // Run profile check
        viewModelScope.launch {
            val existing = repository.getUserProfileOneShot()
            if (existing == null) {
                // Pre-seed an initial profile so we don't start empty
                repository.insertUserProfile(UserProfile())
            }
        }
    }

    // Tab Navigation
    fun setTab(tab: String) {
        _currentTab.value = tab
    }

    // Role switcher
    fun setRole(role: String) {
        _currentRole.value = role
    }

    // Date Management
    fun selectDate(dateString: String) {
        _selectedDate.value = dateString
        // Extract month/year from selected date
        try {
            val parts = dateString.split("-")
            if (parts.size >= 2) {
                _currentMonthYear.value = "${parts[0]}-${parts[1]}"
            }
        } catch (e: Exception) {
            // fallback
        }
    }

    fun selectMonthYear(monthYearString: String) {
        _currentMonthYear.value = monthYearString
    }

    // Mark or update attendance record
    fun logShift(shiftType: String, location: String, otHours: Double, comment: String = "") {
        viewModelScope.launch {
            val dateStr = _selectedDate.value
            val existing = repository.getAttendanceRecordByDate(dateStr)
            val record = AttendanceRecord(
                id = existing?.id ?: 0,
                dateString = dateStr,
                shiftType = shiftType,
                workLocation = location,
                overtimeHours = otHours,
                comment = comment
            )
            repository.insertAttendanceRecord(record)
        }
    }

    // Delete attendance record
    fun deleteShiftForSelectedDate() {
        viewModelScope.launch {
            repository.deleteAttendanceRecordByDate(_selectedDate.value)
        }
    }

    // Update profile details
    fun updateProfile(name: String, designation: String, companyName: String, baseSalary: Double, useDarkMode: Boolean) {
        viewModelScope.launch {
            val updated = UserProfile(
                id = 1,
                name = name,
                designation = designation,
                companyName = companyName,
                monthlyBaseSalary = baseSalary,
                useDarkMode = useDarkMode
            )
            repository.insertUserProfile(updated)
        }
    }

    // Advance Salary Ledger
    fun addAdvancePayment(amount: Double, dateStr: String, description: String) {
        viewModelScope.launch {
            val payment = AdvancePayment(
                amount = amount,
                dateString = dateStr,
                description = description
            )
            repository.insertAdvancePayment(payment)
        }
    }

    fun deleteAdvancePayment(payment: AdvancePayment) {
        viewModelScope.launch {
            repository.deleteAdvancePayment(payment)
        }
    }

    // HR Connections
    fun connectHr(email: String, inviteCode: String) {
        viewModelScope.launch {
            val connection = HrConnection(
                id = 1,
                hrEmail = email,
                inviteCode = inviteCode,
                isLinked = email.isNotEmpty() && inviteCode.isNotEmpty()
            )
            repository.insertHrConnection(connection)
        }
    }

    fun disconnectHr() {
        viewModelScope.launch {
            repository.insertHrConnection(HrConnection(id = 1, hrEmail = "", inviteCode = "", isLinked = false))
        }
    }

    // Calculations & Statistics
    fun getHourlyRate(baseSalary: Double): Double {
        // Standard assumption: 160 working hours per month (40 hours/week * 4 weeks)
        return baseSalary / 160.0
    }

    fun getOtHourlyRate(baseSalary: Double): Double {
        // 1.5x multiplier for overtime premium
        return getHourlyRate(baseSalary) * 1.5
    }

    // Factory Class
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AttendanceViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return AttendanceViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
