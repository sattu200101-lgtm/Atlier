package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET loyaltyPoints = loyaltyPoints + :delta, loyaltyTier = :tier WHERE id = :userId")
    suspend fun updateLoyalty(userId: Long, delta: Int, tier: String)

    @Query("UPDATE users SET isRestricted = :restricted WHERE id = :userId")
    suspend fun setRestricted(userId: Long, restricted: Boolean)
}

@Dao
interface AddressDao {
    @Query("SELECT * FROM addresses WHERE userId = :userId ORDER BY isDefault DESC, id DESC")
    fun observeAddressesForUser(userId: Long): Flow<List<AddressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddress(address: AddressEntity): Long

    @Query("UPDATE addresses SET isDefault = 0 WHERE userId = :userId")
    suspend fun clearDefaultForUser(userId: Long)

    @Query("DELETE FROM addresses WHERE id = :addressId AND userId = :userId")
    suspend fun deleteAddress(addressId: Long, userId: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: Long)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE isVisible = 1 ORDER BY createdAt DESC")
    fun observeVisibleProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :productId")
    fun observeProductById(productId: Long): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE id = :productId")
    suspend fun getProductById(productId: Long): ProductEntity?

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>): List<Long>

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProduct(productId: Long)

    @Query("UPDATE products SET salesCount = salesCount + :qty WHERE id = :productId")
    suspend fun incrementSales(productId: Long, qty: Int)

    @Query("UPDATE products SET ratingAvg = :avg, reviewCount = :count WHERE id = :productId")
    suspend fun updateRatingSummary(productId: Long, avg: Float, count: Int)
}

@Dao
interface VariantDao {
    @Query("SELECT * FROM product_variants")
    fun observeAllVariants(): Flow<List<ProductVariantEntity>>

    @Query("SELECT * FROM product_variants WHERE productId = :productId ORDER BY id ASC")
    fun observeVariantsForProduct(productId: Long): Flow<List<ProductVariantEntity>>

    @Query("SELECT * FROM product_variants WHERE id = :variantId")
    suspend fun getVariantById(variantId: Long): ProductVariantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariants(variants: List<ProductVariantEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariant(variant: ProductVariantEntity): Long

    @Update
    suspend fun updateVariant(variant: ProductVariantEntity)

    @Query("UPDATE product_variants SET stockQuantity = stockQuantity - :qty WHERE id = :variantId AND stockQuantity >= :qty")
    suspend fun deductStockIfAvailable(variantId: Long, qty: Int): Int

    @Query("UPDATE product_variants SET stockQuantity = stockQuantity + :delta WHERE id = :variantId")
    suspend fun adjustStock(variantId: Long, delta: Int)
}

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items WHERE ownerKey = :ownerKey ORDER BY addedAt DESC")
    fun observeCart(ownerKey: String): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE ownerKey = :ownerKey")
    suspend fun getCartSync(ownerKey: String): List<CartItemEntity>

    @Query("SELECT * FROM cart_items WHERE ownerKey = :ownerKey AND productId = :productId AND variantId = :variantId LIMIT 1")
    suspend fun findCartItem(ownerKey: String, productId: Long, variantId: Long): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(item: CartItemEntity): Long

    @Update
    suspend fun updateCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE id = :itemId")
    suspend fun deleteCartItem(itemId: Long)

    @Query("DELETE FROM cart_items WHERE ownerKey = :ownerKey")
    suspend fun clearCart(ownerKey: String)
}

@Dao
interface WishlistDao {
    @Query("SELECT * FROM wishlist_items WHERE ownerKey = :ownerKey ORDER BY addedAt DESC")
    fun observeWishlist(ownerKey: String): Flow<List<WishlistItemEntity>>

    @Query("SELECT * FROM wishlist_items WHERE ownerKey = :ownerKey AND productId = :productId LIMIT 1")
    suspend fun findWishlistItem(ownerKey: String, productId: Long): WishlistItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItemEntity)

    @Query("DELETE FROM wishlist_items WHERE ownerKey = :ownerKey AND productId = :productId")
    suspend fun removeWishlistItem(ownerKey: String, productId: Long)
}

@Dao
interface CouponDao {
    @Query("SELECT * FROM coupons ORDER BY isActive DESC, code ASC")
    fun observeAllCoupons(): Flow<List<CouponEntity>>

