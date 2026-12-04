package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.state.CartSummaryUi
import com.example.ui.theme.*
import com.example.util.FormatUtils

@Composable
fun WishlistScreen(
    wishlistItems: List<WishlistItemEntity>,
    productsById: Map<Long, ProductEntity>,
    variantsByProduct: Map<Long, List<ProductVariantEntity>>,
    onOpenProduct: (Long) -> Unit,
    onRemoveWishlist: (ProductEntity) -> Unit,
    onMoveToCart: (Long) -> Unit,
    onExploreShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SectionHeader(
            title = "Wishlist",
            subtitle = "${wishlistItems.size} saved piece(s) • Price-drop & restock alerts active"
        )
        if (wishlistItems.isEmpty()) {
            AtelierEmptyState(
                icon = Icons.Outlined.FavoriteBorder,
                title = stringResource(R.string.empty_wishlist_title),
                subtitle = stringResource(R.string.empty_wishlist_subtitle),
                actionLabel = "Explore Catalog",
                onAction = onExploreShop,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(wishlistItems, key = { it.id }) { wi ->
                    val product = productsById[wi.productId] ?: return@items
                    val totalStock = variantsByProduct[product.id].orEmpty().sumOf { it.stockQuantity }
                    val priceDropped = product.priceCents < wi.addedPriceCents
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenProduct(product.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AtelierImage(
                                imageKey = product.imageKeysCsv.split(",").first(),
                                contentDescription = product.title,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.brand.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(product.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(FormatUtils.formatPrice(product.priceCents), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    if (priceDropped) {
                                        StatusPill("Price Drop!", AtelierSuccessSoft, AtelierSuccess)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (totalStock > 0) "In Stock ($totalStock)" else "Out of Stock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (totalStock > 0) AtelierSuccess else AtelierError
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onMoveToCart(product.id) },
                                        enabled = totalStock > 0,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text("Move to Bag", style = MaterialTheme.typography.labelMedium)
                                    }
                                    IconButton(onClick = { onRemoveWishlist(product) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove from wishlist")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CartScreen(
    summary: CartSummaryUi,
    isSignedIn: Boolean,
    onUpdateQty: (CartItemEntity, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onRemoveCoupon: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    onProceedCheckout: () -> Unit,
    onSignInPrompt: () -> Unit,
    onExploreShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var couponInput by remember { mutableStateOf("") }
    val hasStockIssues = summary.lines.any { it.hasStockIssue }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SectionHeader(
            title = "Shopping Bag",
            subtitle = "${summary.itemCount} item(s) • Free express shipping over $150"
        )

        if (summary.lines.isEmpty()) {
            AtelierEmptyState(
                icon = Icons.Outlined.ShoppingBag,
                title = stringResource(R.string.empty_cart_title),
                subtitle = stringResource(R.string.empty_cart_subtitle),
                actionLabel = "Browse Collection",
                onAction = onExploreShop,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(summary.lines, key = { it.cartItem.id }) { line ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (line.hasStockIssue) AtelierError else MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AtelierImage(
                                imageKey = line.product.imageKeysCsv.split(",").first(),
                                contentDescription = line.product.title,
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenProduct(line.product.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        line.product.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveItem(line.cartItem.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove item", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    "${line.variant.colorName} • ${line.variant.sizeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (line.hasStockIssue) {
                                    Text(
                                        "Only ${line.variant.stockQuantity} left in stock — please reduce quantity",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AtelierError
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedIconButton(
                                            onClick = { onUpdateQty(line.cartItem, line.cartItem.quantity - 1) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Filled.Remove, "Decrease", modifier = Modifier.size(16.dp))
                                        }
                                        Text("${line.cartItem.quantity}", style = MaterialTheme.typography.titleSmall)
                                        OutlinedIconButton(
                                            onClick = { onUpdateQty(line.cartItem, line.cartItem.quantity + 1) },
                                            enabled = line.cartItem.quantity < line.variant.stockQuantity,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, "Increase", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        FormatUtils.formatPrice(line.lineTotalCents),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Coupon Section
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.LocalOffer, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(8.dp))
                                Text("Promotional Code", style = MaterialTheme.typography.titleSmall)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.uppercase() },
                                    placeholder = { Text("ATELIER15") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("coupon_input")
                                )
                                Button(
                                    onClick = { onApplyCoupon(couponInput) },
                                    enabled = couponInput.isNotBlank(),
                                    modifier = Modifier.testTag("apply_coupon_btn")
                                ) {
                                    Text("Apply")
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("ATELIER15", "WELCOME25", "FREESHIP", "VIP100")) { code ->
                                    AssistChip(
                                        onClick = {
                                            couponInput = code
                                            onApplyCoupon(code)
                                        },
                                        label = { Text(code, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            summary.couponMessage?.let { msg ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (summary.appliedCoupon != null) AtelierSuccess else AtelierError,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (summary.appliedCoupon != null) {
                                        TextButton(onClick = onRemoveCoupon) { Text("Remove") }
                                    }
                                }
                            }
                        }
                    }
                }

                // Order Summary Breakdown
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryLine("Subtotal", FormatUtils.formatPrice(summary.subtotalCents))
                            if (summary.discountCents > 0) {
                                SummaryLine("Promotion (${summary.appliedCoupon?.code.orEmpty()})", "-${FormatUtils.formatPrice(summary.discountCents)}", AtelierSuccess)
                            }
                            val stdShip = summary.shippingFor("STANDARD")
                            SummaryLine("Estimated Standard Shipping", if (stdShip == 0L) "FREE" else FormatUtils.formatPrice(stdShip))
                            SummaryLine("Estimated Tax (8%)", FormatUtils.formatPrice(summary.taxWithPoints(0)))
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            SummaryLine(
                                "Estimated Total",
                                FormatUtils.formatPrice(summary.totalFor("STANDARD", 0)),
                                bold = true
                            )
                        }
                    }
                }
            }

            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (!isSignedIn) {
                        Text(
                            "Sign in or register at checkout to save order history & earn loyalty points.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Button(
                        onClick = { if (isSignedIn) onProceedCheckout() else onSignInPrompt() },
                        enabled = !hasStockIssues,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("checkout_btn")
                    ) {
                        Text(if (isSignedIn) "Proceed to Secure Checkout" else "Sign In to Checkout")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color? = null, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    user: UserEntity,
    addresses: List<AddressEntity>,
    summary: CartSummaryUi,
    onBack: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        addressSummary: String,
        shippingMethod: String,
        paymentMethod: String,
        redeemPoints: Int,
        onSuccess: (OrderEntity) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onOrderConfirmed: (OrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var step by remember { mutableIntStateOf(0) }
    var fullName by remember { mutableStateOf(user.fullName) }
    var email by remember { mutableStateOf(user.email) }
    var phone by remember { mutableStateOf(user.phone) }

    val defaultAddr = addresses.firstOrNull { it.isDefault } ?: addresses.firstOrNull()
    var houseNumber by remember { mutableStateOf(defaultAddr?.houseNumber ?: "420") }
    var street by remember { mutableStateOf(defaultAddr?.street ?: "Jackson Street") }
    var city by remember { mutableStateOf(defaultAddr?.city ?: "San Francisco") }
    var state by remember { mutableStateOf(defaultAddr?.state ?: "CA") }
    var postalCode by remember { mutableStateOf(defaultAddr?.postalCode ?: "94111") }
    var country by remember { mutableStateOf(defaultAddr?.country ?: "United States") }

    var shippingMethod by remember { mutableStateOf("EXPRESS") }
    var paymentMethod by remember { mutableStateOf("CARD") }
    var redeemPoints by remember { mutableIntStateOf(0) }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var confirmedOrder by remember { mutableStateOf<OrderEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(if (confirmedOrder != null) "Order Confirmed" else "Secure Checkout (${step + 1}/4)") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (confirmedOrder != null) onOrderConfirmed(confirmedOrder!!)
                        else if (step > 0) step--
                        else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        confirmedOrder?.let { order ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = AtelierSuccessSoft)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Icon(Icons.Filled.CheckCircle, null, tint = AtelierSuccess, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Thank you, ${order.customerName}!", style = MaterialTheme.typography.headlineMedium, color = AtelierObsidian)
                            Text("Order ${order.id} is confirmed.", style = MaterialTheme.typography.titleSmall, color = AtelierSuccess)
                            Spacer(Modifier.height(4.dp))
                            Text("Payment Status: ${order.paymentStatus} • Ref: ${order.paymentTokenRef}", style = MaterialTheme.typography.labelSmall, color = AtelierObsidian)
                        }
                    }
                }
                item {
                    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Delivery & Tracking", style = MaterialTheme.typography.titleMedium)
                            Text("Address: ${order.shippingAddressSummary}", style = MaterialTheme.typography.bodyMedium)
                            Text("Courier: ${order.courierName} • Tracking: ${order.trackingNumber}", style = MaterialTheme.typography.labelSmall)
                            Text("ETA: ${order.estimatedDeliveryLabel}", style = MaterialTheme.typography.bodyMedium, color = AtelierRoyalBlue)
                            HorizontalDivider()
                            SummaryLine("Total Paid / Payable", FormatUtils.formatPrice(order.totalCents), bold = true)
                        }
                    }
                }
                item {
                    Button(
                        onClick = { onOrderConfirmed(order) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Track My Order")
                    }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    0 -> {
                        item { Text("Step 1: Customer Contact", style = MaterialTheme.typography.headlineMedium) }
                        item { OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(email, { email = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(phone, { phone = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth()) }
                    }
                    1 -> {
                        item { Text("Step 2: Delivery Address", style = MaterialTheme.typography.headlineMedium) }
                        if (addresses.isNotEmpty()) {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(addresses, key = { it.id }) { addr ->
                                        AssistChip(
                                            onClick = {
                                                houseNumber = addr.houseNumber
                                                street = addr.street
                                                city = addr.city
                                                state = addr.state
                                                postalCode = addr.postalCode
                                                country = addr.country
                                            },
                                            label = { Text("${addr.label}: ${addr.street.take(16)}") }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(houseNumber, { houseNumber = it }, label = { Text("House / Apt") }, modifier = Modifier.weight(0.35f))
                                OutlinedTextField(street, { street = it }, label = { Text("Street Address") }, modifier = Modifier.weight(0.65f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(city, { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(state, { state = it }, label = { Text("State") }, modifier = Modifier.weight(0.6f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(postalCode, { postalCode = it }, label = { Text("Postal Code") }, modifier = Modifier.weight(0.8f))
                                OutlinedTextField(country, { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    2 -> {
                        item { Text("Step 3: Shipping Speed", style = MaterialTheme.typography.headlineMedium) }
                        val stdCost = summary.shippingFor("STANDARD")
                        val expCost = summary.shippingFor("EXPRESS")
                        item {
                            ShippingOptionCard(
                                title = "Express Air Courier (DHL)",
                                subtitle = "1–2 business days • Signature & insured tracking",
                                costLabel = if (expCost == 0L) "FREE" else FormatUtils.formatPrice(expCost),
                                selected = shippingMethod == "EXPRESS",
                                onClick = { shippingMethod = "EXPRESS" }
                            )
                        }
                        item {
                            ShippingOptionCard(
                                title = "Standard Ground (FedEx)",
                                subtitle = "3–5 business days • Carbon-neutral delivery",
                                costLabel = if (stdCost == 0L) "FREE" else FormatUtils.formatPrice(stdCost),
                                selected = shippingMethod == "STANDARD",
                                onClick = { shippingMethod = "STANDARD" }
                            )
                        }
                        if (user.loyaltyPoints >= 100) {
                            item {
                                Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Redeem 100 Loyalty Points (-$5.00)", style = MaterialTheme.typography.titleSmall)
                                            Text("Available: ${user.loyaltyPoints} pts (${user.loyaltyTier})", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Switch(
                                            checked = redeemPoints > 0,
                                            onCheckedChange = { redeemPoints = if (it) 100 else 0 }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        item { Text("Step 4: Tokenized Payment Gateway", style = MaterialTheme.typography.headlineMedium) }
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AtelierRoyalBlueSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Shield, null, tint = AtelierRoyalBlue)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Demo Tokenized Mode: Generates verified gateway token references without storing raw PAN or CVV.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AtelierObsidian
                                    )
                                }
                            }
                        }
                        val methods = listOf(
                            Triple("CARD", "Credit / Debit Card (Stripe Hosted Token)", "Visa, Mastercard, Amex"),
                            Triple("UPI", "UPI Instant Pay (Razorpay Token)", "GPay, PhonePe, BHIM"),
                            Triple("WALLET", "Digital Wallet (PayPal Express)", "One-tap tokenized wallet"),
                            Triple("NET_BANKING", "Net Banking", "Direct bank transfer verification"),
                            Triple("COD", "Cash on Delivery", "Pay upon courier handoff")
                        )
                        items(methods) { (code, title, desc) ->
                            ShippingOptionCard(
                                title = title,
                                subtitle = desc,
                                costLabel = if (code == "COD") "Pay Later" else "Verified",
                                selected = paymentMethod == code,
                                onClick = { paymentMethod = code }
                            )
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SummaryLine("Items Subtotal", FormatUtils.formatPrice(summary.subtotalCents))
                                    if (summary.discountCents > 0) {
                                        SummaryLine("Coupon Discount", "-${FormatUtils.formatPrice(summary.discountCents)}", AtelierSuccess)
                                    }
                                    if (redeemPoints > 0) {
                                        SummaryLine("Loyalty Points", "-${FormatUtils.formatPrice(redeemPoints * 5L)}", AtelierSuccess)
                                    }
                                    SummaryLine("Shipping ($shippingMethod)", if (summary.shippingFor(shippingMethod) == 0L) "FREE" else FormatUtils.formatPrice(summary.shippingFor(shippingMethod)))
                                    SummaryLine("Tax (8%)", FormatUtils.formatPrice(summary.taxWithPoints(redeemPoints)))
                                    HorizontalDivider()
                                    SummaryLine("Final Payable", FormatUtils.formatPrice(summary.totalFor(shippingMethod, redeemPoints)), bold = true)
                                }
                            }
                        }
                    }
                }

                errorMessage?.let { err ->
                    item {
                        Text(err, color = AtelierError, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Surface(tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step--; errorMessage = null },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Back")
                        }
                    }
                    Button(
                        onClick = {
                            errorMessage = null
                            if (step < 3) {
                                step++
                            } else {
                                isProcessing = true
                                val addrSummary = "$houseNumber $street, $city, $state $postalCode, $country"
                                onPlaceOrder(
                                    fullName, email, phone, addrSummary,
                                    shippingMethod, paymentMethod, redeemPoints,
                                    { order ->
                                        isProcessing = false
                                        confirmedOrder = order
                                    },
                                    { err ->
                                        isProcessing = false
                                        errorMessage = err
                                    }
                                )
                            }
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("checkout_next_btn")
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(if (step < 3) "Continue" else "Complete Order")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShippingOptionCard(
    title: String,
    subtitle: String,
    costLabel: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected, onClick = onClick)
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(costLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        }
    }
}
