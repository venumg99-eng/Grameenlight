package com.example.grameenlight.data

import androidx.room.TypeConverter
import com.example.grameenlight.model.ComplaintStatus
import com.example.grameenlight.model.PoleStatus

class Converters {
    @TypeConverter
    fun fromPoleStatus(value: PoleStatus): String {
        return value.name
    }

    @TypeConverter
    fun toPoleStatus(value: String): PoleStatus {
        return enumValueOf<PoleStatus>(value)
    }

    @TypeConverter
    fun fromComplaintStatus(value: ComplaintStatus): String {
        return value.name
    }

    @TypeConverter
    fun toComplaintStatus(value: String): ComplaintStatus {
        return enumValueOf<ComplaintStatus>(value)
    }
}
