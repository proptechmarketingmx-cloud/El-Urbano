package com.elurbano.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_reports")
data class PendingReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val routeId: String,
    val reportType: String,
    val hourlyPseudonym: String,
    val timestamp: Long,
    val zone: String,
    val createdAtMillis: Long
)
