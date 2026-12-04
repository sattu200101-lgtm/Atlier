package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.BlogPostEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductVariantEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.FormatUtils
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    categories: List<CategoryEntity>,
    products: List<ProductEntity>,
    variantsByProduct: Map<Long, List<ProductVariantEntity>>,
    wishlistedIds: Set<Long>,
    blogPosts: List<BlogPostEntity>,
    activeTab: String,
    onSelectHomeTab: (String) -> Unit,
    onNavigateToShop: (Long?) -> Unit,
    onOpenProduct: (Long) -> Unit,
    onQuickView: (ProductEntity) -> Unit,
    onToggleWishlist: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPolicy: (String) -> Unit,
    onSubscribeNewsletter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var remainingSeconds by remember { mutableIntStateOf(14_235) }
    LaunchedEffect(Unit) {
        while (remainingSeconds > 0) {
            delay(1000)
            remainingSeconds--
        }
    }

    var selectedBlog by remember { mutableStateOf<BlogPostEntity?>(null) }
    var newsletterEmail by remember { mutableStateOf("") }

    val featuredProducts = remember(products, activeTab) {
        when (activeTab) {
            "Trending" -> products.filter { it.isTrending }
            "Best Sellers" -> products.filter { it.isBestSeller }
            "New Arrivals" -> products.filter { it.isNewArrival }
            "Flash Deals" -> products.filter { it.isFlashDeal }
            else -> products
        }
    }

    val flashDeals = remember(products) { products.filter { it.isFlashDeal } }
    val topBrands = remember(products) { products.map { it.brand }.distinct().take(6) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item { AnnouncementBar() }

        // Search quick trigger bar
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("home_search_bar")
                    .clickable(onClick = onOpenSearch)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero Editorial Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(270.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AtelierImage(
                    imageKey = "hero_editorial",
                    contentDescription = "Atelier Winter 2026 Collection",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Surface(
                        color = AtelierGold,
                        contentColor = AtelierObsidian,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hero_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.hero_headline),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.hero_subheadline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onNavigateToShop(null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = AtelierObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("hero_shop_now_btn")
                        ) {
                            Text(stringResource(R.string.cta_shop_now))
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = { onNavigateToShop(1L) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.cta_explore_collections))
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        // Featured Categories
        item {
            SectionHeader(
                title = "Curated Categories",
                subtitle = "Explore collections by craft & discipline",
                actionLabel = "View All",
                onAction = { onNavigateToShop(null) }
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(categories.filter { it.parentCategoryId == null }, key = { it.id }) { cat ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .width(152.dp)
                            .clickable { onNavigateToShop(cat.id) }
                    ) {
                        Column {
                            AtelierImage(
                                imageKey = cat.imageKey,
                                contentDescription = cat.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            )
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cat.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        // Flash Sale Countdown Banner
        if (flashDeals.isNotEmpty()) {
            item {
                val hrs = remainingSeconds / 3600
                val mins = (remainingSeconds % 3600) / 60
                val secs = remainingSeconds % 60
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AtelierObsidian,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Bolt, null, tint = AtelierGold)
                                Spacer(Modifier.width(6.dp))
                                Text("ARCHIVE FLASH EVENT", style = MaterialTheme.typography.labelLarge, color = AtelierGold)
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = String.format("%02dh : %02dm : %02ds", hrs, mins, secs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Up to 20% Off Flagship Editions + Extra 15% with ATELIER15",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(flashDeals, key = { it.id }) { deal ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.1f),
                                    modifier = Modifier
                                        .width(210.dp)
                                        .clickable { onOpenProduct(deal.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AtelierImage(
                                            imageKey = deal.imageKeysCsv.split(",").first(),
                                            contentDescription = deal.title,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = deal.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = FormatUtils.formatPrice(deal.priceCents),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = AtelierGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        // Collection Discovery Tabs + Product Grid
        item {
            SectionHeader(
                title = "Featured Pieces",
                subtitle = "Crafted essentials & seasonal standouts",
                actionLabel = "Filter & Sort",
                onAction = { onNavigateToShop(null) }
            )
            val tabs = listOf("All", "Trending", "Best Sellers", "New Arrivals", "Flash Deals")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { onSelectHomeTab(tab) },
                        label = { Text(tab) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // 2-column grid rows inside LazyColumn
        val chunked = featuredProducts.chunked(2)
        items(chunked) { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (product in rowItems) {
                    ProductCardGrid(
                        product = product,
                        variants = variantsByProduct[product.id].orEmpty(),
                        isWishlisted = wishlistedIds.contains(product.id),
                        onProductClick = { onOpenProduct(product.id) },
                        onWishlistToggle = { onToggleWishlist(product) },
                        onQuickView = { onQuickView(product) },
                        onAddToCart = { onAddToCart(product) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Brand Showcase
        item {
            Spacer(Modifier.height(20.dp))
            SectionHeader(title = "Featured Maisons & Studios", subtitle = "Partner ateliers & independent makers")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(topBrands) { brand ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable { onNavigateToShop(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.VerifiedUser, null, modifier = Modifier.size(16.dp), tint = AtelierGold)
                            Spacer(Modifier.width(8.dp))
                            Text(brand, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }

        // Atelier Journal / Blog
        if (blogPosts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(20.dp))
                SectionHeader(title = "The Atelier Journal", subtitle = "Stories on material longevity & industrial design")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(blogPosts, key = { it.id }) { post ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .width(270.dp)
                                .clickable { selectedBlog = post }
                        ) {
                            Column {
                                AtelierImage(
                                    imageKey = post.imageKey,
                                    contentDescription = post.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                )
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${post.category.uppercase()} • ${post.readMinutes} MIN READ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = post.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = post.excerpt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Verified Customer Testimonials
        item {
            Spacer(Modifier.height(20.dp))
            SectionHeader(title = "Verified Client Impressions")
            val testimonials = listOf(
                Triple("Elena Vance", "San Francisco, CA", "“The Tuscan leather crossbody and ANC headphones arrived overnight in plastic-free linen packaging.”"),
                Triple("Julian Mercer", "New York, NY", "“Build tolerances on Kanso Lab and Nordic Acoustics pieces rival bespoke flagship studios.”")
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(testimonials) { (name, city, quote) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.width(290.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row {
                                repeat(5) {
                                    Icon(Icons.Filled.Star, null, tint = AtelierGold, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(quote, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(10.dp))
                            Text("$name • $city", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Newsletter + Footer Links
        item {
            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Private Client Dispatch", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Receive early access to limited editions, private previews, and member-only codes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newsletterEmail,
                        onValueChange = { newsletterEmail = it },
                        placeholder = { Text("Enter your email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSubscribeNewsletter(newsletterEmail)
                            newsletterEmail = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Subscribe with Consent")
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                    Text("Trust, Support & Policies", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    val policies = listOf("About Us", "FAQ", "Shipping Policy", "Refund Policy", "Privacy Policy", "Terms & Conditions")
                    policies.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { policy ->
                                TextButton(
                                    onClick = { onOpenPolicy(policy) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(policy, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Lock, null, modifier = Modifier.size(14.dp), tint = AtelierSuccess)
                        Text(
                            "Tokenized Payments • Stripe / Razorpay / PayPal / COD Supported",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    selectedBlog?.let { post ->
        AlertDialog(
            onDismissRequest = { selectedBlog = null },
            icon = { Icon(Icons.Outlined.Article, null) },
            title = { Text(post.title, style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${post.category} • By ${post.author} • ${post.readMinutes} min read", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    AtelierImage(
                        imageKey = post.imageKey,
                        contentDescription = post.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text(post.body, style = MaterialTheme.typography.bodyLarge)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedBlog = null }) { Text("Close") }
            }
        )
    }
}
