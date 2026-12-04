package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.entity.ProductEntity
import com.example.ui.components.AtelierImage
import com.example.ui.screens.*
import com.example.ui.state.AtelierViewModel
import com.example.ui.theme.AtelierTheme
import com.example.util.FormatUtils

private enum class AppDestination {
    HOME, SHOP, WISHLIST, CART, ACCOUNT, PRODUCT_DETAIL, CHECKOUT, ADMIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AtelierViewModel = viewModel()
            val darkOverride by vm.darkModeOverride.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = darkOverride ?: systemDark

            AtelierTheme(darkTheme = isDark) {
                AtelierAppRoot(vm = vm, isDarkTheme = isDark)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AtelierAppRoot(vm: AtelierViewModel, isDarkTheme: Boolean) {
    val isReady by vm.isReady.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val visibleProducts by vm.visibleProducts.collectAsStateWithLifecycle()
    val allProducts by vm.allProducts.collectAsStateWithLifecycle()
    val filteredProducts by vm.filteredProducts.collectAsStateWithLifecycle()
    val variantsByProduct by vm.variantsByProduct.collectAsStateWithLifecycle()
    val allVariants by vm.allVariants.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val recentSearches by vm.recentSearches.collectAsStateWithLifecycle()
    val recentlyViewed by vm.recentlyViewedProducts.collectAsStateWithLifecycle()
    val wishlistItems by vm.wishlistItems.collectAsStateWithLifecycle()
    val wishlistedIds by vm.wishlistedProductIds.collectAsStateWithLifecycle()
    val cartSummary by vm.cartSummary.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val userOrders by vm.userOrders.collectAsStateWithLifecycle()
    val allOrders by vm.allOrders.collectAsStateWithLifecycle()
    val allOrderItemsMap by vm.allOrderItemsMap.collectAsStateWithLifecycle()
    val userAddresses by vm.userAddresses.collectAsStateWithLifecycle()
    val userNotifications by vm.userNotifications.collectAsStateWithLifecycle()
    val userReturns by vm.userReturns.collectAsStateWithLifecycle()
    val userTickets by vm.userTickets.collectAsStateWithLifecycle()
    val userLoyalty by vm.userLoyaltyHistory.collectAsStateWithLifecycle()
    val userReviews by vm.userReviews.collectAsStateWithLifecycle()
    val allCoupons by vm.allCoupons.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val allReturns by vm.allReturns.collectAsStateWithLifecycle()
    val allTickets by vm.allTickets.collectAsStateWithLifecycle()
    val allReviews by vm.allReviews.collectAsStateWithLifecycle()
    val inventoryMovements by vm.inventoryMovements.collectAsStateWithLifecycle()
    val blogPosts by vm.blogPosts.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val adminAnalytics by vm.adminAnalytics.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    var currentDest by remember { mutableStateOf(AppDestination.HOME) }
    var previousTopLevelDest by remember { mutableStateOf(AppDestination.HOME) }
    var selectedProductId by remember { mutableStateOf<Long?>(null) }
    var quickViewProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activePolicyTitle by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            vm.clearToast()
        }
    }

    val productsById = remember(allProducts) { allProducts.associateBy { it.id } }

    fun openProduct(productId: Long) {
        selectedProductId = productId
        vm.recordProductView(productId)
        if (currentDest in listOf(AppDestination.HOME, AppDestination.SHOP, AppDestination.WISHLIST, AppDestination.CART, AppDestination.ACCOUNT)) {
            previousTopLevelDest = currentDest
        }
        currentDest = AppDestination.PRODUCT_DETAIL
    }

    val showBottomBar = currentDest in listOf(
        AppDestination.HOME, AppDestination.SHOP, AppDestination.WISHLIST, AppDestination.CART, AppDestination.ACCOUNT
    )

