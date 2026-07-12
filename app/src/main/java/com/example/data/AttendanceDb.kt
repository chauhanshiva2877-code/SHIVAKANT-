package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ==========================================
// 1. Database Entities
// ==========================================

@Entity(tableName = "attendance_records")
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateString: String, // YYYY-MM-DD
    val shiftType: String,  // "Day Shift", "Night Shift", "Off Day"
    val workLocation: String, // e.g. "HQ Office", "Remote", "Pinned Location"
    val overtimeHours: Double = 0.0,
    val comment: String = ""
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // Single profile row
    val name: String = "Rakhi Chauhan",
    val designation: String = "Software Engineer",
    val companyName: String = "SK Industries",
    val monthlyBaseSalary: Double = 2500.0,
    val useDarkMode: Boolean = false
)

@Entity(tableName = "advance_payments")
data class AdvancePayment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val dateString: String, // YYYY-MM-DD
    val description: String = ""
)

@Entity(tableName = "hr_connections")
data class HrConnection(
    @PrimaryKey val id: Int = 1, // Single HR row
    val hrEmail: String = "",
    val inviteCode: String = "",
    val isLinked: Boolean = false
)

// ==========================================
// 2. Data Access Object (DAO)
// ==========================================

@Dao
interface AppDao {
    // Attendance Records
    @Query("SELECT * FROM attendance_records ORDER BY dateString DESC")
    fun getAllAttendanceRecords(): Flow<List<AttendanceRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceRecord(record: AttendanceRecord)

    @Delete
    suspend fun deleteAttendanceRecord(record: AttendanceRecord)

    @Query("DELETE FROM attendance_records WHERE dateString = :dateString")
    suspend fun deleteAttendanceRecordByDate(dateString: String)

    @Query("SELECT * FROM attendance_records WHERE dateString = :dateString LIMIT 1")
    suspend fun getAttendanceRecordByDate(dateString: String): AttendanceRecord?

    // User Profile
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileOneShot(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)

    // Advance Payments
    @Query("SELECT * FROM advance_payments ORDER BY dateString DESC")
    fun getAllAdvancePayments(): Flow<List<AdvancePayment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdvancePayment(payment: AdvancePayment)

    @Delete
    suspend fun deleteAdvancePayment(payment: AdvancePayment)

    // HR Connections
    @Query("SELECT * FROM hr_connections WHERE id = 1 LIMIT 1")
    fun getHrConnection(): Flow<HrConnection?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHrConnection(connection: HrConnection)
}

// ==========================================
// 3. App Database
// ==========================================

@Database(
    entities = [AttendanceRecord::class, UserProfile::class, AdvancePayment::class, HrConnection::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sk_attendance_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// ==========================================
// 4. App Repository
// ==========================================

class AppRepository(private val appDao: AppDao) {
    val allAttendanceRecords: Flow<List<AttendanceRecord>> = appDao.getAllAttendanceRecords()
    val userProfile: Flow<UserProfile?> = appDao.getUserProfile()
    val allAdvancePayments: Flow<List<AdvancePayment>> = appDao.getAllAdvancePayments()
    val hrConnection: Flow<HrConnection?> = appDao.getHrConnection()

    suspend fun getAttendanceRecordByDate(dateString: String): AttendanceRecord? {
        return appDao.getAttendanceRecordByDate(dateString)
    }

    suspend fun insertAttendanceRecord(record: AttendanceRecord) {
        appDao.insertAttendanceRecord(record)
    }

    suspend fun deleteAttendanceRecord(record: AttendanceRecord) {
        appDao.deleteAttendanceRecord(record)
    }

    suspend fun deleteAttendanceRecordByDate(dateString: String) {
        appDao.deleteAttendanceRecordByDate(dateString)
    }

    suspend fun getUserProfileOneShot(): UserProfile {
        return appDao.getUserProfileOneShot() ?: UserProfile()
    }

    suspend fun insertUserProfile(profile: UserProfile) {
        appDao.insertUserProfile(profile)
    }

    suspend fun insertAdvancePayment(payment: AdvancePayment) {
        appDao.insertAdvancePayment(payment)
    }

    suspend fun deleteAdvancePayment(payment: AdvancePayment) {
        appDao.deleteAdvancePayment(payment)
    }

    suspend fun insertHrConnection(connection: HrConnection) {
        appDao.insertHrConnection(connection)
    }
}
