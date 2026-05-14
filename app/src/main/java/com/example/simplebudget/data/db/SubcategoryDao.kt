package com.example.simplebudget.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.simplebudget.data.model.SubcategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface SubcategoryDao {
    @Query("SELECT * FROM subcategories ORDER BY parentId ASC, sortOrder ASC, id ASC")
    fun getAll(): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM subcategories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SubcategoryEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM subcategories WHERE parentId = :parentId")
    suspend fun maxSortOrderForParent(parentId: Long): Int

    @Query("UPDATE subcategories SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubcategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SubcategoryEntity>)

    @Query("DELETE FROM subcategories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM subcategories WHERE parentId = :parentId")
    suspend fun deleteByParentId(parentId: Long)

    @Query("DELETE FROM subcategories")
    suspend fun deleteAll()

    @Query("SELECT MAX(id) FROM subcategories")
    suspend fun maxId(): Long?
}
