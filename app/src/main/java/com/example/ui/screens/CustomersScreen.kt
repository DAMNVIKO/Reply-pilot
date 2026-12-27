package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.NigerianGeo
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.BuyingIntent
import com.example.data.model.ChannelType
import com.example.data.model.Conversation
import com.example.data.model.Customer
import com.example.data.model.FollowUp
import com.example.data.model.FollowUpPriority
import com.example.data.model.FollowUpStatus
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.Order
import com.example.data.model.PaymentRecord
import com.example.data.model.StaffMember
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveFieldPair
import com.example.ui.components.SegmentedTabStrip
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusPurple
import com.example.ui.theme.StatusPurpleContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer

private enum class CustomerSort(val label: String) {
    NAME("Name A-Z"),
    SPENT("Highest Spend"),
    OUTSTANDING("Highest Balance")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomersScreen(
    business: Business,
    customers: List<Customer>,
    orders: List<Order>,
    payments: List<PaymentRecord>,
    conversations: List<Conversation>,
    followUps: List<FollowUp>,
    isExpanded: Boolean,
    onSaveCustomer: (String?, String, String, String?, String?, String?, String?, String?, String?, List<String>, String?) -> Unit,
    onDeleteCustomer: (Customer) -> Unit,
    onOpenBroadcasts: (() -> Unit)? = null,
    initialTab: Int = 0,
    leads: List<Lead> = emptyList(),
    staffMembers: List<StaffMember> = emptyList(),
    bookingsCount: Int = 0,
    cartsCount: Int = 0,
    onSaveLead: (String?, String?, String, String, ChannelType, String, BuyingIntent, Long, LeadStage, String?, String?, List<String>) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateLeadStage: (String, LeadStage) -> Unit = { _, _ -> },
    onConvertLead: (Lead) -> Unit = {},
    onDeleteLead: (Lead) -> Unit = {},
    onSaveFollowUp: (String?, String, String, String?, String, String, FollowUpPriority) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleFollowUpDone: (FollowUp) -> Unit = {},
    onDeleteFollowUp: (FollowUp) -> Unit = {},
    onOpenBookings: () -> Unit = {},
    onOpenOrderRecovery: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(CustomerSort.SPENT) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var profileCustomer by remember { mutableStateOf<Customer?>(null) }

    var showLeadDialog by remember { mutableStateOf(false) }
    var editingLead by remember { mutableStateOf<Lead?>(null) }
    var showAddFollowUpDialog by remember { mutableStateOf(false) }

    val openLeadsCount = remember(leads) {
        leads.count { it.stageEnum() != LeadStage.WON && it.stageEnum() != LeadStage.LOST }
    }
    val pipelineValueKobo = remember(leads) {
        leads.filter { it.stageEnum() != LeadStage.LOST }.sumOf { it.estimatedValueKobo }
    }
    val pendingFollowUpsCount = remember(followUps) {
        followUps.count { it.statusEnum() != FollowUpStatus.COMPLETED }
    }

    val filteredCustomers = remember(customers, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val list = customers.filter { c ->
            q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.phone.contains(q) ||
                c.state.orEmpty().lowercase().contains(q) ||
                c.tags.orEmpty().any { it.lowercase().contains(q) }
        }
        when (sortMode) {
            CustomerSort.NAME -> list.sortedBy { it.name.lowercase() }
            CustomerSort.SPENT -> list.sortedByDescending { it.totalSpentKobo }
            CustomerSort.OUTSTANDING -> list.sortedByDescending { it.outstandingBalanceKobo }
        }
    }

    val primaryActionLabel = when (activeTab) {
        1 -> "Add Lead"
        2 -> "Add Reminder"
        else -> "Add Customer"
    }
    val primaryActionIcon = when (activeTab) {
        0 -> Icons.Rounded.PersonAdd
        else -> Icons.Rounded.Add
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
                title = "Customers & CRM",
                subtitle = "${customers.size} profiles · $openLeadsCount active leads · $pendingFollowUpsCount reminders",
                primaryActionLabel = primaryActionLabel,
                primaryActionIcon = primaryActionIcon,
                onPrimaryAction = {
                    when (activeTab) {
                        1 -> {
                            editingLead = null
                            showLeadDialog = true
                        }
                        2 -> showAddFollowUpDialog = true
                        else -> {
                            editingCustomer = null
                            showAddCustomerDialog = true
                        }
                    }
                },
                secondaryActionLabel = when {
                    activeTab == 0 && customers.isNotEmpty() -> "Export CSV"
                    activeTab == 1 && leads.isNotEmpty() -> "Export CSV"
                    else -> null
                },
                onSecondaryAction = {
                    if (activeTab == 1) {
                        val csv = buildString {
                            appendLine("Name,Phone,Channel,Intent,Stage,EstimatedNaira,Interest")
                            leads.forEach { l ->
                                appendLine("\"${l.customerName}\",\"${l.phone}\",\"${l.sourceChannel}\",\"${l.buyingIntent}\",\"${l.stage}\",${l.estimatedValueKobo / 100},\"${l.interestDescription.orEmpty()}\"")
                            }
                        }
                        SystemActions.shareText(context, "${business.name} Leads CSV", csv)
                    } else {
                        val csv = buildString {
                            appendLine("Name,Phone,State,Orders,TotalSpentNaira,PaidNaira,OutstandingNaira")
                            customers.forEach { c ->
                                appendLine("\"${c.name}\",\"${c.phone}\",\"${c.state.orEmpty()}\",${c.totalOrders},${c.totalSpentKobo / 100},${c.totalPaidKobo / 100},${c.outstandingBalanceKobo / 100}")
                            }
                        }
                        SystemActions.shareText(context, "${business.name} Customers CSV", csv)
                    }
                },
                modifier = Modifier.testTag("customers_crm_header")
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Compact CRM overview strip
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatusPill(
                    label = "${customers.size} Saved Buyers",
                    containerColor = tokens.accentSoft,
                    contentColor = tokens.primaryBrand
                )
                StatusPill(
                    label = "Pipeline ${CurrencyFormat.formatNaira(pipelineValueKobo, cur)}",
                    containerColor = StatusInfoContainer,
                    contentColor = StatusInfo
                )
                StatusPill(
                    label = "$pendingFollowUpsCount Due Reminders",
                    containerColor = StatusPurpleContainer,
                    contentColor = StatusPurple
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            SegmentedTabStrip(
                tabs = listOf(
                    "Profiles (${customers.size})",
                    "Leads (${leads.size})",
                    "Follow-ups (${followUps.size})"
                ),
                selectedIndex = activeTab,
                onSelect = { activeTab = it },
                testTags = listOf("crm_tab_profiles", "crm_tab_leads", "crm_tab_followups")
            )
        }

        when (activeTab) {
            0 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search name, +234 phone, state, or tag...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().testTag("customers_search_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CustomerSort.entries.forEach { s ->
                                FilterChip(
                                    selected = sortMode == s,
                                    onClick = { sortMode = s },
                                    shape = CircleShape,
                                    label = { Text(s.label) }
                                )
                            }
                            if (onOpenBroadcasts != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenBroadcasts,
                                    shape = CircleShape,
                                    leadingIcon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                                    label = { Text("Broadcast to Tags") },
                                    modifier = Modifier.testTag("customers_open_broadcasts_chip")
                                )
                            }
                        }
                    }
                }

                if (filteredCustomers.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Group,
                            title = "No customers found",
                            message = "Add your repeat buyers or convert leads so you can track balances and order history.",
                            actionLabel = "Add Customer",
                            onAction = {
                                editingCustomer = null
                                showAddCustomerDialog = true
                            }
                        )
                    }
                } else {
                    items(filteredCustomers, key = { it.id }) { cust ->
                        val initials = cust.name.trim()
                            .split(" ")
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercaseChar().toString() }
                            .ifBlank { "C" }
                        ReplyPilotCard(
                            onClick = { profileCustomer = cust },
                            accentStripColor = if (cust.outstandingBalanceKobo > 0L) StatusDanger else tokens.primaryBrand,
                            contentPadding = PaddingValues(15.dp),
                            modifier = Modifier.fillMaxWidth().testTag("customer_card_${cust.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(tokens.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.primaryBrand
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${cust.phone} · ${cust.state ?: "Nigeria"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.mutedText
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingCustomer = cust
                                        showAddCustomerDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit customer")
                                    }
                                    IconButton(onClick = { onDeleteCustomer(cust) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete customer", tint = StatusDanger)
                                    }
                                }
                            }
                            if (!cust.tags.isNullOrEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    cust.tags.take(3).forEach { tag ->
                                        StatusPill(
                                            label = tag,
                                            containerColor = tokens.subtleSurface,
                                            contentColor = tokens.mutedText
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${cust.totalOrders} orders · ${CurrencyFormat.formatNaira(cust.totalSpentKobo, cur)} spent",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                                StatusPill(
                                    label = if (cust.outstandingBalanceKobo > 0L) "Owes ${CurrencyFormat.formatNaira(cust.outstandingBalanceKobo, cur)}" else "Settled",
                                    containerColor = if (cust.outstandingBalanceKobo > 0L) StatusDangerContainer else StatusSuccessContainer,
                                    contentColor = if (cust.outstandingBalanceKobo > 0L) StatusDanger else StatusSuccess
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                item {
                    LeadsCrmContent(
                        currencySymbol = cur,
                        leads = leads,
                        onOpenNewLead = {
                            editingLead = null
                            showLeadDialog = true
                        },
                        onEditLead = { lead ->
                            editingLead = lead
                            showLeadDialog = true
                        },
                        onUpdateLeadStage = onUpdateLeadStage,
                        onConvertLead = onConvertLead,
                        onDeleteLead = onDeleteLead
                    )
                }
            }
            2 -> {
                item {
                    FollowUpsCrmContent(
                        followUps = followUps,
                        bookingsCount = bookingsCount,
                        cartsCount = cartsCount,
                        onAddReminder = { showAddFollowUpDialog = true },
                        onToggleFollowUpDone = onToggleFollowUpDone,
                        onDeleteFollowUp = onDeleteFollowUp,
                        onOpenBookings = onOpenBookings,
                        onOpenOrderRecovery = onOpenOrderRecovery
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddCustomerDialog) {
        CustomerFormDialog(
            initial = editingCustomer,
            defaultState = business.state ?: "Lagos",
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone, email, wa, ig, tt, addr, state, tags, notes ->
                onSaveCustomer(editingCustomer?.id, name, phone, email, wa, ig, tt, addr, state, tags, notes)
                showAddCustomerDialog = false
            }
        )
    }

    if (showLeadDialog) {
        LeadFormDialog(
            initial = editingLead,
            staffMembers = staffMembers,
            onDismiss = { showLeadDialog = false },
            onSave = { name, phone, ch, interest, intent, valueKobo, stage, nextDate, staff, tags ->
                onSaveLead(editingLead?.id, editingLead?.customerId, name, phone, ch, interest, intent, valueKobo, stage, nextDate, staff, tags)
                showLeadDialog = false
            }
        )
    }

    if (showAddFollowUpDialog) {
        AddFollowUpDialog(
            onDismiss = { showAddFollowUpDialog = false },
            onSave = { cust, title, desc, date, time, pri ->
                onSaveFollowUp(null, cust, title, desc, date, time, pri)
                showAddFollowUpDialog = false
            }
        )
    }

    profileCustomer?.let { cust ->
        CustomerProfileDialog(
            customer = cust,
            currencySymbol = cur,
            orders = orders.filter { it.customerId == cust.id || it.customerName.equals(cust.name, ignoreCase = true) },
            payments = payments.filter { it.customerId == cust.id || it.customerName.equals(cust.name, ignoreCase = true) },
            conversations = conversations.filter { it.customerId == cust.id || it.customerName.equals(cust.name, ignoreCase = true) },
            followUps = followUps.filter { it.customerId == cust.id || it.customerName.equals(cust.name, ignoreCase = true) },
            onDismiss = { profileCustomer = null },
            onEdit = {
                profileCustomer = null
                editingCustomer = cust
                showAddCustomerDialog = true
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerFormDialog(
    initial: Customer?,
    defaultState: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String?, String?, String?, String?, String?, List<String>, String?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone ?: "+234") }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var whatsapp by remember { mutableStateOf(initial?.whatsappContact.orEmpty()) }
    var instagram by remember { mutableStateOf(initial?.instagramHandle.orEmpty()) }
    var tiktok by remember { mutableStateOf(initial?.tiktokHandle.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var state by remember { mutableStateOf(initial?.state ?: defaultState) }
    var tagsRaw by remember { mutableStateOf(initial?.tags.orEmpty().joinToString(", ")) }
    var notes by remember { mutableStateOf(initial?.privateNotes.orEmpty()) }
    var stateExpanded by remember { mutableStateOf(false) }

    AdaptiveFormModal(
        title = if (initial == null) "Add Customer" else "Edit Customer",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(
                        name.trim(),
                        phone.trim(),
                        email.trim().ifBlank { null },
                        whatsapp.trim().ifBlank { null },
                        instagram.trim().ifBlank { null },
                        tiktok.trim().ifBlank { null },
                        address.trim().ifBlank { null },
                        state,
                        tags,
                        notes.trim().ifBlank { null }
                    )
                },
                enabled = name.isNotBlank() && phone.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Save") }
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
            label = { Text("Full name *") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone (+234) *") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            },
            secondField = { mod ->
                OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp number") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            }
        )
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(value = instagram, onValueChange = { instagram = it }, label = { Text("Instagram @") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            },
            secondField = { mod ->
                OutlinedTextField(value = tiktok, onValueChange = { tiktok = it }, label = { Text("TikTok @") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            }
        )
        ExposedDropdownMenuBox(expanded = stateExpanded, onExpandedChange = { stateExpanded = !stateExpanded }) {
            OutlinedTextField(
                value = state,
                onValueChange = {},
                readOnly = true,
                shape = RoundedCornerShape(16.dp),
                label = { Text("State") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = stateExpanded, onDismissRequest = { stateExpanded = false }) {
                NigerianGeo.states.forEach { st ->
                    DropdownMenuItem(text = { Text(st) }, onClick = { state = st; stateExpanded = false })
                }
            }
        }
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Delivery address") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = tagsRaw, onValueChange = { tagsRaw = it }, label = { Text("Tags (comma separated)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Private notes") }, minLines = 2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun CustomerProfileDialog(
    customer: Customer,
    currencySymbol: String,
    orders: List<Order>,
    payments: List<PaymentRecord>,
    conversations: List<Conversation>,
    followUps: List<FollowUp>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    AdaptiveFormModal(
        title = customer.name,
        subtitle = "Customer profile & financial history",
        onDismiss = onDismiss,
        confirmButton = {
            OutlinedButton(
                onClick = onEdit,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Edit Profile") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Close") }
        }
    ) {
        Text("Phone: ${customer.phone} · State: ${customer.state ?: "Nigeria"}", style = MaterialTheme.typography.bodySmall)
        if (!customer.address.isNullOrBlank()) {
            Text("Address: ${customer.address}", style = MaterialTheme.typography.bodySmall)
        }
        if (!customer.instagramHandle.isNullOrBlank() || !customer.tiktokHandle.isNullOrBlank()) {
            Text("Social: IG ${customer.instagramHandle ?: "-"} · TikTok ${customer.tiktokHandle ?: "-"}", style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        Text("Financial Summary", style = MaterialTheme.typography.titleSmall)
        Text("Total Orders: ${customer.totalOrders}", style = MaterialTheme.typography.bodySmall)
        Text("Total Spent: ${CurrencyFormat.formatNaira(customer.totalSpentKobo, currencySymbol)}", style = MaterialTheme.typography.bodySmall)
        Text("Total Paid: ${CurrencyFormat.formatNaira(customer.totalPaidKobo, currencySymbol)}", style = MaterialTheme.typography.bodySmall)
        Text(
            "Outstanding Balance: ${CurrencyFormat.formatNaira(customer.outstandingBalanceKobo, currencySymbol)}",
            style = MaterialTheme.typography.bodySmall,
            color = if (customer.outstandingBalanceKobo > 0L) StatusDanger else StatusSuccess,
            fontWeight = FontWeight.SemiBold
        )
        HorizontalDivider()
        Text("Orders (${orders.size}) · Payments (${payments.size}) · Chats (${conversations.size}) · Follow-ups (${followUps.size})", style = MaterialTheme.typography.labelMedium)
        orders.take(4).forEach { o ->
            Text("• ${o.orderNumber} — ${CurrencyFormat.formatNaira(o.totalKobo, currencySymbol)} (${o.orderStatusEnum().label})", style = MaterialTheme.typography.bodySmall)
        }
        if (!customer.privateNotes.isNullOrBlank()) {
            HorizontalDivider()
            Text("Private Notes: ${customer.privateNotes}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
