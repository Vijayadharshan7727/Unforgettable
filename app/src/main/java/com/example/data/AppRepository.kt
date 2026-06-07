package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.*

class AppRepository(private val appDao: AppDao) {

    // User Configuration
    val userFlow: Flow<UserEntity?> = appDao.getUserFlow()
    
    suspend fun getUserSync(): UserEntity? = appDao.getUserSync()
    
    suspend fun saveUser(user: UserEntity) {
        appDao.insertUser(user)
        runSmartNotificationEngine()
    }

    // Fuel Logs
    val allFuelLogs: Flow<List<FuelLogEntity>> = appDao.getAllFuelLogs()
    
    suspend fun getLatestFuelLog(): FuelLogEntity? = appDao.getLatestFuelLog()
    
    suspend fun insertFuelLog(log: FuelLogEntity) {
        appDao.insertFuelLog(log)
        runSmartNotificationEngine()
    }
    
    suspend fun deleteFuelLog(id: Long) = appDao.deleteFuelLogById(id)

    // Travel Logs
    val allTravelLogs: Flow<List<TravelLogEntity>> = appDao.getAllTravelLogs()
    
    suspend fun insertTravelLog(log: TravelLogEntity) {
        appDao.insertTravelLog(log)
        runSmartNotificationEngine()
    }
    
    suspend fun deleteTravelLog(id: Long) = appDao.deleteTravelLogById(id)

    // Vehicles Management
    val allVehicles: Flow<List<VehicleEntity>> = appDao.getAllVehicles()

    suspend fun insertVehicle(vehicle: VehicleEntity) {
        appDao.insertVehicle(vehicle)
        runSmartNotificationEngine()
    }

    suspend fun deleteVehicle(id: Long) {
        appDao.deleteVehicleById(id)
        runSmartNotificationEngine()
    }

    // Checklist Items
    val allChecklistItems: Flow<List<ChecklistItemEntity>> = appDao.getAllChecklistItems()
    
    suspend fun insertChecklistItem(item: ChecklistItemEntity) {
        appDao.insertChecklistItem(item)
        runSmartNotificationEngine()
    }
    
    suspend fun archiveChecklistItem(id: Long) = appDao.archiveChecklistItem(id)

    // Checklist Logs
    fun getChecklistLogsForDate(dateString: String): Flow<List<ChecklistLogEntity>> = 
        appDao.getChecklistLogsForDate(dateString)
        
    suspend fun insertChecklistLog(log: ChecklistLogEntity) {
        appDao.insertChecklistLog(log)
        runSmartNotificationEngine()
    }

    // Reminders
    val pendingReminders: Flow<List<ReminderEntity>> = appDao.getPendingReminders()
    val allReminders: Flow<List<ReminderEntity>> = appDao.getAllReminders()
    
    suspend fun insertReminder(reminder: ReminderEntity) {
        appDao.insertReminder(reminder)
        runSmartNotificationEngine()
    }
    
    suspend fun completeReminder(id: Long) {
        appDao.completeReminder(id)
        runSmartNotificationEngine()
    }
    
    suspend fun deleteReminder(id: Long) = appDao.deleteReminderById(id)

    // Medicines
    val allMedicines: Flow<List<MedicineEntity>> = appDao.getAllMedicines()
    
    suspend fun insertMedicine(medicine: MedicineEntity) {
        appDao.insertMedicine(medicine)
        runSmartNotificationEngine()
    }
    
    suspend fun archiveMedicine(id: Long) = appDao.archiveMedicine(id)

    // Medicine Logs
    fun getMedicineLogsForDate(dateString: String): Flow<List<MedicineLogEntity>> = 
        appDao.getMedicineLogsForDate(dateString)
        
    suspend fun insertMedicineLog(log: MedicineLogEntity) {
        appDao.insertMedicineLog(log)
        runSmartNotificationEngine()
    }

    // Products Expiry
    val allProducts: Flow<List<ProductEntity>> = appDao.getAllProducts()
    
    suspend fun insertProduct(product: ProductEntity) {
        appDao.insertProduct(product)
        runSmartNotificationEngine()
    }
    
    suspend fun deleteProduct(id: Long) = appDao.deleteProductById(id)

    // Steps Logs
    val allStepsLogs: Flow<List<StepsLogEntity>> = appDao.getAllStepsLogsFlow()
    
    fun getStepsLogForDateFlow(dateString: String): Flow<StepsLogEntity?> = 
        appDao.getStepsLogForDateFlow(dateString)

    suspend fun getStepsLogForDate(dateString: String): StepsLogEntity? =
        appDao.getStepsLogForDate(dateString)
        
    suspend fun insertStepsLog(log: StepsLogEntity) {
        appDao.insertStepsLog(log)
        runSmartNotificationEngine()
    }

    // Notifications
    val allNotifications: Flow<List<NotificationEntity>> = appDao.getAllNotifications()
    
    suspend fun deleteNotification(id: Long) = appDao.deleteNotificationById(id)
    suspend fun markNotificationAsRead(id: Long) = appDao.markNotificationAsRead(id)
    suspend fun clearAllNotifications() = appDao.clearAllNotifications()

