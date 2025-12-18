package com.example.ricediseaseapp2.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(record: HistoryRecord)

    // Lấy tất cả, sắp xếp cái mới nhất lên đầu
    @Query("SELECT * FROM history_table ORDER BY id DESC")
    fun getAllHistory(): Flow<List<HistoryRecord>>

    @Query("DELETE FROM history_table")
    suspend fun deleteAll()
}