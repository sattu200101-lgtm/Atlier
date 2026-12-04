package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductVariantEntity
import com.example.data.local.entity.ReviewEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: ProductEntity,
    variants: List<ProductVariantEntity>,
    reviews: List<ReviewEntity>,
    relatedProducts: List<ProductEntity>,
    recentlyViewed: List<ProductEntity>,
    isWishlisted: Boolean,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: (ProductVariantEntity, Int) -> Unit,
    onBuyNow: (ProductVariantEntity, Int) -> Unit,
    onSubmitReview: (Int, String, String, String?) -> Unit,
    onHelpfulReview: (Long) -> Unit,
    onReportReview: (Long) -> Unit,
    onOpenProduct: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val images = remember(product.imageKeysCsv) {
        product.imageKeysCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    val pagerState = rememberPagerState(pageCount = { images.size.coerceAtLeast(1) })
    var selectedVariant by remember(variants) { mutableStateOf(variants.firstOrNull { it.stockQuantity > 0 } ?: variants.firstOrNull()) }
    var quantity by remember { mutableIntStateOf(1) }
    var activeSpecTab by remember { mutableIntStateOf(0) }
    var showZoomDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var reviewSort by remember { mutableStateOf("Helpful") }

    val unitPrice = product.priceCents + (selectedVariant?.priceDeltaCents ?: 0L)
    val discount = FormatUtils.discountPercent(unitPrice, product.originalPriceCents)
    val stockQty = selectedVariant?.stockQuantity ?: 0

    val sortedReviews = remember(reviews, reviewSort) {
        when (reviewSort) {
            "Highest" -> reviews.sortedByDescending { it.rating }
            "Newest" -> reviews.sortedByDescending { it.createdAt }
            else -> reviews.sortedByDescending { it.helpfulCount }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(product.brand, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Check out ${product.title} by ${product.brand} on Atelier (${FormatUtils.formatPrice(unitPrice)})")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Product"))
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share product")
                    }
                    IconButton(onClick = onToggleWishlist) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Save to wishlist",
                            tint = if (isWishlisted) AtelierError else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { selectedVariant?.let { onAddToCart(it, quantity) } },
                        enabled = stockQty > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pdp_add_to_cart_btn")
                    ) {
                        Icon(Icons.Outlined.ShoppingBag, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Bag")
                    }
                    Button(
                        onClick = { selectedVariant?.let { onBuyNow(it, quantity) } },
                        enabled = stockQty > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pdp_buy_now_btn")
                    ) {
                        Text(if (stockQty > 0) "Buy Now" else "Sold Out")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Image Gallery with Zoom trigger
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        AtelierImage(
                            imageKey = images[page],
                            contentDescription = "${product.title} image ${page + 1}",
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { showZoomDialog = true }
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        IconButton(onClick = { showZoomDialog = true }) {
                            Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom product image")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(images.size) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == idx) 10.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(if (pagerState.currentPage == idx) AtelierObsidian else Color.White.copy(alpha = 0.7f))
                            )
                        }
                    }
                }
            }

            // Title, Price, Stock, SKU
            item {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${product.brand.uppercase()} • ${product.conditionLabel.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "SKU: ${selectedVariant?.sku ?: product.sku}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(product.title, style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = FormatUtils.formatPrice(unitPrice),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (product.originalPriceCents > unitPrice) {
                            Text(
                                text = FormatUtils.formatPrice(product.originalPriceCents),
                                style = MaterialTheme.typography.titleMedium.copy(textDecoration = TextDecoration.LineThrough),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (discount > 0) {
                            StatusPill("-$discount%", AtelierGoldSoft, AtelierObsidian)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Star, null, tint = AtelierGold, modifier = Modifier.size(16.dp))
                        Text("${String.format("%.1f", product.ratingAvg)} (${product.reviewCount} reviews)", style = MaterialTheme.typography.bodyMedium)
                        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val (bg, fg, label) = when {
                            stockQty <= 0 -> Triple(AtelierErrorSoft, AtelierError, "Out of Stock")
                            stockQty <= 5 -> Triple(AtelierWarningSoft, AtelierWarning, "Only $stockQty left")
                            else -> Triple(AtelierSuccessSoft, AtelierSuccess, "In Stock ($stockQty)")
                        }
                        StatusPill(label, bg, fg)
                    }
                }
            }

            // Variant Selector + Quantity
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("Select Finish / Size", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(variants, key = { it.id }) { variant ->
                            val isSelected = selectedVariant?.id == variant.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.clickable {
                                    selectedVariant = variant
                                    quantity = 1
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(variant.colorHex))
                                    )
                                    Column {
                                        Text("${variant.colorName} • ${variant.sizeLabel}", style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = if (variant.stockQuantity > 0) "${variant.stockQuantity} available" else "Sold out",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (variant.stockQuantity > 0) MaterialTheme.colorScheme.onSurfaceVariant else AtelierError
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Quantity", style = MaterialTheme.typography.titleSmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { if (quantity > 1) quantity-- },
                                enabled = quantity > 1
                            ) {
                                Icon(Icons.Filled.Remove, "Decrease quantity")
                            }
                            Text("$quantity", style = MaterialTheme.typography.titleMedium)
                            FilledTonalIconButton(
                                onClick = { if (quantity < stockQty) quantity++ },
                                enabled = quantity < stockQty
                            ) {
                                Icon(Icons.Filled.Add, "Increase quantity")
                            }
                        }
                    }
                }
            }

            // Delivery & Policy Highlights
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocalShipping, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Express Delivery in ${product.deliveryDaysExpress} day(s) • Standard in ${product.deliveryDaysStandard} days", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Verified, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(product.warrantyInfo, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AssignmentReturn, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(product.returnPolicy, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Tabbed Details: Description / Specifications / Care
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TabRow(selectedTabIndex = activeSpecTab) {
                        Tab(selected = activeSpecTab == 0, onClick = { activeSpecTab = 0 }, text = { Text("Overview") })
                        Tab(selected = activeSpecTab == 1, onClick = { activeSpecTab = 1 }, text = { Text("Specs") })
                    }
                    Spacer(Modifier.height(12.dp))
                    if (activeSpecTab == 0) {
                        Text(product.description, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(10.dp))
                        Text("Key Highlights", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(product.featuresText, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("Dimensions: ${product.dimensions}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Materials: ${product.materials}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Warranty: ${product.warrantyInfo}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Customer Reviews Section
            item {
                Spacer(Modifier.height(20.dp))
                SectionHeader(
                    title = "Client Reviews (${sortedReviews.size})",
                    actionLabel = "Write Review",
                    onAction = { showReviewDialog = true }
                )
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Helpful", "Highest", "Newest").forEach { sort ->
                        FilterChip(
                            selected = reviewSort == sort,
                            onClick = { reviewSort = sort },
                            label = { Text(sort) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (sortedReviews.isEmpty()) {
                    Text(
                        "Be the first verified buyer to review this piece.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            items(sortedReviews, key = { it.id }) { rev ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(rev.rating) {
                                    Icon(Icons.Filled.Star, null, tint = AtelierGold, modifier = Modifier.size(14.dp))
                                }
                                if (rev.isVerifiedPurchase) {
                                    StatusPill("Verified Purchase", AtelierSuccessSoft, AtelierSuccess)
                                }
                            }
                            Text(FormatUtils.formatDate(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(rev.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(2.dp))
                        Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                        rev.photoUri?.let { uri ->
                            Spacer(Modifier.height(8.dp))
                            AtelierImage(
                                imageKey = uri,
                                contentDescription = "Customer review photo",
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("By ${rev.authorName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row {
                                TextButton(onClick = { onHelpfulReview(rev.id) }) {
                                    Icon(Icons.Outlined.ThumbUp, null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Helpful (${rev.helpfulCount})", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(onClick = { onReportReview(rev.id) }) {
                                    Text("Report", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Related & Recently Viewed Products
            if (relatedProducts.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(16.dp))
                    SectionHeader(title = "Frequently Paired With", subtitle = "Similar & complementary pieces")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(relatedProducts, key = { it.id }) { rel ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .width(160.dp)
                                    .clickable { onOpenProduct(rel.id) }
                            ) {
                                Column {
                                    AtelierImage(
                                        imageKey = rel.imageKeysCsv.split(",").first(),
                                        contentDescription = rel.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp)
                                    )
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(rel.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(FormatUtils.formatPrice(rel.priceCents), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (recentlyViewed.size > 1) {
                item {
                    Spacer(Modifier.height(12.dp))
                    SectionHeader(title = "Recently Viewed")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyViewed.filter { it.id != product.id }, key = { it.id }) { rv ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .width(150.dp)
                                    .clickable { onOpenProduct(rv.id) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    AtelierImage(
                                        imageKey = rv.imageKeysCsv.split(",").first(),
                                        contentDescription = rv.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(90.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(rv.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    Text(FormatUtils.formatPrice(rv.priceCents), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showZoomDialog) {
        var scale by remember { mutableFloatStateOf(1f) }
        AlertDialog(
            onDismissRequest = { showZoomDialog = false },
            title = { Text("Pinch or Tap to Inspect") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 3f)
                            }
                        }
                ) {
                    AtelierImage(
                        imageKey = images[pagerState.currentPage],
                        contentDescription = product.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showZoomDialog = false }) { Text("Done") }
            }
        )
    }

    if (showReviewDialog) {
        ReviewComposerDialog(
            isSignedIn = isSignedIn,
            onDismiss = { showReviewDialog = false },
            onSubmit = { rating, title, body, uri ->
                onSubmitReview(rating, title, body, uri)
                showReviewDialog = false
            }
        )
    }
}

@Composable
private fun ReviewComposerDialog(
    isSignedIn: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Int, String, String, String?) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var title by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        photoUri = uri?.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Write a Product Review") },
        text = {
            if (!isSignedIn) {
                Text("Please sign in from the Account tab to publish a review.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = AtelierGold
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Headline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Your experience") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri == null) "Attach Photo (Optional)" else "Photo Attached ✓")
                    }
                }
            }
        },
        confirmButton = {
            if (isSignedIn) {
                Button(
                    onClick = { onSubmit(rating, title, comment, photoUri) },
                    enabled = title.isNotBlank() && comment.isNotBlank()
                ) {
                    Text("Publish")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
