package com.example.data.sql

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RiderGpsWaypointDao {
    @Query("SELECT * FROM rider_gps_waypoints WHERE businessId = :businessId ORDER BY recordedAtMillis ASC")
    fun observeWaypointsForBusiness(businessId: String): Flow<List<RiderGpsWaypointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaypoint(waypoint: RiderGpsWaypointEntity)

    @Query("DELETE FROM rider_gps_waypoints WHERE businessId = :businessId AND riderId = :riderId")
    suspend fun clearForRider(businessId: String, riderId: String)
}

@Dao
interface AnalyzedDocumentDao {
    @Query("SELECT * FROM analyzed_documents WHERE businessId = :businessId ORDER BY analyzedAtMillis DESC")
    fun observeDocumentsForBusiness(businessId: String): Flow<List<AnalyzedDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: AnalyzedDocumentEntity)

    @Query("DELETE FROM analyzed_documents WHERE id = :docId")
    suspend fun deleteDocumentById(docId: String)
}

@Dao
interface SqlOrderSnapshotDao {
    @Query("SELECT * FROM sql_order_snapshots WHERE businessId = :businessId ORDER BY syncedAtMillis DESC")
    fun observeOrderSnapshots(businessId: String): Flow<List<SqlOrderSnapshotEntity>>

    @Query(
        """
        SELECT 
            COUNT(*) AS totalOrders,
            SUM(CASE WHEN orderStatus = 'COMPLETED' THEN 1 ELSE 0 END) AS completedOrders,
            COALESCE(SUM(CASE WHEN orderStatus != 'CANCELLED' THEN totalKobo ELSE 0 END), 0) AS totalSalesKobo,
            COALESCE(SUM(CASE WHEN orderStatus != 'CANCELLED' THEN amountPaidKobo ELSE 0 END), 0) AS totalPaidKobo,
            COALESCE(SUM(CASE WHEN orderStatus != 'CANCELLED' THEN outstandingKobo ELSE 0 END), 0) AS totalOutstandingKobo
        FROM sql_order_snapshots
        WHERE businessId = :businessId
        """
    )
    fun observeMetrics(businessId: String): Flow<SqlOrderMetricsTuple>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SqlOrderSnapshotEntity>)

    @Query("DELETE FROM sql_order_snapshots WHERE businessId = :businessId")
    suspend fun clearBusinessSnapshots(businessId: String)
}

@Dao
interface SqlSyncEventDao {
    @Query("SELECT * FROM sql_sync_events WHERE businessId = :businessId ORDER BY createdAtMillis DESC LIMIT 20")
    fun observeRecentEvents(businessId: String): Flow<List<SqlSyncEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: SqlSyncEventEntity)
}
