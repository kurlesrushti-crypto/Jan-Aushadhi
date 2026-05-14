package com.example.janaushadhifinder

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    
    // --- Medicine Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity)

    @Query("SELECT * FROM user_medicines WHERE userId = :userId")
    fun getAllMedicinesByUser(userId: String): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM user_medicines WHERE userId = :userId AND isRefill = 1")
    fun getRefillMedicinesByUser(userId: String): Flow<List<MedicineEntity>>

    @Update
    suspend fun updateMedicine(medicine: MedicineEntity)

    @Delete
    suspend fun deleteMedicine(medicine: MedicineEntity)

    @Query("DELETE FROM user_medicines WHERE userId = :userId")
    suspend fun clearUserMedicines(userId: String)

    // --- Reminder Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Query("SELECT * FROM user_reminders WHERE userId = :userId ORDER BY timeInMillis ASC")
    fun getRemindersByUser(userId: String): Flow<List<ReminderEntity>>

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    // --- User Operations ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: User): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?
}
