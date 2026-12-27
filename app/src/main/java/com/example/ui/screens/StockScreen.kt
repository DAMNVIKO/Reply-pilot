package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.Product
import com.example.data.model.StockAvailability
import com.example.data.model.StockMovement
import com.example.data.repository.ProductPhotoAnalysisResult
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
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockScreen(
    business: Business,
    products: List<Product>,
    movements: List<StockMovement>,
    isExpanded: Boolean,
    onSaveProduct: (String?, String, String, String?, String, Long, Long, Long, Long, Boolean) -> Unit,
    onAdjustStock: (String, Long, String) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    productPhotoAiState: UiState<ProductPhotoAnalysisResult>? = null,
    productPhotoUriDraft: String? = null,
    onAnalyzeProductPhoto: (android.net.Uri) -> Unit = {},
    onAttachProductPhoto: (android.net.Uri) -> Unit = {},
    onClearProductPhotoAiState: () -> Unit = {},
    onSaveProductWithPhoto: ((String?, String, String, String?, String, Long, Long, Long, Long, Boolean, String?) -> Unit)? = null
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var onlyLowOrOutStock by remember { mutableStateOf(false) }
    var showProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var adjustProduct by remember { mutableStateOf<Product?>(null) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showPublicCatalogue by remember { mutableStateOf(false) }

    val categories = remember(products) { products.map { it.category }.distinct().sorted() }
    val lowOrOutCount = remember(products) {
        products.count { it.availability() != StockAvailability.IN_STOCK }
    }
    val filtered = remember(products, searchQuery, categoryFilter, onlyLowOrOutStock) {
        val q = searchQuery.trim().lowercase()
        products.filter { p ->
            val matchCat = categoryFilter == null || p.category == categoryFilter
            val matchLow = !onlyLowOrOutStock || p.availability() != StockAvailability.IN_STOCK
            val matchText = q.isEmpty() || p.name.lowercase().contains(q) || p.sku.lowercase().contains(q)
            matchCat && matchLow && matchText
        }
    }

    val inventoryValueKobo = remember(products) { products.sumOf { it.sellingPriceKobo * it.availableQty.coerceAtLeast(0L) } }
    val inventoryCostKobo = remember(products) { products.sumOf { it.costPriceKobo * it.availableQty.coerceAtLeast(0L) } }
    val estProfitKobo = inventoryValueKobo - inventoryCostKobo

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Stock",
                subtitle = "${products.size} SKUs · Retail Value ${CurrencyFormat.formatNaira(inventoryValueKobo, cur)} · Est. Margin ${CurrencyFormat.formatNaira(estProfitKobo, cur)}",
                primaryActionLabel = "Add Product",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = {
                    onClearProductPhotoAiState()
                    editingProduct = null
                    showProductDialog = true
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth().testTag("stock_kpi_strip"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockKpiBadge("Total SKUs", "${products.size}", tokens.accentSoft, tokens.onAccentSoft)
                StockKpiBadge(
                    "Low / Out",
                    "$lowOrOutCount items",
                    if (lowOrOutCount > 0) StatusWarningContainer else StatusSuccessContainer,
                    if (lowOrOutCount > 0) StatusWarning else StatusSuccess
                )
                StockKpiBadge("Retail Value", CurrencyFormat.formatNaira(inventoryValueKobo, cur), StatusInfoContainer, StatusInfo)
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPublicCatalogue = true },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("public_catalogue_button")
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Public Catalogue Preview")
                }
                OutlinedButton(
                    onClick = { showHistoryDialog = true },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Movement History (${movements.size})")
                }
                OutlinedButton(
                    onClick = {
                        val whatsappList = buildString {
                            appendLine("*${business.name} — Available Catalogue*")
                            products.filter { it.publicListingEnabled && it.availableQty > 0L }.forEach { p ->
                                appendLine("• ${p.name}: ${CurrencyFormat.formatNaira(p.sellingPriceKobo, cur)} (${p.availability().label})")
                            }
                        }
                        SystemActions.copyToClipboard(context, "WhatsApp Stock List", whatsappList)
                    },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Copy WhatsApp List") }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search product name or SKU...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = tokens.cardBorder
                ),
                modifier = Modifier.fillMaxWidth().testTag("stock_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = categoryFilter == null && !onlyLowOrOutStock,
                    onClick = {
                        categoryFilter = null
                        onlyLowOrOutStock = false
                    },
                    shape = CircleShape,
                    label = { Text("All") }
                )
                FilterChip(
                    selected = onlyLowOrOutStock,
                    onClick = { onlyLowOrOutStock = !onlyLowOrOutStock },
                    shape = CircleShape,
                    label = { Text("Low / Out Stock") },
                    modifier = Modifier.testTag("stock_filter_low_stock")
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                        shape = CircleShape,
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Inventory2,
                    title = "No products in stock",
                    message = "Add spare parts or retail SKUs with cost and selling prices so ReplyPilot AI can quote accurately and Orders deduct stock safely.",
                    actionLabel = "Add Product",
                    onAction = {
                        editingProduct = null
                        showProductDialog = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { prod ->
                val avail = prod.availability()
                val (badgeBg, badgeFg) = when (avail) {
                    StockAvailability.IN_STOCK -> StatusSuccessContainer to StatusSuccess
                    StockAvailability.FEW_LEFT -> StatusWarningContainer to StatusWarning
                    StockAvailability.OUT_OF_STOCK -> StatusDangerContainer to StatusDanger
                }
                ReplyPilotCard(
                    accentStripColor = badgeFg,
                    modifier = Modifier.fillMaxWidth().testTag("product_card_${prod.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!prod.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = prod.imageUrl,
                                    contentDescription = "${prod.name} photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .testTag("product_photo_${prod.id}")
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("SKU: ${prod.sku} · ${prod.category}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(label = "${avail.label} (${prod.availableQty})", containerColor = badgeBg, contentColor = badgeFg)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sell ${CurrencyFormat.formatNaira(prod.sellingPriceKobo, cur)} · Cost ${CurrencyFormat.formatNaira(prod.costPriceKobo, cur)}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { adjustProduct = prod },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Adjust")
                            }
                            IconButton(onClick = {
                                onClearProductPhotoAiState()
                                editingProduct = prod
                                showProductDialog = true
                            }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit product") }
                            IconButton(onClick = { onDeleteProduct(prod) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete product", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showProductDialog) {
        ProductFormDialog(
            initial = editingProduct,
            productPhotoAiState = productPhotoAiState,
            productPhotoUriDraft = productPhotoUriDraft,
            onAnalyzeProductPhoto = onAnalyzeProductPhoto,
            onAttachProductPhoto = onAttachProductPhoto,
            onDismiss = {
                onClearProductPhotoAiState()
                showProductDialog = false
            },
            onSave = { name, sku, desc, cat, sell, cost, qty, thresh, publicEnabled, imgUrl ->
                if (onSaveProductWithPhoto != null) {
                    onSaveProductWithPhoto(editingProduct?.id, name, sku, desc, cat, sell, cost, qty, thresh, publicEnabled, imgUrl)
                } else {
                    onSaveProduct(editingProduct?.id, name, sku, desc, cat, sell, cost, qty, thresh, publicEnabled)
                }
                onClearProductPhotoAiState()
                showProductDialog = false
            }
        )
    }

    adjustProduct?.let { prod ->
        AdjustStockDialog(
            product = prod,
            onDismiss = { adjustProduct = null },
            onConfirm = { delta, reason ->
                onAdjustStock(prod.id, delta, reason)
                adjustProduct = null
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Stock Movement Audit Log", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (movements.isEmpty()) {
                        Text("No stock movements recorded yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        movements.take(25).forEach { m ->
                            val sign = if (m.deltaQty > 0) "+${m.deltaQty}" else m.deltaQty.toString()
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${m.productName} ($sign): ${m.previousQty} -> ${m.newQty}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    Text("${m.reason} · ${DateFormatters.formatTimestamp(m.createdAt)}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showHistoryDialog = false },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Close") }
            }
        )
    }

    if (showPublicCatalogue) {
        // STRICT INVARIANT: Never expose exact stock counts or cost prices in Public Stock Catalogue Preview
        AlertDialog(
            onDismissRequest = { showPublicCatalogue = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("${business.name} — Public Catalogue", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Customer view displays prices and availability status only (exact warehouse counts are hidden).",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                    products.filter { it.publicListingEnabled }.forEach { p ->
                        val avail = p.availability()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(CurrencyFormat.formatNaira(p.sellingPriceKobo, cur), style = MaterialTheme.typography.labelMedium, color = tokens.onAccentSoft)
                                }
                                StatusPill(
                                    label = avail.label,
                                    containerColor = when (avail) {
                                        StockAvailability.IN_STOCK -> StatusSuccessContainer
                                        StockAvailability.FEW_LEFT -> StatusWarningContainer
                                        StockAvailability.OUT_OF_STOCK -> StatusDangerContainer
                                    },
                                    contentColor = when (avail) {
                                        StockAvailability.IN_STOCK -> StatusSuccess
                                        StockAvailability.FEW_LEFT -> StatusWarning
                                        StockAvailability.OUT_OF_STOCK -> StatusDanger
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPublicCatalogue = false },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductFormDialog(
    initial: Product?,
    productPhotoAiState: UiState<ProductPhotoAnalysisResult>? = null,
    productPhotoUriDraft: String? = null,
    onAnalyzeProductPhoto: (android.net.Uri) -> Unit = {},
    onAttachProductPhoto: (android.net.Uri) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, Long, Long, Long, Long, Boolean, String?) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var sku by remember { mutableStateOf(initial?.sku.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Engine & Drivetrain") }
    var sellNaira by remember { mutableStateOf(CurrencyFormat.koboToEditableNaira(initial?.sellingPriceKobo ?: 0L)) }
    var costNaira by remember { mutableStateOf(CurrencyFormat.koboToEditableNaira(initial?.costPriceKobo ?: 0L)) }
    var qtyText by remember { mutableStateOf(initial?.availableQty?.toString() ?: "10") }
    var thresholdText by remember { mutableStateOf(initial?.lowStockThreshold?.toString() ?: "3") }
    var publicListing by remember { mutableStateOf(initial?.publicListingEnabled ?: true) }
    val resolvedPhotoUrl = productPhotoUriDraft?.takeIf { it.isNotBlank() } ?: initial?.imageUrl

    LaunchedEffect(productPhotoAiState) {
        if (productPhotoAiState is UiState.Success) {
            val ai = productPhotoAiState.data
            if (ai.suggestedName.isNotBlank()) name = ai.suggestedName
            if (ai.suggestedCategory.isNotBlank()) category = ai.suggestedCategory
            if (ai.suggestedSku.isNotBlank()) sku = ai.suggestedSku
            if (ai.suggestedDescription.isNotBlank()) description = ai.suggestedDescription
            if (ai.suggestedPriceNaira > 0L) sellNaira = ai.suggestedPriceNaira.toString()
        }
    }

    val scanPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAnalyzeProductPhoto(uri)
    }

    val attachPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachProductPhoto(uri)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text(if (initial == null) "Add Product" else "Edit Product", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            scanPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = productPhotoAiState !is UiState.Loading,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("stock_scan_product_photo_button")
                    ) {
                        if (productPhotoAiState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analyzing Photo…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Photo (AI)")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            attachPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("stock_attach_product_photo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Attach Photo")
                    }
                }

                if (!resolvedPhotoUrl.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncImage(
                            model = resolvedPhotoUrl,
                            contentDescription = "Selected product photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .testTag("product_form_photo_preview")
                        )
                        Text("Photo attached to catalogue item", style = MaterialTheme.typography.labelSmall)
                    }
                }

                when (productPhotoAiState) {
                    is UiState.Success -> {
                        Surface(
                            color = StatusSuccessContainer,
                            border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("stock_photo_ai_banner")
                        ) {
                            Text(
                                text = "AI filled name, SKU, category, description, and suggested price (${productPhotoAiState.data.modelUsed}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSuccess,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is UiState.Error -> {
                        Surface(color = StatusDangerContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(productPhotoAiState.message, style = MaterialTheme.typography.bodySmall, color = StatusDanger, modifier = Modifier.padding(12.dp))
                        }
                    }
                    else -> Unit
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                    modifier = Modifier.fillMaxWidth().testTag("stock_product_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sellNaira,
                        onValueChange = { sellNaira = it },
                        label = { Text("Sell Price (₦) *") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = costNaira,
                        onValueChange = { costNaira = it },
                        label = { Text("Cost Price (₦) (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Quantity") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it },
                        label = { Text("Low threshold") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Compatibility / description (Optional)") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show on public catalogue", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = publicListing, onCheckedChange = { publicListing = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        sku.trim().ifBlank { "SKU-${System.currentTimeMillis() % 10000}" },
                        description.trim().ifBlank { null },
                        category.trim().ifBlank { "General" },
                        CurrencyFormat.parseNairaInputToKobo(sellNaira),
                        CurrencyFormat.parseNairaInputToKobo(costNaira),
                        qtyText.toLongOrNull() ?: 0L,
                        thresholdText.toLongOrNull() ?: 3L,
                        publicListing,
                        resolvedPhotoUrl
                    )
                },
                enabled = name.isNotBlank() && CurrencyFormat.parseNairaInputToKobo(sellNaira) > 0L,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Save Product") }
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

@Composable
private fun StockKpiBadge(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = 0.85f))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = contentColor)
        }
    }
}

@Composable
private fun AdjustStockDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var deltaText by remember { mutableStateOf("5") }
    var reason by remember { mutableStateOf("Supplier restock") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Adjust Stock · ${product.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current quantity: ${product.availableQty}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { deltaText = it },
                    label = { Text("Change (+/- quantity, e.g. 10 or -2)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (mandatory audit trail)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val delta = deltaText.trim().toLongOrNull() ?: 0L
            Button(
                onClick = { onConfirm(delta, reason.trim()) },
                enabled = delta != 0L && reason.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Apply Adjustment") }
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
