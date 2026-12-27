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
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateFormatters
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.FollowUpPriority
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveFieldPair
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingsScreen(
    business: Business,
    bookings: List<Booking>,
    customers: List<Customer>,
    staffMembers: List<StaffMember>,
    isExpanded: Boolean,
    onCreateBooking: (
        customerName: String,
        customerPhone: String?,
        serviceName: String,
        durationMinutes: Long,
        bookingDateIso: String,
        slotTime: String,
        staffName: String?,
        notes: String?
    ) -> Unit,
    onUpdateBookingStatus: (bookingId: String, status: BookingStatus) -> Unit,
    onDeleteBooking: (Booking) -> Unit,
    onCreateFollowUpFromBooking: (Booking) -> Unit,
    onOpenFollowUps: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    val todayIso = remember { DateFormatters.todayIso() }

    var searchQuery by remember { mutableStateOf("") }
    var filterKey by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val confirmedCount = remember(bookings) { bookings.count { it.statusEnum() == BookingStatus.CONFIRMED || it.statusEnum() == BookingStatus.RESCHEDULED } }
    val completedCount = remember(bookings) { bookings.count { it.statusEnum() == BookingStatus.COMPLETED } }
    val todayCount = remember(bookings, todayIso) { bookings.count { it.bookingDateIso == todayIso && it.statusEnum() != BookingStatus.CANCELLED } }

    val filtered = remember(bookings, searchQuery, filterKey, todayIso) {
        bookings.filter { bk ->
            val matchFilter = when (filterKey) {
                "TODAY" -> bk.bookingDateIso == todayIso
                "CONFIRMED" -> bk.statusEnum() == BookingStatus.CONFIRMED
                "RESCHEDULED" -> bk.statusEnum() == BookingStatus.RESCHEDULED
                "COMPLETED" -> bk.statusEnum() == BookingStatus.COMPLETED
                "CANCELLED" -> bk.statusEnum() == BookingStatus.CANCELLED
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchText = q.isEmpty() ||
                bk.customerName.lowercase().contains(q) ||
                bk.serviceName.lowercase().contains(q) ||
                bk.staffName.orEmpty().lowercase().contains(q)
            matchFilter && matchText
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Bookings",
                subtitle = "Schedule customer consultations, installations, and service slots with conflict protection",
                primaryActionLabel = "Schedule Booking",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = { showAddDialog = true },
                secondaryActionLabel = "Follow-ups",
                onSecondaryAction = onOpenFollowUps
            )
        }

        // KPI Row
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiMetricCard(
                    label = "Total Bookings",
                    value = bookings.size.toString(),
                    hint = "All scheduled slots",
                    icon = Icons.Rounded.CalendarMonth,
                    iconTint = tokens.primaryBrand,
                    iconContainer = tokens.accentSoft,
                    onClick = { filterKey = "ALL" },
                    modifier = Modifier.weight(1f, fill = false)
                )
                KpiMetricCard(
                    label = "Today",
                    value = todayCount.toString(),
                    hint = todayIso,
                    icon = Icons.Rounded.EventAvailable,
                    iconTint = StatusInfo,
                    iconContainer = StatusInfoContainer,
                    onClick = { filterKey = "TODAY" },
                    modifier = Modifier.weight(1f, fill = false)
                )
                KpiMetricCard(
                    label = "Upcoming",
                    value = confirmedCount.toString(),
                    hint = "Confirmed / rescheduled",
                    icon = Icons.Rounded.NotificationsActive,
                    iconTint = StatusWarning,
                    iconContainer = StatusWarningContainer,
                    onClick = { filterKey = "CONFIRMED" },
                    modifier = Modifier.weight(1f, fill = false)
                )
                KpiMetricCard(
                    label = "Completed",
                    value = completedCount.toString(),
                    hint = "Fulfilled appointments",
                    icon = Icons.Rounded.CheckCircle,
                    iconTint = StatusSuccess,
                    iconContainer = StatusSuccessContainer,
                    onClick = { filterKey = "COMPLETED" },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        // Search & Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search customer, service, or assigned staff...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().testTag("bookings_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "ALL" to "All",
                    "TODAY" to "Today",
                    "CONFIRMED" to "Confirmed",
                    "RESCHEDULED" to "Rescheduled",
                    "COMPLETED" to "Completed",
                    "CANCELLED" to "Cancelled"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filterKey == key,
                        onClick = { filterKey = key },
                        shape = CircleShape,
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "No bookings scheduled",
                    message = "Book fitment consultations, pickup slots, or service visits with automatic time-slot conflict checks and staff availability visibility.",
                    actionLabel = "Schedule Booking",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { booking ->
                val st = booking.statusEnum()
                val (pillBg, pillFg) = when (st) {
                    BookingStatus.COMPLETED -> StatusSuccessContainer to StatusSuccess
                    BookingStatus.CANCELLED -> StatusDangerContainer to StatusDanger
                    BookingStatus.RESCHEDULED -> StatusWarningContainer to StatusWarning
                    BookingStatus.CONFIRMED -> tokens.accentSoft to tokens.primaryBrand
                }
                val matchedStaff = staffMembers.firstOrNull { it.name.equals(booking.staffName, ignoreCase = true) }

                ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("booking_card_${booking.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(booking.serviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${booking.customerName} · ${booking.bookingDateIso} at ${booking.slotTime} (${booking.durationMinutes} mins)",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                            if (!booking.customerPhone.isNullOrBlank()) {
                                Text(booking.customerPhone, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(st.label, pillBg, pillFg)
                            IconButton(onClick = { onDeleteBooking(booking) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete booking", tint = StatusDanger)
                            }
                        }
                    }

                    if (!booking.staffName.isNullOrBlank() || !booking.notes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!booking.staffName.isNullOrBlank()) {
                                Text(
                                    text = "Staff: ${booking.staffName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (matchedStaff != null && matchedStaff.availabilityEnum() != StaffAvailability.AVAILABLE) {
                                    StatusPill(
                                        label = "Staff ${matchedStaff.availabilityEnum().label}",
                                        containerColor = StatusWarningContainer,
                                        contentColor = StatusWarning
                                    )
                                }
                            }
                        }
                        if (!booking.notes.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(booking.notes, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BookingStatus.entries.forEach { target ->
                            if (target != st) {
                                OutlinedButton(
                                    onClick = { onUpdateBookingStatus(booking.id, target) },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(target.label)
                                }
                            }
                        }
                        Button(
                            onClick = { onCreateFollowUpFromBooking(booking) },
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("booking_create_followup_${booking.id}")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Follow-up")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddDialog) {
        ScheduleBookingDialog(
            customers = customers,
            staffMembers = staffMembers,
            defaultStaffName = business.ownerName,
            onDismiss = { showAddDialog = false },
            onSave = { cust, phone, svc, mins, date, slot, staff, notes ->
                onCreateBooking(cust, phone, svc, mins, date, slot, staff, notes)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleBookingDialog(
    customers: List<Customer>,
    staffMembers: List<StaffMember>,
    defaultStaffName: String?,
    onDismiss: () -> Unit,
    onSave: (String, String?, String, Long, String, String, String?, String?) -> Unit
) {
    var customer by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+234") }
    var service by remember { mutableStateOf("") }
    var duration by remember { mutableLongStateOf(60L) }
    var date by remember { mutableStateOf(DateFormatters.todayIso()) }
    var slot by remember { mutableStateOf("11:00") }
    var staffName by remember { mutableStateOf(defaultStaffName.orEmpty()) }
    var notes by remember { mutableStateOf("") }

    AdaptiveFormModal(
        title = "Schedule Booking",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        customer.trim(),
                        phone.trim().ifBlank { null },
                        service.trim(),
                        duration,
                        date.trim(),
                        slot.trim(),
                        staffName.trim().ifBlank { null },
                        notes.trim().ifBlank { null }
                    )
                },
                enabled = customer.isNotBlank() && service.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_schedule_booking_button")
            ) {
                Text("Confirm Slot")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
        if (customers.isNotEmpty()) {
            Text("Quick-pick Customer:", style = MaterialTheme.typography.labelSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                customers.take(4).forEach { c ->
                    FilterChip(
                        selected = customer == c.name,
                        onClick = {
                            customer = c.name
                            phone = c.phone
                        },
                        shape = CircleShape,
                        label = { Text(c.name) }
                    )
                }
            }
        }
        OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer name *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+234)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = service, onValueChange = { service = it }, label = { Text("Service / appointment *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())

        Text("Duration & Time Slot:", style = MaterialTheme.typography.labelSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(30L, 45L, 60L, 90L).forEach { mins ->
                FilterChip(selected = duration == mins, onClick = { duration = mins }, shape = CircleShape, label = { Text("${mins}m") })
            }
        }
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            },
            secondField = { mod ->
                OutlinedTextField(value = slot, onValueChange = { slot = it }, label = { Text("Slot (HH:mm)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("09:00", "11:00", "14:00", "16:00").forEach { preset ->
                FilterChip(selected = slot == preset, onClick = { slot = preset }, shape = CircleShape, label = { Text(preset) })
            }
        }

        if (staffMembers.isNotEmpty()) {
            Text("Assign Staff:", style = MaterialTheme.typography.labelSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                staffMembers.forEach { member ->
                    val avail = member.availabilityEnum()
                    FilterChip(
                        selected = staffName == member.name,
                        onClick = { staffName = member.name },
                        shape = CircleShape,
                        label = { Text("${member.name} (${avail.label})") }
                    )
                }
            }
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
    }
}
