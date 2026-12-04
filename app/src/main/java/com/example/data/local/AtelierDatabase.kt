package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.*
import com.example.data.local.entity.*
import com.example.util.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        UserEntity::class,
        AddressEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        ProductVariantEntity::class,
        CartItemEntity::class,
        WishlistItemEntity::class,
        CouponEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        ReviewEntity::class,
        ReturnRequestEntity::class,
        SupportTicketEntity::class,
        NotificationEntity::class,
        InventoryMovementEntity::class,
        BlogPostEntity::class,
        AuditLogEntity::class,
        LoyaltyTransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AtelierDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun addressDao(): AddressDao
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun variantDao(): VariantDao
    abstract fun cartDao(): CartDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun couponDao(): CouponDao
    abstract fun orderDao(): OrderDao
    abstract fun reviewDao(): ReviewDao
    abstract fun returnDao(): ReturnDao
    abstract fun supportDao(): SupportDao
    abstract fun notificationDao(): NotificationDao
    abstract fun inventoryMovementDao(): InventoryMovementDao
    abstract fun blogDao(): BlogDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun loyaltyDao(): LoyaltyDao

    companion object {
        @Volatile
        private var INSTANCE: AtelierDatabase? = null

        fun getInstance(context: Context): AtelierDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AtelierDatabase::class.java,
                    "atelier_commerce.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object SeedDataInitializer {
    suspend fun ensureSeeded(db: AtelierDatabase) = withContext(Dispatchers.IO) {
        if (db.categoryDao().countCategories() > 0 && db.productDao().countProducts() > 0) {
            return@withContext
        }

        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        // 1. Seed Users (Customer + Super Admin + Order Manager)
        val customerSalt = SecurityUtils.generateSalt()
        val adminSalt = SecurityUtils.generateSalt()
        val customerId = db.userDao().insertUser(
            UserEntity(
                id = 1L,
                fullName = "Elena Vance",
                email = "elena@atelier.store",
                phone = "+1 (415) 890-3321",
                passwordHash = SecurityUtils.hashPassword("ShopAtelier2026!", customerSalt),
                passwordSalt = customerSalt,
                role = "CUSTOMER",
                loyaltyPoints = 840,
                loyaltyTier = "GOLD",
                referralCode = "ELENA-VIP",
                createdAt = now - 45 * dayMs
            )
        )
        db.userDao().insertUser(
            UserEntity(
                id = 2L,
                fullName = "Marcus Sterling",
                email = "admin@atelier.store",
                phone = "+1 (415) 890-1000",
                passwordHash = SecurityUtils.hashPassword("AdminAtelier2026!", adminSalt),
                passwordSalt = adminSalt,
                role = "SUPER_ADMIN",
                loyaltyPoints = 2500,
                loyaltyTier = "PRIVILEGE",
                referralCode = "ATELIER-HQ",
                createdAt = now - 90 * dayMs
            )
        )

        db.addressDao().insertAddress(
            AddressEntity(
                userId = customerId,
                label = "Home",
                fullName = "Elena Vance",
                phone = "+1 (415) 890-3321",
                houseNumber = "420",
                street = "Jackson Street, Suite 4B",
                city = "San Francisco",
                state = "CA",
                postalCode = "94111",
                country = "United States",
                isDefault = true
            )
        )
        db.addressDao().insertAddress(
            AddressEntity(
                userId = customerId,
                label = "Office",
                fullName = "Elena Vance",
                phone = "+1 (415) 890-3321",
                houseNumber = "100",
                street = "Montgomery Street, Fl 18",
                city = "San Francisco",
                state = "CA",
                postalCode = "94104",
                country = "United States",
                isDefault = false
            )
        )

        // 2. Seed Categories & Subcategories
        val categories = listOf(
            CategoryEntity(1, "Electronics", "electronics", "Architectural audio, tactile keyboards, and precision wearables.", "cat_electronics", null, 1, true),
            CategoryEntity(2, "Fashion", "fashion", "Italian leather goods, merino knitwear, and cashmere tailoring.", "cat_fashion", null, 2, true),
            CategoryEntity(3, "Footwear", "footwear", "Hand-lasted minimalist calfskin sneakers and boots.", "prod_sneakers", null, 3, true),
            CategoryEntity(4, "Home & Kitchen", "home-kitchen", "Smoked borosilicate pour-over vessels and sculptural ceramics.", "cat_home", null, 4, true),
            CategoryEntity(5, "Furniture & Lighting", "furniture", "Brushed brass architectural lamps and oak studio objects.", "prod_lamp", null, 5, true),
            CategoryEntity(6, "Accessories", "accessories", "Titanium chronographs, fine scarves, and daily carry.", "prod_chronograph", null, 6, true),
            CategoryEntity(7, "Audio Gear", "audio", "Studio-grade wireless ANC headphones.", "prod_headphones", 1L, 7, false),
            CategoryEntity(8, "Knitwear", "knitwear", "Extra-fine Australian merino wool layers.", "prod_sweater", 2L, 8, false)
        )
        db.categoryDao().insertCategories(categories)

        // 3. Seed Products
        val products = listOf(
            ProductEntity(
                id = 1L,
                title = "BeoSound Studio ANC Headphones",
                brand = "Nordic Acoustics",
                sku = "ATL-AUD-001",
                categoryId = 1L,
                subcategoryName = "Audio Gear",
                description = "Precision-milled anodized aluminum over-ear headphones featuring adaptive hybrid active noise cancellation, 45-hour battery endurance, and supple lambskin ear cushions.",
                featuresText = "• 40mm custom neodymium drivers\n• Hybrid ANC (-42 dB isolation)\n• Multipoint Bluetooth 5.4 & lossless USB-C DAC\n• 45-hour playback + 10-min rapid charge",
                dimensions = "19.5 x 17.0 x 8.2 cm • 295g",
                materials = "Bead-blasted aluminum, lambskin leather, memory foam",
                warrantyInfo = "2-Year International Atelier Care Warranty",
                returnPolicy = "30-day complimentary returns & exchanges",
                priceCents = 34900,
                originalPriceCents = 42900,
                ratingAvg = 4.9f,
                reviewCount = 3,
                salesCount = 412,
                conditionLabel = "New",
                isTrending = true,
                isBestSeller = true,
                isNewArrival = false,
                isFeatured = true,
                isFlashDeal = true,
                deliveryDaysStandard = 3,
                deliveryDaysExpress = 1,
                imageKeysCsv = "prod_headphones,cat_electronics,hero_editorial",
                createdAt = now - 14 * dayMs
            ),
            ProductEntity(
                id = 2L,
                title = "Monolith 65% Anodized Keyboard",
                brand = "Kanso Lab",
                sku = "ATL-TEC-002",
                categoryId = 1L,
                subcategoryName = "Desk Tech",
                description = "CNC-machined solid aluminum 65% mechanical keyboard with gasket-mounted acoustic dampening, hot-swappable tactile switches, and tri-mode wireless.",
                featuresText = "• Full CNC 6063 aluminum chassis\n• Gasket mount with Poron acoustic foam\n• PBT dye-sub keycaps & south-facing RGB\n• QMK / VIA programmable layers",
                dimensions = "31.8 x 11.4 x 3.1 cm • 1,420g",
                materials = "6063 anodized aluminum, brass weight plate, PBT",
                warrantyInfo = "2-Year Hardware Replacement Warranty",
                returnPolicy = "30-day complimentary returns",
                priceCents = 21900,
                originalPriceCents = 25900,
                ratingAvg = 4.8f,
                reviewCount = 2,
                salesCount = 289,
                conditionLabel = "New",
                isTrending = true,
                isBestSeller = false,
                isNewArrival = true,
                isFeatured = true,
                isFlashDeal = false,
                deliveryDaysStandard = 4,
                deliveryDaysExpress = 1,
                imageKeysCsv = "prod_keyboard,cat_electronics",
                createdAt = now - 4 * dayMs
            ),
            ProductEntity(
                id = 3L,
                title = "Apex Titanium Edition Smartwatch",
                brand = "Chronos Tech",
                sku = "ATL-WRB-003",
                categoryId = 1L,
                subcategoryName = "Wearables",
                description = "Grade-5 brushed titanium wearable engineered with sapphire crystal glass, dual-frequency GPS, ECG heart analytics, and woven alpine nylon strap.",
                featuresText = "• Grade-5 aerospace titanium case\n• 2,000-nit LTPO OLED sapphire display\n• 72-hour expedition battery mode\n• 100m water resistance (EN13319)",
                dimensions = "47 x 41 x 11.2 mm • 54g",
                materials = "Grade-5 Titanium, Sapphire Crystal, Fluoroelastomer",
                warrantyInfo = "2-Year Atelier Precision Warranty",
                returnPolicy = "30-day complimentary returns",
                priceCents = 59900,
                originalPriceCents = 64900,
                ratingAvg = 4.9f,
                reviewCount = 2,
                salesCount = 356,
                conditionLabel = "New",
                isTrending = false,
                isBestSeller = true,
                isNewArrival = true,
                isFeatured = true,
                isFlashDeal = false,
                deliveryDaysStandard = 3,
                deliveryDaysExpress = 1,
                imageKeysCsv = "prod_smartwatch,cat_electronics",
                createdAt = now - 3 * dayMs
            ),
            ProductEntity(
                id = 4L,
                title = "Firenze Full-Grain Saddle Crossbody",
                brand = "Casa Bellini",
                sku = "ATL-FSH-004",
                categoryId = 2L,
                subcategoryName = "Leather Goods",
                description = "Hand-stitched in Florence from vegetable-tanned Tuscan pebbled calfskin with solid brushed brass hardware and suede-lined compartments.",
                featuresText = "• Full-grain Tuscan vegetable-tanned leather\n• Custom solid brass buckle closure\n• Adjustable detachable shoulder strap\n• Dedicated phone & card slip pockets",
                dimensions = "24 x 18 x 7.5 cm • 510g",
                materials = "100% Italian calfskin, cotton twill & suede lining",
                warrantyInfo = "Lifetime Stitching & Hardware Care",
                returnPolicy = "30-day unworn return with dust bag",
                priceCents = 38500,
                originalPriceCents = 45000,
                ratingAvg = 5.0f,
                reviewCount = 2,
                salesCount = 264,
                conditionLabel = "New",
                isTrending = true,
                isBestSeller = true,
                isNewArrival = false,
                isFeatured = true,
                isFlashDeal = true,
                deliveryDaysStandard = 4,
                deliveryDaysExpress = 2,
                imageKeysCsv = "prod_leather_bag,cat_fashion",
                createdAt = now - 20 * dayMs
            ),
            ProductEntity(
                id = 5L,
                title = "Capri Minimalist Calfskin Sneakers",
                brand = "Atelier Milano",
                sku = "ATL-FTW-005",
                categoryId = 3L,
                subcategoryName = "Low-Top Sneakers",
                description = "Clean architectural low-top silhouette crafted with supple Nappa leather uppers, breathable calfskin lining, and stitched Margom natural rubber cupsoles.",
                featuresText = "• Full Nappa calfskin upper & lining\n• Sidewall-stitched Margom Italian sole\n• Waxed organic cotton laces\n• Remolded cushioned footbed",
                dimensions = "EU 38 – EU 45 • 380g per shoe",
                materials = "Italian Nappa leather, Margom rubber",
                warrantyInfo = "1-Year Craftsmanship Guarantee",
                returnPolicy = "30-day free size exchange",
                priceCents = 24500,
                originalPriceCents = 29000,
                ratingAvg = 4.8f,
                reviewCount = 2,
                salesCount = 498,
                conditionLabel = "New",
                isTrending = true,
                isBestSeller = true,
                isNewArrival = false,
                isFeatured = true,
                isFlashDeal = false,
                deliveryDaysStandard = 3,
                deliveryDaysExpress = 1,
                imageKeysCsv = "prod_sneakers,cat_fashion",
                createdAt = now - 18 * dayMs
            ),
            ProductEntity(
                id = 6L,
                title = "Highland Extra-Fine Merino Crewneck",
                brand = "Loom & Vale",
                sku = "ATL-FSH-006",
                categoryId = 2L,
                subcategoryName = "Knitwear",
                description = "Knitted in 7-gauge moss stitch from 100% ethically sourced 17.5-micron Australian merino wool for breathable four-season warmth.",
                featuresText = "• 100% RWS-certified extra-fine merino\n• Fully fashioned saddle shoulder construction\n• Ribbed collar, cuffs, and hem\n• Naturally odor-resistant & thermoregulating",
                dimensions = "Relaxed tailored fit (XS–XL)",
                materials = "100% 17.5-micron Virgin Merino Wool",
                warrantyInfo = "1-Year Pilling & Seam Repair",
                returnPolicy = "30-day return with tags attached",
                priceCents = 17500,
                originalPriceCents = 21000,
                ratingAvg = 4.7f,
                reviewCount = 1,
                salesCount = 195,
                conditionLabel = "New",
                isTrending = false,
                isBestSeller = false,
                isNewArrival = true,
                isFeatured = false,
                isFlashDeal = false,
                deliveryDaysStandard = 4,
                deliveryDaysExpress = 2,
                imageKeysCsv = "prod_sweater,cat_fashion",
                createdAt = now - 2 * dayMs
            ),
            ProductEntity(
                id = 7L,
                title = "Kyoto Matte Stoneware Vessel",
                brand = "Studio Sora",
                sku = "ATL-HOM-007",
                categoryId = 4L,
                subcategoryName = "Ceramics",
                description = "Wheel-thrown by ceramic artisans using raw stoneware clay finished in a velvety matte limestone glaze. Waterproof interior for fresh or dried botanicals.",
                featuresText = "• Hand-thrown small-batch stoneware\n• Satin matte exterior, sealed waterproof interior\n• Felt-padded base protects timber surfaces",
                dimensions = "22 cm height x 16 cm diameter • 1.1 kg",
                materials = "High-fired Japanese stoneware clay",
                warrantyInfo = "Breakage-Free Transit Guarantee",
                returnPolicy = "30-day complimentary returns",
                priceCents = 9400,
                originalPriceCents = 11500,
                ratingAvg = 4.9f,
                reviewCount = 1,
                salesCount = 172,
                conditionLabel = "New",
                isTrending = false,
                isBestSeller = false,
                isNewArrival = true,
                isFeatured = true,
                isFlashDeal = false,
                deliveryDaysStandard = 5,
                deliveryDaysExpress = 2,
                imageKeysCsv = "prod_vase,cat_home",
                createdAt = now - 5 * dayMs
            ),
            ProductEntity(
                id = 8L,
                title = "Echo Smoked Glass Pour-Over Carafe",
                brand = "Echo Roastery",
                sku = "ATL-HOM-008",
                categoryId = 4L,
                subcategoryName = "Coffee Ritual",
                description = "Double-walled smoked borosilicate glass coffee server paired with a laser-etched stainless steel micro-mesh dripper for clean, oil-rich extraction.",
                featuresText = "• 600ml heat-resistant borosilicate glass\n• Reusable dual-layer stainless steel filter\n• Drip-free precision spout\n• Dishwasher safe",
                dimensions = "18.5 x 13.0 cm • 600ml capacity",
                materials = "Smoked borosilicate glass, 304 stainless steel",
                warrantyInfo = "1-Year Thermal Glass Guarantee",
                returnPolicy = "30-day complimentary returns",
                priceCents = 7800,
                originalPriceCents = 9800,
                ratingAvg = 4.8f,
                reviewCount = 1,
                salesCount = 318,
                conditionLabel = "New",
                isTrending = true,
                isBestSeller = true,
                isNewArrival = false,
                isFeatured = true,
                isFlashDeal = true,
                deliveryDaysStandard = 3,
                deliveryDaysExpress = 1,
                imageKeysCsv = "prod_carafe,cat_home",
                createdAt = now - 11 * dayMs
            ),
            ProductEntity(
                id = 9L,
                title = "Helios Brushed Brass Atelier Lamp",
                brand = "Lumen Haus",
                sku = "ATL-FRN-009",
                categoryId = 5L,
                subcategoryName = "Lighting",
                description = "Articulated architectural task lamp machined from solid unlacquered brass with a 2700K warm-dimming LED bulb and braided linen power cord.",
                featuresText = "• Solid brushed brass counterweight arm\n• 360° swivel articulated lamp head\n• Warm 2700K CRI 95+ LED included\n• Weighted felt-lined base",
                dimensions = "46 cm height x 16 cm base • 2.4 kg",
                materials = "Solid brushed brass, braided Belgian linen cord",
                warrantyInfo = "3-Year Lighting Electronics Warranty",
                returnPolicy = "30-day complimentary returns",
                priceCents = 28500,
                originalPriceCents = 34000,
                ratingAvg = 4.9f,
                reviewCount = 1,
                salesCount = 144,
                conditionLabel = "Limited Edition",
                isTrending = false,
                isBestSeller = false,
                isNewArrival = true,
                isFeatured = true,
                isFlashDeal = false,
                deliveryDaysStandard = 5,
                deliveryDaysExpress = 2,
                imageKeysCsv = "prod_lamp,cat_home",
                createdAt = now - 1 * dayMs
            ),
            ProductEntity(
                id = 10L,
                title = "Geneva Titanium Chronograph 40mm",
                brand = "Vespera Horology",
                sku = "ATL-ACC-010",
                categoryId = 6L,
                subcategoryName = "Timepieces",
                description = "Ultra-lightweight brushed titanium chronograph powered by a Swiss Sellita automatic movement with textured slate sunburst dial and integrated bracelet.",
                featuresText = "• Swiss automatic column-wheel movement (56h reserve)\n• Anti-reflective domed sapphire crystal\n• Brushed titanium integrated bracelet\n• 10 ATM / 100m water resistance",
                dimensions = "40 mm case x 11.4 mm thickness",
                materials = "Grade-2 Titanium, Sapphire Glass",
                warrantyInfo = "5-Year Horology Movement Warranty",
                returnPolicy = "14-day unworn insured return",
                priceCents = 89000,
                originalPriceCents = 98000,
                ratingAvg = 5.0f,
                reviewCount = 1,
                salesCount = 87,
                conditionLabel = "Limited Edition",
                isTrending = true,
                isBestSeller = false,
                isNewArrival = true,
                isFeatured = true,
                isFlashDeal = false,
                deliveryDaysStandard = 2,
                deliveryDaysExpress = 1,
                imageKeysCsv = "prod_chronograph,hero_editorial",
                createdAt = now - 6 * dayMs
            ),
            ProductEntity(
                id = 11L,
                title = "Como Pure Cashmere Fringed Scarf",
                brand = "Loom & Vale",
                sku = "ATL-ACC-011",
                categoryId = 6L,
                subcategoryName = "Scarves",
                description = "Loom-woven in Como from Grade-A Inner Mongolian camel cashmere, finished with teasel-brushed softness and hand-twisted fringe.",
                featuresText = "• 100% Grade-A 2-ply pure cashmere\n• Generous 200 x 70 cm wrap dimensions\n• Signature hand-twisted tassels",
                dimensions = "200 x 70 cm • 260g",
                materials = "100% Cashmere",
                warrantyInfo = "1-Year Craftsmanship Guarantee",
                returnPolicy = "30-day return with tags",
                priceCents = 19500,
                originalPriceCents = 24000,
                ratingAvg = 4.8f,
                reviewCount = 1,
                salesCount = 229,
                conditionLabel = "New",
                isTrending = false,
                isBestSeller = true,
                isNewArrival = false,
                isFeatured = false,
                isFlashDeal = true,
                deliveryDaysStandard = 3,
                deliveryDaysExpress = 1,
                imageKeysCsv = "prod_scarf,hero_editorial",
                createdAt = now - 9 * dayMs
            )
        )
        db.productDao().insertProducts(products)

        // 4. Seed Variants with realistic stock levels (including low stock for admin alerts!)
        val variants = listOf(
            ProductVariantEntity(1, 1, "ATL-AUD-001-BLK", "Obsidian Black", 0xFF1A1C22, "One Size", 0, 18, 5),
            ProductVariantEntity(2, 1, "ATL-AUD-001-SND", "Warm Sand", 0xFFC8B8A2, "One Size", 0, 4, 5),
            ProductVariantEntity(3, 2, "ATL-TEC-002-GRY", "Space Gray", 0xFF454852, "Tactile Brown", 0, 14, 5),
            ProductVariantEntity(4, 2, "ATL-TEC-002-SLV", "Raw Silver", 0xFFC5C7CC, "Linear Red", 1000, 3, 5),
            ProductVariantEntity(5, 3, "ATL-WRB-003-TIT", "Natural Titanium", 0xFF8B8E94, "47mm", 0, 9, 4),
            ProductVariantEntity(6, 3, "ATL-WRB-003-OBS", "DLC Obsidian", 0xFF1E2024, "47mm", 3000, 2, 4),
            ProductVariantEntity(7, 4, "ATL-FSH-004-COG", "Cognac Tan", 0xFF9C5427, "Standard", 0, 12, 4),
            ProductVariantEntity(8, 4, "ATL-FSH-004-ESP", "Espresso", 0xFF3E2723, "Standard", 0, 6, 4),
            ProductVariantEntity(9, 5, "ATL-FTW-005-WHT-41", "Chalk White", 0xFFF5F5F0, "EU 41", 0, 15, 5),
            ProductVariantEntity(10, 5, "ATL-FTW-005-WHT-42", "Chalk White", 0xFFF5F5F0, "EU 42", 0, 11, 5),
            ProductVariantEntity(11, 5, "ATL-FTW-005-WHT-43", "Chalk White", 0xFFF5F5F0, "EU 43", 0, 4, 5),
            ProductVariantEntity(12, 6, "ATL-FSH-006-OLV-M", "Dark Olive", 0xFF464D34, "M", 0, 20, 5),
            ProductVariantEntity(13, 6, "ATL-FSH-006-OLV-L", "Dark Olive", 0xFF464D34, "L", 0, 7, 5),
            ProductVariantEntity(14, 6, "ATL-FSH-006-CHR-M", "Charcoal", 0xFF2B2D33, "M", 0, 0, 5), // Out of stock variant!
            ProductVariantEntity(15, 7, "ATL-HOM-007-LIM", "Matte Limestone", 0xFFEAE7E0, "22 cm", 0, 22, 5),
            ProductVariantEntity(16, 8, "ATL-HOM-008-SMK", "Smoked Glass", 0xFF4A4D52, "600 ml", 0, 26, 5),
            ProductVariantEntity(17, 9, "ATL-FRN-009-BRS", "Brushed Brass", 0xFFC5A059, "Desk Height", 0, 3, 5),
            ProductVariantEntity(18, 10, "ATL-ACC-010-SLT", "Slate Dial", 0xFF70747C, "40 mm", 0, 4, 3),
            ProductVariantEntity(19, 11, "ATL-ACC-011-CML", "Warm Camel", 0xFFC49562, "200x70 cm", 0, 16, 5),
            ProductVariantEntity(20, 11, "ATL-ACC-011-IVR", "Ivory", 0xFFF2EFE9, "200x70 cm", 0, 8, 5)
        )
        db.variantDao().insertVariants(variants)

        // 5. Seed Coupons
        val coupons = listOf(
            CouponEntity("ATELIER15", "15% off orders over $100", "PERCENTAGE", 15, 10000, null, false, 500, 42, now + 60 * dayMs, true),
            CouponEntity("WELCOME25", "$25 off your first order ($150+)", "FIXED_CENTS", 2500, 15000, null, true, 1000, 128, now + 90 * dayMs, true),
            CouponEntity("FREESHIP", "Complimentary express shipping", "FREE_SHIPPING", 0, 5000, null, false, 1000, 89, now + 30 * dayMs, true),
            CouponEntity("VIP100", "$100 off Orders $500+", "FIXED_CENTS", 10000, 50000, null, false, 100, 11, now + 45 * dayMs, true)
        )
        db.couponDao().insertCoupons(coupons)

        // 6. Seed Reviews
        val reviews = listOf(
            ReviewEntity(1, 1L, 1L, "Elena Vance", 5, "Acoustic clarity & zero fatigue", "I wear these 6 hours daily in open offices. The lambskin earpads and hybrid ANC are remarkable.", true, null, 24, false, true, now - 8 * dayMs),
            ReviewEntity(2, 1L, 99L, "Julian Mercer", 5, "Build quality feels sculpted", "Anodized aluminum hinges feel miles ahead of plastic competitors. Multipoint works seamlessly.", true, null, 15, false, true, now - 12 * dayMs),
            ReviewEntity(3, 1L, 98L, "Sora Takahashi", 4, "Rich soundstage", "Warm neutral tuning straight out of the box. Slightly snug clamp the first day, perfect after.", true, null, 7, false, true, now - 15 * dayMs),
            ReviewEntity(4, 2L, 97L, "Devon Park", 5, "Best prebuilt gasket feel", "Heavy aluminum block, deep thocky acoustics, and instant VIA remapping.", true, null, 19, false, true, now - 3 * dayMs),
            ReviewEntity(5, 4L, 1L, "Elena Vance", 5, "Supple Tuscan leather", "The cognac patina deepens beautifully every week. Brass clasp feels heirloom quality.", true, null, 31, false, true, now - 16 * dayMs),
            ReviewEntity(6, 5L, 96L, "Camille Laurent", 5, "Effortless everyday sneaker", "Minimalist profile pairs with tailored trousers and denim equally well.", true, null, 14, false, true, now - 10 * dayMs),
            ReviewEntity(7, 8L, 95L, "Noah Lindqvist", 5, "Cleanest pour-over coffee", "Stainless filter keeps the aromatic oils without paper taste.", true, null, 11, false, true, now - 7 * dayMs)
        )
        db.reviewDao().insertReviews(reviews)

        // 7. Seed Sample Orders for Customer Dashboard & Admin Analytics
        val order1Id = "ATL-2026-1041"
        db.orderDao().insertOrder(
            OrderEntity(
                id = order1Id,
                userId = customerId,
                customerName = "Elena Vance",
                customerEmail = "elena@atelier.store",
                customerPhone = "+1 (415) 890-3321",
                shippingAddressSummary = "420 Jackson Street, Suite 4B, San Francisco, CA 94111, United States",
                shippingMethod = "EXPRESS",
                shippingCents = 0L,
                subtotalCents = 73400L,
                discountCents = 11010L,
                taxCents = 4991L,
                totalCents = 67381L,
                couponCode = "ATELIER15",
                paymentMethod = "CARD",
                paymentTokenRef = "tok_stripe_9F44B21C8A12",
                paymentStatus = "PAID",
                orderStatus = "SHIPPED",
                trackingNumber = "1Z999AA1019283746",
                courierName = "DHL Express",
                estimatedDeliveryLabel = "Arriving Tomorrow by 6:00 PM",
                createdAt = now - 2 * dayMs,
                updatedAt = now - dayMs / 2
            )
        )
        db.orderDao().insertOrderItems(
            listOf(
                OrderItemEntity(0, order1Id, 1L, 1L, "BeoSound Studio ANC Headphones", "Nordic Acoustics", "Obsidian Black • One Size", "ATL-AUD-001-BLK", "prod_headphones", 34900L, 1),
                OrderItemEntity(0, order1Id, 4L, 7L, "Firenze Full-Grain Saddle Crossbody", "Casa Bellini", "Cognac Tan • Standard", "ATL-FSH-004-COG", "prod_leather_bag", 38500L, 1)
            )
        )

        val order2Id = "ATL-2026-1018"
        db.orderDao().insertOrder(
            OrderEntity(
                id = order2Id,
                userId = customerId,
                customerName = "Elena Vance",
                customerEmail = "elena@atelier.store",
                customerPhone = "+1 (415) 890-3321",
                shippingAddressSummary = "420 Jackson Street, Suite 4B, San Francisco, CA 94111, United States",
                shippingMethod = "STANDARD",
                shippingCents = 0L,
                subtotalCents = 24500L,
                discountCents = 0L,
                taxCents = 1960L,
                totalCents = 26460L,
                couponCode = null,
                paymentMethod = "CARD",
                paymentTokenRef = "tok_stripe_7B10E32D4C08",
                paymentStatus = "PAID",
                orderStatus = "DELIVERED",
                trackingNumber = "1Z999AA1018812201",
                courierName = "FedEx Ground",
                estimatedDeliveryLabel = "Delivered",
                createdAt = now - 16 * dayMs,
                updatedAt = now - 12 * dayMs
            )
        )
        db.orderDao().insertOrderItems(
            listOf(
                OrderItemEntity(0, order2Id, 5L, 9L, "Capri Minimalist Calfskin Sneakers", "Atelier Milano", "Chalk White • EU 41", "ATL-FTW-005-WHT-41", "prod_sneakers", 24500L, 1)
            )
        )

        // 8. Seed Wishlist, Notifications, Blog Posts, Loyalty History, Inventory Logs, Audit Logs
        db.wishlistDao().insertWishlistItem(
            WishlistItemEntity(ownerKey = "user_$customerId", productId = 10L, addedPriceCents = 94000L, addedAt = now - 3 * dayMs)
        )
        db.wishlistDao().insertWishlistItem(
            WishlistItemEntity(ownerKey = "user_$customerId", productId = 9L, addedPriceCents = 28500L, addedAt = now - 1 * dayMs)
        )

        db.notificationDao().insertNotification(
            NotificationEntity(0, customerId, "Order ATL-2026-1041 Shipped", "DHL Express picked up your parcel. Tracking: 1Z999AA1019283746.", "ORDER", false, now - dayMs / 2)
        )
        db.notificationDao().insertNotification(
            NotificationEntity(0, customerId, "Wishlist Price Drop!", "Geneva Titanium Chronograph 40mm dropped from $940 to $890.", "PROMO", false, now - dayMs)
        )

        db.loyaltyDao().insertTransaction(
            LoyaltyTransactionEntity(0, customerId, 674, "Earned on Order ATL-2026-1041", now - 2 * dayMs)
        )
        db.loyaltyDao().insertTransaction(
            LoyaltyTransactionEntity(0, customerId, 166, "Welcome & Gold Tier Bonus", now - 16 * dayMs)
        )

        db.blogDao().insertPosts(
            listOf(
                BlogPostEntity(
                    title = "The Architecture of Quiet: Inside Anodized Acoustic Chambers",
                    category = "Design & Engineering",
                    author = "Soren Lindqvist",
                    readMinutes = 4,
                    excerpt = "How milled aluminum cavities eliminate resonance while preserving airy vocal warmth.",
                    body = "Great headphones disappear the moment music starts. In our winter design study, we examine how rigid CNC-machined housings suppress micro-vibrations at 200Hz–600Hz, letting 40mm neodymium drivers breathe without artificial bass boost. Paired with replaceable lambskin cushions, architectural audio is built to serve decades rather than product cycles.",
                    imageKey = "cat_electronics",
                    publishedAt = now - 5 * dayMs
                ),
                BlogPostEntity(
                    title = "Vegetable-Tanned Patina: Caring for Tuscan Saddle Leather",
                    category = "Craftsmanship",
                    author = "Giulia Bellini",
                    readMinutes = 3,
                    excerpt = "Why untreated full-grain calfskin ages like fine timber—and three simple habits to keep it supple.",
                    body = "Unlike chrome-plated synthetic coatings, vegetable-tanned Tuscan hides absorb sunlight, natural oils, and travel stories. Wipe dust with a dry cotton cloth after travel, condition twice yearly with neutral beeswax balm, and store stuffed with acid-free tissue inside its breathable cotton dust bag.",
                    imageKey = "cat_fashion",
                    publishedAt = now - 9 * dayMs
                ),
                BlogPostEntity(
                    title = "Morning Rituals: Smoked Glass & Metal-Mesh Extraction",
                    category = "Living",
                    author = "Kenji Sato",
                    readMinutes = 5,
                    excerpt = "Balancing aromatic coffee oils and crisp clarity using dual-etched stainless pour-over filters.",
                    body = "Paper filters trap delicate aromatic lipids; traditional metal meshes can allow sediment. Dual-layer photo-etched micro-mesh solves both: 120-micron inner precision paired with a smoked borosilicate carafe that retains thermal stability from bloom to final pour.",
                    imageKey = "cat_home",
                    publishedAt = now - 14 * dayMs
                )
            )
        )

        db.inventoryMovementDao().insertMovement(
            InventoryMovementEntity(0, 1L, 1L, "BeoSound Studio ANC Headphones", "Obsidian Black • One Size", -1, 18, "Order ATL-2026-1041", "system@atelier.store", now - 2 * dayMs)
        )
        db.inventoryMovementDao().insertMovement(
            InventoryMovementEntity(0, 9L, 17L, "Helios Brushed Brass Atelier Lamp", "Brushed Brass • Desk Height", 10, 3, "Initial Batch Allocation", "admin@atelier.store", now - 3 * dayMs)
        )
        db.auditLogDao().insertLog(
            AuditLogEntity(0, "admin@atelier.store", "SUPER_ADMIN", "CATALOG_PUBLISH", "Winter 2026 Collection", "Published 11 curated products and 4 promotional coupons", now - 3 * dayMs)
        )
    }
}