    // --- SMART NOTIFICATION ENGINE ---
    suspend fun runSmartNotificationEngine() {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        
        val sdf = SimpleDateFormat("yyyy-MM-DD", Locale.US)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        
        val user = appDao.getUserSync() ?: return

        // 1. Petrol Alert check
        if (user.petrolAlertPref) {
            val latestFill = appDao.getLatestFuelLog()
            var daysSinceLastFill = 0L
            var totalKmSinceFill = 0.0
            
            if (latestFill != null) {
                daysSinceLastFill = (now - latestFill.timestamp) / (1000 * 60 * 60 * 24)
                
                // Sum kms of travel items after last fill
                val travelLogs = appDao.getAllTravelLogs().firstOrNull() ?: emptyList()
                totalKmSinceFill = travelLogs
                    .filter { it.timestamp > latestFill.timestamp }
                    .sumOf { it.km }
            } else {
                // If they never recorded any fills, maybe no travels logged yet
                daysSinceLastFill = 15L // simulate to prompt initial record!
                totalKmSinceFill = 200.0
            }
            
            val avgFillDistance = 180.0
            if (daysSinceLastFill > 8 || totalKmSinceFill > (avgFillDistance * 0.85)) {
                val message = if (daysSinceLastFill > 8) {
                    "Last filled $daysSinceLastFill days ago — consider refuelling! ⛽"
                } else {
                    "You've travelled ${totalKmSinceFill.toInt()}km since last fill — fuel level is low! ⚠️"
                }
                triggerNotification(message, "petrol")
            }
        }

        // 2. Weekly accumulated travel distance check
        val travelLogs = appDao.getAllTravelLogs().firstOrNull() ?: emptyList()
        val sevenDaysAgo = now - (7L * 24 * 60 * 60 * 1000)
        val weeklyKm = travelLogs
            .filter { it.timestamp >= sevenDaysAgo }
            .sumOf { it.km }
            
        if (weeklyKm > 180.0) {
            triggerNotification("Long travel this week (${weeklyKm.toInt()}km) — petrol check recommended! 🏍️", "travel")
        }

        // 3. Expiry Alert check
        if (user.expiryAlertPref) {
            val products = appDao.getAllProducts().firstOrNull() ?: emptyList()
            var expiringCount = 0
            for (p in products) {
                val diffDays = (p.expiryDate - now) / (1000 * 60 * 60 * 24)
                if (diffDays in 0..7) {
                    expiringCount++
                }
                
                // Specific high level document highlight (like passport)
                if (p.name.lowercase().contains("passport") && diffDays in 0..45) {
                    triggerNotification("Passport expires in ${diffDays.toInt()} days — renew soon! 📄", "expiry")
                }
            }
            
            if (expiringCount > 0) {
                triggerNotification("$expiringCount absolute essentials are expiring this week! Check Expiry Panel. 💊", "expiry")
            }
        }

        // 4. Tasks & Checks alert
        val checklistItems = appDao.getAllChecklistItems().firstOrNull() ?: emptyList()
        val checklistLogs = appDao.getChecklistLogsForDate(todayStr).firstOrNull() ?: emptyList()
        val uncompletedTasks = checklistItems.size - checklistLogs.size
        
        if (uncompletedTasks > 0 && currentHour >= 9) {
            triggerNotification("Morning checklist: $uncompletedTasks essential item(s) pending. Double check! 🎒", "task")
        }

        // 5. Steps check for late hours
        if (user.stepsAlertPref) {
            val stepLogToday = appDao.getStepsLogForDate(todayStr)
            val stepsToday = stepLogToday?.steps ?: 0
            if (stepsToday < 3000 && currentHour >= 19) {
                triggerNotification("Steps < 3,000 for today. Time for a refreshing night walk! 🚶", "steps")
            }
        }

        // 6. Streak check (motivational)
        val stepsLogsSorted = appDao.getAllStepsLogsSync()
        var streak = 0
        for (log in stepsLogsSorted) {
            if (log.steps >= user.stepGoal) {
                streak++
            } else {
                break
            }
        }
        if (streak >= 5) {
            triggerNotification("You hit your step goal $streak days in a row! 🏆 Keep it going!", "streak")
        }
    }

    private suspend fun triggerNotification(message: String, type: String) {
        // Simple deduplication - check if the notification already exists and is unread
        val notifications = appDao.getAllNotifications().firstOrNull() ?: emptyList()
        val alreadyExists = notifications.any { it.message == message && !it.read }
        if (!alreadyExists) {
            appDao.insertNotification(
                NotificationEntity(
                    message = message,
                    type = type,
                    timestamp = System.currentTimeMillis(),
                    read = false
                )
            )
        }
    }

    // AI Chat History
    val allChatMessages: Flow<List<AiChatMessageEntity>> = appDao.getAllChatMessages()
    suspend fun insertChatMessage(msg: AiChatMessageEntity) = appDao.insertChatMessage(msg)
    suspend fun clearChatHistory() = appDao.clearChatHistory()

    // AI Trip Plans
    val allTripPlans: Flow<List<AiTripPlanEntity>> = appDao.getAllTripPlans()
    suspend fun insertTripPlan(trip: AiTripPlanEntity) = appDao.insertTripPlan(trip)
    suspend fun deleteTripPlan(id: Long) = appDao.deleteTripPlanById(id)
}
