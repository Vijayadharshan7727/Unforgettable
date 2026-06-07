package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.BuildConfig
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AppViewModel(private val repository: AppRepository) : ViewModel() {

    // Tab state (0 -> Home, 1 -> Vehicle, 2 -> Tasks, 3 -> Products, 4 -> Activity)
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    fun selectTab(tabIndex: Int) {
        _currentTab.value = tabIndex
        viewModelScope.launch {
            repository.runSmartNotificationEngine()
        }
    }

    // Pull-to-refresh simulation state
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun triggerRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.runSmartNotificationEngine()
            kotlinx.coroutines.delay(800)
            _isRefreshing.value = false
        }
    }

    // App state flows from Repository
    val userState: StateFlow<UserEntity?> = repository.userFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val fuelLogs: StateFlow<List<FuelLogEntity>> = repository.allFuelLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val travelLogs: StateFlow<List<TravelLogEntity>> = repository.allTravelLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val checklistItems: StateFlow<List<ChecklistItemEntity>> = repository.allChecklistItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Checklist Logs for Today
    private val todayString: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val todayChecklistLogs: StateFlow<List<ChecklistLogEntity>> = repository.getChecklistLogsForDate(todayString)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingReminders: StateFlow<List<ReminderEntity>> = repository.pendingReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReminders: StateFlow<List<ReminderEntity>> = repository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val medicines: StateFlow<List<MedicineEntity>> = repository.allMedicines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayMedicineLogs: StateFlow<List<MedicineLogEntity>> = repository.getMedicineLogsForDate(todayString)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stepsLogs: StateFlow<List<StepsLogEntity>> = repository.allStepsLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vehicles: StateFlow<List<VehicleEntity>> = repository.allVehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySteps: StateFlow<StepsLogEntity?> = repository.getStepsLogForDateFlow(todayString)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            // Check if user table is empty. If so, seed database with default onboarding and sample data
            val u = repository.getUserSync()
            if (u == null) {
                seedInitialData()
            } else {
                repository.runSmartNotificationEngine()
            }
            
            // Seed a welcome message if chat history is empty
            val history = repository.allChatMessages.firstOrNull() ?: emptyList()
            if (history.isEmpty()) {
                repository.insertChatMessage(
                    AiChatMessageEntity(
                        text = "Hello! I am your UNFORGETTABLE Co-pilot. Ask me anything about your vehicles, wellness stats, or plan your next great trip!",
                        sender = "ai"
                    )
                )
            }
        }
    }

    private suspend fun seedInitialData() {
        val now = System.currentTimeMillis()
        val oneDayMs = 24 * 60 * 60 * 1000L

        // 1. Save Initial User with onboardingCompleted = false
        val defaultUser = UserEntity(
            id = 1,
            name = "Vijay",
            weight = 72.5,
            stepGoal = 10000,
            vehicleName = "TVS Raider 125",
            vehicleModel = "Raider 125",
            vehiclePlate = "TN 07 BQ 7227",
            onboardingCompleted = true, // We seed standard so they can explore instantly, settings edits allowed
            petrolAlertPref = true,
            stepsAlertPref = true,
            expiryAlertPref = true
        )
        repository.saveUser(defaultUser)

        // 2. Seed Checklist items
        val wallet = ChecklistItemEntity(label = "Wallet & ID Card", repeatType = "Daily")
        val keys = ChecklistItemEntity(label = "Vehicles Keys", repeatType = "Daily")
        val charger = ChecklistItemEntity(label = "Phone Charger", repeatType = "Daily")
        val bottle = ChecklistItemEntity(label = "Water Bottle (1L)", repeatType = "Daily")
        repository.insertChecklistItem(wallet)
        repository.insertChecklistItem(keys)
        repository.insertChecklistItem(charger)
        repository.insertChecklistItem(bottle)

        // Ticked some today
        // We will postpone ticking logs so user can interactive tick them themselves!
        
        // 3. Seed Medicines
        repository.insertMedicine(MedicineEntity(name = "Multivitamin", dose = "1 caps", timing = "Morning"))
        repository.insertMedicine(MedicineEntity(name = "Omega-3", dose = "1 caps", timing = "Night"))

        // 4. Seed Reminders
        repository.insertReminder(ReminderEntity(title = "Electricity TNEB Bill", datetime = now + (3 * oneDayMs), repeatType = "None", category = "bill", amount = 1200.0))
        repository.insertReminder(ReminderEntity(title = "Semester Final Exam", datetime = now + oneDayMs + (4 * 60 * 60 * 1000), repeatType = "None", category = "appointment"))
        
        // 5. Seed Products
        repository.insertProduct(ProductEntity(name = "Indian Passport", category = "Documents", purchaseDate = now - (365 * oneDayMs), expiryDate = now + (45 * oneDayMs), notes = "Needs renewal soon"))
        repository.insertProduct(ProductEntity(name = "Paracetamol (500mg)", category = "Medicine", purchaseDate = now - (5 * oneDayMs), expiryDate = now + (4 * oneDayMs), notes = "Expired soon! check cabinet"))
        repository.insertProduct(ProductEntity(name = "Nivea Skincare Cream", category = "Skincare", purchaseDate = now - (30 * oneDayMs), expiryDate = now + (25 * oneDayMs), notes = "Daily face usage"))
        repository.insertProduct(ProductEntity(name = "Whole Wheat Bread", category = "Food", purchaseDate = now - (4 * oneDayMs), expiryDate = now - (1 * oneDayMs), notes = "Warning: Expired yesterday"))

        // 6. Seed Fuel logs
        // Log deep history for graph
        repository.insertFuelLog(FuelLogEntity(timestamp = now - (24 * oneDayMs), litres = 7.2, cost = 720.0, odometer = 10120.0, mileageCalculated = 45.0))
        repository.insertFuelLog(FuelLogEntity(timestamp = now - (16 * oneDayMs), litres = 6.8, cost = 680.0, odometer = 10450.0, mileageCalculated = 48.5))
        repository.insertFuelLog(FuelLogEntity(timestamp = now - (8 * oneDayMs), litres = 6.5, cost = 650.0, odometer = 10760.0, mileageCalculated = 47.7))

        // 7. Seed Travel entries
        repository.insertTravelLog(TravelLogEntity(timestamp = now - (7 * oneDayMs), mode = "bike", km = 18.0, fromLocation = "Home", toLocation = "Office"))
        repository.insertTravelLog(TravelLogEntity(timestamp = now - (6 * oneDayMs), mode = "bike", km = 25.0, fromLocation = "Home", toLocation = "Mall"))
        repository.insertTravelLog(TravelLogEntity(timestamp = now - (5 * oneDayMs), mode = "bike", km = 12.0, fromLocation = "Home", toLocation = "Gym"))
        repository.insertTravelLog(TravelLogEntity(timestamp = now - (4 * oneDayMs), mode = "bike", km = 42.0, fromLocation = "Home", toLocation = "Outing"))
        repository.insertTravelLog(TravelLogEntity(timestamp = now - (3 * oneDayMs), mode = "bike", km = 15.0, fromLocation = "Home", toLocation = "Office"))
        repository.insertTravelLog(TravelLogEntity(timestamp = now - (2 * oneDayMs), mode = "walk", km = 4.0, fromLocation = "Park", toLocation = "Gym"))
        repository.insertTravelLog(TravelLogEntity(timestamp = now - (1 * oneDayMs), mode = "bike", km = 35.0, fromLocation = "Home", toLocation = "Relative House"))
        repository.insertTravelLog(TravelLogEntity(timestamp = now, mode = "bike", km = 15.0, fromLocation = "Home", toLocation = "Office"))

        // 8. Seed Step logs (this week)
        for (i in 6 downTo 1) {
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now - (i * oneDayMs)))
            val stepCount = when (i) {
                6 -> 5400
                5 -> 10100 // Goal met!
                4 -> 6000
                3 -> 11200 // Goal met!
                2 -> 9800
                1 -> 10500 // Goal met!
                else -> 8000
            }
            repository.insertStepsLog(
                StepsLogEntity(
                    dateString = dateStr,
                    steps = stepCount,
                    calories = stepCount * 0.04,
                    activeMin = (stepCount / 100) + 15
                )
            )
        }
        
        // Today's base steps
        repository.insertStepsLog(
            StepsLogEntity(
                dateString = todayString,
                steps = 6240,
                calories = 6240 * 0.04,
                activeMin = (6240 / 100) + 15
            )
        )

        // 9. Seed Vehicles
        repository.insertVehicle(
            com.example.data.VehicleEntity(
                name = "TVS Raider 125",
                model = "Raider 125",
                plate = "TN 07 BQ 7227",
                mileage = 45.0,
                nextServiceDate = now + (45 * oneDayMs),
                fuelLevel = 0.85,
                odometer = 10760.0,
                isPrimary = true
            )
        )

        _currentTab.value = 0
        repository.runSmartNotificationEngine()
    }

    // USER ACTIONS
    fun saveUserProfile(name: String, weight: Double, stepGoal: Int, vehicleName: String, vehicleModel: String, vehiclePlate: String, completed: Boolean, monthlySalary: Double = 50000.0) {
        viewModelScope.launch {
            val current = repository.getUserSync() ?: UserEntity()
            val updated = current.copy(
                name = name,
                weight = weight,
                stepGoal = stepGoal,
                vehicleName = vehicleName,
                vehicleModel = vehicleModel,
                vehiclePlate = vehiclePlate,
                onboardingCompleted = completed,
                monthlySalary = monthlySalary
            )
            repository.saveUser(updated)
        }
    }

    fun updateNotificationPreferences(petrol: Boolean, steps: Boolean, expiry: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSync() ?: return@launch
            val updated = current.copy(
                petrolAlertPref = petrol,
                stepsAlertPref = steps,
                expiryAlertPref = expiry
            )
            repository.saveUser(updated)
        }
    }

    // FUEL LOGGING
    fun logPetrolFill(dateMillis: Long, litres: Double, cost: Double, odometer: Double) {
        viewModelScope.launch {
            // Find current previous log to calculate mileage automatically
            val previousLog = repository.getLatestFuelLog()
            val mileage = if (previousLog != null && odometer > previousLog.odometer) {
                (odometer - previousLog.odometer) / litres
            } else {
                45.5 // Default normal fuel mileage
            }

            val newLog = FuelLogEntity(
                timestamp = dateMillis,
                litres = litres,
                cost = cost,
                odometer = odometer,
                mileageCalculated = mileage
            )
            repository.insertFuelLog(newLog)
        }
    }

    fun removeFuelLog(id: Long) {
        viewModelScope.launch {
            repository.deleteFuelLog(id)
            repository.runSmartNotificationEngine()
        }
    }

    // TRAVEL LOGGING
    fun logTravel(dateMillis: Long, mode: String, km: Double, from: String, to: String) {
        viewModelScope.launch {
            repository.insertTravelLog(
                TravelLogEntity(
                    timestamp = dateMillis,
                    mode = mode,
                    km = km,
                    fromLocation = from,
                    toLocation = to
                )
            )
            
            // Tacking on steps directly if they log walking!
            if (mode.lowercase() == "walk") {
                val addedSteps = (km * 1300).toInt() // approx 1300 steps per km
                logDailySteps(addedSteps)
            }
        }
    }

    fun removeTravelLog(id: Long) {
        viewModelScope.launch {
            repository.deleteTravelLog(id)
            repository.runSmartNotificationEngine()
        }
    }

    // CHECKLIST ACTIONS
    fun addChecklistItem(label: String, type: String) {
        viewModelScope.launch {
            repository.insertChecklistItem(
                ChecklistItemEntity(
                    label = label,
                    repeatType = type,
                    active = true
                )
            )
        }
    }

    fun removeChecklistItem(id: Long) {
        viewModelScope.launch {
            repository.archiveChecklistItem(id)
            repository.runSmartNotificationEngine()
        }
    }

    fun toggleChecklistItemToday(itemId: Long, taken: Boolean) {
        viewModelScope.launch {
            repository.insertChecklistLog(
                ChecklistLogEntity(
                    dateString = todayString,
                    itemId = itemId,
                    status = if (taken) "taken" else "skipped"
                )
            )
        }
    }

    // MEDICINE ACTIONS
    fun addMedicine(name: String, dose: String, timing: String) {
        viewModelScope.launch {
            repository.insertMedicine(
                MedicineEntity(
                    name = name,
                    dose = dose,
                    timing = timing,
                    active = true
                )
            )
        }
    }

    fun removeMedicine(id: Long) {
        viewModelScope.launch {
            repository.archiveMedicine(id)
            repository.runSmartNotificationEngine()
        }
    }

    fun toggleMedicineToday(medicineId: Long, taken: Boolean) {
        viewModelScope.launch {
            repository.insertMedicineLog(
                MedicineLogEntity(
                    dateString = todayString,
                    medicineId = medicineId,
                    status = if (taken) "taken" else "skipped"
                )
            )
        }
    }

    // REMINDERS ACTIONS
    fun addReminder(title: String, datetimeMillis: Long, repeatType: String, category: String, amount: Double) {
        viewModelScope.launch {
            repository.insertReminder(
                ReminderEntity(
                    title = title,
                    datetime = datetimeMillis,
                    repeatType = repeatType,
                    category = category,
                    amount = amount,
                    completed = false
                )
            )
        }
    }

    fun completeReminder(id: Long) {
        viewModelScope.launch {
            repository.completeReminder(id)
        }
    }

    fun removeReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
        }
    }

    // PRODUCTS ACTIONS
    fun addProduct(name: String, category: String, purchaseDateMillis: Long, expiryDateMillis: Long, notes: String) {
        viewModelScope.launch {
            repository.insertProduct(
                ProductEntity(
                    name = name,
                    category = category,
                    purchaseDate = purchaseDateMillis,
                    expiryDate = expiryDateMillis,
                    notes = notes
                )
            )
        }
    }

    fun removeProduct(id: Long) {
        viewModelScope.launch {
            repository.deleteProduct(id)
        }
    }

    // STEPS ACTIONS
    fun logDailySteps(additionalSteps: Int) {
        viewModelScope.launch {
            val existing = repository.getStepsLogForDate(todayString)
            if (existing != null) {
                val newSteps = existing.steps + additionalSteps
                val newCalories = newSteps * 0.04
                val newMin = (newSteps / 100) + 15
                repository.insertStepsLog(
                    existing.copy(steps = newSteps, calories = newCalories, activeMin = newMin)
                )
            } else {
                repository.insertStepsLog(
                    StepsLogEntity(
                        dateString = todayString,
                        steps = additionalSteps,
                        calories = additionalSteps * 0.04,
                        activeMin = (additionalSteps / 100) + 15
                    )
                )
            }
        }
    }

    fun changeDailyGoal(newGoal: Int) {
        viewModelScope.launch {
            val current = repository.getUserSync() ?: return@launch
            repository.saveUser(current.copy(stepGoal = newGoal))
        }
    }

    // NOTIFICATIONS
    fun dismissNotification(id: Long) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun markNotifRead(id: Long) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearAllNotifications()
        }
    }

    // SYSTEM RESET
    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllNotifications()
            // Drop entire tables content is done via clean DB actions or re-insert default
            seedInitialData()
        }
    }

    // VEHICLE MANAGEMENT ACTIONS
    fun addVehicle(name: String, model: String, plate: String, mileage: Double, currentOdometer: Double, nextServiceDate: Long, fuelLevel: Double, fuelCapacity: Double = 6.5) {
        viewModelScope.launch {
            val list = repository.allVehicles.firstOrNull() ?: emptyList()
            repository.insertVehicle(
                com.example.data.VehicleEntity(
                    name = name,
                    model = model,
                    plate = plate,
                    mileage = mileage,
                    odometer = currentOdometer,
                    nextServiceDate = nextServiceDate,
                    fuelLevel = fuelLevel,
                    fuelCapacity = fuelCapacity,
                    isPrimary = list.isEmpty()
                )
            )
        }
    }

    fun deleteVehicle(id: Long) {
        viewModelScope.launch {
            repository.deleteVehicle(id)
        }
    }

    fun makeVehiclePrimary(id: Long) {
        viewModelScope.launch {
            val list = repository.allVehicles.firstOrNull() ?: return@launch
            list.forEach { veh ->
                if (veh.id == id && !veh.isPrimary) {
                    repository.insertVehicle(veh.copy(isPrimary = true))
                } else if (veh.id != id && veh.isPrimary) {
                    repository.insertVehicle(veh.copy(isPrimary = false))
                }
            }
        }
    }

    fun updateVehicleSpecs(id: Long, name: String, model: String, plate: String, mileage: Double, odometer: Double, nextServiceDate: Long, fuelLevel: Double, fuelCapacity: Double, isPrimary: Boolean) {
        viewModelScope.launch {
            repository.insertVehicle(
                com.example.data.VehicleEntity(
                    id = id,
                    name = name,
                    model = model,
                    plate = plate,
                    mileage = mileage,
                    odometer = odometer,
                    nextServiceDate = nextServiceDate,
                    fuelLevel = fuelLevel,
                    fuelCapacity = fuelCapacity,
                    isPrimary = isPrimary
                )
            )
        }
    }

    // =============================================================
    // AI CHAT & TRIP PLANNER ACTIONS
    // =============================================================

    val aiChatMessages: StateFlow<List<AiChatMessageEntity>> = repository.allChatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            // Add user message
            val userMsg = AiChatMessageEntity(text = text, sender = "user")
            repository.insertChatMessage(userMsg)

            _isChatLoading.value = true

            // Gather smart system-level context about user's current stats to make AI helpful
            val userProfile = repository.getUserSync()
            val primaryVehicle = repository.allVehicles.firstOrNull()?.find { it.isPrimary }
                ?: repository.allVehicles.firstOrNull()?.firstOrNull()
            
            val todayChecklists = repository.getChecklistLogsForDate(todayString).firstOrNull() ?: emptyList()
            val checklistsTotal = repository.allChecklistItems.firstOrNull()?.size ?: 0
            val stepsToday = repository.getStepsLogForDate(todayString)?.steps ?: 0
            val stepGoal = userProfile?.stepGoal ?: 10000

            val contextBuilder = StringBuilder()
            contextBuilder.append("You are 'UNFORGETTABLE Co-pilot', a personalized assistant companion.\n")
            if (userProfile != null) {
                contextBuilder.append("User Name: ${userProfile.name}\n")
                contextBuilder.append("Daily Step Goal: $stepGoal steps. Today's steps: $stepsToday.\n")
            }
            if (primaryVehicle != null) {
                contextBuilder.append("Primary Vehicle: ${primaryVehicle.name} (${primaryVehicle.model}), Fuel level: ${(primaryVehicle.fuelLevel * 100).toInt()}%, Mileage: ${primaryVehicle.mileage} km/L, Tank Capacity: ${primaryVehicle.fuelCapacity} L.\n")
            }
            contextBuilder.append("Checklist Status Today: ${todayChecklists.size}/$checklistsTotal completed.\n")
            contextBuilder.append("Be highly helpful, motivating, concise, and structured. Focus on vehicle questions, trip prep, checklists, and wellness progress. Respond in clean, clear paragraphs.")

            val systemInstruction = com.example.network.Content(
                parts = listOf(com.example.network.Part(text = contextBuilder.toString()))
            )

            // Accumulate history
            val history = repository.allChatMessages.firstOrNull() ?: emptyList()
            val recentHistory = history.takeLast(15) // window limit

            // Map messages to Gemini Content representation
            val chatContents = recentHistory.map { msg ->
                com.example.network.Content(
                    parts = listOf(com.example.network.Part(text = msg.text)),
                    role = if (msg.sender == "user") "user" else "model"
                )
            }

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val request = com.example.network.GenerateContentRequest(
                    contents = chatContents,
                    systemInstruction = systemInstruction,
                    generationConfig = com.example.network.GenerationConfig(temperature = 0.7f)
                )

                val response = com.example.network.GeminiApiClient.service.generateContent(
                    model = "gemini-3.5-flash",
                    apiKey = apiKey,
                    request = request
                )

                val aiText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "I'm sorry, I couldn't reach my brain center. Please try again in a few seconds."

                val aiMsg = AiChatMessageEntity(text = aiText, sender = "ai")
                repository.insertChatMessage(aiMsg)

            } catch (e: Exception) {
                val errorMsg = AiChatMessageEntity(
                    text = "A connection drop occurred. Make sure your GEMINI_API_KEY is configured in AI Studio secrets, or try again. (${e.localizedMessage})",
                    sender = "ai"
                )
                repository.insertChatMessage(errorMsg)
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            repository.insertChatMessage(
                AiChatMessageEntity(
                    text = "Hello! I am your UNFORGETTABLE Co-pilot. Ask me anything about your vehicles, wellness stats, or plan your next great trip!",
                    sender = "ai"
                )
            )
        }
    }

    // AI Trip Plans
    val aiTripPlans: StateFlow<List<AiTripPlanEntity>> = repository.allTripPlans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isTripPlanning = MutableStateFlow(false)
    val isTripPlanning: StateFlow<Boolean> = _isTripPlanning.asStateFlow()

    fun createTripPlan(destination: String, durationDays: Int, budget: String, vehicleId: Long) {
        if (destination.isBlank() || durationDays <= 0) return
        viewModelScope.launch {
            _isTripPlanning.value = true

            // Query selected vehicle spec
            val chosenVehicle = repository.allVehicles.firstOrNull()?.find { it.id == vehicleId }
                ?: repository.allVehicles.firstOrNull()?.find { it.isPrimary }
                ?: repository.allVehicles.firstOrNull()?.firstOrNull()

            val vehicleInfo = if (chosenVehicle != null) {
                "${chosenVehicle.name} (Mileage: ${chosenVehicle.mileage} km/L, Tank Capacity: ${chosenVehicle.fuelCapacity} L)"
            } else {
                "general specs (no vehicle assigned)"
            }

            val prompt = """
                Plan a detailed road trip details.
                Destination: $destination
                Duration: $durationDays days
                Budget Level: $budget
                Vehicle: $vehicleInfo
                
                Please generate three distinct parts. Wrap each part in clear markers:
                
                [ITINERARY]
                Provide a beautiful day-by-day markdown itinerary including key sights, duration, and roads to explore.
                
                [PACKING]
                Provide a comprehensive markdown checkbox checklist tailored for the destination and duration.
                
                [ESTIMATE]
                Provide realistic road trip calculations:
                1. Estimated round-trip distance (km)
                2. Approximate fuel needed in Liters (using mileage of ${chosenVehicle?.mileage ?: 45.0} km/L)
                3. Total fuel cost estimation (assuming 1.2 USD or 105 INR per liter)
                4. General pre-ride checklist specific to ${chosenVehicle?.name ?: "your vehicle"} (brakes, pressure, fuel levels).
            """.trimIndent()

            val systemInstruction = com.example.network.Content(
                parts = listOf(com.example.network.Part(text = "You are a professional road trip coordinator and automobile logistics system. Produce beautifully structured, markdown-compatible trip planners."))
            )

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val request = com.example.network.GenerateContentRequest(
                    contents = listOf(com.example.network.Content(parts = listOf(com.example.network.Part(text = prompt)))),
                    systemInstruction = systemInstruction,
                    generationConfig = com.example.network.GenerationConfig(temperature = 0.7f)
                )

                val response = com.example.network.GeminiApiClient.service.generateContent(
                    model = "gemini-3.5-flash",
                    apiKey = apiKey,
                    request = request
                )

                val replyText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "Error planning trip."

                // Parse sections
                var itinerary = replyText
                var packing = ""
                var estimate = ""

                if (replyText.contains("[ITINERARY]") || replyText.contains("[PACKING]") || replyText.contains("[ESTIMATE]")) {
                    val itineraryIndex = replyText.indexOf("[ITINERARY]")
                    val packingIndex = replyText.indexOf("[PACKING]")
                    val estimateIndex = replyText.indexOf("[ESTIMATE]")

                    val sortedIndices = listOf(
                        Pair("itinerary", itineraryIndex),
                        Pair("packing", packingIndex),
                        Pair("estimate", estimateIndex)
                    ).filter { it.second != -1 }.sortedBy { it.second }

                    for (i in sortedIndices.indices) {
                        val currentPair = sortedIndices[i]
                        val start = currentPair.second + if (currentPair.first == "itinerary") 11 else if (currentPair.first == "packing") 9 else 10
                        val end = if (i + 1 < sortedIndices.size) sortedIndices[i+1].second else replyText.length
                        val segment = replyText.substring(start, end).trim()
                        when (currentPair.first) {
                            "itinerary" -> itinerary = segment
                            "packing" -> packing = segment
                            "estimate" -> estimate = segment
                        }
                    }
                }

                val tripEntity = AiTripPlanEntity(
                    destination = destination,
                    durationDays = durationDays,
                    budget = budget,
                    generatedItinerary = itinerary,
                    fuelEstimate = estimate.ifBlank { "Distance & Fuel estimate included in itinerary." },
                    packingList = packing.ifBlank { "- Fuel cards & wallet\n- Spare tires / Toolkits\n- Water & light snacks" },
                    selectedVehicleName = chosenVehicle?.name ?: "Default Cruiser"
                )

                repository.insertTripPlan(tripEntity)

            } catch (e: Exception) {
                // Generates friendly local fallback template
                val tripEntity = AiTripPlanEntity(
                    destination = destination,
                    durationDays = durationDays,
                    budget = budget,
                    generatedItinerary = "### Standard Road Trip to $destination\n\n- **Day 1**: Departure & scenic drive. Check-in at hotel and explore nearby regions.\n- **Day 2**: Outdoor trekking, scenic lookouts, and food walks.\n- **Day 3**: Free morning, local shopping, packing up, and safe travel back home.",
                    fuelEstimate = "### Pre-route Checklist\n- Check engine oil levels and health\n- Inspect tyre state & alignment\n- Ensure brake pads are perfect\n\nEstimated Distance: ~320 km\nEstimated Fuel Needed: ~${String.format("%.1f", 320.0 / (chosenVehicle?.mileage ?: 45.0))} L",
                    packingList = "- Identification documents & driver's permit\n- Medical first-aid kit\n- Proper warm wear/gears\n- Spare cash",
                    selectedVehicleName = chosenVehicle?.name ?: "Default Cruiser"
                )
                repository.insertTripPlan(tripEntity)
            } finally {
                _isTripPlanning.value = false
            }
        }
    }

    fun deleteTripPlan(id: Long) {
        viewModelScope.launch {
            repository.deleteTripPlan(id)
        }
    }

    // =============================================================
    // AI TASK & ALERT COMPILER ACTIONS
    // =============================================================

    val aiParsedTask = MutableStateFlow<ParsedAiTask?>(null)
    val isAiTaskCompiling = MutableStateFlow(false)
    val aiTaskError = MutableStateFlow<String?>(null)

    fun compileTaskWithAi(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            isAiTaskCompiling.value = true
            aiTaskError.value = null
            aiParsedTask.value = null
            
            val systemInstruction = """
                You are an AI task and reminder parser. Your job is to extract task, medicine, and reminder information from natural language and return a STRICT JSON object matching this schema:
                {
                  "type": "checklist" | "medicine" | "reminder",
                  "label": "checklist item label if checklist",
                  "repeatType": "Daily" | "Weekdays" | "Custom",
                  "medName": "medicine name if medicine",
                  "medDose": "medicine dose, e.g. 1 tablet, 10ml, 1 capsule",
                  "medTiming": "Morning" | "Afternoon" | "Night",
                  "reminderTitle": "reminder title if reminder",
                  "reminderCategory": "bill" | "appointment" | "personal",
                  "reminderAmount": 100.0,
                  "reminderDelayHours": 24
                }
                Do not include any outer markdown wrappers, thoughts, or comments. Return ONLY raw JSON text.
                If the user asks for medicine, select "medicine" type.
                If they ask for a pack item, checklist, keys, wallet, or custom daily task state, select "checklist".
                Otherwise, select "reminder" and estimate reminderDelayHours (e.g. tomorrow is 24, next Friday is relative to now, default is 2).
            """.trimIndent()
            
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val request = com.example.network.GenerateContentRequest(
                    contents = listOf(com.example.network.Content(parts = listOf(com.example.network.Part(text = prompt)))),
                    systemInstruction = com.example.network.Content(parts = listOf(com.example.network.Part(text = systemInstruction))),
                    generationConfig = com.example.network.GenerationConfig(temperature = 0.1f)
                )

                val response = com.example.network.GeminiApiClient.service.generateContent(
                    model = "gemini-3.5-flash",
                    apiKey = apiKey,
                    request = request
                )

                val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
                val parsed = parseJsonToTask(jsonText)
                if (parsed != null) {
                    aiParsedTask.value = parsed
                } else {
                    aiTaskError.value = "Failed to parse AI output. Make sure you describe a valid reminder, medicine or checklist."
                }
            } catch (e: Exception) {
                aiTaskError.value = "AI compile error: ${e.localizedMessage}"
            } finally {
                isAiTaskCompiling.value = false
            }
        }
    }

    fun confirmAndAddParsedTask(task: ParsedAiTask) {
        viewModelScope.launch {
            when (task.type) {
                "checklist" -> {
                    addChecklistItem(task.label.ifBlank { "New Checklist Item" }, task.repeatType)
                }
                "medicine" -> {
                    addMedicine(task.medName.ifBlank { "New Pill" }, task.medDose, task.medTiming)
                }
                "reminder" -> {
                    val delayMs = task.reminderDelayHours * 60 * 60 * 1000L
                    addReminder(
                        title = task.reminderTitle.ifBlank { "New Reminder" },
                        datetimeMillis = System.currentTimeMillis() + delayMs,
                        repeatType = "Once",
                        category = task.reminderCategory,
                        amount = task.reminderAmount
                    )
                }
            }
            aiParsedTask.value = null
        }
    }

    fun cancelParsedTask() {
        aiParsedTask.value = null
        aiTaskError.value = null
    }
}

