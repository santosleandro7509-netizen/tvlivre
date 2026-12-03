package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val number: String,
    val shortNum: String,
    val name: String,
    val category: String,
    val description: String,
    val logoUrl: String,
    val streamUrl: String,
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

enum class StreamHealth {
    UNKNOWN,
    TESTING,
    ONLINE,
    OFFLINE_OR_SIMULATED
}
