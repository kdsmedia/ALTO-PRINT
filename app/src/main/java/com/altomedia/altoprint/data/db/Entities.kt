package com.altomedia.altoprint.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "print_jobs")
data class PrintJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String,
    val sourceUri: String?,
    val pageSelection: String? = null,
    val settingsJson: String,
    val pages: Int,
    val copies: Int,
    val status: String,
    val progress: Float,
    val error: String?,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "print_history")
data class PrintHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String,
    val sourceUri: String?,
    val settingsJson: String = "",
    val pageSelection: String? = null,
    val pages: Int = 0,
    val paper: String,
    val copies: Int,
    val colorMode: String,
    val quality: String,
    val status: String,
    val error: String?,
    val printedAt: Long
)

@Entity(tableName = "print_presets")
data class PrintPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val settingsJson: String,
    val createdAt: Long
)