    @Query("SELECT * FROM coupons WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getCouponByCode(code: String): CouponEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoupons(coupons: List<CouponEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoupon(coupon: CouponEntity)

    @Query("UPDATE coupons SET usedCount = usedCount + 1 WHERE code = :code")
    suspend fun incrementUsage(code: String)

    @Query("DELETE FROM coupons WHERE code = :code")
    suspend fun deleteCoupon(code: String)
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeOrdersForUser(userId: Long): Flow<List<OrderEntity>>

    @Query("SELECT COUNT(*) FROM orders WHERE userId = :userId")
    suspend fun countOrdersForUser(userId: Long): Int

    @Query("SELECT * FROM orders WHERE id = :orderId")
    suspend fun getOrderById(orderId: String): OrderEntity?

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    fun observeItemsForOrder(orderId: String): Flow<List<OrderItemEntity>>

    @Query("SELECT * FROM order_items")
    fun observeAllOrderItems(): Flow<List<OrderItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("UPDATE orders SET orderStatus = :status, updatedAt = :updatedAt WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: String, status: String, updatedAt: Long)

    @Query("UPDATE orders SET paymentStatus = :paymentStatus, orderStatus = :orderStatus, updatedAt = :updatedAt WHERE id = :orderId")
    suspend fun updateOrderAndPaymentStatus(orderId: String, orderStatus: String, paymentStatus: String, updatedAt: Long)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE productId = :productId AND isApproved = 1 ORDER BY createdAt DESC")
    fun observeApprovedReviewsForProduct(productId: Long): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeAllReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeReviewsByUser(userId: Long): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviews(reviews: List<ReviewEntity>)

    @Query("UPDATE reviews SET helpfulCount = helpfulCount + 1 WHERE id = :reviewId")
    suspend fun incrementHelpful(reviewId: Long)

    @Query("UPDATE reviews SET isReported = 1 WHERE id = :reviewId")
    suspend fun reportReview(reviewId: Long)

    @Query("UPDATE reviews SET isApproved = :approved, isReported = 0 WHERE id = :reviewId")
    suspend fun moderateReview(reviewId: Long, approved: Boolean)

    @Query("SELECT * FROM reviews WHERE productId = :productId AND isApproved = 1")
    suspend fun getApprovedReviewsSync(productId: Long): List<ReviewEntity>
}

@Dao
interface ReturnDao {
    @Query("SELECT * FROM return_requests ORDER BY createdAt DESC")
    fun observeAllReturns(): Flow<List<ReturnRequestEntity>>

    @Query("SELECT * FROM return_requests WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeReturnsForUser(userId: Long): Flow<List<ReturnRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturn(ret: ReturnRequestEntity): Long

    @Query("UPDATE return_requests SET status = :status, adminNote = :adminNote WHERE id = :id")
    suspend fun updateReturnStatus(id: Long, status: String, adminNote: String)
}

@Dao
interface SupportDao {
    @Query("SELECT * FROM support_tickets ORDER BY updatedAt DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeTicketsForUser(userId: Long): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicketEntity): Long

    @Query("UPDATE support_tickets SET status = :status, adminReply = :reply, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTicket(id: Long, status: String, reply: String?, updatedAt: Long)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId OR userId = 0 ORDER BY createdAt DESC")
    fun observeNotifications(userId: Long): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId OR userId = 0")
    suspend fun markAllRead(userId: Long)
}

@Dao
interface InventoryMovementDao {
    @Query("SELECT * FROM inventory_movements ORDER BY createdAt DESC LIMIT 100")
    fun observeMovements(): Flow<List<InventoryMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: InventoryMovementEntity)
}

@Dao
interface BlogDao {
    @Query("SELECT * FROM blog_posts ORDER BY publishedAt DESC")
    fun observeBlogPosts(): Flow<List<BlogPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<BlogPostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: BlogPostEntity): Long
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 150")
    fun observeLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLogEntity)
}

@Dao
interface LoyaltyDao {
    @Query("SELECT * FROM loyalty_transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeLoyaltyForUser(userId: Long): Flow<List<LoyaltyTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: LoyaltyTransactionEntity)
}
