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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.Lead
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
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
fun TeamScreen(
    business: Business,
    staffMembers: List<StaffMember>,
    conversations: List<Conversation>,
    leads: List<Lead>,
    actingRole: StaffRole,
    isExpanded: Boolean,
    onSetActingRole: (StaffRole) -> Unit,
    onSaveStaff: (String?, String, String?, StaffRole, StaffAvailability, String, String?) -> Unit,
    onDeleteStaff: (StaffMember) -> Unit,
    onOpenStaffLeave: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf<StaffRole?>(null) }
    var editingStaff by remember { mutableStateOf<StaffMember?>(null) }
    var showStaffDialog by remember { mutableStateOf(false) }

    val filtered = remember(staffMembers, searchQuery, roleFilter) {
        staffMembers.filter { member ->
            val matchRole = roleFilter == null || member.roleEnum() == roleFilter
            val q = searchQuery.trim().lowercase()
            val matchText = q.isEmpty() ||
                member.name.lowercase().contains(q) ||
                member.email.orEmpty().lowercase().contains(q) ||
                member.roleEnum().label.lowercase().contains(q)
            matchRole && matchText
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
                title = "Team & Permissions",
                subtitle = "Manage staff members, role responsibilities, assignments, and active permission guards",
                primaryActionLabel = "Add Member",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = {
                    editingStaff = null
                    showStaffDialog = true
                },
                secondaryActionLabel = "Staff & Leave",
                onSecondaryAction = onOpenStaffLeave
            )
        }

        // Active Operator Role Switcher (enforces Team Permissions across navigation)
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("role_permission_switcher_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = tokens.onAccentSoft)
                        Column {
                            Text(
                                text = "Active Operator Role Perspective",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Modules permitted: ${actingRole.permissionsSummary()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    StatusPill(actingRole.label, tokens.accentSoft, tokens.onAccentSoft)
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StaffRole.entries.forEach { role ->
                        FilterChip(
                            selected = actingRole == role,
                            onClick = { onSetActingRole(role) },
                            shape = CircleShape,
                            label = { Text(role.label) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("switch_role_${role.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Search & Role Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search team member by name, email, or role...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth().testTag("team_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = roleFilter == null,
                    onClick = { roleFilter = null },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text("All Roles (${staffMembers.size})") }
                )
                StaffRole.entries.forEach { role ->
                    FilterChip(
                        selected = roleFilter == role,
                        onClick = { roleFilter = if (roleFilter == role) null else role },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        label = { Text(role.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Groups,
                    title = "No team members found",
                    message = "Add sales reps, inventory managers, accountants, or delivery managers to assign chats, leads, and permissions.",
                    actionLabel = "Add Team Member",
                    onAction = {
                        editingStaff = null
                        showStaffDialog = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { member ->
                val assignedConvs = conversations.count {
                    it.assignedStaffId == member.id || it.assignedStaffName.equals(member.name, ignoreCase = true)
                }
                val assignedLeads = leads.count { it.assignedStaffName.equals(member.name, ignoreCase = true) }
                val role = member.roleEnum()
                val avail = member.availabilityEnum()
                val (availBg, availFg) = when (avail) {
                    StaffAvailability.AVAILABLE -> StatusSuccessContainer to StatusSuccess
                    StaffAvailability.BUSY -> StatusWarningContainer to StatusWarning
                    StaffAvailability.ON_LEAVE -> StatusDangerContainer to StatusDanger
                    StaffAvailability.OFFLINE -> tokens.subtleSurface to tokens.mutedText
                }

                ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("team_member_card_${member.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = listOfNotNull(member.email, member.workingHours).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                editingStaff = member
                                showStaffDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit team member")
                            }
                            IconButton(onClick = { onDeleteStaff(member) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove team member", tint = StatusDanger)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(role.label, StatusInfoContainer, StatusInfo)
                        StatusPill(avail.label, availBg, availFg)
                        StatusPill("$assignedConvs chats · $assignedLeads leads", tokens.accentSoft, tokens.onAccentSoft)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Module access: ${role.permissionsSummary()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }
        }

        // Role Responsibilities & Permissions Matrix
        item {
            Spacer(modifier = Modifier.height(6.dp))
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Role Permissions Matrix",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                StaffRole.entries.forEachIndexed { idx, role ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(role.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = role.permissionsSummary(),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Surface(
                            color = if (actingRole == role) tokens.primaryBrand else tokens.subtleSurface,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${role.allowedModules().size} modules",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (actingRole == role) tokens.onPrimaryBrand else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showStaffDialog) {
        StaffFormDialog(
            initial = editingStaff,
            onDismiss = { showStaffDialog = false },
            onSave = { name, email, role, avail, hours, leaveNote ->
                onSaveStaff(editingStaff?.id, name, email, role, avail, hours, leaveNote)
                showStaffDialog = false
            }
        )
    }
}
