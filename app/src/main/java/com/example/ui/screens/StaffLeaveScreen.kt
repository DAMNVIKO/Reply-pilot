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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveTwoColumnGrid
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
fun StaffLeaveScreen(
    business: Business,
    staffMembers: List<StaffMember>,
    leaveRequests: List<LeaveRequest>,
    conversations: List<Conversation>,
    isExpanded: Boolean,
    onUpdateAvailability: (staffId: String, availability: StaffAvailability, leaveNote: String?) -> Unit,
    onSubmitLeaveRequest: (staffId: String, staffName: String, startDateIso: String, endDateIso: String, reason: String) -> Unit,
    onUpdateLeaveStatus: (leaveId: String, staffId: String, status: LeaveStatus) -> Unit,
    onDeleteLeaveRequest: (LeaveRequest) -> Unit,
    onOpenTeam: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var leaveFilter by remember { mutableStateOf<LeaveStatus?>(null) }
    var showRequestDialog by remember { mutableStateOf(false) }

    val availableCount = remember(staffMembers) { staffMembers.count { it.availabilityEnum() == StaffAvailability.AVAILABLE } }
    val busyCount = remember(staffMembers) { staffMembers.count { it.availabilityEnum() == StaffAvailability.BUSY } }
    val onLeaveCount = remember(staffMembers) { staffMembers.count { it.availabilityEnum() == StaffAvailability.ON_LEAVE } }
    val pendingLeaves = remember(leaveRequests) { leaveRequests.count { it.statusEnum() == LeaveStatus.PENDING } }

    val filteredLeaves = remember(leaveRequests, leaveFilter) {
        if (leaveFilter == null) leaveRequests else leaveRequests.filter { it.statusEnum() == leaveFilter }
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
                title = "Staff & Leave",
                subtitle = "Manage live staff availability, shift schedules, and leave approvals",
                primaryActionLabel = "Request Leave",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = { showRequestDialog = true },
                secondaryActionLabel = "Team & Roles",
                onSecondaryAction = onOpenTeam
            )
        }

        // Smart routing info banner
        item {
            Surface(
                color = StatusInfoContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Inbox Auto-Routing: Only staff marked Available receive automatic Inbox & Website Chat assignments. Approving a leave request automatically marks the staff member On Leave.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusInfo,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // KPI Row
        item {
            ResponsiveTwoColumnGrid(
                isExpanded = isExpanded,
                items = listOf(
                    { mod ->
                        KpiMetricCard(
                            label = "Available",
                            value = availableCount.toString(),
                            hint = "Receiving chat assignments",
                            icon = Icons.Rounded.EventAvailable,
                            iconTint = StatusSuccess,
                            iconContainer = StatusSuccessContainer,
                            onClick = {},
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Busy",
                            value = busyCount.toString(),
                            hint = "Paused for new routing",
                            icon = Icons.Rounded.Schedule,
                            iconTint = StatusWarning,
                            iconContainer = StatusWarningContainer,
                            onClick = {},
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "On Leave",
                            value = onLeaveCount.toString(),
                            hint = "Excused from queue",
                            icon = Icons.Rounded.EventBusy,
                            iconTint = StatusDanger,
                            iconContainer = StatusDangerContainer,
                            onClick = {},
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Pending Leave",
                            value = pendingLeaves.toString(),
                            hint = "Awaiting approval",
                            icon = Icons.Rounded.PendingActions,
                            iconTint = tokens.primaryBrand,
                            iconContainer = tokens.accentSoft,
                            onClick = { leaveFilter = LeaveStatus.PENDING },
                            modifier = mod
                        )
                    }
                )
            )
        }

        // Staff Availability Section
        item {
            Text(
                text = "Staff Availability & Shifts (${staffMembers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (staffMembers.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.EventAvailable,
                    title = "No staff members added",
                    message = "Add team members in Team so you can manage shift availability and approve leave.",
                    actionLabel = "Open Team",
                    onAction = onOpenTeam
                )
            }
        } else {
            items(staffMembers, key = { "avail_${it.id}" }) { member ->
                val activeChats = conversations.count {
                    (it.assignedStaffId == member.id || it.assignedStaffName.equals(member.name, ignoreCase = true)) &&
                        it.statusEnum() != ConversationStatus.CLOSED
                }
                val avail = member.availabilityEnum()
                val (pillBg, pillFg) = when (avail) {
                    StaffAvailability.AVAILABLE -> StatusSuccessContainer to StatusSuccess
                    StaffAvailability.BUSY -> StatusWarningContainer to StatusWarning
                    StaffAvailability.ON_LEAVE -> StatusDangerContainer to StatusDanger
                    StaffAvailability.OFFLINE -> tokens.subtleSurface to tokens.mutedText
                }

                ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("staff_avail_card_${member.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${member.roleEnum().label} · ${member.workingHours ?: "Standard hours"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                            Text(
                                text = "$activeChats active chat${if (activeChats == 1) "" else "s"} assigned",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.primaryBrand
                            )
                        }
                        StatusPill(avail.label, pillBg, pillFg)
                    }

                    if (!member.leaveNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Note: ${member.leaveNote}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StaffAvailability.entries.forEach { target ->
                            FilterChip(
                                selected = avail == target,
                                onClick = {
                                    if (avail != target) {
                                        onUpdateAvailability(member.id, target, if (target == StaffAvailability.AVAILABLE) "" else member.leaveNote)
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                label = { Text(target.label) }
                            )
                        }
                    }
                }
            }
        }

        // Leave Requests Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Leave Requests & Absence Tracking (${leaveRequests.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = leaveFilter == null,
                    onClick = { leaveFilter = null },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text("All (${leaveRequests.size})") }
                )
                LeaveStatus.entries.forEach { st ->
                    FilterChip(
                        selected = leaveFilter == st,
                        onClick = { leaveFilter = if (leaveFilter == st) null else st },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        label = { Text(st.label) }
                    )
                }
            }
        }

        if (filteredLeaves.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.PendingActions,
                    title = "No leave requests",
                    message = "Log staff leave requests to review approvals and keep conversation auto-assignment accurate.",
                    actionLabel = "Request Leave",
                    onAction = { showRequestDialog = true }
                )
            }
        } else {
            items(filteredLeaves, key = { it.id }) { leave ->
                val st = leave.statusEnum()
                val (pillBg, pillFg) = when (st) {
                    LeaveStatus.APPROVED -> StatusSuccessContainer to StatusSuccess
                    LeaveStatus.REJECTED -> StatusDangerContainer to StatusDanger
                    LeaveStatus.PENDING -> StatusWarningContainer to StatusWarning
                }
                ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("leave_card_${leave.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(leave.staffName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${leave.startDateIso} to ${leave.endDateIso}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(st.label, pillBg, pillFg)
                            IconButton(onClick = { onDeleteLeaveRequest(leave) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete leave request", tint = StatusDanger)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(leave.reason, style = MaterialTheme.typography.bodyMedium)
                    if (!leave.reviewedByName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Reviewed by ${leave.reviewedByName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText
                        )
                    }
                    if (st == LeaveStatus.PENDING) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateLeaveStatus(leave.id, leave.staffId, LeaveStatus.APPROVED) },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("approve_leave_${leave.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Approve")
                            }
                            OutlinedButton(
                                onClick = { onUpdateLeaveStatus(leave.id, leave.staffId, LeaveStatus.REJECTED) },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("reject_leave_${leave.id}")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showRequestDialog) {
        RequestLeaveDialog(
            staffMembers = staffMembers,
            defaultStaffName = business.ownerName ?: "Owner",
            onDismiss = { showRequestDialog = false },
            onSubmit = { staffId, staffName, start, end, reason ->
                onSubmitLeaveRequest(staffId, staffName, start, end, reason)
                showRequestDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RequestLeaveDialog(
    staffMembers: List<StaffMember>,
    defaultStaffName: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String) -> Unit
) {
    var selectedStaff by remember { mutableStateOf(staffMembers.firstOrNull()) }
    var staffName by remember { mutableStateOf(selectedStaff?.name ?: defaultStaffName) }
    var startDate by remember { mutableStateOf(DateFormatters.todayIso()) }
    var endDate by remember { mutableStateOf(DateFormatters.todayIso()) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Submit Leave Request", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (staffMembers.isNotEmpty()) {
                    Text("Select Staff Member:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        staffMembers.forEach { member ->
                            FilterChip(
                                selected = selectedStaff?.id == member.id,
                                onClick = {
                                    selectedStaff = member
                                    staffName = member.name
                                },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                label = { Text(member.name) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = staffName,
                        onValueChange = { staffName = it },
                        label = { Text("Staff name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start (YYYY-MM-DD)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End (YYYY-MM-DD)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Leave reason *") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("leave_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        selectedStaff?.id.orEmpty(),
                        staffName.trim(),
                        startDate.trim(),
                        endDate.trim(),
                        reason.trim()
                    )
                },
                enabled = staffName.isNotBlank() && reason.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_submit_leave_button")
            ) {
                Text("Submit Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