// --- AI Task / Reminder DTO ---
data class ParsedAiTask(
    val type: String, // "checklist" | "medicine" | "reminder"
    val label: String = "",
    val repeatType: String = "Daily",
    val medName: String = "",
    val medDose: String = "1 tablet",
    val medTiming: String = "Morning",
    val reminderTitle: String = "",
    val reminderCategory: String = "personal",
    val reminderAmount: Double = 0.0,
    val reminderDelayHours: Int = 2
)

// Regex-based robust parser
fun parseJsonToTask(rawJson: String): ParsedAiTask? {
    try {
        var jsonText = rawJson.trim()
        if (jsonText.startsWith("```")) {
            jsonText = jsonText.substringAfter("```")
            if (jsonText.startsWith("json")) {
                jsonText = jsonText.substringAfter("json")
            }
            jsonText = jsonText.substringBeforeLast("```").trim()
        }
        
        fun extractString(key: String, default: String): String {
            val pattern = "\"$key\"\\s*:\\s*\"([^\"]*)\"".toRegex(RegexOption.IGNORE_CASE)
            return pattern.find(jsonText)?.groupValues?.getOrNull(1) ?: default
        }
        
        fun extractDouble(key: String, default: Double): Double {
            val pattern = "\"$key\"\\s*:\\s*([0-9.]+)".toRegex(RegexOption.IGNORE_CASE)
            return pattern.find(jsonText)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: default
        }
        
        fun extractInt(key: String, default: Int): Int {
            val pattern = "\"$key\"\\s*:\\s*([0-9]+)".toRegex(RegexOption.IGNORE_CASE)
            return pattern.find(jsonText)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: default
        }
        
        val type = extractString("type", "reminder").lowercase()
        val label = extractString("label", "")
        val repeatType = extractString("repeatType", "Daily")
        val medName = extractString("medName", "")
        val medDose = extractString("medDose", "1 tablet")
        val medTiming = extractString("medTiming", "Morning")
        val reminderTitle = extractString("reminderTitle", "")
        val reminderCategory = extractString("reminderCategory", "personal")
        val reminderAmount = extractDouble("reminderAmount", 0.0)
        val reminderDelayHours = extractInt("reminderDelayHours", 2)
        
        return ParsedAiTask(
            type = type,
            label = label,
            repeatType = repeatType,
            medName = medName,
            medDose = medDose,
            medTiming = medTiming,
            reminderTitle = reminderTitle,
            reminderCategory = reminderCategory,
            reminderAmount = reminderAmount,
            reminderDelayHours = reminderDelayHours
        )
    } catch (e: Exception) {
        return null
    }
}
