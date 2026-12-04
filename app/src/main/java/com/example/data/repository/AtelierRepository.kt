package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AtelierDatabase
import com.example.data.local.SeedDataInitializer
import com.example.data.local.entity.*
import com.example.util.SecurityUtils
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import java.util.UUID

data class CheckoutRequest(
    val userId: Long,
    val ownerKey: String,
    val customerName: String,
    val customerEmail: String,
    val customerPhone: String,
    val shippingAddressSummary: String,
    val shippingMethod: String, // STANDARD or EXPRESS
    val paymentMethod: String,  // CARD, UPI, NET_BANKING, WALLET, COD
    val couponCode: String?,
    val redeemPoints: Int = 0
)

data class CouponValidationResult(
    val coupon: CouponEntity?,
    val discountCents: Long,
    val waivesShipping: Boolean,
    val message: String
)

class AtelierRepository(
    private val db: AtelierDatabase,
    private val prefs: SessionPreferences
) {
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeCategories()
    val visibleProducts: Flow<List<ProductEntity>> = db.productDao().observeVisibleProducts()
    val allProducts: Flow<List<ProductEntity>> = db.productDao().observeAllProducts()
    val allVariants: Flow<List<ProductVariantEntity>> = db.variantDao().observeAllVariants()
    val allCoupons: Flow<List<CouponEntity>> = db.couponDao().observeAllCoupons()
    val allOrders: Flow<List<OrderEntity>> = db.orderDao().observeAllOrders()
    val allOrderItems: Flow<List<OrderItemEntity>> = db.orderDao().observeAllOrderItems()
    val allUsers: Flow<List<UserEntity>> = db.userDao().observeAllUsers()
    val allReviews: Flow<List<ReviewEntity>> = db.reviewDao().observeAllReviews()
    val allReturns: Flow<List<ReturnRequestEntity>> = db.returnDao().observeAllReturns()
    val allTickets: Flow<List<SupportTicketEntity>> = db.supportDao().observeAllTickets()
    val inventoryMovements: Flow<List<InventoryMovementEntity>> = db.inventoryMovementDao().observeMovements()
    val blogPosts: Flow<List<BlogPostEntity>> = db.blogDao().observeBlogPosts()
    val auditLogs: Flow<List<AuditLogEntity>> = db.auditLogDao().observeLogs()

    suspend fun initialize() {
        SeedDataInitializer.ensureSeeded(db)
    }

    fun observeUser(userId: Long): Flow<UserEntity?> = db.userDao().observeUserById(userId)
    fun observeAddresses(userId: Long): Flow<List<AddressEntity>> = db.addressDao().observeAddressesForUser(userId)
    fun observeCart(ownerKey: String): Flow<List<CartItemEntity>> = db.cartDao().observeCart(ownerKey)
    fun observeWishlist(ownerKey: String): Flow<List<WishlistItemEntity>> = db.wishlistDao().observeWishlist(ownerKey)
    fun observeOrdersForUser(userId: Long): Flow<List<OrderEntity>> = db.orderDao().observeOrdersForUser(userId)
    fun observeReviewsForProduct(productId: Long): Flow<List<ReviewEntity>> = db.reviewDao().observeApprovedReviewsForProduct(productId)
    fun observeReviewsByUser(userId: Long): Flow<List<ReviewEntity>> = db.reviewDao().observeReviewsByUser(userId)
    fun observeReturnsForUser(userId: Long): Flow<List<ReturnRequestEntity>> = db.returnDao().observeReturnsForUser(userId)
    fun observeTicketsForUser(userId: Long): Flow<List<SupportTicketEntity>> = db.supportDao().observeTicketsForUser(userId)
    fun observeNotifications(userId: Long): Flow<List<NotificationEntity>> = db.notificationDao().observeNotifications(userId)
    fun observeLoyalty(userId: Long): Flow<List<LoyaltyTransactionEntity>> = db.loyaltyDao().observeLoyaltyForUser(userId)

    // --- Authentication ---

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (!SecurityUtils.isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        val user = db.userDao().getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for $cleanEmail."))
        if (user.isRestricted) {
            return Result.failure(IllegalStateException("This account is restricted. Please contact support."))
        }
        if (!SecurityUtils.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }
        mergeGuestStateIntoUser(user.id)
        prefs.setSignedInUserId(user.id)
        return Result.success(user)
    }

    suspend fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        referralCodeUsed: String?,
        newsletterOptIn: Boolean
    ): Result<UserEntity> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Please enter your full name."))
        if (!SecurityUtils.isValidEmail(cleanEmail)) return Result.failure(IllegalArgumentException("Enter a valid email address."))
        if (!SecurityUtils.isValidPhone(phone)) return Result.failure(IllegalArgumentException("Enter a valid mobile number."))
        if (password.length < 8) return Result.failure(IllegalArgumentException("Password must be at least 8 characters."))
        if (db.userDao().getUserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalStateException("An account with this email already exists."))
        }

        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword(password, salt)
        val generatedCode = cleanName.take(4).uppercase(Locale.US).filter { it.isLetter() }.ifEmpty { "ATEL" } +
            "-" + UUID.randomUUID().toString().take(4).uppercase(Locale.US)

        val referrer = referralCodeUsed?.trim()?.takeIf { it.isNotBlank() }?.let {
            db.userDao().getUserByReferralCode(it.uppercase(Locale.US))
        }
        val initialPoints = if (referrer != null) 450 else 250

        val newId = db.userDao().insertUser(
            UserEntity(
                fullName = cleanName,
                email = cleanEmail,
                phone = phone.trim(),
                passwordHash = hash,
                passwordSalt = salt,
                role = "CUSTOMER",
                loyaltyPoints = initialPoints,
                loyaltyTier = "BRONZE",
                referralCode = generatedCode,
                newsletterSubscribed = newsletterOptIn
            )
        )

        db.loyaltyDao().insertTransaction(
            LoyaltyTransactionEntity(0, newId, initialPoints, if (referrer != null) "Welcome + Referral Bonus" else "Welcome Bonus", System.currentTimeMillis())
        )
        if (referrer != null) {
            val refPoints = referrer.loyaltyPoints + 200
            db.userDao().updateLoyalty(referrer.id, 200, tierForPoints(refPoints))
            db.loyaltyDao().insertTransaction(
                LoyaltyTransactionEntity(0, referrer.id, 200, "Referral reward for inviting $cleanName", System.currentTimeMillis())
            )
        }
        db.notificationDao().insertNotification(
            NotificationEntity(0, newId, "Welcome to Atelier", "Your account is verified. Enjoy $initialPoints bonus points and code WELCOME25.", "SYSTEM")
        )

        mergeGuestStateIntoUser(newId)
        prefs.setSignedInUserId(newId)
        return Result.success(db.userDao().getUserById(newId)!!)
    }

    suspend fun logout() {
        prefs.setSignedInUserId(null)
    }

    suspend fun updateProfile(userId: Long, fullName: String, phone: String, newsletter: Boolean): Result<Unit> {
        val user = db.userDao().getUserById(userId) ?: return Result.failure(IllegalStateException("User not found"))
        if (fullName.trim().length < 2) return Result.failure(IllegalArgumentException("Name is too short."))
        db.userDao().updateUser(user.copy(fullName = fullName.trim(), phone = phone.trim(), newsletterSubscribed = newsletter))
        return Result.success(Unit)
    }

    suspend fun changePassword(userId: Long, currentPassword: String, newPassword: String): Result<Unit> {
        val user = db.userDao().getUserById(userId) ?: return Result.failure(IllegalStateException("User not found"))
        if (!SecurityUtils.verifyPassword(currentPassword, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("New password must be at least 8 characters."))
        }
        val newSalt = SecurityUtils.generateSalt()
        val newHash = SecurityUtils.hashPassword(newPassword, newSalt)
        db.userDao().updateUser(user.copy(passwordSalt = newSalt, passwordHash = newHash))
        return Result.success(Unit)
    }

    suspend fun resetPasswordLocal(email: String, newPassword: String): Result<Unit> {
        val user = db.userDao().getUserByEmail(email.trim()) ?: return Result.failure(IllegalArgumentException("Email not found."))
        if (newPassword.length < 8) return Result.failure(IllegalArgumentException("Password must be at least 8 characters."))
        val newSalt = SecurityUtils.generateSalt()
        val newHash = SecurityUtils.hashPassword(newPassword, newSalt)
        db.userDao().updateUser(user.copy(passwordSalt = newSalt, passwordHash = newHash))
        return Result.success(Unit)
    }

    private suspend fun mergeGuestStateIntoUser(userId: Long) {
        val guestItems = db.cartDao().getCartSync("guest")
        val targetOwner = "user_$userId"
        for (item in guestItems) {
            val existing = db.cartDao().findCartItem(targetOwner, item.productId, item.variantId)
            val variant = db.variantDao().getVariantById(item.variantId)
            val maxStock = variant?.stockQuantity ?: item.quantity
            if (existing != null) {
                val mergedQty = (existing.quantity + item.quantity).coerceAtMost(maxStock.coerceAtLeast(1))
                db.cartDao().updateCartItem(existing.copy(quantity = mergedQty))
                db.cartDao().deleteCartItem(item.id)
            } else {
                db.cartDao().updateCartItem(item.copy(ownerKey = targetOwner))
            }
        }
    }

    // --- Cart & Wishlist ---

    suspend fun addToCart(ownerKey: String, productId: Long, variantId: Long, quantity: Int = 1): Result<Unit> {
        val variant = db.variantDao().getVariantById(variantId)
            ?: return Result.failure(IllegalArgumentException("Variant unavailable."))
        if (variant.stockQuantity <= 0) {
            return Result.failure(IllegalStateException("This variant is currently out of stock."))
        }
        val existing = db.cartDao().findCartItem(ownerKey, productId, variantId)
        val newQty = (existing?.quantity ?: 0) + quantity
        if (newQty > variant.stockQuantity) {
            return Result.failure(IllegalStateException("Only ${variant.stockQuantity} units available in stock."))
        }
        if (existing != null) {
            db.cartDao().updateCartItem(existing.copy(quantity = newQty))
        } else {
            db.cartDao().insertCartItem(CartItemEntity(ownerKey = ownerKey, productId = productId, variantId = variantId, quantity = quantity))
        }
        return Result.success(Unit)
    }

    suspend fun updateCartQuantity(item: CartItemEntity, newQty: Int): Result<Unit> {
        if (newQty <= 0) {
            db.cartDao().deleteCartItem(item.id)
            return Result.success(Unit)
        }
        val variant = db.variantDao().getVariantById(item.variantId)
            ?: return Result.failure(IllegalStateException("Variant no longer available."))
        if (newQty > variant.stockQuantity) {
            return Result.failure(IllegalStateException("Only ${variant.stockQuantity} in stock."))
        }
        db.cartDao().updateCartItem(item.copy(quantity = newQty))
        return Result.success(Unit)
    }

    suspend fun removeCartItem(itemId: Long) {
        db.cartDao().deleteCartItem(itemId)
    }

    suspend fun toggleWishlist(ownerKey: String, product: ProductEntity): Boolean {
        val existing = db.wishlistDao().findWishlistItem(ownerKey, product.id)
        return if (existing != null) {
            db.wishlistDao().removeWishlistItem(ownerKey, product.id)
            false
        } else {
            db.wishlistDao().insertWishlistItem(
                WishlistItemEntity(ownerKey = ownerKey, productId = product.id, addedPriceCents = product.priceCents)
            )
            true
        }
    }

    suspend fun moveWishlistToCart(ownerKey: String, productId: Long, defaultVariantId: Long): Result<Unit> {
        val res = addToCart(ownerKey, productId, defaultVariantId, 1)
        if (res.isSuccess) {
            db.wishlistDao().removeWishlistItem(ownerKey, productId)
        }
        return res
    }

    // --- Coupon Engine ---

    suspend fun validateCoupon(
        rawCode: String,
        subtotalCents: Long,
        userId: Long?,
        productCategoryIds: Set<Long>
    ): CouponValidationResult {
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.isBlank()) return CouponValidationResult(null, 0L, false, "Enter a coupon code.")
        val coupon = db.couponDao().getCouponByCode(code)
            ?: return CouponValidationResult(null, 0L, false, "Coupon '$code' not found.")
        val now = System.currentTimeMillis()
        if (!coupon.isActive) return CouponValidationResult(null, 0L, false, "This promotion has ended.")
        if (coupon.expiresAtEpochMs < now) return CouponValidationResult(null, 0L, false, "This coupon has expired.")
        if (coupon.usedCount >= coupon.usageLimit) return CouponValidationResult(null, 0L, false, "Coupon usage limit reached.")
        if (subtotalCents < coupon.minOrderCents) {
            return CouponValidationResult(null, 0L, false, "Minimum order of $${coupon.minOrderCents / 100} required.")
        }
        if (coupon.firstOrderOnly && userId != null && db.orderDao().countOrdersForUser(userId) > 0) {
            return CouponValidationResult(null, 0L, false, "Valid for first order only.")
        }
        if (coupon.categoryIdFilter != null && !productCategoryIds.contains(coupon.categoryIdFilter)) {
            return CouponValidationResult(null, 0L, false, "Not applicable to items in your cart.")
        }

        val discount = when (coupon.discountType) {
            "PERCENTAGE" -> (subtotalCents * coupon.discountValue) / 100L
            "FIXED_CENTS" -> coupon.discountValue.coerceAtMost(subtotalCents)
            else -> 0L
        }
        val waivesShipping = coupon.discountType == "FREE_SHIPPING"
        val msg = if (waivesShipping) "Free express shipping applied!" else "Applied ${coupon.code}: ${coupon.description}"
        return CouponValidationResult(coupon, discount, waivesShipping, msg)
    }

    // --- Atomic Checkout Transaction ---

    suspend fun placeOrder(req: CheckoutRequest): Result<OrderEntity> {
        if (req.customerName.isBlank() || !SecurityUtils.isValidEmail(req.customerEmail) || !SecurityUtils.isValidPhone(req.customerPhone)) {
            return Result.failure(IllegalArgumentException("Please provide valid customer contact details."))
        }
        if (req.shippingAddressSummary.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a complete delivery address."))
        }

        return try {
            val createdOrder = db.withTransaction {
                val cartItems = db.cartDao().getCartSync(req.ownerKey)
                if (cartItems.isEmpty()) throw IllegalStateException("Your cart is empty.")

                var subtotalCents = 0L
                val categoryIds = mutableSetOf<Long>()
                val orderItems = mutableListOf<OrderItemEntity>()
                val orderId = "ATL-2026-" + (1100..9999).random()

                for (ci in cartItems) {
                    val product = db.productDao().getProductById(ci.productId)
                        ?: throw IllegalStateException("A product in your cart is no longer available.")
                    val variant = db.variantDao().getVariantById(ci.variantId)
                        ?: throw IllegalStateException("Selected variant for ${product.title} is unavailable.")

                    val updatedRows = db.variantDao().deductStockIfAvailable(variant.id, ci.quantity)
                    if (updatedRows == 0) {
                        throw IllegalStateException("Insufficient stock for ${product.title} (${variant.colorName}).")
                    }

                    val unitPrice = product.priceCents + variant.priceDeltaCents
                    subtotalCents += unitPrice * ci.quantity
                    categoryIds.add(product.categoryId)

                    val firstImage = product.imageKeysCsv.split(",").firstOrNull()?.trim() ?: "prod_headphones"
                    orderItems.add(
                        OrderItemEntity(
                            orderId = orderId,
                            productId = product.id,
                            variantId = variant.id,
                            productTitle = product.title,
                            brand = product.brand,
                            variantSummary = "${variant.colorName} • ${variant.sizeLabel}",
                            sku = variant.sku,
                            imageKey = firstImage,
                            unitPriceCents = unitPrice,
                            quantity = ci.quantity
                        )
                    )
                    db.productDao().incrementSales(product.id, ci.quantity)
                    db.inventoryMovementDao().insertMovement(
                        InventoryMovementEntity(
                            0, product.id, variant.id, product.title,
                            "${variant.colorName} • ${variant.sizeLabel}",
                            -ci.quantity, variant.stockQuantity - ci.quantity,
                            "Order $orderId", req.customerEmail
                        )
                    )
                }

                var discountCents = 0L
                var waivesShipping = false
                var appliedCoupon: String? = null
                if (!req.couponCode.isNullOrBlank()) {
                    val validation = validateCoupon(req.couponCode, subtotalCents, req.userId, categoryIds)
                    if (validation.coupon != null) {
                        discountCents = validation.discountCents
                        waivesShipping = validation.waivesShipping
                        appliedCoupon = validation.coupon.code
                        db.couponDao().incrementUsage(validation.coupon.code)
                    }
                }

                // Loyalty points redemption: 100 pts = $5.00 (500 cents)
                val user = db.userDao().getUserById(req.userId)
                val usablePoints = if (user != null && req.redeemPoints > 0) {
                    req.redeemPoints.coerceAtMost(user.loyaltyPoints)
                } else 0
                val pointsDiscountCents = (usablePoints * 5L).coerceAtMost((subtotalCents - discountCents).coerceAtLeast(0L))
                val totalDiscountCents = discountCents + pointsDiscountCents

                val baseShipping = when {
                    waivesShipping -> 0L
                    req.shippingMethod == "EXPRESS" -> if (subtotalCents >= 15000L) 0L else 1800L
                    else -> if (subtotalCents >= 10000L) 0L else 900L
                }
                val taxable = (subtotalCents - totalDiscountCents).coerceAtLeast(0L)
                val taxCents = (taxable * 8L) / 100L
                val totalCents = taxable + baseShipping + taxCents

                val providerName = when (req.paymentMethod) {
                    "CARD" -> "StripeDemo"
                    "UPI" -> "RazorpayDemo"
                    "WALLET" -> "PayPalDemo"
                    "NET_BANKING" -> "BankGatewayDemo"
                    else -> "COD"
                }
                val tokenRef = SecurityUtils.generateTokenizedPaymentRef(providerName)
                val paymentStatus = if (req.paymentMethod == "COD") "PENDING_COD" else "PAID"
                val initialOrderStatus = if (req.paymentMethod == "COD") "CONFIRMED" else "PROCESSING"
                val tracking = "ATLTRK" + UUID.randomUUID().toString().replace("-", "").take(10).uppercase(Locale.US)
                val courier = if (req.shippingMethod == "EXPRESS") "DHL Express" else "FedEx Ground"
                val eta = if (req.shippingMethod == "EXPRESS") "Estimated in 1–2 business days" else "Estimated in 3–5 business days"

                val order = OrderEntity(
                    id = orderId,
                    userId = req.userId,
                    customerName = req.customerName.trim(),
                    customerEmail = req.customerEmail.trim(),
                    customerPhone = req.customerPhone.trim(),
                    shippingAddressSummary = req.shippingAddressSummary.trim(),
                    shippingMethod = req.shippingMethod,
                    shippingCents = baseShipping,
                    subtotalCents = subtotalCents,
                    discountCents = totalDiscountCents,
                    taxCents = taxCents,
                    totalCents = totalCents,
                    couponCode = appliedCoupon,
                    paymentMethod = req.paymentMethod,
                    paymentTokenRef = tokenRef,
                    paymentStatus = paymentStatus,
                    orderStatus = initialOrderStatus,
                    trackingNumber = tracking,
                    courierName = courier,
                    estimatedDeliveryLabel = eta
                )

                db.orderDao().insertOrder(order)
                db.orderDao().insertOrderItems(orderItems)
                db.cartDao().clearCart(req.ownerKey)

                if (user != null) {
                    val earnedPoints = (totalCents / 100L).toInt().coerceAtLeast(10)
                    val netDelta = earnedPoints - usablePoints
                    val newPoints = (user.loyaltyPoints + netDelta).coerceAtLeast(0)
                    db.userDao().updateLoyalty(user.id, netDelta, tierForPoints(newPoints))
                    if (usablePoints > 0) {
                        db.loyaltyDao().insertTransaction(
                            LoyaltyTransactionEntity(0, user.id, -usablePoints, "Redeemed on Order $orderId", System.currentTimeMillis())
                        )
                    }
                    db.loyaltyDao().insertTransaction(
                        LoyaltyTransactionEntity(0, user.id, earnedPoints, "Earned from Order $orderId", System.currentTimeMillis())
                    )
                    db.notificationDao().insertNotification(
                        NotificationEntity(0, user.id, "Order $orderId Confirmed", "Payment ($paymentStatus) verified. Tracking #$tracking via $courier.", "ORDER")
                    )
                }
                order
            }
            Result.success(createdOrder)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Addresses, Reviews, Returns, Support, Notifications ---

    suspend fun saveAddress(address: AddressEntity) {
        if (address.isDefault) {
            db.addressDao().clearDefaultForUser(address.userId)
        }
        db.addressDao().insertAddress(address)
    }

    suspend fun deleteAddress(addressId: Long, userId: Long) {
        db.addressDao().deleteAddress(addressId, userId)
    }

    suspend fun submitReview(
        productId: Long,
        userId: Long,
        authorName: String,
        rating: Int,
        title: String,
        comment: String,
        photoUri: String?,
        isVerifiedPurchase: Boolean
    ) {
        db.reviewDao().insertReview(
            ReviewEntity(
                productId = productId,
                userId = userId,
                authorName = authorName,
                rating = rating.coerceIn(1, 5),
                title = title.trim(),
                comment = comment.trim(),
                isVerifiedPurchase = isVerifiedPurchase,
                photoUri = photoUri
            )
        )
        recalculateProductRating(productId)
    }

    suspend fun markReviewHelpful(reviewId: Long) = db.reviewDao().incrementHelpful(reviewId)
    suspend fun reportReview(reviewId: Long) = db.reviewDao().reportReview(reviewId)

    suspend fun moderateReview(reviewId: Long, productId: Long, approved: Boolean, actorEmail: String, actorRole: String) {
        db.reviewDao().moderateReview(reviewId, approved)
        recalculateProductRating(productId)
        logAudit(actorEmail, actorRole, "MODERATE_REVIEW", "Review #$reviewId", "Approved=$approved")
    }

    private suspend fun recalculateProductRating(productId: Long) {
        val approved = db.reviewDao().getApprovedReviewsSync(productId)
        val count = approved.size
        val avg = if (count == 0) 5.0f else approved.map { it.rating }.average().toFloat()
        db.productDao().updateRatingSummary(productId, avg, count)
    }

    suspend fun submitReturnRequest(
        orderId: String,
        orderItemId: Long,
        userId: Long,
        productTitle: String,
        reason: String,
        resolutionType: String,
        refundAmountCents: Long,
        photoUri: String?
    ) {
        db.returnDao().insertReturn(
            ReturnRequestEntity(
                orderId = orderId,
                orderItemId = orderItemId,
                userId = userId,
                productTitle = productTitle,
                reason = reason,
                resolutionType = resolutionType,
                refundAmountCents = refundAmountCents,
                photoUri = photoUri
            )
        )
        db.orderDao().updateOrderStatus(orderId, "RETURN_REQUESTED", System.currentTimeMillis())
        db.notificationDao().insertNotification(
            NotificationEntity(0, userId, "Return Request Received", "We received your $resolutionType request for $productTitle ($orderId).", "ORDER")
        )
    }

    suspend fun createSupportTicket(userId: Long, email: String, orderId: String?, subject: String, category: String, message: String) {
        db.supportDao().insertTicket(
            SupportTicketEntity(
                userId = userId,
                customerEmail = email,
                orderId = orderId?.takeIf { it.isNotBlank() },
                subject = subject.trim(),
                category = category,
                message = message.trim()
            )
        )
    }

    suspend fun markNotificationRead(id: Long) = db.notificationDao().markRead(id)
    suspend fun markAllNotificationsRead(userId: Long) = db.notificationDao().markAllRead(userId)

    // --- Admin Management ---

    suspend fun saveProductWithVariant(
        product: ProductEntity,
        defaultVariant: ProductVariantEntity,
        actorEmail: String,
        actorRole: String
    ) {
        val savedId = db.productDao().insertProduct(product)
        val pid = if (product.id > 0) product.id else savedId
        db.variantDao().insertVariant(defaultVariant.copy(productId = pid))
        logAudit(actorEmail, actorRole, if (product.id > 0) "UPDATE_PRODUCT" else "CREATE_PRODUCT", product.title, "SKU ${product.sku} @ $${product.priceCents / 100.0}")
    }

    suspend fun deleteProduct(productId: Long, title: String, actorEmail: String, actorRole: String) {
        db.productDao().deleteProduct(productId)
        logAudit(actorEmail, actorRole, "DELETE_PRODUCT", title, "Product ID $productId removed")
    }

    suspend fun adjustStock(variant: ProductVariantEntity, productTitle: String, delta: Int, reason: String, actorEmail: String, actorRole: String) {
        val newQty = (variant.stockQuantity + delta).coerceAtLeast(0)
        db.variantDao().updateVariant(variant.copy(stockQuantity = newQty))
        db.inventoryMovementDao().insertMovement(
            InventoryMovementEntity(0, variant.productId, variant.id, productTitle, "${variant.colorName} • ${variant.sizeLabel}", delta, newQty, reason, actorEmail)
        )
        logAudit(actorEmail, actorRole, "ADJUST_STOCK", "$productTitle (${variant.sku})", "Delta $delta -> New qty $newQty ($reason)")
    }

    suspend fun updateOrderStatus(order: OrderEntity, newStatus: String, actorEmail: String, actorRole: String) {
        val now = System.currentTimeMillis()
        if (newStatus == "REFUNDED") {
            db.orderDao().updateOrderAndPaymentStatus(order.id, "REFUNDED", "REFUNDED", now)
        } else {
            db.orderDao().updateOrderStatus(order.id, newStatus, now)
        }
        db.notificationDao().insertNotification(
            NotificationEntity(0, order.userId, "Order ${order.id} Update", "Your order status is now $newStatus.", "ORDER")
        )
        logAudit(actorEmail, actorRole, "ORDER_STATUS", order.id, "Changed from ${order.orderStatus} to $newStatus")
    }

    suspend fun processReturn(ret: ReturnRequestEntity, newStatus: String, adminNote: String, actorEmail: String, actorRole: String) {
        db.returnDao().updateReturnStatus(ret.id, newStatus, adminNote)
        val order = db.orderDao().getOrderById(ret.orderId)
        if (order != null) {
            when (newStatus) {
                "APPROVED" -> db.orderDao().updateOrderStatus(order.id, "RETURNED", System.currentTimeMillis())
                "REFUND_PROCESSED" -> db.orderDao().updateOrderAndPaymentStatus(order.id, "REFUNDED", "REFUNDED", System.currentTimeMillis())
            }
        }
        db.notificationDao().insertNotification(
            NotificationEntity(0, ret.userId, "Return Update (${ret.orderId})", "Status: $newStatus. $adminNote", "ORDER")
        )
        logAudit(actorEmail, actorRole, "PROCESS_RETURN", "Return #${ret.id} (${ret.orderId})", "$newStatus: $adminNote")
    }

    suspend fun replySupportTicket(ticketId: Long, userId: Long, status: String, reply: String, actorEmail: String, actorRole: String) {
        db.supportDao().updateTicket(ticketId, status, reply, System.currentTimeMillis())
        db.notificationDao().insertNotification(
            NotificationEntity(0, userId, "Support Ticket #$ticketId Updated", reply, "SYSTEM")
        )
        logAudit(actorEmail, actorRole, "SUPPORT_REPLY", "Ticket #$ticketId", "Status: $status")
    }

    suspend fun saveCoupon(coupon: CouponEntity, actorEmail: String, actorRole: String) {
        db.couponDao().insertCoupon(coupon.copy(code = coupon.code.trim().uppercase(Locale.US)))
        logAudit(actorEmail, actorRole, "SAVE_COUPON", coupon.code, "${coupon.discountType}: ${coupon.discountValue}")
    }

    suspend fun deleteCoupon(code: String, actorEmail: String, actorRole: String) {
        db.couponDao().deleteCoupon(code)
        logAudit(actorEmail, actorRole, "DELETE_COUPON", code, "Coupon deleted")
    }

    suspend fun saveCategory(category: CategoryEntity, actorEmail: String, actorRole: String) {
        db.categoryDao().insertCategory(category)
        logAudit(actorEmail, actorRole, "SAVE_CATEGORY", category.name, "Slug: ${category.slug}")
    }

    suspend fun deleteCategory(categoryId: Long, name: String, actorEmail: String, actorRole: String) {
        db.categoryDao().deleteCategory(categoryId)
        logAudit(actorEmail, actorRole, "DELETE_CATEGORY", name, "Category removed")
    }

    suspend fun setUserRestricted(user: UserEntity, restricted: Boolean, actorEmail: String, actorRole: String) {
        db.userDao().setRestricted(user.id, restricted)
        logAudit(actorEmail, actorRole, if (restricted) "RESTRICT_USER" else "UNRESTRICT_USER", user.email, "Restricted=$restricted")
    }

    suspend fun updateUserRole(user: UserEntity, newRole: String, actorEmail: String, actorRole: String) {
        db.userDao().updateUser(user.copy(role = newRole))
        logAudit(actorEmail, actorRole, "UPDATE_ROLE", user.email, "Role changed to $newRole")
    }

    private suspend fun logAudit(actorEmail: String, actorRole: String, action: String, target: String, details: String) {
        db.auditLogDao().insertLog(
            AuditLogEntity(0, actorEmail, actorRole, action, target, details)
        )
    }

    private fun tierForPoints(points: Int): String = when {
        points >= 2000 -> "PRIVILEGE"
        points >= 800 -> "GOLD"
        points >= 400 -> "SILVER"
        else -> "BRONZE"
    }
}
