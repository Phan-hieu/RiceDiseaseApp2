package com.example.ricediseaseapp2.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history_table")
data class HistoryRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val diseaseName: String,
    val imagePath: String,
    val confidence: String, // Lưu chuỗi phần trăm (VD: "95.5%")
    val date: String

)