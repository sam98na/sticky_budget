package com.example.simplebudget.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "logs")
internal data class LogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val subcategoryId: Long,
    val subcategoryName: String,
    val colorValue: Long,
    val amount: Double,
    val note: String,
    val createdAt: Long
)
