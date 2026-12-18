package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.ListingCategory
import com.example.data.ListingMode
import com.example.data.MarketplaceListing

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey val id: String,
    val titleHi: String,
    val titleEn: String,
    val categoryId: String,
    val modeId: String,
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
    val drawableKey: String?,
    val photoUrisSerialized: String,
    val isUserCreated: Boolean,
    val isSaved: Boolean,
    val isSold: Boolean,
    val createdAt: Long
) {
    fun toDomain(): MarketplaceListing {
        val cat = ListingCategory.entries.find { it.id == categoryId } ?: ListingCategory.CROPS
        val mode = ListingMode.entries.find { it.id == modeId } ?: ListingMode.SELL
        val uris = if (photoUrisSerialized.isBlank()) {
            emptyList()
        } else {
            photoUrisSerialized.split("||").filter { it.isNotBlank() }
        }
        return MarketplaceListing(
            id = id,
            titleHi = titleHi,
            titleEn = titleEn,
            category = cat,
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
            photoUris = uris,
            isUserCreated = isUserCreated,
            isSaved = isSaved,
            isSold = isSold,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(item: MarketplaceListing): ListingEntity {
            return ListingEntity(
                id = item.id,
                titleHi = item.titleHi,
                titleEn = item.titleEn,
                categoryId = item.category.id,
                modeId = item.mode.id,
                priceRupees = item.priceRupees,
                priceUnitHi = item.priceUnitHi,
                quantityHi = item.quantityHi,
                descriptionHi = item.descriptionHi,
                sellerName = item.sellerName,
                phone = item.phone,
                state = item.state,
                district = item.district,
                block = item.block,
                panchayat = item.panchayat,
                village = item.village,
                latitude = item.latitude,
                longitude = item.longitude,
                drawableKey = item.drawableKey,
                photoUrisSerialized = item.photoUris.joinToString("||"),
                isUserCreated = item.isUserCreated,
                isSaved = item.isSaved,
                isSold = item.isSold,
                createdAt = item.createdAt
            )
        }
    }
}
