package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.FormatUtils

@Composable
fun AuthAccountScreen(
    currentUser: UserEntity?,
    orders: List<OrderEntity>,
    orderItemsMap: Map<String, List<OrderItemEntity>>,
    addresses: List<AddressEntity>,
    notifications: List<NotificationEntity>,
    returns: List<ReturnRequestEntity>,
    tickets: List<SupportTicketEntity>,
    loyaltyHistory: List<LoyaltyTransactionEntity>,
    userReviews: List<ReviewEntity>,
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    onLogin: (String, String, (UserEntity) -> Unit, (String) -> Unit) -> Unit,
    onRegister: (String, String, String, String, String?, Boolean, (UserEntity) -> Unit, (String) -> Unit) -> Unit,
    onResetPassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onLogout: () -> Unit,
    onUpdateProfile: (String, String, Boolean) -> Unit,
    onChangePassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onSaveAddress: (AddressEntity) -> Unit,
    onDeleteAddress: (Long) -> Unit,
    onSubmitReturn: (OrderEntity, OrderItemEntity, String, String, String?) -> Unit,
    onCreateTicket: (String?, String, String, String) -> Unit,
    onMarkNotificationRead: (Long) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (currentUser == null) {
        AuthGatewayView(
            onLogin = onLogin,
            onRegister = onRegister,
            onResetPassword = onResetPassword,
            modifier = modifier
        )
    } else {
        CustomerDashboardView(
            user = currentUser,
            orders = orders,
            orderItemsMap = orderItemsMap,
            addresses = addresses,
            notifications = notifications,
            returns = returns,
            tickets = tickets,
            loyaltyHistory = loyaltyHistory,
            userReviews = userReviews,
            isDarkTheme = isDarkTheme,
            onToggleDarkTheme = onToggleDarkTheme,
            onLogout = onLogout,
            onUpdateProfile = onUpdateProfile,
            onChangePassword = onChangePassword,
            onSaveAddress = onSaveAddress,
            onDeleteAddress = onDeleteAddress,
            onSubmitReturn = onSubmitReturn,
            onCreateTicket = onCreateTicket,
            onMarkNotificationRead = onMarkNotificationRead,
            onMarkAllNotificationsRead = onMarkAllNotificationsRead,
            onOpenAdminDashboard = onOpenAdminDashboard,
            modifier = modifier
        )
    }
}

