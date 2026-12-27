package com.example.data.sql

import androidx.room.withTransaction
import com.example.data.model.Business
import com.example.data.model.Order
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SqlOperationalRepository(
    private val db: ReplyPilotSqlDatabase
) {
    private val waypointDao = db.riderGpsWaypointDao()
    private val docDao = db.analyzedDocumentDao()
    private val orderSnapshotDao = db.sqlOrderSnapshotDao()
    private val syncEventDao = db.sqlSyncEventDao()

    fun observeWaypoints(businessId: String): Flow<List<RiderGpsWaypointEntity>> =
        waypointDao.observeWaypointsForBusiness(businessId)

    fun observeAnalyzedDocuments(businessId: String): Flow<List<AnalyzedDocumentEntity>> =
        docDao.observeDocumentsForBusiness(businessId)

    fun observeOrderSnapshots(businessId: String): Flow<List<SqlOrderSnapshotEntity>> =
        orderSnapshotDao.observeOrderSnapshots(businessId)

    fun observeOrderMetrics(businessId: String): Flow<SqlOrderMetricsTuple> =
        orderSnapshotDao.observeMetrics(businessId)

    fun observeSyncEvents(businessId: String): Flow<List<SqlSyncEventEntity>> =
        syncEventDao.observeRecentEvents(businessId)

    suspend fun recordRiderWaypoint(
        businessId: String,
        riderId: String,
        deliveryId: String?,
        city: String,
        zone: String,
        lat: Double,
        lng: Double,
        speedKmh: Long,
        trackingStatus: String
    ) {
        waypointDao.insertWaypoint(
            RiderGpsWaypointEntity(
                id = "wp_${UUID.randomUUID().toString().take(12)}",
                businessId = businessId,
                riderId = riderId,
                deliveryId = deliveryId,
                city = city,
                zone = zone,
                lat = lat,
                lng = lng,
                speedKmh = speedKmh,
                trackingStatus = trackingStatus,
                recordedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearRiderWaypoints(businessId: String, riderId: String) {
        waypointDao.clearForRider(businessId, riderId)
    }

    suspend fun saveAnalyzedDocument(entity: AnalyzedDocumentEntity) {
        db.withTransaction {
            docDao.insertDocument(entity)
            syncEventDao.insertEvent(
                SqlSyncEventEntity(
                    id = "sync_${UUID.randomUUID().toString().take(12)}",
                    businessId = entity.businessId,
                    eventType = "DOC_ANALYSIS_SAVED",
                    rowCount = 1,
                    detail = "${entity.fileName} (${entity.documentType})"
                )
            )
        }
    }

    suspend fun deleteAnalyzedDocument(docId: String) {
        docDao.deleteDocumentById(docId)
    }

    suspend fun syncOrdersToSql(businessId: String, orders: List<Order>, triggerLabel: String = "WORKSPACE_SYNC") {
        val now = System.currentTimeMillis()
        val entities = orders.map { o ->
            SqlOrderSnapshotEntity(
                id = o.id,
                businessId = businessId,
                orderNumber = o.orderNumber,
                customerName = o.customerName,
                orderStatus = o.orderStatus,
                paymentStatus = o.paymentStatus,
                totalKobo = o.totalKobo,
                amountPaidKobo = o.amountPaidKobo,
                outstandingKobo = o.outstandingKobo,
                deliveryState = o.deliveryState ?: "Lagos",
                syncedAtMillis = now
            )
        }
        db.withTransaction {
            orderSnapshotDao.clearBusinessSnapshots(businessId)
            if (entities.isNotEmpty()) {
                orderSnapshotDao.upsertAll(entities)
            }
            syncEventDao.insertEvent(
                SqlSyncEventEntity(
                    id = "sync_${UUID.randomUUID().toString().take(12)}",
                    businessId = businessId,
                    eventType = triggerLabel,
                    rowCount = entities.size,
                    detail = "Synced ${entities.size} order rows to SQLite cache"
                )
            )
        }
    }

    suspend fun clearAllLocalSqlData() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        db.clearAllTables()
    }

    companion object {
        fun sqlEscape(value: String?): String {
            if (value == null) return "NULL"
            return "'${value.replace("'", "''")}'"
        }

        fun buildPostgresCompatibleSqlDump(
            business: Business,
            orders: List<SqlOrderSnapshotEntity>,
            waypoints: List<RiderGpsWaypointEntity>,
            documents: List<AnalyzedDocumentEntity>
        ): String = buildString {
            appendLine("-- ReplyPilot PostgreSQL / SQLite Operational Export")
            appendLine("-- Business: ${business.name} (${business.id})")
            appendLine("CREATE TABLE IF NOT EXISTS sql_order_snapshots (")
            appendLine("  id VARCHAR(128) PRIMARY KEY,")
            appendLine("  business_id VARCHAR(128) NOT NULL,")
            appendLine("  order_number VARCHAR(64) NOT NULL,")
            appendLine("  customer_name TEXT NOT NULL,")
            appendLine("  order_status VARCHAR(32) NOT NULL,")
            appendLine("  payment_status VARCHAR(32) NOT NULL,")
            appendLine("  total_kobo BIGINT NOT NULL,")
            appendLine("  amount_paid_kobo BIGINT NOT NULL,")
            appendLine("  outstanding_kobo BIGINT NOT NULL,")
            appendLine("  delivery_state VARCHAR(64) NOT NULL,")
            appendLine("  synced_at_millis BIGINT NOT NULL")
            appendLine(");")
            appendLine()
            appendLine("CREATE TABLE IF NOT EXISTS rider_gps_waypoints (")
            appendLine("  id VARCHAR(128) PRIMARY KEY,")
            appendLine("  business_id VARCHAR(128) NOT NULL,")
            appendLine("  rider_id VARCHAR(128) NOT NULL,")
            appendLine("  delivery_id VARCHAR(128),")
            appendLine("  city VARCHAR(64) NOT NULL,")
            appendLine("  zone TEXT NOT NULL,")
            appendLine("  lat DOUBLE PRECISION NOT NULL,")
            appendLine("  lng DOUBLE PRECISION NOT NULL,")
            appendLine("  speed_kmh BIGINT NOT NULL,")
            appendLine("  tracking_status VARCHAR(32) NOT NULL,")
            appendLine("  recorded_at_millis BIGINT NOT NULL")
            appendLine(");")
            appendLine()
            appendLine("CREATE TABLE IF NOT EXISTS analyzed_documents (")
            appendLine("  id VARCHAR(128) PRIMARY KEY,")
            appendLine("  business_id VARCHAR(128) NOT NULL,")
            appendLine("  file_name TEXT NOT NULL,")
            appendLine("  mime_type VARCHAR(255) NOT NULL,")
            appendLine("  file_size_bytes BIGINT NOT NULL,")
            appendLine("  document_title TEXT NOT NULL,")
            appendLine("  document_type VARCHAR(64) NOT NULL,")
            appendLine("  executive_summary TEXT NOT NULL,")
            appendLine("  model_used VARCHAR(64) NOT NULL,")
            appendLine("  analyzed_at_millis BIGINT NOT NULL")
            appendLine(");")
            appendLine()
            orders.forEach { o ->
                appendLine(
                    "INSERT INTO sql_order_snapshots VALUES (${sqlEscape(o.id)}, ${sqlEscape(o.businessId)}, ${sqlEscape(o.orderNumber)}, ${sqlEscape(o.customerName)}, ${sqlEscape(o.orderStatus)}, ${sqlEscape(o.paymentStatus)}, ${o.totalKobo}, ${o.amountPaidKobo}, ${o.outstandingKobo}, ${sqlEscape(o.deliveryState)}, ${o.syncedAtMillis}) ON CONFLICT (id) DO NOTHING;"
                )
            }
            waypoints.forEach { w ->
                appendLine(
                    "INSERT INTO rider_gps_waypoints VALUES (${sqlEscape(w.id)}, ${sqlEscape(w.businessId)}, ${sqlEscape(w.riderId)}, ${sqlEscape(w.deliveryId)}, ${sqlEscape(w.city)}, ${sqlEscape(w.zone)}, ${w.lat}, ${w.lng}, ${w.speedKmh}, ${sqlEscape(w.trackingStatus)}, ${w.recordedAtMillis}) ON CONFLICT (id) DO NOTHING;"
                )
            }
            documents.forEach { d ->
                appendLine(
                    "INSERT INTO analyzed_documents VALUES (${sqlEscape(d.id)}, ${sqlEscape(d.businessId)}, ${sqlEscape(d.fileName)}, ${sqlEscape(d.mimeType)}, ${d.fileSizeBytes}, ${sqlEscape(d.documentTitle)}, ${sqlEscape(d.documentType)}, ${sqlEscape(d.executiveSummary)}, ${sqlEscape(d.modelUsed)}, ${d.analyzedAtMillis}) ON CONFLICT (id) DO NOTHING;"
                )
            }
        }
    }
}
