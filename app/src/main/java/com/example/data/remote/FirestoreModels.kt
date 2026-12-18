package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.AiDoctorDiagnosis
import com.example.data.DoctorTargetType
import com.example.data.ListingCategory
import com.example.data.ListingMode
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.example.data.SampleData
import com.example.data.VillageLocation
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerName: String = "किसान भाई",
    val phone: String = "",
    val languageCode: String = "hi",
    val state: String = SampleData.defaultLocation.state,
    val district: String = SampleData.defaultLocation.district,
    val block: String = SampleData.defaultLocation.block,
    val panchayat: String = SampleData.defaultLocation.panchayat,
    val village: String = SampleData.defaultLocation.village,
    val latitude: Double = SampleData.defaultLocation.latitude,
    val longitude: Double = SampleData.defaultLocation.longitude,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toVillageLocation(): VillageLocation = VillageLocation(
        state = state.ifBlank { SampleData.defaultLocation.state },
        district = district.ifBlank { SampleData.defaultLocation.district },
        block = block.ifBlank { SampleData.defaultLocation.block },
        panchayat = panchayat.ifBlank { SampleData.defaultLocation.panchayat },
        village = village.ifBlank { SampleData.defaultLocation.village },
        latitude = latitude,
        longitude = longitude
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleHi: String = "",
    val titleEn: String = "",
    val categoryId: String = ListingCategory.CROPS.id,
    val modeId: String = ListingMode.SELL.id,
    val priceRupees: Long = 0L,
    val priceUnitHi: String = "कुल कीमत",
    val quantityHi: String = "",
    val descriptionHi: String = "",
    val sellerName: String = "किसान भाई",
    val phone: String = "",
    val state: String = "",
    val district: String = "",
    val block: String = "",
    val panchayat: String = "",
    val village: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val drawableKey: String? = null,
    val photoUris: List<String> = emptyList(),
    val sold: Boolean = false,
    val moderationStatus: String = ModerationStatus.APPROVED.id,
    val moderationReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(isSaved: Boolean): MarketplaceListing {
        val category = ListingCategory.entries.firstOrNull { it.id == categoryId } ?: ListingCategory.CROPS
        val mode = ListingMode.entries.firstOrNull { it.id == modeId } ?: ListingMode.SELL
        val modStatus = ModerationStatus.entries.firstOrNull { it.id == moderationStatus }
            ?: ModerationStatus.APPROVED
        return MarketplaceListing(
            id = id,
            titleHi = titleHi,
            titleEn = titleEn,
            category = category,
            mode = mode,
            priceRupees = priceRupees,
            priceUnitHi = priceUnitHi,
            quantityHi = quantityHi,
            descriptionHi = descriptionHi,
            sellerName = sellerName,
            phone = phone,
            state = state,
            district = district,
            block = block,
            panchayat = panchayat,
            village = village,
            latitude = latitude,
            longitude = longitude,
            drawableKey = drawableKey,
            photoUris = photoUris,
            isUserCreated = true,
            isSaved = isSaved,
            isSold = sold,
            moderationStatus = modStatus,
            moderationReason = moderationReason,
            createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSavedRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreDoctorLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = DoctorTargetType.CROP.name,
    val diseaseName: String = "",
    val cause: String = "",
    val medicineAndDosage: String = "",
    val preventionTip: String = "",
    val urgency: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomainDiagnosis(): AiDoctorDiagnosis = AiDoctorDiagnosis(
        diseaseName = diseaseName,
        cause = cause,
        medicineAndDosage = medicineAndDosage,
        preventionTip = preventionTip,
        urgency = urgency
    )
}