    if (!isReady) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && showBottomBar) {
                NavigationRail(
                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                ) {
                    Spacer(Modifier.height(12.dp))
                    NavigationRailItem(
                        selected = currentDest == AppDestination.HOME,
                        onClick = { currentDest = AppDestination.HOME },
                        icon = { Icon(Icons.Filled.Home, null) },
                        label = { Text(stringResource(R.string.nav_home)) }
                    )
                    NavigationRailItem(
                        selected = currentDest == AppDestination.SHOP,
                        onClick = { currentDest = AppDestination.SHOP },
                        icon = { Icon(Icons.Filled.Storefront, null) },
                        label = { Text(stringResource(R.string.nav_shop)) }
                    )
                    NavigationRailItem(
                        selected = currentDest == AppDestination.WISHLIST,
                        onClick = { currentDest = AppDestination.WISHLIST },
                        icon = { Icon(Icons.Filled.FavoriteBorder, null) },
                        label = { Text(stringResource(R.string.nav_wishlist)) }
                    )
                    NavigationRailItem(
                        selected = currentDest == AppDestination.CART,
                        onClick = { currentDest = AppDestination.CART },
                        icon = {
                            BadgedBox(badge = { if (cartSummary.itemCount > 0) Badge { Text("${cartSummary.itemCount}") } }) {
                                Icon(Icons.Filled.ShoppingBag, null)
                            }
                        },
                        label = { Text(stringResource(R.string.nav_cart)) }
                    )
                    NavigationRailItem(
                        selected = currentDest == AppDestination.ACCOUNT,
                        onClick = { currentDest = AppDestination.ACCOUNT },
                        icon = { Icon(Icons.Filled.PersonOutline, null) },
                        label = { Text(stringResource(R.string.nav_account)) }
                    )
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (showBottomBar) {
                        AtelierHeaderBar(
                            cartCount = cartSummary.itemCount,
                            wishlistCount = wishlistItems.size,
                            isAdmin = currentUser != null && currentUser?.role != "CUSTOMER",
                            onOpenSearch = { currentDest = AppDestination.SHOP },
                            onOpenWishlist = { currentDest = AppDestination.WISHLIST },
                            onOpenCart = { currentDest = AppDestination.CART },
                            onOpenAdmin = { currentDest = AppDestination.ADMIN }
                        )
                    }
                },
                bottomBar = {
                    if (showBottomBar && !useNavRail) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentDest == AppDestination.HOME,
                                onClick = { currentDest = AppDestination.HOME },
                                icon = { Icon(if (currentDest == AppDestination.HOME) Icons.Filled.Home else Icons.Outlined.Home, null) },
                                label = { Text(stringResource(R.string.nav_home)) },
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = currentDest == AppDestination.SHOP,
                                onClick = { currentDest = AppDestination.SHOP },
                                icon = { Icon(if (currentDest == AppDestination.SHOP) Icons.Filled.Storefront else Icons.Outlined.Storefront, null) },
                                label = { Text(stringResource(R.string.nav_shop)) },
                                modifier = Modifier.testTag("nav_shop")
                            )
                            NavigationBarItem(
                                selected = currentDest == AppDestination.WISHLIST,
                                onClick = { currentDest = AppDestination.WISHLIST },
                                icon = {
                                    BadgedBox(badge = { if (wishlistItems.isNotEmpty()) Badge { Text("${wishlistItems.size}") } }) {
                                        Icon(if (currentDest == AppDestination.WISHLIST) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null)
                                    }
                                },
                                label = { Text(stringResource(R.string.nav_wishlist)) },
                                modifier = Modifier.testTag("nav_wishlist")
                            )
                            NavigationBarItem(
                                selected = currentDest == AppDestination.CART,
                                onClick = { currentDest = AppDestination.CART },
                                icon = {
                                    BadgedBox(badge = { if (cartSummary.itemCount > 0) Badge { Text("${cartSummary.itemCount}") } }) {
                                        Icon(if (currentDest == AppDestination.CART) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag, null)
                                    }
                                },
                                label = { Text(stringResource(R.string.nav_cart)) },
                                modifier = Modifier.testTag("nav_cart")
                            )
                            NavigationBarItem(
                                selected = currentDest == AppDestination.ACCOUNT,
                                onClick = { currentDest = AppDestination.ACCOUNT },
                                icon = { Icon(if (currentDest == AppDestination.ACCOUNT) Icons.Filled.Person else Icons.Outlined.PersonOutline, null) },
                                label = { Text(stringResource(R.string.nav_account)) },
                                modifier = Modifier.testTag("nav_account")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val contentModifier = Modifier.padding(innerPadding)
                when (currentDest) {
                    AppDestination.HOME -> HomeScreen(
                        categories = categories,
                        products = visibleProducts,
                        variantsByProduct = variantsByProduct,
                        wishlistedIds = wishlistedIds,
                        blogPosts = blogPosts,
                        activeTab = filterState.activeHomeTab,
                        onSelectHomeTab = { tab -> vm.updateFilter { it.copy(activeHomeTab = tab) } },
                        onNavigateToShop = { catId ->
                            vm.updateFilter { it.copy(selectedCategoryId = catId) }
                            currentDest = AppDestination.SHOP
                        },
                        onOpenProduct = { openProduct(it) },
                        onQuickView = { quickViewProduct = it },
                        onToggleWishlist = { vm.toggleWishlist(it) },
                        onAddToCart = { vm.addToCart(it) },
                        onOpenSearch = { currentDest = AppDestination.SHOP },
                        onOpenPolicy = { activePolicyTitle = it },
                        onSubscribeNewsletter = { email ->
                            if (email.contains("@")) vm.showToast("Subscribed $email to Atelier Dispatches!")
                            else vm.showToast("Please enter a valid email address.")
                        },
                        modifier = contentModifier
                    )

                    AppDestination.SHOP -> ShopSearchScreen(
                        categories = categories,
                        allProducts = visibleProducts,
                        filteredProducts = filteredProducts,
                        variantsByProduct = variantsByProduct,
                        filterState = filterState,
                        recentSearches = recentSearches,
                        wishlistedIds = wishlistedIds,
                        onUpdateFilter = { vm.updateFilter(it) },
                        onClearFilters = { vm.clearFilters() },
                        onRecordSearch = { vm.recordSearchQuery(it) },
                        onClearSearchHistory = { vm.clearSearchHistory() },
                        onOpenProduct = { openProduct(it) },
                        onQuickView = { quickViewProduct = it },
                        onToggleWishlist = { vm.toggleWishlist(it) },
                        onAddToCart = { vm.addToCart(it) },
                        modifier = contentModifier
                    )

                    AppDestination.WISHLIST -> WishlistScreen(
                        wishlistItems = wishlistItems,
                        productsById = productsById,
                        variantsByProduct = variantsByProduct,
                        onOpenProduct = { openProduct(it) },
                        onRemoveWishlist = { vm.toggleWishlist(it) },
                        onMoveToCart = { vm.moveWishlistToCart(it) },
                        onExploreShop = { currentDest = AppDestination.SHOP },
                        modifier = contentModifier
                    )

                    AppDestination.CART -> CartScreen(
                        summary = cartSummary,
                        isSignedIn = currentUser != null,
                        onUpdateQty = { item, qty -> vm.updateCartQuantity(item, qty) },
                        onRemoveItem = { vm.removeCartItem(it) },
                        onApplyCoupon = { vm.applyCoupon(it) },
                        onRemoveCoupon = { vm.removeCoupon() },
                        onOpenProduct = { openProduct(it) },
                        onProceedCheckout = { currentDest = AppDestination.CHECKOUT },
                        onSignInPrompt = { currentDest = AppDestination.ACCOUNT },
                        onExploreShop = { currentDest = AppDestination.SHOP },
                        modifier = contentModifier
                    )

                    AppDestination.ACCOUNT -> AuthAccountScreen(
                        currentUser = currentUser,
                        orders = userOrders,
                        orderItemsMap = allOrderItemsMap,
                        addresses = userAddresses,
                        notifications = userNotifications,
                        returns = userReturns,
                        tickets = userTickets,
                        loyaltyHistory = userLoyalty,
                        userReviews = userReviews,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = { vm.toggleDarkMode(isDarkTheme) },
                        onLogin = { e, p, ok, err -> vm.login(e, p, ok, err) },
                        onRegister = { n, e, ph, p, r, nl, ok, err -> vm.register(n, e, ph, p, r, nl, ok, err) },
                        onResetPassword = { e, p, cb -> vm.resetPasswordDemo(e, p, cb) },
                        onLogout = { vm.logout() },
                        onUpdateProfile = { n, ph, nl -> vm.updateProfile(n, ph, nl) },
                        onChangePassword = { c, n, cb -> vm.changePassword(c, n, cb) },
                        onSaveAddress = { vm.saveAddress(it) },
                        onDeleteAddress = { vm.deleteAddress(it) },
                        onSubmitReturn = { o, i, r, res, uri -> vm.submitReturnRequest(o, i, r, res, uri) },
                        onCreateTicket = { oid, sub, cat, msg -> vm.createSupportTicket(oid, sub, cat, msg) },
                        onMarkNotificationRead = { vm.markNotificationRead(it) },
                        onMarkAllNotificationsRead = { vm.markAllNotificationsRead() },
                        onOpenAdminDashboard = { currentDest = AppDestination.ADMIN },
                        modifier = contentModifier
                    )

                    AppDestination.PRODUCT_DETAIL -> {
                        val prod = selectedProductId?.let { productsById[it] }
                        if (prod == null) {
                            currentDest = previousTopLevelDest
                        } else {
                            val prodReviews by vm.observeReviewsForProduct(prod.id).collectAsStateWithLifecycle(emptyList())
                            val related = remember(prod, visibleProducts) {
                                visibleProducts.filter { it.id != prod.id && (it.categoryId == prod.categoryId || it.brand == prod.brand) }.take(5)
                            }
                            ProductDetailScreen(
                                product = prod,
                                variants = variantsByProduct[prod.id].orEmpty(),
                                reviews = prodReviews,
                                relatedProducts = related,
                                recentlyViewed = recentlyViewed,
                                isWishlisted = wishlistedIds.contains(prod.id),
                                isSignedIn = currentUser != null,
                                onBack = { currentDest = previousTopLevelDest },
                                onToggleWishlist = { vm.toggleWishlist(prod) },
                                onAddToCart = { variant, qty -> vm.addToCart(prod, variant, qty) },
                                onBuyNow = { variant, qty ->
                                    vm.addToCart(prod, variant, qty)
                                    currentDest = if (currentUser != null) AppDestination.CHECKOUT else AppDestination.CART
                                },
                                onSubmitReview = { r, t, c, u -> vm.submitReview(prod.id, r, t, c, u) },
                                onHelpfulReview = { vm.markReviewHelpful(it) },
                                onReportReview = { vm.reportReview(it) },
                                onOpenProduct = { openProduct(it) }
                            )
                        }
                    }

                    AppDestination.CHECKOUT -> {
                        val user = currentUser
                        if (user == null) {
                            currentDest = AppDestination.ACCOUNT
                        } else {
                            CheckoutScreen(
                                user = user,
                                addresses = userAddresses,
                                summary = cartSummary,
                                onBack = { currentDest = AppDestination.CART },
                                onPlaceOrder = { name, email, phone, addr, ship, pay, pts, ok, err ->
                                    vm.placeOrder(name, email, phone, addr, ship, pay, pts, ok, err)
                                },
                                onOrderConfirmed = { currentDest = AppDestination.ACCOUNT }
                            )
                        }
                    }

                    AppDestination.ADMIN -> AdminDashboardScreen(
                        currentUser = currentUser,
                        analytics = adminAnalytics,
                        products = allProducts,
                        variants = allVariants,
                        categories = categories,
                        orders = allOrders,
                        coupons = allCoupons,
                        users = allUsers,
                        returns = allReturns,
                        tickets = allTickets,
                        reviews = allReviews,
                        inventoryMovements = inventoryMovements,
                        auditLogs = auditLogs,
                        onBack = { currentDest = AppDestination.ACCOUNT },
                        onSaveProduct = { p, v -> vm.adminSaveProduct(p, v) },
                        onDeleteProduct = { vm.adminDeleteProduct(it) },
                        onAdjustStock = { v, t, d, r -> vm.adminAdjustStock(v, t, d, r) },
                        onUpdateOrderStatus = { o, s -> vm.adminUpdateOrderStatus(o, s) },
                        onProcessReturn = { r, s, n -> vm.adminProcessReturn(r, s, n) },
                        onReplyTicket = { t, s, r -> vm.adminReplyTicket(t, s, r) },
                        onSaveCoupon = { vm.adminSaveCoupon(it) },
                        onDeleteCoupon = { vm.adminDeleteCoupon(it) },
                        onSaveCategory = { vm.adminSaveCategory(it) },
                        onDeleteCategory = { vm.adminDeleteCategory(it) },
                        onToggleUserRestriction = { vm.adminToggleUserRestriction(it) },
                        onUpdateUserRole = { u, r -> vm.adminUpdateUserRole(u, r) },
                        onModerateReview = { rev, ok -> vm.adminModerateReview(rev, ok) }
                    )
                }
            }
        }
    }

    // Quick-View Product Modal
    quickViewProduct?.let { prod ->
        val firstVar = variantsByProduct[prod.id]?.firstOrNull()
        AlertDialog(
            onDismissRequest = { quickViewProduct = null },
            title = { Text(prod.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtelierImage(
                        imageKey = prod.imageKeysCsv.split(",").first(),
                        contentDescription = prod.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text("${prod.brand} • ${FormatUtils.formatPrice(prod.priceCents)}", style = MaterialTheme.typography.titleMedium)
                    Text(prod.description, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                    firstVar?.let { v ->
                        Text("Variant: ${v.colorName} • ${v.sizeLabel} (${v.stockQuantity} in stock)", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addToCart(prod, firstVar, 1)
                    quickViewProduct = null
                }) { Text("Quick Add") }
            },
            dismissButton = {
                TextButton(onClick = {
                    val id = prod.id
                    quickViewProduct = null
                    openProduct(id)
                }) { Text("Full Details") }
            }
        )
    }

    // Policy & FAQ Modal
    activePolicyTitle?.let { title ->
        val body = when (title) {
            "About Us" -> "Atelier curates architectural audio, Italian calfskin leather goods, and sculptural home essentials directly from independent workshops."
            "FAQ" -> "• How fast is shipping? Express orders dispatch same-day (1–2 days).\n• Can I return items? Complimentary 30-day returns on unworn/unused items.\n• Are payments secure? All cards & wallets use tokenized gateway verification."
            "Shipping Policy" -> "Complimentary Standard shipping on orders $100+ and complimentary Express shipping on orders $150+. Real-time DHL/FedEx tracking included."
            "Refund Policy" -> "Approved returns are refunded directly to your original payment method within 3–5 business days after warehouse inspection."
            "Privacy Policy" -> "Atelier processes customer profiles, saved addresses, and order records locally on-device with salted PBKDF2 password protection."
            else -> "All purchases are protected under Atelier's Buyer Guarantee and published craftsmanship warranties."
        }
        AlertDialog(
            onDismissRequest = { activePolicyTitle = null },
            title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { activePolicyTitle = null }) { Text("Done") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AtelierHeaderBar(
    cartCount: Int,
    wishlistCount: Int,
    isAdmin: Boolean,
    onOpenSearch: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ATELIER", style = MaterialTheme.typography.headlineMedium)
            }
        },
        actions = {
            if (isAdmin) {
                IconButton(onClick = onOpenAdmin) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admin Console")
                }
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search Catalog")
            }
            IconButton(onClick = onOpenWishlist) {
                BadgedBox(badge = { if (wishlistCount > 0) Badge { Text("$wishlistCount") } }) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Wishlist")
                }
            }
            IconButton(onClick = onOpenCart) {
                BadgedBox(badge = { if (cartCount > 0) Badge { Text("$cartCount") } }) {
                    Icon(Icons.Outlined.ShoppingBag, contentDescription = "Shopping Bag")
                }
            }
        }
    )
}
