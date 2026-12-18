package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.KisanAiRepository
import com.example.data.AiDoctorDiagnosis
import com.example.data.AiSearchAnswer
import com.example.data.AppLanguage
import com.example.data.DoctorTargetType
import com.example.data.KisanRepository
import com.example.data.ListingCategory
import com.example.data.ListingMode
import com.example.data.ListingModerationResult
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.example.data.SampleData
import com.example.data.SearchNormalizer
import com.example.data.VillageLocation
import com.example.data.local.UserSession
import com.example.data.remote.FirestoreDoctorLog
import com.example.data.remote.FirestoreUserListing
import com.example.data.remote.FirestoreUserProfile
import com.example.data.remote.KisanFirestoreRepository
import com.example.ui.components.decodeBitmapForModeration
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "KisanViewModel"

sealed interface AiSearchUiState {
    data object Idle : AiSearchUiState
    data object Loading : AiSearchUiState
    data class Success(val answer: AiSearchAnswer) : AiSearchUiState
    data class Error(val message: String) : AiSearchUiState
}

sealed interface AiDoctorUiState {
    data object Idle : AiDoctorUiState
    data object Loading : AiDoctorUiState
    data class Success(val diagnosis: AiDoctorDiagnosis) : AiDoctorUiState
    data class Error(val message: String) : AiDoctorUiState
}

sealed interface CloudSyncState<out T> {
    data object Loading : CloudSyncState<Nothing>
    data class Ready<T>(val data: T) : CloudSyncState<T>
    data class Error(val message: String) : CloudSyncState<Nothing>
}

