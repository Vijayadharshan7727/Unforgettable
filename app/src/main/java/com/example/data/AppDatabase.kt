package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Vijay",
    val weight: Double = 70.0,
    val stepGoal: Int = 10000,
    val vehicleName: String = "Vespa SXL 150",
    val vehicleModel: String = "SXL 150",
    val vehiclePlate: String = "TN 01 AB 1234",
    val onboardingCompleted: Boolean = false,
    val petrolAlertPref: Boolean = true,
    val stepsAlertPref: Boolean = true,
    val expiryAlertPref: Boolean = true,
    val monthlySalary: Double = 50000.0
)

@Entity(tableName = "fuel_logs")
data class FuelLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long, // Date of fill
    val litres: Double,
    val cost: Double,
    val odometer: Double,
    val mileageCalculated: Double
)

@Entity(tableName = "travel_logs")
data class TravelLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long, // Date of travel
    val mode: String, // bike, car, walk, bus
    val km: Double,
    val fromLocation: String = "",
    val toLocation: String = ""
)

@Entity(tableName = "checklist_items")
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val repeatType: String = "Daily", // Daily, Weekdays, Custom
    val active: Boolean = true
)

@Entity(tableName = "checklist_logs")
data class ChecklistLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateString: String, // YYYY-MM-DD
    val itemId: Long,
    val status: String // taken, skipped
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val datetime: Long, // due timestamp
    val repeatType: String = "None", // None, Daily, Weekly
    val category: String, // bill, appointment, personal, medicine
    val amount: Double = 0.0, // Bill amount or pending charges if any
    val completed: Boolean = false
)

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dose: String = "1 tablet",
    val timing: String, // Morning, Afternoon, Night
    val active: Boolean = true
)

@Entity(tableName = "medicine_logs")
data class MedicineLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateString: String, // YYYY-MM-DD
    val medicineId: Long,
    val status: String // taken, skipped
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // Medicine, Food, Skincare, Documents, Subscriptions, Other
    val purchaseDate: Long,
    val expiryDate: Long,
    val notes: String = ""
)

@Entity(tableName = "steps_logs")
data class StepsLogEntity(
    @PrimaryKey val dateString: String, // YYYY-MM-DD
    val steps: Int,
    val calories: Double,
    val activeMin: Int
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val message: String,
    val type: String, // petrol, steps, expiry, task, travel, streak
    val timestamp: Long,
    val read: Boolean = false
)

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val model: String = "",
    val plate: String = "",
    val mileage: Double = 45.0, // average mileage (km/l)
    val nextServiceDate: Long = System.currentTimeMillis() + 60L * 24 * 60 * 60 * 1000, // By default 60 days
    val fuelLevel: Double = 0.5, // 0.0 to 1.0 (defaults to 50%)
    val odometer: Double = 10000.0,
    val fuelCapacity: Double = 6.5, // Litres capacity
    val isPrimary: Boolean = false
)

@Entity(tableName = "ai_chat_messages")
data class AiChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val sender: String, // "user" or "ai"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_trip_plans")
data class AiTripPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val destination: String,
    val durationDays: Int,
    val budget: String = "Medium",
    val generatedItinerary: String, // markdown or text format from Gemini
    val fuelEstimate: String = "", // Estimated fuel needed
    val packingList: String = "", // packing list markdown list
    val selectedVehicleName: String = "",
    val timestamp: Long = System.currentTimeMillis()
)


