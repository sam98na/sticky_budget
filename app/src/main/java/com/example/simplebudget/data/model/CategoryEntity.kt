package com.example.simplebudget.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
internal data class CategoryEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val colorValue: Long,
    val sortOrder: Int = 0
)
