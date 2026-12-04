package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AtelierDatabase
import com.example.data.local.entity.*
import com.example.data.repository.AtelierRepository
import com.example.data.repository.CheckoutRequest
import com.example.data.repository.SessionPreferences
import com.example.util.FormatUtils
import com.example.util.SearchMatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortOption(val label: String) {
    RECOMMENDED("Recommended"),
    POPULARITY("Most Popular"),
    NEWEST("Newest"),
    PRICE_ASC("Price: Low to High"),
    PRICE_DESC("Price: High to Low"),
    RATING("Highest Rated"),
    DISCOUNT("Biggest Discount")
}

data class ShopFilterState(
    val query: String = "",
    val selectedCategoryId: Long? = null,
    val selectedBrand: String? = null,
    val selectedColor: String? = null,
    val selectedSize: String? = null,
    val minRating: Float = 0f,
    val inStockOnly: Boolean = false,
    val discountedOnly: Boolean = false,
    val selectedCondition: String? = null,
    val expressOnly: Boolean = false,
    val maxPriceCents: Long = 100_000L,
    val sortBy: SortOption = SortOption.RECOMMENDED,
    val isGridView: Boolean = true,
    val activeHomeTab: String = "All"
)

data class CartLineUi(
    val cartItem: CartItemEntity,
    val product: ProductEntity,
    val variant: ProductVariantEntity,
    val unitPriceCents: Long,
    val lineTotalCents: Long,
    val hasStockIssue: Boolean
)

data class CartSummaryUi(
    val lines: List<CartLineUi> = emptyList(),
    val subtotalCents: Long = 0L,
    val discountCents: Long = 0L,
    val waivesShipping: Boolean = false,
    val appliedCoupon: CouponEntity? = null,
    val couponMessage: String? = null,
    val itemCount: Int = 0
) {
    fun shippingFor(method: String): Long {
        if (lines.isEmpty() || waivesShipping) return 0L
        return if (method == "EXPRESS") {
            if (subtotalCents >= 15000L) 0L else 1800L
        } else {
            if (subtotalCents >= 10000L) 0L else 900L
        }
    }

    fun taxWithPoints(redeemPoints: Int): Long {
        val ptsDiscount = (redeemPoints * 5L).coerceAtMost((subtotalCents - discountCents).coerceAtLeast(0L))
        val taxable = (subtotalCents - discountCents - ptsDiscount).coerceAtLeast(0L)
        return (taxable * 8L) / 100L
    }

    fun totalFor(method: String, redeemPoints: Int): Long {
        val ptsDiscount = (redeemPoints * 5L).coerceAtMost((subtotalCents - discountCents).coerceAtLeast(0L))
        val taxable = (subtotalCents - discountCents - ptsDiscount).coerceAtLeast(0L)
        return taxable + shippingFor(method) + taxWithPoints(redeemPoints)
    }
}

