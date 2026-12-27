package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.ui.components.AdaptiveFormModal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffFormDialog(
    initial: StaffMember?,
    onDismiss: () -> Unit,
    onSave: (String, String?, StaffRole, StaffAvailability, String, String?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var role by remember { mutableStateOf(initial?.roleEnum() ?: StaffRole.SALES_REP) }
    var availability by remember { mutableStateOf(initial?.availabilityEnum() ?: StaffAvailability.AVAILABLE) }
    var hours by remember { mutableStateOf(initial?.workingHours ?: "Mon-Sat 8:00 AM - 6:00 PM WAT") }
    var leaveNote by remember { mutableStateOf(initial?.leaveNote.orEmpty()) }

    AdaptiveFormModal(
        title = if (initial == null) "Add Team Member" else "Edit Team Member",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), email.trim().ifBlank { null }, role, availability, hours.trim(), leaveNote.trim().ifBlank { null }) },
                enabled = name.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Save Staff") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Staff name *") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = hours,
            onValueChange = { hours = it },
            label = { Text("Working hours") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Text("Role", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StaffRole.entries.forEach { r ->
                FilterChip(
                    selected = role == r,
                    onClick = { role = r },
                    label = { Text(r.label) },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }
        Text("Availability", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StaffAvailability.entries.forEach { a ->
                FilterChip(
                    selected = availability == a,
                    onClick = { availability = a },
                    label = { Text(a.label) },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }
        if (availability == StaffAvailability.ON_LEAVE) {
            OutlinedTextField(
                value = leaveNote,
                onValueChange = { leaveNote = it },
                label = { Text("Leave note") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun QuickReplyFormDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Sales") }
    var body by remember { mutableStateOf("") }

    AdaptiveFormModal(
        title = "New Quick Reply Template",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), category.trim().ifBlank { "General" }, body.trim()) },
                enabled = title.isNotBlank() && body.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Save Template") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title *") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Category") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Reply text *") },
            minLines = 3,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
