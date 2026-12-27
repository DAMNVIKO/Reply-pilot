package com.example.data.sql

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rider_gps_waypoints",
    indices = [
        Index(value = ["businessId", "riderId", "recordedAtMillis"]),
        Index(value = ["businessId", "deliveryId"])
    ]
)
data class RiderGpsWaypointEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val riderId: String,
    val deliveryId: String? = null,
    val city: String,
    val zone: String,
    val lat: Double,
    val lng: Double,
    val speedKmh: Long,
    val trackingStatus: String,
    val recordedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "analyzed_documents",
    indices = [Index(value = ["businessId", "analyzedAtMillis"])]
)
data class AnalyzedDocumentEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val documentTitle: String,
    val documentType: String,
    val executiveSummary: String,
    val keyPointsJson: String,
    val extractedFieldsJson: String,
    val suggestedAction: String,
    val extractedContextText: String,
    val modelUsed: String,
    val analyzedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sql_order_snapshots",
    indices = [Index(value = ["businessId", "orderStatus"])]
)
data class SqlOrderSnapshotEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val orderNumber: String,
    val customerName: String,
    val orderStatus: String,
    val paymentStatus: String,
    val totalKobo: Long,
    val amountPaidKobo: Long,
    val outstandingKobo: Long,
    val deliveryState: String,
    val syncedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sql_sync_events",
    indices = [Index(value = ["businessId", "createdAtMillis"])]
)
data class SqlSyncEventEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val eventType: String,
    val rowCount: Int,
    val detail: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class SqlOrderMetricsTuple(
    val totalOrders: Int = 0,
    val completedOrders: Int = 0,
    val totalSalesKobo: Long = 0L,
    val totalPaidKobo: Long = 0L,
    val totalOutstandingKobo: Long = 0L
)
