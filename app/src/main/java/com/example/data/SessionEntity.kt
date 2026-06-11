package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

@Entity(tableName = "ecg_sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val duration: Int, // in seconds
    val avgBpm: Double,
    val hrvRmssd: Double,
    val normalCount: Int,
    val svebCount: Int,
    val vebCount: Int,
    val fusionCount: Int,
    val gemmaReport: String?,
    val rawSignal: List<Float>
)

class DataConverters {
    @TypeConverter
    fun fromFloatList(list: List<Float>?): String {
        return list?.joinToString(",") ?: ""
    }

    @TypeConverter
    fun toFloatList(data: String?): List<Float> {
        if (data.isNullOrEmpty()) return emptyList()
        return data.split(",").mapNotNull { it.toFloatOrNull() }
    }
}
