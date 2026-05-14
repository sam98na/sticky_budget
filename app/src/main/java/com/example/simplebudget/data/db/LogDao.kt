package com.example.simplebudget.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.simplebudget.data.model.LogEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface LogDao {
    @Query("SELECT * FROM logs ORDER BY dateEpochDay ASC, createdAt ASC")
    fun getAll(): Flow<List<LogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<LogEntity>)

    @Query("DELETE FROM logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM logs")
    suspend fun deleteAll()

    @Query("UPDATE logs SET amount = :amount, note = :note WHERE id = :id")
    suspend fun updateLog(id: Long, amount: Double, note: String)
}
