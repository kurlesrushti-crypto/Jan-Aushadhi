package com.example.janaushadhifinder

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String,
    val brandPrice: Double,
    val genericPrice: Double,
    val quantity: Int = 1,
    val isRefill: Boolean, // true for refill list, false for general saved items
    val userId: String // Email or phone of the user
)

@Entity(tableName = "user_reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val medicineName: String,
    val timeInMillis: Long,
    val formattedTime: String,
    val formattedDate: String,
    val userId: String
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey val email: String,
    val password: String
)
