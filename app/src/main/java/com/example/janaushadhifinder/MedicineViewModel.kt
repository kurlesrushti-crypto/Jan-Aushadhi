package com.example.janaushadhifinder

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.nio.charset.Charset
import java.util.Locale

data class InventoryItem(
    val medicine: Medicine,
    val quantity: Int = 1
)

class MedicineViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: MedicineRepository
    private val sessionManager: SessionManager = SessionManager(application)
    
    private val _currentUserId = MutableStateFlow(sessionManager.getUserId() ?: "")
    val currentUserId: StateFlow<String> = _currentUserId

    // Cache of all medicines for easy access across screens
    private val _allMedicines = MutableLiveData<List<Medicine>>(emptyList())
    val allMedicines: LiveData<List<Medicine>> = _allMedicines

    init {
        Log.d("FinderDebug", "ViewModel Initialized. Current User: ${_currentUserId.value}")
        val userDao = AppDatabase.getDatabase(application).userDao()
        repository = MedicineRepository(userDao)
        
        loadAllMedicines(application)
        
        // Force database wake-up
        viewModelScope.launch(Dispatchers.IO) {
            try {
                userDao.getAllMedicinesByUser("init_check")
                Log.d("FinderDebug", "Database connection successful")
            } catch (e: Exception) {
                Log.e("FinderDebug", "Database Error: ${e.message}")
            }
        }
    }

    private fun loadAllMedicines(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val inputStream = context.assets.open("medicines.json")
                val size = inputStream.available()
                val buffer = ByteArray(size)
                inputStream.read(buffer)
                inputStream.close()
                
                val jsonString = String(buffer, Charset.defaultCharset())
                val jsonArray = org.json.JSONArray(jsonString)
                val list = mutableListOf<Medicine>()

                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    list.add(
                        Medicine(
                            id = jsonObject.getInt("id"),
                            brandName = jsonObject.getString("brandName"),
                            genericName = jsonObject.getString("genericName"),
                            brandPrice = jsonObject.getDouble("brandPrice"),
                            genericPrice = jsonObject.getDouble("genericPrice"),
                            category = jsonObject.getString("category")
                        )
                    )
                }
                _allMedicines.postValue(list.sortedBy { it.brandName })
                Log.d("FinderDebug", "Loaded ${list.size} medicines into ViewModel")
            } catch (e: Exception) {
                Log.e("FinderDebug", "Error loading medicines: ${e.message}")
            }
        }
    }

    // --- User Profile Logic ---
    val currentUserName: LiveData<String> = _currentUserId.map { email ->
        if (email.contains("@")) {
            email.substringBefore("@").uppercase(Locale.getDefault())
        } else {
            email.uppercase(Locale.getDefault())
        }
    }.asLiveData()

    // --- Store Locator Logic ---
    private val _allStores = MutableStateFlow(listOf(
        Store(1, "Hubballi Main PMBJK", "Opp KIMS Hospital, PB Road, Hubballi", "0.5 KM", true, "08:00 AM - 10:00 PM", 15.3524, 75.1328),
        Store(2, "Vidya Nagar Kendra", "Vidya Nagar Main Road, Hubballi", "2.1 KM", true, "09:00 AM - 09:00 PM", 15.3700, 75.1200),
        Store(3, "Unkal Lake Kendra", "Near Unkal Lake, Hubballi", "1.8 KM", false, "10:00 AM - 08:00 PM", 15.3850, 75.1150),
        Store(4, "Chetana Colony PMBJK", "Chetana Colony, Hubballi", "3.4 KM", true, "09:00 AM - 09:30 PM", 15.3400, 75.1450),
        Store(5, "Indiranagar Kendra", "12th Main, HAL 2nd Stage, Bangalore", "1.2 KM", true, "09:00 AM - 09:00 PM", 12.9716, 77.6412),
        Store(6, "Whitefield Kendra", "Hope Farm Junction, Bangalore", "4.5 KM", false, "10:00 AM - 07:00 PM", 12.9845, 77.7521),
        Store(7, "HSR Layout Kendra", "27th Main, Bangalore", "3.1 KM", true, "09:00 AM - 10:00 PM", 12.9128, 77.6387),
        Store(8, "Hebbal PMBJK", "Outer Ring Road, Bangalore", "8.5 KM", true, "09:00 AM - 09:00 PM", 13.0358, 77.5970)
    ))

    private val _storeSearchQuery = MutableStateFlow("")
    val storeSearchQuery: StateFlow<String> = _storeSearchQuery

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredStores: StateFlow<List<Store>> = combine(_allStores, _storeSearchQuery) { stores, query ->
        if (query.isBlank()) stores
        else {
            val lowerQuery = query.lowercase(Locale.getDefault()).trim()
            stores.filter { 
                it.name.lowercase(Locale.getDefault()).contains(lowerQuery) ||
                it.address.lowercase(Locale.getDefault()).contains(lowerQuery) ||
                calculateSimilarity(it.name.lowercase(), lowerQuery) > 0.6
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateStoreSearch(query: String) {
        _storeSearchQuery.value = query
    }

    // Saved Medicines (Savings Hub)
    @OptIn(ExperimentalCoroutinesApi::class)
    val savedMedicines: LiveData<List<MedicineEntity>> = _currentUserId.flatMapLatest { userId ->
        if (userId.isEmpty()) flowOf(emptyList())
        else repository.getSavedMedicines(userId)
    }.asLiveData()

    // Calculated Savings Percentage
    val averageSavingsPercentage: LiveData<Int> = savedMedicines.map { list ->
        if (list.isEmpty()) 0
        else {
            val totalBranded = list.sumOf { it.brandPrice * it.quantity }
            val totalGeneric = list.sumOf { it.genericPrice * it.quantity }
            if (totalBranded == 0.0) 0
            else (((totalBranded - totalGeneric) / totalBranded) * 100).toInt()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val refillMedicines: LiveData<List<MedicineEntity>> = _currentUserId.flatMapLatest { userId ->
        repository.getRefillMedicines(userId)
    }.asLiveData()

    @OptIn(ExperimentalCoroutinesApi::class)
    val reminders: LiveData<List<ReminderEntity>> = _currentUserId.flatMapLatest { userId ->
        repository.getReminders(userId)
    }.asLiveData()

    // --- Session Management ---
    fun loginUser(userId: String) {
        sessionManager.saveUserSession(userId)
        _currentUserId.value = userId
    }

    fun logoutUser() {
        sessionManager.clearSession()
        _currentUserId.value = ""
    }

    // --- Logic for Savings Hub ---
    
    fun saveMedicine(medicine: Medicine, isRefill: Boolean = false) {
        val userId = _currentUserId.value
        if (userId.isEmpty()) {
            Log.e("FinderDebug", "Cannot save: No user logged in")
            return
        }
        
        viewModelScope.launch(Dispatchers.IO) {
            Log.d("FinderDebug", "Saving ${medicine.brandName} for user $userId")
            val entity = MedicineEntity(
                name = medicine.brandName,
                category = medicine.category,
                brandPrice = medicine.brandPrice,
                genericPrice = medicine.genericPrice,
                isRefill = isRefill,
                userId = userId
            )
            repository.saveMedicine(entity)
        }
    }

    fun removeMedicine(entity: MedicineEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeMedicine(entity)
        }
    }

    fun updateMedicineQuantity(entity: MedicineEntity, delta: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val newQty = maxOf(1, entity.quantity + delta)
            if (newQty != entity.quantity) {
                val updatedEntity = entity.copy(quantity = newQty)
                repository.updateMedicine(updatedEntity)
                Log.d("FinderDebug", "Updated ${entity.name} quantity from ${entity.quantity} to $newQty")
            }
        }
    }

    fun clearUserHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory(_currentUserId.value)
        }
    }

    fun calculateTotalSavings(list: List<MedicineEntity>): Double {
        return list.sumOf { (it.brandPrice - it.genericPrice) * it.quantity }
    }

    fun calculateAverageSavingsPercentage(): Int {
        val list = savedMedicines.value ?: return 0
        if (list.isEmpty()) return 0
        val totalBranded = list.sumOf { it.brandPrice * it.quantity }
        val totalGeneric = list.sumOf { it.genericPrice * it.quantity }
        if (totalBranded == 0.0) return 0
        return (((totalBranded - totalGeneric) / totalBranded) * 100).toInt()
    }

    // --- Reminders Logic (Room + AlarmManager) ---
    
    fun addReminder(name: String, timeInMillis: Long, formattedDate: String, formattedTime: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val reminder = ReminderEntity(
                medicineName = name,
                timeInMillis = timeInMillis,
                formattedDate = formattedDate,
                formattedTime = formattedTime,
                userId = _currentUserId.value
            )
            val id = repository.addReminder(reminder)
            scheduleAlarm(reminder.copy(id = id.toInt()))
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeReminder(reminder)
            cancelAlarm(reminder)
        }
    }

    private fun scheduleAlarm(reminder: ReminderEntity) {
        val alarmManager = getApplication<Application>().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(getApplication(), ReminderBroadcastReceiver::class.java).apply {
            putExtra("medicine_name", reminder.medicineName)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            reminder.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminder.timeInMillis,
            pendingIntent
        )
    }

    private fun cancelAlarm(reminder: ReminderEntity) {
        val alarmManager = getApplication<Application>().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(getApplication(), ReminderBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            reminder.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    // --- Fuzzy Search Logic ---
    
    fun performFuzzySearch(query: String, allMedicines: List<Medicine>): List<Medicine> {
        if (query.isBlank()) return allMedicines
        val lowerQuery = query.lowercase(Locale.getDefault()).trim()
        
        return allMedicines.map { medicine ->
            val brand = medicine.brandName.lowercase(Locale.getDefault())
            val generic = medicine.genericName.lowercase(Locale.getDefault())
            val containsScore = if (brand.contains(lowerQuery) || generic.contains(lowerQuery)) 1.0 else 0.0
            val brandSim = calculateSimilarity(brand, lowerQuery)
            val genericSim = calculateSimilarity(generic, lowerQuery)
            val fuzzyScore = maxOf(brandSim, genericSim)
            val finalScore = if (containsScore > 0) 1.0 + containsScore else fuzzyScore
            medicine to finalScore
        }
        .filter { it.second >= 0.7 }
        .sortedByDescending { it.second }
        .map { it.first }
    }

    private fun calculateSimilarity(s1: String, s2: String): Double {
        if (s1 == s2) return 1.0
        if (s1.isEmpty() || s2.isEmpty()) return 0.0
        val distance = calculateLevenshteinDistance(s1.take(s2.length + 2), s2)
        val maxLength = maxOf(s1.take(s2.length + 2).length, s2.length)
        return 1.0 - (distance.toDouble() / maxLength)
    }

    private fun calculateLevenshteinDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }
        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j
        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
            }
        }
        return dp[s1.length][s2.length]
    }
}
