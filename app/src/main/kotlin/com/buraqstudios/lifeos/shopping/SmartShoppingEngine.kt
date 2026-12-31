package com.buraqstudios.lifeos.shopping

import com.buraqstudios.lifeos.model.AffiliateTags
import java.net.URLEncoder

enum class ShoppingPlatform(val label: String, val accentHex: Long) {
    AMAZON("Amazon", 0xFFFF9900),
    FLIPKART("Flipkart", 0xFF2874F0),
    MYNTRA("Myntra", 0xFFFF3F6C),
    MEESHO("Meesho", 0xFF9F2089),
    AJIO("Ajio", 0xFF2C4152),
    CROMA("Croma", 0xFF00B5B5)
}

data class PlatformListing(
    val platform: ShoppingPlatform,
    val mrp: Double,
    val salePrice: Double,
    val couponDiscount: Double = 0.0,
    val bankCashback: Double = 0.0,
    val rating: Float = 4.3f,
    val deliveryDays: Int = 2,
    val searchQuery: String,
    val offerNote: String = ""
) {
    val effectivePrice: Double
        get() = (salePrice - couponDiscount - bankCashback).coerceAtLeast(1.0)

    val discountPercent: Int
        get() = if (mrp <= 0.0) 0 else (((mrp - effectivePrice) / mrp) * 100.0).toInt().coerceIn(0, 99)
}

data class SmartProduct(
    val id: String,
    val title: String,
    val category: String,
    val keywords: List<String>,
    val listings: List<PlatformListing>
)

data class RankedListing(
    val listing: PlatformListing,
    val smartScore: Double
)

data class RankedDeal(
    val product: SmartProduct,
    val bestListing: PlatformListing,
    val secondBestListing: PlatformListing?,
    val allRanked: List<RankedListing>,
    val savingsVsNextBest: Double,
    val savingsVsHighest: Double,
    val isCustomSearchFallback: Boolean = false
)

object SmartShoppingEngine {

    val CATEGORIES = listOf("All", "Shoes", "Electronics", "Fashion", "Fitness", "Study", "Home")

