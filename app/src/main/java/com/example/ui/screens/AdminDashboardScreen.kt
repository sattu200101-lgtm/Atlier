package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.AtelierEmptyState
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.StatusPill
import com.example.ui.state.AdminAnalyticsUi
import com.example.ui.theme.*
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    currentUser: UserEntity?,
    analytics: AdminAnalyticsUi,
    products: List<ProductEntity>,
    variants: List<ProductVariantEntity>,
    categories: List<CategoryEntity>,
    orders: List<OrderEntity>,
    coupons: List<CouponEntity>,
    users: List<UserEntity>,
    returns: List<ReturnRequestEntity>,
    tickets: List<SupportTicketEntity>,
    reviews: List<ReviewEntity>,
    inventoryMovements: List<InventoryMovementEntity>,
    auditLogs: List<AuditLogEntity>,
    onBack: () -> Unit,
    onSaveProduct: (ProductEntity, ProductVariantEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onAdjustStock: (ProductVariantEntity, String, Int, String) -> Unit,
    onUpdateOrderStatus: (OrderEntity, String) -> Unit,
    onProcessReturn: (ReturnRequestEntity, String, String) -> Unit,
    onReplyTicket: (SupportTicketEntity, String, String) -> Unit,
    onSaveCoupon: (CouponEntity) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onToggleUserRestriction: (UserEntity) -> Unit,
    onUpdateUserRole: (UserEntity, String) -> Unit,
    onModerateReview: (ReviewEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    if (currentUser == null || currentUser.role == "CUSTOMER") {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Restricted Access") },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    }
                )
            }
        ) { padding ->
            AtelierEmptyState(
                icon = Icons.Filled.Lock,
                title = "Administrator Authorization Required",
                subtitle = "Sign in with an administrator role to access inventory, order processing, and store analytics.",
                modifier = Modifier.padding(padding)
            )
        }
        return
    }

    var activeTab by remember { mutableStateOf("OVERVIEW") }
    var showProductEditor by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showCouponDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var orderSearch by remember { mutableStateOf("") }

    val productsById = remember(products) { products.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Atelier Admin Console", style = MaterialTheme.typography.titleMedium)
                        Text("${currentUser.fullName} • ${currentUser.role}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to Store") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val tabs = listOf(
                "OVERVIEW" to "Overview",
                "PRODUCTS" to "Products",
                "INVENTORY" to "Inventory",
                "ORDERS" to "Orders",
                "COUPONS" to "Coupons",
                "CUSTOMERS" to "Customers",
                "OPS" to "Returns/Tickets",
                "AUDIT" to "Audit"
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs) { (key, label) ->
                    FilterChip(
                        selected = activeTab == key,
                        onClick = { activeTab = key },
                        label = { Text(label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    "OVERVIEW" -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiCard("Total Revenue", FormatUtils.formatPrice(analytics.totalRevenueCents), AtelierSuccess, Modifier.weight(1f))
                                AdminKpiCard("Avg Order Value", FormatUtils.formatPrice(analytics.avgOrderValueCents), AtelierRoyalBlue, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiCard("Orders", "${analytics.totalOrders} (${analytics.pendingOrders} active)", AtelierObsidian, Modifier.weight(1f))
                                AdminKpiCard("Low Stock Alerts", "${analytics.lowStockCount} SKUs", if (analytics.lowStockCount > 0) AtelierWarning else AtelierSuccess, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiCard("Customers", "${analytics.totalCustomers}", AtelierObsidian, Modifier.weight(1f))
                                AdminKpiCard("Catalog SKUs", "${analytics.totalProducts} products", AtelierObsidian, Modifier.weight(1f))
                            }
                        }
                        // Revenue Bar Chart via Jetpack Compose Canvas
                        item {
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Weekly Revenue Trend", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(12.dp))
                                    val barColor = MaterialTheme.colorScheme.secondary
                                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    val maxVal = (analytics.revenueSeries.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp)
                                    ) {
                                        val count = analytics.revenueSeries.size.coerceAtLeast(1)
                                        val slotW = size.width / count
                                        val barW = slotW * 0.55f
                                        analytics.revenueSeries.forEachIndexed { idx, (_, value) ->
                                            val x = idx * slotW + (slotW - barW) / 2f
                                            drawRoundRect(
                                                color = trackColor,
                                                topLeft = Offset(x, 0f),
                                                size = Size(barW, size.height),
                                                cornerRadius = CornerRadius(10f, 10f)
                                            )
                                            val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                                            val barH = size.height * ratio
                                            drawRoundRect(
                                                color = barColor,
                                                topLeft = Offset(x, size.height - barH),
                                                size = Size(barW, barH),
                                                cornerRadius = CornerRadius(10f, 10f)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                        analytics.revenueSeries.forEach { (day, _) ->
                                            Text(day, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text("Top Selling Products", style = MaterialTheme.typography.titleMedium)
                        }
                        items(analytics.topProducts, key = { it.id }) { prod ->
                            Card(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                ListItem(
                                    headlineContent = { Text(prod.title) },
                                    supportingContent = { Text("${prod.brand} • ${prod.sku}") },
                                    trailingContent = { Text("${prod.salesCount} sold", style = MaterialTheme.typography.titleSmall) }
                                )
                            }
                        }
                    }

                    "PRODUCTS" -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        editingProduct = null
                                        showProductEditor = true
                                    },
                                    modifier = Modifier.weight(1f).testTag("admin_add_product_btn")
                                ) {
                                    Icon(Icons.Filled.Add, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("New Product")
                                }
                                OutlinedButton(
                                    onClick = { showCategoryDialog = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add Category")
                                }
                            }
                        }
                        items(products, key = { it.id }) { product ->
                            val prodVars = variants.filter { it.productId == product.id }
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(product.title, style = MaterialTheme.typography.titleMedium)
                                            Text("${product.sku} • ${FormatUtils.formatPrice(product.priceCents)} • Stock: ${prodVars.sumOf { it.stockQuantity }}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                editingProduct = product
                                                showProductEditor = true
                                            }) {
                                                Icon(Icons.Outlined.Edit, "Edit product")
                                            }
                                            IconButton(onClick = { onDeleteProduct(product) }) {
                                                Icon(Icons.Outlined.DeleteOutline, "Delete product", tint = AtelierError)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text("Categories (${categories.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(categories, key = { it.id }) { cat ->
                            Card(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                ListItem(
                                    headlineContent = { Text(cat.name) },
                                    supportingContent = { Text(cat.description) },
                                    trailingContent = {
                                        IconButton(onClick = { onDeleteCategory(cat) }) {
                                            Icon(Icons.Outlined.DeleteOutline, "Delete category")
                                        }
                                    }
                                )
                            }
                        }
                    }

                    "INVENTORY" -> {
                        items(variants, key = { it.id }) { v ->
                            val title = productsById[v.productId]?.title ?: "Product #${v.productId}"
                            val isLow = v.stockQuantity <= v.lowStockThreshold
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (isLow) AtelierWarning else MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall)
                                        Text("${v.colorName} • ${v.sizeLabel} (${v.sku})", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "Stock: ${v.stockQuantity}" + if (isLow) " (LOW STOCK)" else "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (v.stockQuantity == 0) AtelierError else if (isLow) AtelierWarning else AtelierSuccess
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onAdjustStock(v, title, -1, "Manual Audit Adjustment") },
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            enabled = v.stockQuantity > 0
                                        ) { Text("-1") }
                                        Button(
                                            onClick = { onAdjustStock(v, title, 10, "Supplier Restock") },
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) { Text("+10") }
                                    }
                                }
                            }
                        }
                        item {
                            Text("Recent Inventory Movements", style = MaterialTheme.typography.titleMedium)
                        }
                        items(inventoryMovements.take(15), key = { it.id }) { mv ->
                            ListItem(
                                headlineContent = { Text("${mv.productTitle} (${mv.variantLabel})") },
                                supportingContent = { Text("${mv.reason} • By ${mv.actorEmail}") },
                                trailingContent = {
                                    Text(
                                        "${if (mv.delta >= 0) "+" else ""}${mv.delta} -> ${mv.newQuantity}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }

                    "ORDERS" -> {
                        item {
                            OutlinedTextField(
                                value = orderSearch,
                                onValueChange = { orderSearch = it },
                                placeholder = { Text("Search order ID, customer, or email…") },
                                leadingIcon = { Icon(Icons.Filled.Search, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val filteredOrders = orders.filter {
                            orderSearch.isBlank() ||
                                it.id.contains(orderSearch, true) ||
                                it.customerName.contains(orderSearch, true) ||
                                it.customerEmail.contains(orderSearch, true)
                        }
                        items(filteredOrders, key = { it.id }) { order ->
                            var expanded by remember { mutableStateOf(false) }
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${order.id} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                                        OrderStatusBadge(order.orderStatus)
                                    }
                                    Text("${FormatUtils.formatPrice(order.totalCents)} • ${order.paymentMethod} (${order.paymentStatus})", style = MaterialTheme.typography.bodySmall)
                                    Box {
                                        OutlinedButton(onClick = { expanded = true }) {
                                            Text("Update Status")
                                            Icon(Icons.Filled.ArrowDropDown, null)
                                        }
                                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                            listOf("CONFIRMED", "PROCESSING", "PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED", "REFUNDED").forEach { st ->
                                                DropdownMenuItem(
                                                    text = { Text(st) },
                                                    onClick = {
                                                        onUpdateOrderStatus(order, st)
                                                        expanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "COUPONS" -> {
                        item {
                            Button(onClick = { showCouponDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Create Promotion / Coupon")
                            }
                        }
                        items(coupons, key = { it.code }) { c ->
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                ListItem(
                                    headlineContent = { Text("${c.code} — ${c.description}") },
                                    supportingContent = { Text("${c.discountType} (${c.discountValue}) • Used ${c.usedCount}/${c.usageLimit}") },
                                    trailingContent = {
                                        IconButton(onClick = { onDeleteCoupon(c.code) }) {
                                            Icon(Icons.Outlined.DeleteOutline, "Delete coupon", tint = AtelierError)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    "CUSTOMERS" -> {
                        items(users, key = { it.id }) { u ->
                            var roleMenu by remember { mutableStateOf(false) }
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                                            Text("${u.email} • ${u.loyaltyPoints} pts", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(u.role, AtelierRoyalBlueSoft, AtelierRoyalBlue)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box {
                                            OutlinedButton(onClick = { roleMenu = true }) { Text("Change Role") }
                                            DropdownMenu(expanded = roleMenu, onDismissRequest = { roleMenu = false }) {
                                                listOf("CUSTOMER", "PRODUCT_MANAGER", "ORDER_MANAGER", "INVENTORY_MANAGER", "SUPPORT_AGENT", "SUPER_ADMIN").forEach { role ->
                                                    DropdownMenuItem(
                                                        text = { Text(role) },
                                                        onClick = {
                                                            onUpdateUserRole(u, role)
                                                            roleMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        if (u.id != currentUser.id) {
                                            OutlinedButton(onClick = { onToggleUserRestriction(u) }) {
                                                Text(if (u.isRestricted) "Unrestrict" else "Restrict Account")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "OPS" -> {
                        item { Text("Return & Refund Requests (${returns.size})", style = MaterialTheme.typography.titleMedium) }
                        items(returns, key = { it.id }) { r ->
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${r.productTitle} (${r.orderId})", style = MaterialTheme.typography.titleSmall)
                                        OrderStatusBadge(r.status)
                                    }
                                    Text("${r.resolutionType}: ${r.reason}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onProcessReturn(r, "REFUND_PROCESSED", "Refund issued via gateway") }) {
                                            Text("Approve & Refund")
                                        }
                                        OutlinedButton(onClick = { onProcessReturn(r, "REJECTED", "Outside return policy window") }) {
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }
                        item { Text("Support Tickets (${tickets.size})", style = MaterialTheme.typography.titleMedium) }
                        items(tickets, key = { it.id }) { tk ->
                            var replyText by remember { mutableStateOf(tk.adminReply ?: "") }
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tk.subject, style = MaterialTheme.typography.titleSmall)
                                        OrderStatusBadge(tk.status)
                                    }
                                    Text("${tk.customerEmail}: ${tk.message}", style = MaterialTheme.typography.bodySmall)
                                    OutlinedTextField(replyText, { replyText = it }, label = { Text("Admin Response") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = { onReplyTicket(tk, "RESOLVED", replyText) }, enabled = replyText.isNotBlank()) {
                                        Text("Send Reply & Resolve")
                                    }
                                }
                            }
                        }
                        item { Text("Review Moderation (${reviews.count { it.isReported }} flagged)", style = MaterialTheme.typography.titleMedium) }
                        items(reviews.filter { it.isReported || !it.isApproved }, key = { it.id }) { rev ->
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, AtelierWarning)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${rev.title} (${rev.rating}★) by ${rev.authorName}", style = MaterialTheme.typography.titleSmall)
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onModerateReview(rev, true) }) { Text("Approve") }
                                        OutlinedButton(onClick = { onModerateReview(rev, false) }) { Text("Hide") }
                                    }
                                }
                            }
                        }
                    }

                    "AUDIT" -> {
                        items(auditLogs, key = { it.id }) { log ->
                            Card(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                ListItem(
                                    headlineContent = { Text("${log.action}: ${log.target}") },
                                    supportingContent = { Text("${log.details}\n${log.actorEmail} (${log.actorRole}) • ${FormatUtils.formatDateTime(log.createdAt)}") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProductEditor) {
        AdminProductEditorDialog(
            initial = editingProduct,
            categories = categories,
            onDismiss = { showProductEditor = false },
            onSave = { prod, variant ->
                onSaveProduct(prod, variant)
                showProductEditor = false
            }
        )
    }

    if (showCouponDialog) {
        var code by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("PERCENTAGE") }
        var value by remember { mutableStateOf("10") }
        var minOrder by remember { mutableStateOf("50") }
        AlertDialog(
            onDismissRequest = { showCouponDialog = false },
            title = { Text("Create Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it.uppercase() }, label = { Text("Code (e.g. WINTER20)") })
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PERCENTAGE", "FIXED_CENTS", "FREE_SHIPPING").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.take(6)) })
                        }
                    }
                    OutlinedTextField(value, { value = it }, label = { Text(if (type == "PERCENTAGE") "Percent (e.g. 20)" else "Amount in dollars (e.g. 25)") })
                    OutlinedTextField(minOrder, { minOrder = it }, label = { Text("Minimum order ($)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rawVal = value.toLongOrNull() ?: 10L
                        val finalVal = if (type == "FIXED_CENTS") rawVal * 100L else rawVal
                        onSaveCoupon(
                            CouponEntity(
                                code = code,
                                description = desc.ifBlank { "Promotional Offer" },
                                discountType = type,
                                discountValue = finalVal,
                                minOrderCents = (minOrder.toLongOrNull() ?: 0L) * 100L,
                                expiresAtEpochMs = System.currentTimeMillis() + 30L * 86_400_000L
                            )
                        )
                        showCouponDialog = false
                    },
                    enabled = code.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCouponDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCategoryDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("New Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Category Name") })
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCategory(
                            CategoryEntity(
                                name = name,
                                slug = name.lowercase().replace(" ", "-"),
                                description = desc,
                                imageKey = "cat_home"
                            )
                        )
                        showCategoryDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCategoryDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminKpiCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun AdminProductEditorDialog(
    initial: ProductEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (ProductEntity, ProductVariantEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var brand by remember { mutableStateOf(initial?.brand ?: "Atelier Studio") }
    var sku by remember { mutableStateOf(initial?.sku ?: "ATL-NEW-${(100..999).random()}") }
    var priceDollars by remember { mutableStateOf(initial?.let { (it.priceCents / 100).toString() } ?: "199") }
    var stockQty by remember { mutableStateOf("15") }
    var description by remember { mutableStateOf(initial?.description ?: "Precision-crafted modern essential.") }
    var imageUri by remember { mutableStateOf(initial?.imageKeysCsv?.split(",")?.firstOrNull() ?: "prod_headphones") }
    val selectedCategory = categories.firstOrNull { it.id == initial?.categoryId } ?: categories.firstOrNull()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Product" else "Edit Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Product Title") })
                OutlinedTextField(brand, { brand = it }, label = { Text("Brand") })
                OutlinedTextField(sku, { sku = it }, label = { Text("SKU") })
                OutlinedTextField(priceDollars, { priceDollars = it }, label = { Text("Price (USD)") })
                if (initial == null) {
                    OutlinedTextField(stockQty, { stockQty = it }, label = { Text("Initial Variant Stock") })
                }
                OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 2)
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text("Upload Product Photo (Photo Picker)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = (priceDollars.toLongOrNull() ?: 199L) * 100L
                    val prod = (initial ?: ProductEntity(
                        title = title,
                        brand = brand,
                        sku = sku,
                        categoryId = selectedCategory?.id ?: 1L,
                        subcategoryName = selectedCategory?.name ?: "General",
                        description = description,
                        featuresText = "• Precision crafted\n• Atelier verified quality",
                        dimensions = "Standard dimensions",
                        materials = "Signature studio materials",
                        warrantyInfo = "2-Year Atelier Warranty",
                        returnPolicy = "30-day complimentary returns",
                        priceCents = cents,
                        originalPriceCents = (cents * 115L) / 100L,
                        isNewArrival = true,
                        isFeatured = true,
                        imageKeysCsv = imageUri
                    )).copy(
                        title = title,
                        brand = brand,
                        sku = sku,
                        priceCents = cents,
                        description = description,
                        imageKeysCsv = imageUri
                    )
                    val variant = ProductVariantEntity(
                        productId = prod.id,
                        sku = "$sku-STD",
                        colorName = "Signature",
                        colorHex = 0xFF1A1C22,
                        sizeLabel = "Standard",
                        stockQuantity = stockQty.toIntOrNull() ?: 15
                    )
                    onSave(prod, variant)
                },
                enabled = title.isNotBlank() && sku.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
