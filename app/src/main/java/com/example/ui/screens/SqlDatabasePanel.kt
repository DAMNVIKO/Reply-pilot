package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.sql.AnalyzedDocumentEntity
import com.example.data.sql.RiderGpsWaypointEntity
import com.example.data.sql.SqlOrderMetricsTuple
import com.example.data.sql.SqlOrderSnapshotEntity
import com.example.data.sql.SqlSyncEventEntity
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveTwoColumnGrid
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SqlDatabasePanel(
    business: Business,
    isExpanded: Boolean,
    orderSnapshots: List<SqlOrderSnapshotEntity>,
    orderMetrics: SqlOrderMetricsTuple,
    waypoints: List<RiderGpsWaypointEntity>,
    analyzedDocuments: List<AnalyzedDocumentEntity>,
    syncEvents: List<SqlSyncEventEntity>,
    onSyncWorkspaceToSql: () -> Unit,
    onExportPostgresSqlDump: () -> String
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    ReplyPilotCard(
        accentStripColor = tokens.primaryBrand,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sql_database_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Relational SQL Database & Telemetry Store",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "On-device Room SQLite engine (`replypilot_analytics.db`) indexing order snapshots, rider GPS trails, and analyzed documents with PostgreSQL-compatible `.sql` dump export.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                label = "Room SQLite Active",
                containerColor = StatusSuccessContainer,
                contentColor = StatusSuccess
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        ResponsiveTwoColumnGrid(
            isExpanded = isExpanded,
            items = listOf(
                { itemMod ->
                    KpiMetricCard(
                        label = "SQL Order Rows",
                        value = orderMetrics.totalOrders.toString(),
                        hint = "${orderMetrics.completedOrders} completed · ${CurrencyFormat.formatNaira(orderMetrics.totalSalesKobo, cur)}",
                        icon = Icons.Rounded.ReceiptLong,
                        iconTint = tokens.primaryBrand,
                        iconContainer = tokens.accentSoft,
                        onClick = onSyncWorkspaceToSql,
                        modifier = itemMod
                    )
                },
                { itemMod ->
                    KpiMetricCard(
                        label = "SQL Paid Revenue",
                        value = CurrencyFormat.formatNaira(orderMetrics.totalPaidKobo, cur),
                        hint = "Outstanding ${CurrencyFormat.formatNaira(orderMetrics.totalOutstandingKobo, cur)}",
                        icon = Icons.Rounded.Storage,
                        iconTint = StatusSuccess,
                        iconContainer = StatusSuccessContainer,
                        onClick = onSyncWorkspaceToSql,
                        modifier = itemMod
                    )
                },
                { itemMod ->
                    KpiMetricCard(
                        label = "GPS Waypoints",
                        value = waypoints.size.toString(),
                        hint = "Indexed route breadcrumbs for Maps",
                        icon = Icons.Rounded.LocalShipping,
                        iconTint = StatusInfo,
                        iconContainer = StatusInfoContainer,
                        onClick = onSyncWorkspaceToSql,
                        modifier = itemMod
                    )
                },
                { itemMod ->
                    KpiMetricCard(
                        label = "Analyzed Files",
                        value = analyzedDocuments.size.toString(),
                        hint = "Cached PDF, Word, Excel & PPTX extracts",
                        icon = Icons.Rounded.Description,
                        iconTint = StatusWarning,
                        iconContainer = StatusWarningContainer,
                        onClick = onSyncWorkspaceToSql,
                        modifier = itemMod
                    )
                }
            )
        )

        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSyncWorkspaceToSql,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sql_sync_now_button")
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sync Orders to SQLite")
            }
            OutlinedButton(
                onClick = {
                    val sqlDump = onExportPostgresSqlDump()
                    SystemActions.shareText(context, "${business.name} PostgreSQL Backup (.sql)", sqlDump)
                },
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sql_export_postgres_button")
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export PostgreSQL (.sql)")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            color = StatusInfoContainer,
            border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Cloud sync continues via Firebase Firestore (source of truth). Exported `.sql` dumps use standard PostgreSQL `CREATE TABLE` and `INSERT ... ON CONFLICT DO NOTHING` syntax for external Cloud SQL PostgreSQL import.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Recent SQLite Query Cache & Sync Events (${syncEvents.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (syncEvents.isEmpty()) {
            Text(
                text = "No SQLite transactions recorded yet for ${business.name}. Tap 'Sync Orders to SQLite' or track a rider on Google Maps.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText
            )
        } else {
            syncEvents.take(10).forEachIndexed { idx, ev ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = tokens.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ev.eventType, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = ev.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${ev.rowCount} rows · ${DateFormatters.formatEpochMillis(ev.createdAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }
        }
    }
}
