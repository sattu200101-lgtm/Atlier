package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = "CUSTOMER", // CUSTOMER, SUPER_ADMIN, PRODUCT_MANAGER, ORDER_MANAGER, INVENTORY_MANAGER, SUPPORT_AGENT
    val loyaltyPoints: Int = 250,
    val loyaltyTier: String = "BRONZE", // BRONZE, SILVER, GOLD, PRIVILEGE
    val referralCode: String,
    val isRestricted: Boolean = false,
    val emailVerified: Boolean = true,
    val newsletterSubscribed: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "addresses",
    indices = [Index(value = ["userId"])]
)
data class AddressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val label: String, // Home, Office, Other
    val fullName: String,
    val phone: String,
    val houseNumber: String,
    val street: String,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val slug: String,
    val description: String,
    val imageKey: String,
    val parentCategoryId: Long? = null,
    val sortOrder: Int = 0,
    val isFeatured: Boolean = true
)

@Entity(
    tableName = "products",
    indices = [Index(value = ["categoryId"]), Index(value = ["sku"], unique = true)]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val brand: String,
    val sku: String,
    val categoryId: Long,
    val subcategoryName: String,
    val description: String,
    val featuresText: String,
    val dimensions: String,
    val materials: String,
    val warrantyInfo: String,
    val returnPolicy: String,
    val priceCents: Long,
    val originalPriceCents: Long,
    val ratingAvg: Float = 4.8f,
    val reviewCount: Int = 0,
    val salesCount: Int = 0,
    val conditionLabel: String = "New", // New, Refurbished, Limited Edition
    val isTrending: Boolean = false,
    val isBestSeller: Boolean = false,
    val isNewArrival: Boolean = false,
    val isFeatured: Boolean = false,
    val isFlashDeal: Boolean = false,
    val isVisible: Boolean = true,
    val deliveryDaysStandard: Int = 4,
    val deliveryDaysExpress: Int = 1,
    val imageKeysCsv: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "product_variants",
    indices = [Index(value = ["productId"])]
)
data class ProductVariantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val sku: String,
    val colorName: String,
    val colorHex: Long,
    val sizeLabel: String,
    val priceDeltaCents: Long = 0,
    val stockQuantity: Int,
    val lowStockThreshold: Int = 5
)

@Entity(
    tableName = "cart_items",
    indices = [Index(value = ["ownerKey"]), Index(value = ["productId", "variantId"])]
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerKey: String,
    val productId: Long,
    val variantId: Long,
    val quantity: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wishlist_items",
    indices = [Index(value = ["ownerKey"]), Index(value = ["productId"])]
)
data class WishlistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerKey: String,
    val productId: Long,
    val addedPriceCents: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "coupons")
data class CouponEntity(
    @PrimaryKey val code: String,
    val description: String,
    val discountType: String, // PERCENTAGE, FIXED_CENTS, FREE_SHIPPING
    val discountValue: Long,
    val minOrderCents: Long = 0,
    val categoryIdFilter: Long? = null,
    val firstOrderOnly: Boolean = false,
    val usageLimit: Int = 100,
    val usedCount: Int = 0,
    val expiresAtEpochMs: Long,
    val isActive: Boolean = true
)

@Entity(
    tableName = "orders",
    indices = [Index(value = ["userId"])]
)
data class OrderEntity(
    @PrimaryKey val id: String,
    val userId: Long,
    val customerName: String,
    val customerEmail: String,
    val customerPhone: String,
    val shippingAddressSummary: String,
    val shippingMethod: String, // STANDARD, EXPRESS
    val shippingCents: Long,
    val subtotalCents: Long,
    val discountCents: Long,
    val taxCents: Long,
    val totalCents: Long,
    val couponCode: String? = null,
    val paymentMethod: String, // CARD, UPI, NET_BANKING, WALLET, COD
    val paymentTokenRef: String,
    val paymentStatus: String, // PAID, PENDING_COD, REFUNDED, PARTIAL_REFUND
    val orderStatus: String, // PENDING, CONFIRMED, PROCESSING, PACKED, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED, RETURN_REQUESTED, RETURNED, REFUNDED
    val trackingNumber: String,
    val courierName: String,
    val estimatedDeliveryLabel: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "order_items",
    indices = [Index(value = ["orderId"])]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: String,
    val productId: Long,
    val variantId: Long,
    val productTitle: String,
    val brand: String,
    val variantSummary: String,
    val sku: String,
    val imageKey: String,
    val unitPriceCents: Long,
    val quantity: Int
)

@Entity(
    tableName = "reviews",
    indices = [Index(value = ["productId"]), Index(value = ["userId"])]
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val userId: Long,
    val authorName: String,
    val rating: Int,
    val title: String,
    val comment: String,
    val isVerifiedPurchase: Boolean = false,
    val photoUri: String? = null,
    val helpfulCount: Int = 0,
    val isReported: Boolean = false,
    val isApproved: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "return_requests",
    indices = [Index(value = ["orderId"]), Index(value = ["userId"])]
)
data class ReturnRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: String,
    val orderItemId: Long,
    val userId: Long,
    val productTitle: String,
    val reason: String,
    val resolutionType: String, // REFUND, EXCHANGE
    val status: String = "REQUESTED", // REQUESTED, APPROVED, REJECTED, REFUND_PROCESSED
    val refundAmountCents: Long,
    val photoUri: String? = null,
    val adminNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "support_tickets",
    indices = [Index(value = ["userId"])]
)
data class SupportTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val customerEmail: String,
    val orderId: String? = null,
    val subject: String,
    val category: String,
    val message: String,
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED
    val adminReply: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val body: String,
    val type: String, // ORDER, PROMO, STOCK, SYSTEM
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inventory_movements")
data class InventoryMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val variantId: Long,
    val productTitle: String,
    val variantLabel: String,
    val delta: Int,
    val newQuantity: Int,
    val reason: String,
    val actorEmail: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "blog_posts")
data class BlogPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val author: String,
    val readMinutes: Int,
    val excerpt: String,
    val body: String,
    val imageKey: String,
    val publishedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorEmail: String,
    val actorRole: String,
    val action: String,
    val target: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loyalty_transactions",
    indices = [Index(value = ["userId"])]
)
data class LoyaltyTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val pointsDelta: Int,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)
