package com.example.data

import com.example.data.local.ListingDao
import com.example.data.local.ListingEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class KisanRepository(
    private val listingDao: ListingDao,
    private val userPreferences: UserPreferences
) {
    val userSession: Flow<UserSession> = userPreferences.sessionFlow

    val listings: Flow<List<MarketplaceListing>> = listingDao.observeAllListings().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureSeeded() {
        if (listingDao.countListings() == 0) {
            listingDao.insertAll(SampleData.initialListings.map { ListingEntity.fromDomain(it) })
        }
    }

    suspend fun setLanguage(language: AppLanguage) = userPreferences.setLanguage(language)

    suspend fun completeLogin(phone: String) = userPreferences.completeOtpLogin(phone)

    suspend fun saveLocation(location: VillageLocation) = userPreferences.saveLocation(location)

    suspend fun logout() = userPreferences.logout()

    suspend fun addListing(listing: MarketplaceListing) {
        listingDao.insert(ListingEntity.fromDomain(listing))
    }

    suspend fun toggleSaved(id: String, currentlySaved: Boolean) {
        listingDao.updateSaved(id, !currentlySaved)
    }

    suspend fun toggleSold(id: String, currentlySold: Boolean) {
        listingDao.updateSold(id, !currentlySold)
    }

    suspend fun deleteListing(id: String) {
        listingDao.deleteById(id)
    }
}
