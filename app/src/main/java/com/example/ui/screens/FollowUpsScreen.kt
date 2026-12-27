package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateFormatters
import com.example.data.model.Business
import com.example.data.model.FollowUp
import com.example.data.model.FollowUpPriority
import com.example.data.model.FollowUpStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FollowUpsScreen(
    business: Business,
    followUps: List<FollowUp>,
    bookingsCount: Int,
    cartsCount: Int,
    isExpanded: Boolean,
    onSaveFollowUp: (String?, String, String, String?, String, String, FollowUpPriority) -> Unit,
    onToggleFollowUpDone: (FollowUp) -> Unit,
    onDeleteFollowUp: (FollowUp) -> Unit,
    onOpenBookings: () -> Unit,
    onOpenOrderRecovery: () -> Unit
) {
    var showAddFollowUp by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Follow-ups",
                subtitle = "Customer callback reminders, quote checks, and payment follow-ups",
                primaryActionLabel = "Add Reminder",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = { showAddFollowUp = true }
            )
        }
        item {
            FollowUpsCrmContent(
                followUps = followUps,
                bookingsCount = bookingsCount,
                cartsCount = cartsCount,
                onAddReminder = { showAddFollowUp = true },
                onToggleFollowUpDone = onToggleFollowUpDone,
                onDeleteFollowUp = onDeleteFollowUp,
                onOpenBookings = onOpenBookings,
                onOpenOrderRecovery = onOpenOrderRecovery
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddFollowUp) {
        AddFollowUpDialog(
            onDismiss = { showAddFollowUp = false },
            onSave = { cust, title, desc, date, time, pri ->
                onSaveFollowUp(null, cust, title, desc, date, time, pri)
                showAddFollowUp = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FollowUpsCrmContent(
    followUps: List<FollowUp>,
    bookingsCount: Int,
    cartsCount: Int,
    onAddReminder: () -> Unit,
    onToggleFollowUpDone: (FollowUp) -> Unit,
    onDeleteFollowUp: (FollowUp) -> Unit,
    onOpenBookings: () -> Unit,
    onOpenOrderRecovery: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }

    val todayIso = remember { DateFormatters.todayIso() }
    val filteredFollowUps = remember(followUps, filterMode, searchQuery, todayIso) {
        followUps.filter { item ->
            val matchFilter = when (filterMode) {
                "TODAY" -> item.statusEnum() != FollowUpStatus.COMPLETED && item.dueDateIso == todayIso
                "OVERDUE" -> item.statusEnum() != FollowUpStatus.COMPLETED && item.dueDateIso < todayIso
                "COMPLETED" -> item.statusEnum() == FollowUpStatus.COMPLETED
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchText = q.isEmpty() ||
                item.customerName.lowercase().contains(q) ||
                item.title.lowercase().contains(q) ||
                item.description.orEmpty().lowercase().contains(q)
            matchFilter && matchText
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onOpenBookings,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("followups_open_bookings_button")
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bookings ($bookingsCount)")
            }
            OutlinedButton(
                onClick = onOpenOrderRecovery,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("followups_open_recovery_button")
            ) {
                Icon(Icons.Rounded.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Order Recovery ($cartsCount)")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search customer or reminder...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().testTag("followups_search_input")
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All (${followUps.size})", "TODAY" to "Today", "OVERDUE" to "Overdue", "COMPLETED" to "Completed").forEach { (k, label) ->
                FilterChip(
                    selected = filterMode == k,
                    onClick = { filterMode = k },
                    shape = CircleShape,
                    label = { Text(label) }
                )
            }
        }

        if (filteredFollowUps.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.NotificationsActive,
                title = "No follow-up reminders",
                message = "Schedule reminders to confirm quotes, check on pending deliveries, or follow up unpaid invoices.",
                actionLabel = "Add Reminder",
                onAction = onAddReminder
            )
        } else {
            filteredFollowUps.forEach { f ->
                val isDone = f.statusEnum() == FollowUpStatus.COMPLETED
                val isOverdue = !isDone && f.dueDateIso < todayIso
                ReplyPilotCard(
                    accentStripColor = when {
                        isDone -> StatusSuccess
                        isOverdue -> StatusDanger
                        else -> tokens.primaryBrand
                    },
                    modifier = Modifier.fillMaxWidth().testTag("followup_card_${f.id}")
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleFollowUpDone(f) }) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Toggle completion",
                                tint = if (isDone) StatusSuccess else tokens.mutedText
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${f.customerName} · Due ${f.dueDateIso} at ${f.dueTime ?: "10:00"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                            if (!f.description.isNullOrBlank()) {
                                Text(f.description, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            }
                        }
                        StatusPill(
                            label = if (isOverdue) "Overdue" else f.priorityEnum().label,
                            containerColor = if (isOverdue) StatusDangerContainer else StatusWarningContainer,
                            contentColor = if (isOverdue) StatusDanger else StatusWarning
                        )
                        IconButton(onClick = { onDeleteFollowUp(f) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = StatusDanger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AddFollowUpDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, String, FollowUpPriority) -> Unit
) {
    var customer by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(DateFormatters.todayIso()) }
    var dueTime by remember { mutableStateOf("10:00") }
    var priority by remember { mutableStateOf(FollowUpPriority.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Add Follow-up Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer name *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reminder title *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dueTime, onValueChange = { dueTime = it }, label = { Text("Time") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FollowUpPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, shape = CircleShape, label = { Text(p.label) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(customer.trim(), title.trim(), notes.trim().ifBlank { null }, dueDate.trim(), dueTime.trim(), priority) },
                enabled = customer.isNotBlank() && title.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