@Dao
interface AppDao {
    // User configuration
    @Query("SELECT * FROM users WHERE id = 1 LIMIT 1")
    fun getUserFlow(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = 1 LIMIT 1")
    suspend fun getUserSync(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    // Vehicles
    @Query("SELECT * FROM vehicles ORDER BY id ASC")
    fun getAllVehicles(): Flow<List<VehicleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteVehicleById(id: Long)

    // Fuel logs
    @Query("SELECT * FROM fuel_logs ORDER BY timestamp DESC")
    fun getAllFuelLogs(): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestFuelLog(): FuelLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelLog(log: FuelLogEntity)

    @Query("DELETE FROM fuel_logs WHERE id = :id")
    suspend fun deleteFuelLogById(id: Long)

    // Travel logs
    @Query("SELECT * FROM travel_logs ORDER BY timestamp DESC")
    fun getAllTravelLogs(): Flow<List<TravelLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTravelLog(log: TravelLogEntity)

    @Query("DELETE FROM travel_logs WHERE id = :id")
    suspend fun deleteTravelLogById(id: Long)

    // Checklist Items
    @Query("SELECT * FROM checklist_items WHERE active = 1")
    fun getAllChecklistItems(): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(item: ChecklistItemEntity)

    @Query("UPDATE checklist_items SET active = 0 WHERE id = :id")
    suspend fun archiveChecklistItem(id: Long)

    // Checklist logs
    @Query("SELECT * FROM checklist_logs WHERE dateString = :dateString")
    fun getChecklistLogsForDate(dateString: String): Flow<List<ChecklistLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistLog(log: ChecklistLogEntity)

    // Reminders
    @Query("SELECT * FROM reminders WHERE completed = 0 ORDER BY datetime ASC")
    fun getPendingReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY datetime ASC")
    fun getAllReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity)

    @Query("UPDATE reminders SET completed = 1 WHERE id = :id")
    suspend fun completeReminder(id: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    // Medicines
    @Query("SELECT * FROM medicines WHERE active = 1")
    fun getAllMedicines(): Flow<List<MedicineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity)

    @Query("UPDATE medicines SET active = 0 WHERE id = :id")
    suspend fun archiveMedicine(id: Long)

    // Medicine logs
    @Query("SELECT * FROM medicine_logs WHERE dateString = :dateString")
    fun getMedicineLogsForDate(dateString: String): Flow<List<MedicineLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicineLog(log: MedicineLogEntity)

    // Products
    @Query("SELECT * FROM products ORDER BY expiryDate ASC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    // Steps log
    @Query("SELECT * FROM steps_logs ORDER BY dateString DESC")
    fun getAllStepsLogsFlow(): Flow<List<StepsLogEntity>>

    @Query("SELECT * FROM steps_logs ORDER BY dateString DESC")
    suspend fun getAllStepsLogsSync(): List<StepsLogEntity>

    @Query("SELECT * FROM steps_logs WHERE dateString = :dateString LIMIT 1")
    suspend fun getStepsLogForDate(dateString: String): StepsLogEntity?

    @Query("SELECT * FROM steps_logs WHERE dateString = :dateString LIMIT 1")
    fun getStepsLogForDateFlow(dateString: String): Flow<StepsLogEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStepsLog(log: StepsLogEntity)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notif: NotificationEntity)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotificationById(id: Long)

    @Query("UPDATE notifications SET read = 1 WHERE id = :id")
    suspend fun markNotificationAsRead(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()

    // AI Chat History
    @Query("SELECT * FROM ai_chat_messages ORDER BY timestamp ASC")
    fun getAllChatMessages(): Flow<List<AiChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: AiChatMessageEntity)

    @Query("DELETE FROM ai_chat_messages")
    suspend fun clearChatHistory()

    // AI Trip Plans
    @Query("SELECT * FROM ai_trip_plans ORDER BY timestamp DESC")
    fun getAllTripPlans(): Flow<List<AiTripPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTripPlan(trip: AiTripPlanEntity)

    @Query("DELETE FROM ai_trip_plans WHERE id = :id")
    suspend fun deleteTripPlanById(id: Long)
}

@Database(
    entities = [
        UserEntity::class,
        FuelLogEntity::class,
        TravelLogEntity::class,
        ChecklistItemEntity::class,
        ChecklistLogEntity::class,
        ReminderEntity::class,
        MedicineEntity::class,
        MedicineLogEntity::class,
        ProductEntity::class,
        StepsLogEntity::class,
        NotificationEntity::class,
        VehicleEntity::class,
        AiChatMessageEntity::class,
        AiTripPlanEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
}
