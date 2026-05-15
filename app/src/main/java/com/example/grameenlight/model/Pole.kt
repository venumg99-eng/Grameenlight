package com.example.grameenlight.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class PoleStatus {
    WORKING,
    FUSED,
    DAYTIME_ON
}

@Entity(tableName = "poles")
data class Pole(
    @PrimaryKey val poleId: String,
    val latitude: Double,
    val longitude: Double,
    val status: PoleStatus
)
