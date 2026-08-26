package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.TaskLabel
import kotlinx.coroutines.flow.Flow

@Dao
interface LabelDao {
    @Query("SELECT * FROM labels ORDER BY name ASC")
    fun getAllLabelsFlow(): Flow<List<TaskLabel>>

    @Query("SELECT * FROM labels")
    suspend fun getAllLabelsList(): List<TaskLabel>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLabel(label: TaskLabel): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(labels: List<TaskLabel>)

    @Update
    suspend fun updateLabel(label: TaskLabel)

    @Delete
    suspend fun deleteLabel(label: TaskLabel)

    @Query("DELETE FROM labels WHERE id = :id")
    suspend fun deleteLabelById(id: Long)

    @Query("DELETE FROM labels")
    suspend fun clearAll()
}