class KisanViewModel(
    private val localRepository: KisanRepository,
    private val firestoreRepository: KisanFirestoreRepository,
    private val aiRepository: KisanAiRepository,
    private val currentUserId: String,
    private val initialLanguage: AppLanguage,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    val cloudProfileState: StateFlow<CloudSyncState<FirestoreUserProfile?>> =
        firestoreRepository.observeUserProfile(currentUserId)
            .map<FirestoreUserProfile?, CloudSyncState<FirestoreUserProfile?>> { CloudSyncState.Ready(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing profile", root)
                emit(CloudSyncState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudSyncState.Loading
            )

    private val cloudListingsFlow: StateFlow<List<FirestoreUserListing>> =
        firestoreRepository.observeUserListings(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing user listings", root)
                _cloudError.value = root.message ?: "Failed to sync listings"
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    private val savedIdsFlow: StateFlow<Set<String>> =
        firestoreRepository.observeSavedListingIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing saved IDs", root)
                _cloudError.value = root.message ?: "Failed to sync saved items"
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptySet()
            )

    val doctorLogs: StateFlow<List<FirestoreDoctorLog>> =
        firestoreRepository.observeDoctorLogs(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing doctor logs", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val userSession: StateFlow<UserSession> = combine(
        localRepository.userSession,
        cloudProfileState
    ) { localSession, profileState ->
        val cloudProfile = (profileState as? CloudSyncState.Ready)?.data
        if (cloudProfile != null) {
            val lang = AppLanguage.entries.firstOrNull { it.code == cloudProfile.languageCode }
                ?: localSession.language
            UserSession(
                language = lang,
                hasSelectedLanguage = true,
                isLoggedIn = true,
                phoneNumber = cloudProfile.phone,
                farmerName = cloudProfile.farmerName,
                hasCompletedLocation = true,
                location = cloudProfile.toVillageLocation()
            )
        } else {
            localSession.copy(
                language = if (localSession.hasSelectedLanguage) localSession.language else initialLanguage,
                isLoggedIn = true,
                farmerName = defaultDisplayName.ifBlank { localSession.farmerName }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UserSession(
            language = initialLanguage,
            hasSelectedLanguage = true,
            isLoggedIn = true,
            farmerName = defaultDisplayName.ifBlank { "किसान भाई" }
        )
    )

    val allListings: StateFlow<List<MarketplaceListing>> = combine(
        cloudListingsFlow,
        savedIdsFlow
    ) { cloudListings, savedIds ->
        val userItems = cloudListings.map { it.toDomain(isSaved = it.id in savedIds) }
        val sampleItems = SampleData.initialListings.map { it.copy(isSaved = it.id in savedIds) }
        (userItems + sampleItems).sortedWith(
            compareByDescending<MarketplaceListing> { it.isUserCreated }
                .thenByDescending { it.createdAt }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SampleData.initialListings
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(ListingCategory.ALL)
    val selectedCategory: StateFlow<ListingCategory> = _selectedCategory.asStateFlow()

    private val _machineryModeFilter = MutableStateFlow<ListingMode?>(null)
    val machineryModeFilter: StateFlow<ListingMode?> = _machineryModeFilter.asStateFlow()

    private val _aiSearchState = MutableStateFlow<AiSearchUiState>(AiSearchUiState.Idle)
    val aiSearchState: StateFlow<AiSearchUiState> = _aiSearchState.asStateFlow()

    private val _aiDoctorState = MutableStateFlow<AiDoctorUiState>(AiDoctorUiState.Idle)
    val aiDoctorState: StateFlow<AiDoctorUiState> = _aiDoctorState.asStateFlow()

    val typoCorrectionHint: StateFlow<String?> = _searchQuery.map { q ->
        SearchNormalizer.analyzeQuery(q).correctedDisplay
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val filteredMarketplaceListings: StateFlow<List<MarketplaceListing>> = combine(
        allListings,
        _searchQuery,
        _selectedCategory,
        _aiSearchState,
        userSession
    ) { listings, query, category, aiState, session ->
        val active = listings.filter {
            !it.isSold && it.moderationStatus == ModerationStatus.APPROVED
        }
        val byCategory = if (category == ListingCategory.ALL) {
            active
        } else {
            active.filter { it.category == category }
        }
        val bySearch = if (query.isBlank()) {
            byCategory
        } else {
            byCategory.filter { SearchNormalizer.matchesListing(it, query) }
        }

        if (aiState is AiSearchUiState.Success && aiState.answer.matchedListingIds.isNotEmpty()) {
            val priorityIds = aiState.answer.matchedListingIds
            val prioritized = priorityIds.mapNotNull { id -> active.find { it.id == id } }
            val rest = bySearch.filter { it.id !in priorityIds }
            (prioritized + rest).distinctBy { it.id }
        } else {
            bySearch.sortedWith(
                compareByDescending<MarketplaceListing> { it.isUserCreated }
                    .thenBy { it.distanceKmFrom(session.location.latitude, session.location.longitude) }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SampleData.initialListings)

    fun clearCloudError() {
        _cloudError.value = null
    }

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            localRepository.setLanguage(language)
            val current = (cloudProfileState.value as? CloudSyncState.Ready)?.data
            if (current != null) {
                firestoreRepository.saveUserProfile(
                    currentUserId,
                    current.copy(languageCode = language.code)
                ).onFailure { _cloudError.value = it.localizedMessage }
            }
        }
    }

    fun saveLocationAndPhone(location: VillageLocation, phone: String? = null) {
        viewModelScope.launch {
            val current = (cloudProfileState.value as? CloudSyncState.Ready)?.data
            val resolvedPhone = (phone ?: current?.phone ?: userSession.value.phoneNumber)
                .filter { it.isDigit() }
                .take(15)
            val resolvedName = current?.farmerName ?: userSession.value.farmerName
            val resolvedLang = current?.languageCode ?: userSession.value.language.code
            localRepository.saveLocation(location)
            if (resolvedPhone.isNotBlank()) {
                localRepository.completeLogin(resolvedPhone)
            }
            val result = firestoreRepository.saveUserProfile(
                currentUserId,
                FirestoreUserProfile(
                    userId = currentUserId,
                    farmerName = resolvedName,
                    phone = resolvedPhone,
                    languageCode = resolvedLang,
                    state = location.state,
                    district = location.district,
                    block = location.block,
                    panchayat = location.panchayat,
                    village = location.village,
                    latitude = location.latitude,
                    longitude = location.longitude
                )
            )
            result.onFailure { _cloudError.value = it.localizedMessage }
        }
    }

    fun detectNearestLocationFromGps(lat: Double, lng: Double) {
        val nearest = SampleData.nearestVillage(lat, lng)
        saveLocationAndPhone(nearest.copy(latitude = lat, longitude = lng))
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank() && _aiSearchState.value !is AiSearchUiState.Idle) {
            _aiSearchState.value = AiSearchUiState.Idle
        }
    }

    fun selectCategory(category: ListingCategory) {
        _selectedCategory.value = category
    }

    fun setMachineryModeFilter(mode: ListingMode?) {
        _machineryModeFilter.value = mode
    }

    fun toggleSaved(listing: MarketplaceListing) {
        viewModelScope.launch {
            val result = firestoreRepository.setListingSaved(
                userId = currentUserId,
                listingId = listing.id,
                saved = !listing.isSaved
            )
            result.onFailure { _cloudError.value = it.localizedMessage }
        }
    }

    fun toggleSold(listing: MarketplaceListing) {
        viewModelScope.launch {
            val result = firestoreRepository.updateListingSold(
                userId = currentUserId,
                listingId = listing.id,
                sold = !listing.isSold
            )
            result.onFailure { _cloudError.value = it.localizedMessage }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            val result = firestoreRepository.deleteUserListing(
                userId = currentUserId,
                listingId = listingId
            )
            result.onFailure { _cloudError.value = it.localizedMessage }
        }
    }

    suspend fun moderatePhoto(
        bitmap: Bitmap,
        category: ListingCategory
    ): ListingModerationResult {
        return aiRepository.moderatePhoto(
            bitmap = bitmap,
            category = category,
            language = userSession.value.language
        )
    }

    fun recheckListingModeration(context: Context, listing: MarketplaceListing) {
        viewModelScope.launch {
            val bitmaps = listing.photoUris.mapNotNull { decodeBitmapForModeration(context, it) }
            val result = aiRepository.moderateFullListing(
                bitmaps = bitmaps,
                title = listing.titleHi,
                description = listing.descriptionHi,
                category = listing.category,
                language = userSession.value.language
            )
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            firestoreRepository.updateListingModeration(
                userId = currentUserId,
                listingId = listing.id,
                status = result.status,
                reason = result.reason
            ).onFailure { _cloudError.value = it.localizedMessage }
        }
    }

    fun publishListing(
        context: Context,
        title: String,
        category: ListingCategory,
        mode: ListingMode,
        priceRupees: Long,
        priceUnit: String,
        quantity: String,
        description: String,
        phone: String,
        location: VillageLocation,
        photoUris: List<String>,
        onModerationResult: (ListingModerationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val bitmaps = photoUris.mapNotNull { decodeBitmapForModeration(context, it) }
            val moderation = if (bitmaps.isEmpty()) {
                ListingModerationResult(
                    status = ModerationStatus.PENDING,
                    reason = "फोटो जांच के लिए प्रतीक्षारत (Pending Review)"
                )
            } else {
                aiRepository.moderateFullListing(
                    bitmaps = bitmaps,
                    title = title,
                    description = description,
                    category = category,
                    language = userSession.value.language
                )
            }
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }

            val newItem = MarketplaceListing(
                id = "user_${System.currentTimeMillis()}",
                titleHi = title,
                titleEn = title,
                category = category,
                mode = mode,
                priceRupees = priceRupees,
                priceUnitHi = priceUnit.ifBlank { if (mode == ListingMode.RENT) "प्रति घंटा" else "कुल कीमत" },
                quantityHi = quantity.ifBlank { "1 नग" },
                descriptionHi = description,
                sellerName = userSession.value.farmerName,
                phone = phone,
                state = location.state,
                district = location.district,
                block = location.block,
                panchayat = location.panchayat,
                village = location.village,
                latitude = location.latitude,
                longitude = location.longitude,
                drawableKey = when (category) {
                    ListingCategory.MACHINERY -> "img_tractor_sample"
                    ListingCategory.LIVESTOCK -> "img_livestock_cow"
                    ListingCategory.SEEDS -> "img_seeds_fertilizer"
                    else -> "img_crop_wheat"
                },
                photoUris = photoUris,
                isUserCreated = true,
                moderationStatus = moderation.status,
                moderationReason = moderation.reason
            )
            val result = firestoreRepository.createUserListing(currentUserId, newItem)
            result.onFailure { _cloudError.value = it.localizedMessage }
            onModerationResult(moderation)
        }
    }

    fun askAiSearch(customPrompt: String? = null) {
        val query = (customPrompt ?: _searchQuery.value).trim()
        if (query.isEmpty()) return
        _searchQuery.value = query
        viewModelScope.launch {
            _aiSearchState.value = AiSearchUiState.Loading
            try {
                val approvedActive = allListings.value.filter {
                    !it.isSold && it.moderationStatus == ModerationStatus.APPROVED
                }
                val answer = aiRepository.askAiSearch(
                    query = query,
                    userLocation = userSession.value.location,
                    listings = approvedActive,
                    language = userSession.value.language
                )
                _aiSearchState.value = AiSearchUiState.Success(answer)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI search timed out", e)
                _aiSearchState.value = AiSearchUiState.Error("इंटरनेट धीमा होने के कारण AI जवाब में समय लगा। कृपया दोबारा प्रयास करें।")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI search failed", e)
                _aiSearchState.value = AiSearchUiState.Error(
                    e.localizedMessage ?: "AI से संपर्क नहीं हो सका। कृपया पुनः प्रयास करें।"
                )
            }
        }
    }

    fun clearAiSearch() {
        _aiSearchState.value = AiSearchUiState.Idle
    }

    fun diagnoseImage(bitmap: Bitmap, targetType: DoctorTargetType) {
        viewModelScope.launch {
            _aiDoctorState.value = AiDoctorUiState.Loading
            try {
                val diagnosis = aiRepository.diagnosePhoto(
                    bitmap = bitmap,
                    targetType = targetType,
                    language = userSession.value.language
                )
                _aiDoctorState.value = AiDoctorUiState.Success(diagnosis)
                firestoreRepository.saveDoctorLog(currentUserId, targetType, diagnosis)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Doctor timed out", e)
                _aiDoctorState.value = AiDoctorUiState.Error("फोटो जांचने में अधिक समय लगा। कृपया दोबारा कोशिश करें।")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Doctor failed", e)
                _aiDoctorState.value = AiDoctorUiState.Error(
                    e.localizedMessage ?: "AI डॉक्टर जांच में त्रुटि आई। कृपया पुनः प्रयास करें।"
                )
            }
        }
    }

    fun resetDoctor() {
        _aiDoctorState.value = AiDoctorUiState.Idle
    }
}
