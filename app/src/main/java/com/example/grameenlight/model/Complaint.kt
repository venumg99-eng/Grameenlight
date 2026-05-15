package com.example.grameenlight.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ComplaintStatus {
    PENDING,
    ASSIGNED,
    FIXED
}

@Entity(tableName = "complaints")
data class Complaint(
    @PrimaryKey val complaintId: String,
    val poleId: String,
    val issueType: String,
    val status: ComplaintStatus,
    val timestamp: Long
)