    val SAMPLE_CATALOG: List<SmartProduct> = listOf(
        SmartProduct(
            id = "shoe_nike_run",
            title = "Nike Revolution 7 Running Shoes",
            category = "Shoes",
            keywords = listOf("shoe", "shoes", "running", "sneakers", "nike", "footwear", "jogging"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.AMAZON, 4995.0, 2299.0, 200.0, 300.0, 4.5f, 1, "Nike Revolution 7 Running Shoes", "Extra ₹200 coupon + ₹300 SBI Card off"),
                PlatformListing(ShoppingPlatform.FLIPKART, 4995.0, 2699.0, 0.0, 200.0, 4.4f, 2, "Nike Revolution 7 Running Shoes", "₹200 Axis Bank discount"),
                PlatformListing(ShoppingPlatform.MYNTRA, 4995.0, 2899.0, 250.0, 0.0, 4.5f, 3, "Nike Revolution 7 Running Shoes", "MYNTRA250 coupon"),
                PlatformListing(ShoppingPlatform.AJIO, 4995.0, 2999.0, 200.0, 0.0, 4.3f, 3, "Nike Revolution 7 Running Shoes", "FLAT200 off")
            )
        ),
        SmartProduct(
            id = "shoe_campus_casual",
            title = "Campus OXYFIT Walking & Sports Shoes",
            category = "Shoes",
            keywords = listOf("shoe", "shoes", "sports", "walking", "campus", "sneakers", "cheap shoe"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.MEESHO, 1899.0, 649.0, 50.0, 0.0, 4.1f, 4, "Campus OXYFIT Men Walking Shoes", "Meesho Smart Saver"),
                PlatformListing(ShoppingPlatform.AMAZON, 1899.0, 799.0, 50.0, 0.0, 4.3f, 1, "Campus OXYFIT Walking Shoes", "Prime 1-day delivery"),
                PlatformListing(ShoppingPlatform.FLIPKART, 1899.0, 749.0, 0.0, 0.0, 4.2f, 2, "Campus OXYFIT Walking Shoes", "Flipkart Assured"),
                PlatformListing(ShoppingPlatform.MYNTRA, 1899.0, 899.0, 0.0, 0.0, 4.3f, 3, "Campus OXYFIT Walking Shoes", "Standard price")
            )
        ),
        SmartProduct(
            id = "shoe_puma_sneaker",
            title = "Puma Smashic Unisex Classic Sneakers",
            category = "Shoes",
            keywords = listOf("shoe", "shoes", "sneaker", "sneakers", "puma", "casual"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.FLIPKART, 4499.0, 1699.0, 100.0, 150.0, 4.4f, 2, "Puma Smashic Sneakers", "SuperCoin + Bank ₹150 off"),
                PlatformListing(ShoppingPlatform.AMAZON, 4499.0, 1999.0, 0.0, 100.0, 4.4f, 1, "Puma Smashic Sneakers", "₹100 ICICI cashback"),
                PlatformListing(ShoppingPlatform.MYNTRA, 4499.0, 1849.0, 150.0, 0.0, 4.5f, 2, "Puma Smashic Sneakers", "EORS Deal"),
                PlatformListing(ShoppingPlatform.AJIO, 4499.0, 2099.0, 150.0, 0.0, 4.2f, 3, "Puma Smashic Sneakers", "Code TRENDS")
            )
        ),
        SmartProduct(
            id = "elec_sony_anc",
            title = "Sony WH-CH720N Wireless ANC Headphones",
            category = "Electronics",
            keywords = listOf("headphone", "headphones", "earphone", "sony", "anc", "bluetooth", "audio"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.AMAZON, 14990.0, 7990.0, 500.0, 750.0, 4.6f, 1, "Sony WH-CH720N ANC Headphones", "₹500 coupon + ₹750 HDFC instant off"),
                PlatformListing(ShoppingPlatform.FLIPKART, 14990.0, 8490.0, 0.0, 500.0, 4.5f, 2, "Sony WH-CH720N", "₹500 Axis Bank off"),
                PlatformListing(ShoppingPlatform.CROMA, 14990.0, 8990.0, 0.0, 500.0, 4.5f, 2, "Sony WH-CH720N", "Croma ZipCare Deal")
            )
        ),
        SmartProduct(
            id = "elec_boat_watch",
            title = "Noise ColorFit Pro 5 AMOLED Smartwatch",
            category = "Electronics",
            keywords = listOf("watch", "smartwatch", "noise", "amoled", "fitness tracker"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.FLIPKART, 4999.0, 1899.0, 100.0, 150.0, 4.3f, 1, "Noise ColorFit Pro 5 Smartwatch", "Big Saving Days + ₹150 bank off"),
                PlatformListing(ShoppingPlatform.AMAZON, 4999.0, 2199.0, 100.0, 0.0, 4.3f, 1, "Noise ColorFit Pro 5", "₹100 coupon"),
                PlatformListing(ShoppingPlatform.CROMA, 4999.0, 2299.0, 0.0, 0.0, 4.2f, 2, "Noise ColorFit Pro 5", "In-store pickup")
            )
        ),
        SmartProduct(
            id = "fash_cotton_kurta",
            title = "Ethnic Pure Cotton Straight Kurta Set",
            category = "Fashion",
            keywords = listOf("kurta", "shirt", "fashion", "clothes", "ethnic", "dress", "apparel"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.MEESHO, 1999.0, 529.0, 40.0, 0.0, 4.2f, 4, "Men Cotton Straight Kurta", "Lowest direct manufacturer price"),
                PlatformListing(ShoppingPlatform.MYNTRA, 1999.0, 799.0, 100.0, 0.0, 4.5f, 2, "Cotton Straight Kurta", "MYNTRA100 coupon"),
                PlatformListing(ShoppingPlatform.AMAZON, 1999.0, 849.0, 0.0, 0.0, 4.3f, 2, "Cotton Straight Kurta", "Prime delivery"),
                PlatformListing(ShoppingPlatform.FLIPKART, 1999.0, 749.0, 0.0, 0.0, 4.2f, 2, "Cotton Straight Kurta", "Flipkart fashion")
            )
        ),
        SmartProduct(
            id = "fit_whey_protein",
            title = "Optimum Nutrition Gold Standard Whey (1 kg)",
            category = "Fitness",
            keywords = listOf("protein", "whey", "gym", "fitness", "supplement", "workout"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.AMAZON, 3899.0, 2799.0, 150.0, 200.0, 4.6f, 1, "Optimum Nutrition Gold Standard Whey 1kg", "Subscribe & Save + ₹200 card off"),
                PlatformListing(ShoppingPlatform.FLIPKART, 3899.0, 2999.0, 0.0, 150.0, 4.4f, 2, "ON Gold Standard Whey 1kg", "₹150 Axis Bank off")
            )
        ),
        SmartProduct(
            id = "study_desk_lamp",
            title = "Philips Air Rechargeable LED Study Desk Lamp",
            category = "Study",
            keywords = listOf("lamp", "study", "desk", "light", "reading", "book"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.AMAZON, 2195.0, 1099.0, 100.0, 0.0, 4.5f, 1, "Philips LED Rechargeable Study Lamp", "₹100 Lightning Coupon"),
                PlatformListing(ShoppingPlatform.FLIPKART, 2195.0, 1249.0, 0.0, 50.0, 4.4f, 2, "Philips Study Lamp", "₹50 card off"),
                PlatformListing(ShoppingPlatform.MEESHO, 2195.0, 1189.0, 0.0, 0.0, 4.1f, 4, "LED Rechargeable Study Lamp", "Free delivery")
            )
        ),
        SmartProduct(
            id = "home_mixer_bottle",
            title = "Milton Thermosteel Flask 1000ml (Hot & Cold)",
            category = "Home",
            keywords = listOf("bottle", "flask", "milton", "kitchen", "home", "water"),
            listings = listOf(
                PlatformListing(ShoppingPlatform.FLIPKART, 1199.0, 699.0, 0.0, 50.0, 4.5f, 2, "Milton Thermosteel 1000ml", "₹50 UPI instant discount"),
                PlatformListing(ShoppingPlatform.AMAZON, 1199.0, 749.0, 40.0, 0.0, 4.6f, 1, "Milton Thermosteel 1000ml", "₹40 coupon"),
                PlatformListing(ShoppingPlatform.MEESHO, 1199.0, 779.0, 0.0, 0.0, 4.2f, 4, "Milton Thermosteel 1000ml", "Standard deal")
            )
        )
    )

    fun analyzeDeals(query: String, category: String): List<RankedDeal> {
        val cleanQuery = query.trim().lowercase()
        val matched = SAMPLE_CATALOG.filter { product ->
            val catOk = category == "All" || product.category.equals(category, ignoreCase = true)
            val queryOk = cleanQuery.isBlank() ||
                product.title.lowercase().contains(cleanQuery) ||
                product.category.lowercase().contains(cleanQuery) ||
                product.keywords.any { it.contains(cleanQuery) || cleanQuery.contains(it) }
            catOk && queryOk
        }

        val ranked = matched.map { scoreProduct(it) }
            .sortedByDescending { it.bestListing.discountPercent }

        if (ranked.isNotEmpty() || cleanQuery.isBlank()) {
            return ranked
        }

        // Dynamic live comparison fallback for any user search query (ready for live affiliate feed)
        val fallback = SmartProduct(
            id = "search_${cleanQuery.hashCode()}",
            title = "Compare \"${query.trim()}\" across marketplaces",
            category = if (category == "All") "General" else category,
            keywords = listOf(cleanQuery),
            listings = listOf(
                PlatformListing(ShoppingPlatform.AMAZON, 2000.0, 1299.0, 100.0, 100.0, 4.4f, 1, query.trim(), "Live search + coupon check"),
                PlatformListing(ShoppingPlatform.FLIPKART, 2000.0, 1349.0, 50.0, 50.0, 4.3f, 2, query.trim(), "Flipkart Assured comparison"),
                PlatformListing(ShoppingPlatform.MYNTRA, 2000.0, 1449.0, 100.0, 0.0, 4.4f, 3, query.trim(), "Fashion & lifestyle deal"),
                PlatformListing(ShoppingPlatform.MEESHO, 2000.0, 1149.0, 0.0, 0.0, 4.0f, 4, query.trim(), "Budget-first marketplace")
            )
        )
        return listOf(scoreProduct(fallback, isFallback = true))
    }

    fun scoreProduct(product: SmartProduct, isFallback: Boolean = false): RankedDeal {
        val minEffective = product.listings.minOf { it.effectivePrice }
        val maxEffective = product.listings.maxOf { it.effectivePrice }

        val scored = product.listings.map { listing ->
            // Comparative Smart Score:
            // 65% weight on lowest net price vs peers, 20% discount %, 10% rating, 5% faster delivery
            val priceRatio = (minEffective / listing.effectivePrice).coerceIn(0.1, 1.0)
            val discRatio = (listing.discountPercent / 100.0).coerceIn(0.0, 1.0)
            val ratingRatio = (listing.rating / 5.0).coerceIn(0.0, 1.0)
            val speedRatio = (1.0 / listing.deliveryDays.coerceAtLeast(1)).coerceIn(0.1, 1.0)
            val smartScore = (priceRatio * 65.0) + (discRatio * 20.0) + (ratingRatio * 10.0) + (speedRatio * 5.0)
            RankedListing(listing, smartScore)
        }.sortedWith(
            compareBy<RankedListing> { it.listing.effectivePrice }
                .thenByDescending { it.smartScore }
        )

        val best = scored.first().listing
        val second = scored.getOrNull(1)?.listing
        val savingsNext = if (second != null) (second.effectivePrice - best.effectivePrice).coerceAtLeast(0.0) else 0.0
        val savingsMax = (maxEffective - best.effectivePrice).coerceAtLeast(0.0)

        return RankedDeal(
            product = product,
            bestListing = best,
            secondBestListing = second,
            allRanked = scored,
            savingsVsNextBest = savingsNext,
            savingsVsHighest = savingsMax,
            isCustomSearchFallback = isFallback
        )
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    fun buildAffiliateUrl(listing: PlatformListing, tags: AffiliateTags): String {
        val q = encode(listing.searchQuery)
        return when (listing.platform) {
            ShoppingPlatform.AMAZON -> "https://www.amazon.in/s?k=$q&tag=${encode(tags.amazonTag)}"
            ShoppingPlatform.FLIPKART -> "https://www.flipkart.com/search?q=$q&affid=${encode(tags.flipkartAffId)}"
            ShoppingPlatform.MYNTRA -> "https://www.myntra.com/$q?utm_source=${encode(tags.myntraUtm)}"
            ShoppingPlatform.MEESHO -> "https://www.meesho.com/search?q=$q&ref=${encode(tags.meeshoRef)}"
            ShoppingPlatform.AJIO -> "https://www.ajio.com/search/?text=$q"
            ShoppingPlatform.CROMA -> "https://www.croma.com/searchB?q=$q%3Arelevance"
        }
    }
}
