package com.example.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class AppLanguage(val code: String, val nativeLabel: String, val subtitle: String) {
    HI("hi", "हिंदी", "सरल हिंदी (मुख्य भाषा)"),
    EN("en", "English", "Simple English"),
    TE("te", "తెలుగు", "తెలుగు (Telugu)"),
    MR("mr", "मराठी", "मराठी (Marathi)")
}

enum class ListingCategory(
    val id: String,
    val labelHi: String,
    val labelEn: String
) {
    ALL("ALL", "सभी", "All"),
    CROPS("CROPS", "फसल / अनाज", "Crops & Grain"),
    LIVESTOCK("LIVESTOCK", "पशुधन", "Livestock"),
    MACHINERY("MACHINERY", "मशीनरी / ट्रैक्टर", "Machinery"),
    LAND("LAND", "ज़मीन", "Farm Land"),
    SEEDS("SEEDS", "खाद-बीज", "Seeds & Fertilizer")
}

enum class ListingMode(val id: String, val labelHi: String, val labelEn: String) {
    SELL("SELL", "बिक्री", "Buy / Sell"),
    RENT("RENT", "किराए पर", "Rent (Hr/Acre)")
}

enum class ModerationStatus(val id: String) {
    APPROVED("APPROVED"),
    PENDING("PENDING"),
    REJECTED("REJECTED")
}

data class ListingModerationResult(
    val status: ModerationStatus,
    val reason: String
)

data class VillageLocation(
    val state: String,
    val district: String,
    val block: String,
    val panchayat: String,
    val village: String,
    val latitude: Double,
    val longitude: Double
) {
    fun shortLabel(): String = "$village, $block"
    fun fullLabel(): String = "$village, $panchayat, $block, $district, $state"
}

data class MarketplaceListing(
    val id: String,
    val titleHi: String,
    val titleEn: String,
    val category: ListingCategory,
    val mode: ListingMode = ListingMode.SELL,
    val priceRupees: Long,
    val priceUnitHi: String,
    val quantityHi: String,
    val descriptionHi: String,
    val sellerName: String,
    val phone: String,
    val state: String,
    val district: String,
    val block: String,
    val panchayat: String,
    val village: String,
    val latitude: Double,
    val longitude: Double,
    val drawableKey: String? = null,
    val photoUris: List<String> = emptyList(),
    val isUserCreated: Boolean = false,
    val isSaved: Boolean = false,
    val isSold: Boolean = false,
    val moderationStatus: ModerationStatus = ModerationStatus.APPROVED,
    val moderationReason: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun distanceKmFrom(userLat: Double, userLng: Double): Double {
        return calculateDistanceKm(userLat, userLng, latitude, longitude)
    }
}

data class SeedFertilizerItem(
    val id: String,
    val nameHi: String,
    val nameEn: String,
    val typeHi: String,
    val brand: String,
    val priceRupees: Int,
    val unitHi: String,
    val shopNameHi: String,
    val village: String,
    val block: String,
    val latitude: Double,
    val longitude: Double,
    val phone: String,
    val inStock: Boolean = true,
    val certified: Boolean = true
)

enum class DoctorTargetType(val labelHi: String, val labelEn: String) {
    CROP("फसल / पौधे की बीमारी", "Crop / Plant Disease"),
    LIVESTOCK("गाय / भैंस / बकरी की बीमारी", "Livestock Disease")
}

data class AiDoctorDiagnosis(
    val diseaseName: String,
    val cause: String,
    val medicineAndDosage: String,
    val preventionTip: String,
    val urgency: String
)

data class AiSearchAnswer(
    val spokenAnswer: String,
    val matchedListingIds: List<String>
)

fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return Math.round(r * c * 10.0) / 10.0
}
