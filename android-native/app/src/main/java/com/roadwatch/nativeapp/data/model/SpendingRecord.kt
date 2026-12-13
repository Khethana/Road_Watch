package com.roadwatch.nativeapp.data.model

data class SpendingRecord(
    val id: String = "",
    val month: String = "", // e.g., "Jan", "Feb"
    val allocated: Double = 0.0,
    val spent: Double = 0.0,
    val contractor: String = "",
    val area: String = "",
    val project: String = "",
    val status: String = "ongoing" // completed, ongoing, delayed
)