@Composable
private fun AuthGatewayView(
    onLogin: (String, String, (UserEntity) -> Unit, (String) -> Unit) -> Unit,
    onRegister: (String, String, String, String, String?, Boolean, (UserEntity) -> Unit, (String) -> Unit) -> Unit,
    onResetPassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("LOGIN") } // LOGIN, REGISTER, FORGOT
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var referral by remember { mutableStateOf("") }
    var newsletter by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Atelier Private Access", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Sign in to track orders, sync your bag, redeem rewards, or manage the store.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Quick Demo Account Chips
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Demo Sign-In (Salted PBKDF2 Verified)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                mode = "LOGIN"
                                email = "elena@atelier.store"
                                password = "ShopAtelier2026!"
                                errorMsg = null
                            },
                            modifier = Modifier.weight(1f).testTag("fill_customer_demo")
                        ) {
                            Text("Customer Demo", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                mode = "LOGIN"
                                email = "admin@atelier.store"
                                password = "AdminAtelier2026!"
                                errorMsg = null
                            },
                            modifier = Modifier.weight(1f).testTag("fill_admin_demo")
                        ) {
                            Text("Admin Demo", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == "LOGIN", onClick = { mode = "LOGIN"; errorMsg = null }, label = { Text("Sign In") })
                FilterChip(selected = mode == "REGISTER", onClick = { mode = "REGISTER"; errorMsg = null }, label = { Text("Create Account") })
                FilterChip(selected = mode == "FORGOT", onClick = { mode = "FORGOT"; errorMsg = null }, label = { Text("Reset Password") })
            }
        }

        if (mode == "REGISTER") {
            item { OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(phone, { phone = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth()) }
        }
        item {
            OutlinedTextField(
                email, { email = it },
                label = { Text("Email Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
            )
        }
        item {
            OutlinedTextField(
                password, { password = it },
                label = { Text(if (mode == "FORGOT") "New Password (8+ chars)" else "Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
            )
        }
        if (mode == "REGISTER") {
            item {
                OutlinedTextField(referral, { referral = it }, label = { Text("Referral Code (Optional, try ELENA-VIP)") }, modifier = Modifier.fillMaxWidth())
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = newsletter, onCheckedChange = { newsletter = it })
                    Text("Receive member-only drops & editorial dispatches", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        errorMsg?.let { err ->
            item { Text(err, color = AtelierError, style = MaterialTheme.typography.bodyMedium) }
        }
        infoMsg?.let { msg ->
            item { Text(msg, color = AtelierSuccess, style = MaterialTheme.typography.bodyMedium) }
        }

        item {
            Button(
                onClick = {
                    errorMsg = null
                    infoMsg = null
                    when (mode) {
                        "LOGIN" -> onLogin(email, password, {}, { errorMsg = it })
                        "REGISTER" -> onRegister(fullName, email, phone, password, referral, newsletter, {}, { errorMsg = it })
                        "FORGOT" -> onResetPassword(email, password) { ok, msg ->
                            if (ok) {
                                infoMsg = msg
                                mode = "LOGIN"
                            } else {
                                errorMsg = msg
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_submit_btn")
            ) {
                Text(
                    when (mode) {
                        "LOGIN" -> "Sign In"
                        "REGISTER" -> "Create Account"
                        else -> "Update Password"
                    }
                )
            }
        }
    }
}

@Composable
private fun CustomerDashboardView(
    user: UserEntity,
    orders: List<OrderEntity>,
    orderItemsMap: Map<String, List<OrderItemEntity>>,
    addresses: List<AddressEntity>,
    notifications: List<NotificationEntity>,
    returns: List<ReturnRequestEntity>,
    tickets: List<SupportTicketEntity>,
    loyaltyHistory: List<LoyaltyTransactionEntity>,
    userReviews: List<ReviewEntity>,
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    onLogout: () -> Unit,
    onUpdateProfile: (String, String, Boolean) -> Unit,
    onChangePassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onSaveAddress: (AddressEntity) -> Unit,
    onDeleteAddress: (Long) -> Unit,
    onSubmitReturn: (OrderEntity, OrderItemEntity, String, String, String?) -> Unit,
    onCreateTicket: (String?, String, String, String) -> Unit,
    onMarkNotificationRead: (Long) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf("OVERVIEW") }
    var selectedOrderForDetail by remember { mutableStateOf<OrderEntity?>(null) }
    var returnTarget by remember { mutableStateOf<Pair<OrderEntity, OrderItemEntity>?>(null) }
    var showAddAddress by remember { mutableStateOf(false) }
    var showTicketDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showProfileEdit by remember { mutableStateOf(false) }

    val unreadCount = notifications.count { !it.isRead }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile & Loyalty Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AtelierObsidian,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(shape = CircleShape, color = AtelierGold, modifier = Modifier.size(48.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        user.fullName.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = AtelierObsidian
                                    )
                                }
                            }
                            Column {
                                Text(user.fullName, style = MaterialTheme.typography.titleLarge)
                                Text(user.email, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
                            }
                        }
                        StatusPill("${user.loyaltyTier} • ${user.role}", AtelierGold, AtelierObsidian)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("REWARD BALANCE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                            Text("${user.loyaltyPoints} pts", style = MaterialTheme.typography.headlineMedium, color = AtelierGold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("REFERRAL CODE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                            Text(user.referralCode, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                    }
                    if (user.role != "CUSTOMER") {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onOpenAdminDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierRoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("open_admin_dashboard_btn")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Open Administrator Console")
                        }
                    }
                }
            }
        }

        // Section Switcher Pills
        item {
            val sections = listOf(
                "OVERVIEW" to "Overview",
                "ORDERS" to "Orders (${orders.size})",
                "ADDRESSES" to "Addresses",
                "NOTIFICATIONS" to "Alerts ($unreadCount)",
                "RETURNS" to "Returns",
                "SUPPORT" to "Support",
                "LOYALTY" to "Rewards"
            )
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections) { (key, label) ->
                    FilterChip(
                        selected = activeSection == key,
                        onClick = { activeSection = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (activeSection) {
            "OVERVIEW" -> {
                item {
                    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Account Settings & Security", style = MaterialTheme.typography.titleMedium)
                            ListItem(
                                headlineContent = { Text("Personal Information") },
                                supportingContent = { Text("${user.fullName} • ${user.phone}") },
                                leadingContent = { Icon(Icons.Outlined.Person, null) },
                                trailingContent = { TextButton(onClick = { showProfileEdit = true }) { Text("Edit") } }
                            )
                            ListItem(
                                headlineContent = { Text("Password & Security") },
                                supportingContent = { Text("PBKDF2-SHA256 Protected • Verified Email") },
                                leadingContent = { Icon(Icons.Outlined.Lock, null) },
                                trailingContent = { TextButton(onClick = { showPasswordDialog = true }) { Text("Change") } }
                            )
                            ListItem(
                                headlineContent = { Text("Appearance Mode") },
                                supportingContent = { Text(if (isDarkTheme) "Obsidian Dark" else "Editorial Ivory") },
                                leadingContent = { Icon(Icons.Outlined.Palette, null) },
                                trailingContent = { Switch(checked = isDarkTheme, onCheckedChange = { onToggleDarkTheme() }) }
                            )
                            ListItem(
                                headlineContent = { Text("My Published Reviews") },
                                supportingContent = { Text("${userReviews.size} verified product review(s)") },
                                leadingContent = { Icon(Icons.Outlined.RateReview, null) }
                            )
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onLogout,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AtelierError),
                        border = BorderStroke(1.dp, AtelierError),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }

            "ORDERS" -> {
                if (orders.isEmpty()) {
                    item {
                        AtelierEmptyState(Icons.Outlined.Inventory2, "No orders placed yet", "Your order history and live courier tracking will appear here.")
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        val itemsList = orderItemsMap[order.id].orEmpty()
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().clickable { selectedOrderForDetail = order }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(order.id, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    OrderStatusBadge(order.orderStatus)
                                }
                                Text("${itemsList.sumOf { it.quantity }} item(s) • ${FormatUtils.formatPrice(order.totalCents)} • ${order.paymentStatus}", style = MaterialTheme.typography.bodyMedium)
                                Text("Tracking: ${order.trackingNumber} (${order.courierName})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Text("Tap to view timeline, invoice & return options", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            "ADDRESSES" -> {
                item {
                    Button(onClick = { showAddAddress = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Delivery Address")
                    }
                }
                items(addresses, key = { it.id }) { addr ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        ListItem(
                            headlineContent = { Text("${addr.label} — ${addr.fullName}") },
                            supportingContent = { Text("${addr.houseNumber} ${addr.street}, ${addr.city}, ${addr.state} ${addr.postalCode}, ${addr.country}") },
                            trailingContent = {
                                IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, "Delete address")
                                }
                            }
                        )
                    }
                }
            }

            "NOTIFICATIONS" -> {
                if (unreadCount > 0) {
                    item {
                        TextButton(onClick = onMarkAllNotificationsRead) { Text("Mark all as read") }
                    }
                }
                items(notifications, key = { it.id }) { n ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (n.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth().clickable { onMarkNotificationRead(n.id) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(n.type, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(n.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            "RETURNS" -> {
                if (returns.isEmpty()) {
                    item {
                        AtelierEmptyState(Icons.Outlined.AssignmentReturn, "No return requests", "You can request a return or exchange from any delivered order.")
                    }
                } else {
                    items(returns, key = { it.id }) { ret ->
                        Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ret.productTitle} (${ret.orderId})", style = MaterialTheme.typography.titleSmall)
                                    OrderStatusBadge(ret.status)
                                }
                                Text("${ret.resolutionType}: ${ret.reason}", style = MaterialTheme.typography.bodySmall)
                                Text("Refund Amount: ${FormatUtils.formatPrice(ret.refundAmountCents)}", style = MaterialTheme.typography.labelMedium)
                                if (ret.adminNote.isNotBlank()) {
                                    Text("Store Note: ${ret.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }

            "SUPPORT" -> {
                item {
                    Button(onClick = { showTicketDialog = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.SupportAgent, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Support Ticket")
                    }
                }
                items(tickets, key = { it.id }) { tk ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(tk.subject, style = MaterialTheme.typography.titleSmall)
                                OrderStatusBadge(tk.status)
                            }
                            Text("${tk.category} • ${tk.orderId ?: "General"}", style = MaterialTheme.typography.labelSmall)
                            Text(tk.message, style = MaterialTheme.typography.bodySmall)
                            tk.adminReply?.let { reply ->
                                Surface(color = AtelierSuccessSoft, shape = RoundedCornerShape(8.dp)) {
                                    Text("Concierge Reply: $reply", style = MaterialTheme.typography.bodySmall, color = AtelierObsidian, modifier = Modifier.padding(8.dp))
                                }
                            }
                        }
                    }
                }
            }

            "LOYALTY" -> {
                items(loyaltyHistory, key = { it.id }) { tx ->
                    ListItem(
                        headlineContent = { Text(tx.description) },
                        supportingContent = { Text(FormatUtils.formatDateTime(tx.createdAt)) },
                        trailingContent = {
                            Text(
                                if (tx.pointsDelta >= 0) "+${tx.pointsDelta} pts" else "${tx.pointsDelta} pts",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (tx.pointsDelta >= 0) AtelierSuccess else AtelierError
                            )
                        }
                    )
                }
            }
        }
    }

    // Order Detail & Tracking Modal
    selectedOrderForDetail?.let { order ->
        val itemsList = orderItemsMap[order.id].orEmpty()
        AlertDialog(
            onDismissRequest = { selectedOrderForDetail = null },
            title = { Text("Order ${order.id}") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                    item {
                        Text("Tracking #${order.trackingNumber} via ${order.courierName}", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(6.dp))
                        OrderTrackingTimeline(order.orderStatus)
                    }
                    item {
                        Text("Items", style = MaterialTheme.typography.titleSmall)
                    }
                    items(itemsList, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.quantity}x ${item.productTitle}", style = MaterialTheme.typography.bodyMedium)
                                Text("${item.variantSummary} • ${FormatUtils.formatPrice(item.unitPriceCents)}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (order.orderStatus == "DELIVERED") {
                                TextButton(onClick = {
                                    selectedOrderForDetail = null
                                    returnTarget = order to item
                                }) {
                                    Text("Return")
                                }
                            }
                        }
                    }
                    item {
                        HorizontalDivider()
                        Text("Address: ${order.shippingAddressSummary}", style = MaterialTheme.typography.bodySmall)
                        Text("Payment: ${order.paymentMethod} (${order.paymentStatus}) • ${order.paymentTokenRef}", style = MaterialTheme.typography.labelSmall)
                        Text("Total: ${FormatUtils.formatPrice(order.totalCents)}", style = MaterialTheme.typography.titleSmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedOrderForDetail = null }) { Text("Close") } }
        )
    }

    // Return Request Dialog with Photo Picker
    returnTarget?.let { (order, item) ->
        var reason by remember { mutableStateOf("Size or finish didn't match expectations") }
        var resolution by remember { mutableStateOf("REFUND") }
        var photoUri by remember { mutableStateOf<String?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> photoUri = uri?.toString() }
        AlertDialog(
            onDismissRequest = { returnTarget = null },
            title = { Text("Return ${item.productTitle}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = resolution == "REFUND", onClick = { resolution = "REFUND" }, label = { Text("Refund") })
                        FilterChip(selected = resolution == "EXCHANGE", onClick = { resolution = "EXCHANGE" }, label = { Text("Exchange") })
                    }
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason for return") }, minLines = 2)
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (photoUri == null) "Attach Photo (Optional)" else "Photo Attached ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReturn(order, item, reason, resolution, photoUri)
                    returnTarget = null
                }) { Text("Submit Return") }
            },
            dismissButton = { TextButton(onClick = { returnTarget = null }) { Text("Cancel") } }
        )
    }

    // Add Address Dialog
    if (showAddAddress) {
        var label by remember { mutableStateOf("Home") }
        var house by remember { mutableStateOf("") }
        var street by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }
        var state by remember { mutableStateOf("") }
        var postal by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAddress = false },
            title = { Text("New Delivery Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(label, { label = it }, label = { Text("Label (Home/Office)") })
                    OutlinedTextField(house, { house = it }, label = { Text("House / Apt") })
                    OutlinedTextField(street, { street = it }, label = { Text("Street") })
                    OutlinedTextField(city, { city = it }, label = { Text("City") })
                    OutlinedTextField(state, { state = it }, label = { Text("State") })
                    OutlinedTextField(postal, { postal = it }, label = { Text("Postal Code") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAddress(
                            AddressEntity(
                                userId = user.id, label = label, fullName = user.fullName,
                                phone = user.phone, houseNumber = house, street = street,
                                city = city, state = state, postalCode = postal, country = "United States", isDefault = true
                            )
                        )
                        showAddAddress = false
                    },
                    enabled = street.isNotBlank() && city.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAddress = false }) { Text("Cancel") } }
        )
    }

    // Support Ticket Dialog
    if (showTicketDialog) {
        var subject by remember { mutableStateOf("") }
        var orderId by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Order Delivery") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTicketDialog = false },
            title = { Text("New Support Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject") })
                    OutlinedTextField(orderId, { orderId = it }, label = { Text("Order ID (Optional)") })
                    OutlinedTextField(category, { category = it }, label = { Text("Category") })
                    OutlinedTextField(message, { message = it }, label = { Text("Describe how we can help") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTicket(orderId, subject, category, message)
                        showTicketDialog = false
                    },
                    enabled = subject.isNotBlank() && message.isNotBlank()
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showTicketDialog = false }) { Text("Cancel") } }
        )
    }

    if (showProfileEdit) {
        var name by remember { mutableStateOf(user.fullName) }
        var phone by remember { mutableStateOf(user.phone) }
        var news by remember { mutableStateOf(user.newsletterSubscribed) }
        AlertDialog(
            onDismissRequest = { showProfileEdit = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name") })
                    OutlinedTextField(phone, { phone = it }, label = { Text("Mobile") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = news, onCheckedChange = { news = it })
                        Text("Subscribed to newsletter")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, phone, news)
                    showProfileEdit = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileEdit = false }) { Text("Cancel") } }
        )
    }

    if (showPasswordDialog) {
        var cur by remember { mutableStateOf("") }
        var nxt by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cur, { cur = it }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation())
                    OutlinedTextField(nxt, { nxt = it }, label = { Text("New Password (8+ chars)") }, visualTransformation = PasswordVisualTransformation())
                    msg?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onChangePassword(cur, nxt) { ok, resMsg ->
                        msg = resMsg
                        if (ok) showPasswordDialog = false
                    }
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") } }
        )
    }
}
