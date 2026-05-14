package com.example.simplebudget.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subcategories")
internal data class SubcategoryEntity(
    @PrimaryKey val id: Long,
    val parentId: Long,
    val name: String,
    val colorValue: Long,
    val sortOrder: Int = 0
)
