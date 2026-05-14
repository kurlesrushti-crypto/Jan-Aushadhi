package com.example.janaushadhifinder

data class Medicine(
    val id: Int,
    val brandName: String,
    val genericName: String,
    val brandPrice: Double,
    val genericPrice: Double,
    val category: String
) {
    val savings: Double
        get() = brandPrice - genericPrice
        
    val savingsPercentage: Int
        get() = if (brandPrice > 0) ((savings / brandPrice) * 100).toInt() else 0
}
