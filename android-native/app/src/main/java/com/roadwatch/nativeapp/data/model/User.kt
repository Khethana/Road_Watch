package com.roadwatch.nativeapp.data.model

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "citizen",
    val avatar: String = "",
    val ward: String = "Unknown",
    val joinedDate: String = ""
)
