package com.example.janaushadhifinder

data class Store(
    val id: Int,
    val name: String,
    val address: String,
    val distance: String,
    val isOpen: Boolean,
    val hours: String,
    val latitude: Double,
    val longitude: Double
)
