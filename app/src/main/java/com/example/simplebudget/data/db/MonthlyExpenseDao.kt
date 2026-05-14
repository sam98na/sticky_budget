package com.example.simplebudget.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.simplebudget.data.model.MonthlyExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface MonthlyExpenseDao {
    @Query("SELECT * FROM monthly_expenses ORDER BY createdAt ASC")
    fun getAll(): Flow<List<MonthlyExpenseEntity>>

    @Query("SELECT * FROM monthly_expenses ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<MonthlyExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MonthlyExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MonthlyExpenseEntity>)

    @Query("UPDATE monthly_expenses SET label = :label, amount = :amount WHERE id = :id")
    suspend fun update(id: Long, label: String, amount: Double)

    @Query("DELETE FROM monthly_expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM monthly_expenses")
    suspend fun deleteAll()
}