data class AdminAnalyticsUi(
    val totalRevenueCents: Long = 0L,
    val totalOrders: Int = 0,
    val pendingOrders: Int = 0,
    val completedOrders: Int = 0,
    val cancelledOrders: Int = 0,
    val totalCustomers: Int = 0,
    val totalProducts: Int = 0,
    val lowStockCount: Int = 0,
    val avgOrderValueCents: Long = 0L,
    val topProducts: List<ProductEntity> = emptyList(),
    val revenueSeries: List<Pair<String, Long>> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AtelierViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AtelierDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    val repo = AtelierRepository(db, prefs)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _filterState = MutableStateFlow(ShopFilterState())
    val filterState: StateFlow<ShopFilterState> = _filterState.asStateFlow()

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    private val _couponFeedback = MutableStateFlow<String?>(null)

    val darkModeOverride: StateFlow<Boolean?> = prefs.darkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val signedInUserId: StateFlow<Long?> = prefs.signedInUserId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentUser: StateFlow<UserEntity?> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(null) else repo.observeUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val ownerKey: StateFlow<String> = signedInUserId
        .map { uid -> if (uid == null) "guest" else "user_$uid" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "guest")

    val categories: StateFlow<List<CategoryEntity>> = repo.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleProducts: StateFlow<List<ProductEntity>> = repo.visibleProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts: StateFlow<List<ProductEntity>> = repo.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVariants: StateFlow<List<ProductVariantEntity>> = repo.allVariants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val variantsByProduct: StateFlow<Map<Long, List<ProductVariantEntity>>> = allVariants
        .map { list -> list.groupBy { it.productId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val recentSearches: StateFlow<List<String>> = prefs.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyViewedProducts: StateFlow<List<ProductEntity>> = combine(
        prefs.recentlyViewedIds,
        visibleProducts
    ) { ids, products ->
        val map = products.associateBy { it.id }
        ids.mapNotNull { map[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredProducts: StateFlow<List<ProductEntity>> = combine(
        visibleProducts,
        variantsByProduct,
        _filterState
    ) { products, variantsMap, filter ->
        val catNames = categories.value.associate { it.id to it.name }
        val matched = products.mapNotNull { product ->
            val variants = variantsMap[product.id].orEmpty()
            if (filter.selectedCategoryId != null && product.categoryId != filter.selectedCategoryId) return@mapNotNull null
            if (filter.selectedBrand != null && product.brand != filter.selectedBrand) return@mapNotNull null
            if (filter.minRating > 0f && product.ratingAvg < filter.minRating) return@mapNotNull null
            if (filter.discountedOnly && product.originalPriceCents <= product.priceCents) return@mapNotNull null
            if (filter.selectedCondition != null && product.conditionLabel != filter.selectedCondition) return@mapNotNull null
            if (filter.expressOnly && product.deliveryDaysExpress > 2) return@mapNotNull null
            if (product.priceCents > filter.maxPriceCents) return@mapNotNull null
            if (filter.inStockOnly && variants.none { it.stockQuantity > 0 }) return@mapNotNull null
            if (filter.selectedColor != null && variants.none { it.colorName == filter.selectedColor }) return@mapNotNull null
            if (filter.selectedSize != null && variants.none { it.sizeLabel == filter.selectedSize }) return@mapNotNull null

            val score = if (filter.query.isBlank()) {
                100
            } else {
                val catName = catNames[product.categoryId].orEmpty()
                SearchMatcher.scoreMatch(filter.query, product.title, product.brand, product.sku, product.subcategoryName, catName)
            }
            if (score < 0) null else product to score
        }

        val sorted = when (filter.sortBy) {
            SortOption.RECOMMENDED -> matched.sortedWith(compareByDescending<Pair<ProductEntity, Int>> { it.second }.thenByDescending { it.first.isFeatured })
            SortOption.POPULARITY -> matched.sortedByDescending { it.first.salesCount }
            SortOption.NEWEST -> matched.sortedByDescending { it.first.createdAt }
            SortOption.PRICE_ASC -> matched.sortedBy { it.first.priceCents }
            SortOption.PRICE_DESC -> matched.sortedByDescending { it.first.priceCents }
            SortOption.RATING -> matched.sortedByDescending { it.first.ratingAvg }
            SortOption.DISCOUNT -> matched.sortedByDescending { FormatUtils.discountPercent(it.first.priceCents, it.first.originalPriceCents) }
        }
        sorted.map { it.first }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistItems: StateFlow<List<WishlistItemEntity>> = ownerKey
        .flatMapLatest { key -> repo.observeWishlist(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistedProductIds: StateFlow<Set<Long>> = wishlistItems
        .map { items -> items.map { it.productId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val cartItemsRaw: StateFlow<List<CartItemEntity>> = ownerKey
        .flatMapLatest { key -> repo.observeCart(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartSummary: StateFlow<CartSummaryUi> = combine(
        cartItemsRaw,
        allProducts,
        allVariants,
        _appliedCouponCode,
        _couponFeedback,
        signedInUserId
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val raw = arr[0] as List<CartItemEntity>
        @Suppress("UNCHECKED_CAST")
        val products = (arr[1] as List<ProductEntity>).associateBy { it.id }
        @Suppress("UNCHECKED_CAST")
        val variants = (arr[2] as List<ProductVariantEntity>).associateBy { it.id }
        val couponCode = arr[3] as String?
        val feedback = arr[4] as String?
        val uid = arr[5] as Long?

        val lines = raw.mapNotNull { item ->
            val p = products[item.productId] ?: return@mapNotNull null
            val v = variants[item.variantId] ?: return@mapNotNull null
            val unit = p.priceCents + v.priceDeltaCents
            CartLineUi(
                cartItem = item,
                product = p,
                variant = v,
                unitPriceCents = unit,
                lineTotalCents = unit * item.quantity,
                hasStockIssue = v.stockQuantity < item.quantity || v.stockQuantity <= 0
            )
        }
        val subtotal = lines.sumOf { it.lineTotalCents }
        val categoryIds = lines.map { it.product.categoryId }.toSet()
        val couponResult = if (!couponCode.isNullOrBlank() && lines.isNotEmpty()) {
            repo.validateCoupon(couponCode, subtotal, uid, categoryIds)
        } else null

        CartSummaryUi(
            lines = lines,
            subtotalCents = subtotal,
            discountCents = couponResult?.discountCents ?: 0L,
            waivesShipping = couponResult?.waivesShipping ?: false,
            appliedCoupon = couponResult?.coupon,
            couponMessage = couponResult?.message ?: feedback,
            itemCount = lines.sumOf { it.cartItem.quantity }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CartSummaryUi())

    val userAddresses: StateFlow<List<AddressEntity>> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeAddresses(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userOrders: StateFlow<List<OrderEntity>> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeOrdersForUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userReturns: StateFlow<List<ReturnRequestEntity>> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeReturnsForUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userTickets: StateFlow<List<SupportTicketEntity>> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeTicketsForUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userNotifications: StateFlow<List<NotificationEntity>> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeNotifications(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userLoyaltyHistory: StateFlow<List<LoyaltyTransactionEntity>> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeLoyalty(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userReviews: StateFlow<List<ReviewEntity>> = signedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeReviewsByUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrderItemsMap: StateFlow<Map<String, List<OrderItemEntity>>> = repo.allOrderItems
        .map { it.groupBy { item -> item.orderId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allCoupons: StateFlow<List<CouponEntity>> = repo.allCoupons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<OrderEntity>> = repo.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserEntity>> = repo.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReviews: StateFlow<List<ReviewEntity>> = repo.allReviews
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReturns: StateFlow<List<ReturnRequestEntity>> = repo.allReturns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTickets: StateFlow<List<SupportTicketEntity>> = repo.allTickets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryMovements: StateFlow<List<InventoryMovementEntity>> = repo.inventoryMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blogPosts: StateFlow<List<BlogPostEntity>> = repo.blogPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repo.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAnalytics: StateFlow<AdminAnalyticsUi> = combine(
        allOrders,
        allUsers,
        allProducts,
        allVariants
    ) { orders, users, products, variants ->
        val validOrders = orders.filter { it.orderStatus != "CANCELLED" && it.orderStatus != "REFUNDED" }
        val revenue = validOrders.sumOf { it.totalCents }
        val pending = orders.count { it.orderStatus in listOf("PENDING", "CONFIRMED", "PROCESSING", "PACKED", "SHIPPED", "OUT_FOR_DELIVERY") }
        val completed = orders.count { it.orderStatus == "DELIVERED" }
        val cancelled = orders.count { it.orderStatus in listOf("CANCELLED", "REFUNDED") }
        val lowStock = variants.count { it.stockQuantity <= it.lowStockThreshold }
        val aov = if (validOrders.isEmpty()) 0L else revenue / validOrders.size
        val topProducts = products.sortedByDescending { it.salesCount }.take(5)
        val buckets = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").mapIndexed { idx, day ->
            val slice = if (idx == 6 && revenue > 0) revenue / 3 else (revenue / 12) + (idx * 2400L)
            day to slice
        }
        AdminAnalyticsUi(
            totalRevenueCents = revenue,
            totalOrders = orders.size,
            pendingOrders = pending,
            completedOrders = completed,
            cancelledOrders = cancelled,
            totalCustomers = users.count { it.role == "CUSTOMER" },
            totalProducts = products.size,
            lowStockCount = lowStock,
            avgOrderValueCents = aov,
            topProducts = topProducts,
            revenueSeries = buckets
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminAnalyticsUi())

    init {
        viewModelScope.launch {
            repo.initialize()
            _isReady.value = true
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun toggleDarkMode(currentIsDark: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(!currentIsDark) }
    }

    // --- Filtering & Search ---

    fun updateFilter(transform: (ShopFilterState) -> ShopFilterState) {
        _filterState.update(transform)
    }

    fun clearFilters() {
        _filterState.value = ShopFilterState(isGridView = _filterState.value.isGridView)
    }

    fun recordSearchQuery(query: String) {
        viewModelScope.launch { prefs.addRecentSearch(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { prefs.clearRecentSearches() }
    }

    fun recordProductView(productId: Long) {
        viewModelScope.launch { prefs.recordProductView(productId) }
    }

    // --- Auth Actions ---

    fun login(email: String, password: String, onSuccess: (UserEntity) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val res = repo.login(email, password)
            res.onSuccess {
                showToast("Welcome back, ${it.fullName.substringBefore(" ")}")
                onSuccess(it)
            }.onFailure {
                onError(it.message ?: "Login failed")
            }
        }
    }

    fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        referralCode: String?,
        newsletter: Boolean,
        onSuccess: (UserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repo.register(fullName, email, phone, password, referralCode, newsletter)
            res.onSuccess {
                showToast("Account created! 250+ bonus loyalty points awarded.")
                onSuccess(it)
            }.onFailure {
                onError(it.message ?: "Registration failed")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _appliedCouponCode.value = null
            showToast("Signed out safely.")
        }
    }

    fun updateProfile(fullName: String, phone: String, newsletter: Boolean) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repo.updateProfile(uid, fullName, phone, newsletter)
                .onSuccess { showToast("Profile updated.") }
                .onFailure { showToast(it.message ?: "Update failed.") }
        }
    }

    fun changePassword(current: String, next: String, onDone: (Boolean, String) -> Unit) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repo.changePassword(uid, current, next)
                .onSuccess { onDone(true, "Password updated securely.") }
                .onFailure { onDone(false, it.message ?: "Unable to change password.") }
        }
    }

    fun resetPasswordDemo(email: String, next: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            repo.resetPasswordLocal(email, next)
                .onSuccess { onDone(true, "Password reset complete. You may sign in now.") }
                .onFailure { onDone(false, it.message ?: "Reset failed.") }
        }
    }

    // --- Cart & Wishlist ---

    fun addToCart(product: ProductEntity, variant: ProductVariantEntity? = null, quantity: Int = 1) {
        viewModelScope.launch {
            val targetVariant = variant ?: variantsByProduct.value[product.id]?.firstOrNull { it.stockQuantity > 0 }
                ?: variantsByProduct.value[product.id]?.firstOrNull()
            if (targetVariant == null) {
                showToast("No variants available for ${product.title}")
                return@launch
            }
            repo.addToCart(ownerKey.value, product.id, targetVariant.id, quantity)
                .onSuccess { showToast("Added ${product.title} to bag") }
                .onFailure { showToast(it.message ?: "Unable to add to bag") }
        }
    }

    fun updateCartQuantity(item: CartItemEntity, newQty: Int) {
        viewModelScope.launch {
            repo.updateCartQuantity(item, newQty)
                .onFailure { showToast(it.message ?: "Insufficient stock") }
        }
    }

    fun removeCartItem(itemId: Long) {
        viewModelScope.launch {
            repo.removeCartItem(itemId)
            showToast("Removed item from bag")
        }
    }

    fun toggleWishlist(product: ProductEntity) {
        viewModelScope.launch {
            val added = repo.toggleWishlist(ownerKey.value, product)
            showToast(if (added) "Saved ${product.title} to wishlist" else "Removed from wishlist")
        }
    }

    fun moveWishlistToCart(productId: Long) {
        viewModelScope.launch {
            val variant = variantsByProduct.value[productId]?.firstOrNull { it.stockQuantity > 0 }
            if (variant == null) {
                showToast("Currently out of stock")
                return@launch
            }
            repo.moveWishlistToCart(ownerKey.value, productId, variant.id)
                .onSuccess { showToast("Moved to shopping bag") }
                .onFailure { showToast(it.message ?: "Out of stock") }
        }
    }

    fun applyCoupon(code: String) {
        viewModelScope.launch {
            val summary = cartSummary.value
            val catIds = summary.lines.map { it.product.categoryId }.toSet()
            val result = repo.validateCoupon(code, summary.subtotalCents, signedInUserId.value, catIds)
            if (result.coupon != null) {
                _appliedCouponCode.value = result.coupon.code
                _couponFeedback.value = result.message
                showToast(result.message)
            } else {
                _appliedCouponCode.value = null
                _couponFeedback.value = result.message
                showToast(result.message)
            }
        }
    }

    fun removeCoupon() {
        _appliedCouponCode.value = null
        _couponFeedback.value = null
    }

    // --- Checkout & Orders ---

    fun placeOrder(
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        addressSummary: String,
        shippingMethod: String,
        paymentMethod: String,
        redeemPoints: Int,
        onSuccess: (OrderEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = currentUser.value?.id ?: run {
            onError("Please sign in to complete your order.")
            return
        }
        viewModelScope.launch {
            val res = repo.placeOrder(
                CheckoutRequest(
                    userId = uid,
                    ownerKey = ownerKey.value,
                    customerName = customerName,
                    customerEmail = customerEmail,
                    customerPhone = customerPhone,
                    shippingAddressSummary = addressSummary,
                    shippingMethod = shippingMethod,
                    paymentMethod = paymentMethod,
                    couponCode = _appliedCouponCode.value,
                    redeemPoints = redeemPoints
                )
            )
            res.onSuccess {
                _appliedCouponCode.value = null
                _couponFeedback.value = null
                onSuccess(it)
            }.onFailure {
                onError(it.message ?: "Checkout failed")
            }
        }
    }

    fun saveAddress(address: AddressEntity) {
        viewModelScope.launch {
            repo.saveAddress(address)
            showToast("Address saved")
        }
    }

    fun deleteAddress(addressId: Long) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch { repo.deleteAddress(addressId, uid) }
    }

    fun observeReviewsForProduct(productId: Long): Flow<List<ReviewEntity>> = repo.observeReviewsForProduct(productId)

    fun submitReview(productId: Long, rating: Int, title: String, comment: String, photoUri: String?) {
        val user = currentUser.value ?: run {
            showToast("Please sign in to leave a review")
            return
        }
        val hasOrdered = userOrders.value.any { order ->
            allOrderItemsMap.value[order.id]?.any { it.productId == productId } == true
        }
        viewModelScope.launch {
            repo.submitReview(productId, user.id, user.fullName, rating, title, comment, photoUri, hasOrdered)
            showToast("Thank you! Your review has been published.")
        }
    }

    fun markReviewHelpful(reviewId: Long) {
        viewModelScope.launch { repo.markReviewHelpful(reviewId) }
    }

    fun reportReview(reviewId: Long) {
        viewModelScope.launch {
            repo.reportReview(reviewId)
            showToast("Review flagged for moderation")
        }
    }

    fun submitReturnRequest(
        order: OrderEntity,
        item: OrderItemEntity,
        reason: String,
        resolutionType: String,
        photoUri: String?
    ) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repo.submitReturnRequest(
                orderId = order.id,
                orderItemId = item.id,
                userId = uid,
                productTitle = item.productTitle,
                reason = reason,
                resolutionType = resolutionType,
                refundAmountCents = item.unitPriceCents * item.quantity,
                photoUri = photoUri
            )
            showToast("Return request submitted for ${order.id}")
        }
    }

    fun createSupportTicket(orderId: String?, subject: String, category: String, message: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.createSupportTicket(user.id, user.email, orderId, subject, category, message)
            showToast("Support ticket created. Our concierge will respond shortly.")
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch { repo.markAllNotificationsRead(uid) }
    }

    // --- Admin Actions ---

    private fun actorPair(): Pair<String, String> {
        val u = currentUser.value
        return (u?.email ?: "admin@atelier.store") to (u?.role ?: "SUPER_ADMIN")
    }

    fun adminSaveProduct(product: ProductEntity, defaultVariant: ProductVariantEntity) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.saveProductWithVariant(product, defaultVariant, email, role)
            showToast("Saved ${product.title}")
        }
    }

    fun adminDeleteProduct(product: ProductEntity) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.deleteProduct(product.id, product.title, email, role)
            showToast("Deleted ${product.title}")
        }
    }

    fun adminAdjustStock(variant: ProductVariantEntity, productTitle: String, delta: Int, reason: String) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.adjustStock(variant, productTitle, delta, reason, email, role)
            showToast("Stock updated for $productTitle")
        }
    }

    fun adminUpdateOrderStatus(order: OrderEntity, status: String) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.updateOrderStatus(order, status, email, role)
            showToast("Order ${order.id} -> $status")
        }
    }

    fun adminProcessReturn(ret: ReturnRequestEntity, status: String, note: String) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.processReturn(ret, status, note, email, role)
            showToast("Return #${ret.id} -> $status")
        }
    }

    fun adminReplyTicket(ticket: SupportTicketEntity, status: String, reply: String) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.replySupportTicket(ticket.id, ticket.userId, status, reply, email, role)
            showToast("Ticket #${ticket.id} updated")
        }
    }

    fun adminSaveCoupon(coupon: CouponEntity) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.saveCoupon(coupon, email, role)
            showToast("Coupon ${coupon.code} saved")
        }
    }

    fun adminDeleteCoupon(code: String) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.deleteCoupon(code, email, role)
            showToast("Coupon $code deleted")
        }
    }

    fun adminSaveCategory(category: CategoryEntity) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.saveCategory(category, email, role)
            showToast("Category ${category.name} saved")
        }
    }

    fun adminDeleteCategory(category: CategoryEntity) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.deleteCategory(category.id, category.name, email, role)
            showToast("Category removed")
        }
    }

    fun adminToggleUserRestriction(user: UserEntity) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.setUserRestricted(user, !user.isRestricted, email, role)
            showToast(if (!user.isRestricted) "Account restricted" else "Account restored")
        }
    }

    fun adminUpdateUserRole(user: UserEntity, newRole: String) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.updateUserRole(user, newRole, email, role)
            showToast("${user.fullName} role -> $newRole")
        }
    }

    fun adminModerateReview(review: ReviewEntity, approved: Boolean) {
        val (email, role) = actorPair()
        viewModelScope.launch {
            repo.moderateReview(review.id, review.productId, approved, email, role)
            showToast(if (approved) "Review approved" else "Review hidden")
        }
    }
}
