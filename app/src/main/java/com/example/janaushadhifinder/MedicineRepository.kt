package com.example.janaushadhifinder

import kotlinx.coroutines.flow.Flow

class MedicineRepository(private val userDao: UserDao) {

    fun getSavedMedicines(userId: String): Flow<List<MedicineEntity>> {
        return userDao.getAllMedicinesByUser(userId)
    }

    fun getRefillMedicines(userId: String): Flow<List<MedicineEntity>> {
        return userDao.getRefillMedicinesByUser(userId)
    }

    suspend fun saveMedicine(medicine: MedicineEntity) {
        userDao.insertMedicine(medicine)
    }

    suspend fun updateMedicine(medicine: MedicineEntity) {
        userDao.updateMedicine(medicine)
    }

    suspend fun removeMedicine(medicine: MedicineEntity) {
        userDao.deleteMedicine(medicine)
    }

    suspend fun clearHistory(userId: String) {
        userDao.clearUserMedicines(userId)
    }

    fun getReminders(userId: String): Flow<List<ReminderEntity>> {
        return userDao.getRemindersByUser(userId)
    }

    suspend fun addReminder(reminder: ReminderEntity): Long {
        return userDao.insertReminder(reminder)
    }

    suspend fun removeReminder(reminder: ReminderEntity) {
        userDao.deleteReminder(reminder)
    }
}
