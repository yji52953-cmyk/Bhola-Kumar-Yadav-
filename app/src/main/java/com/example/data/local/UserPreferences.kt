package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.AppLanguage
import com.example.data.SampleData
import com.example.data.VillageLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "kisan_prefs")

data class UserSession(
    val language: AppLanguage = AppLanguage.HI,
    val hasSelectedLanguage: Boolean = false,
    val isLoggedIn: Boolean = false,
    val phoneNumber: String = "",
    val farmerName: String = "किसान भाई",
    val hasCompletedLocation: Boolean = false,
    val location: VillageLocation = SampleData.defaultLocation
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val HAS_SELECTED_LANG = booleanPreferencesKey("has_selected_lang")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val PHONE_NUMBER = stringPreferencesKey("phone_number")
        val FARMER_NAME = stringPreferencesKey("farmer_name")
        val HAS_LOCATION = booleanPreferencesKey("has_location")
        val STATE = stringPreferencesKey("loc_state")
        val DISTRICT = stringPreferencesKey("loc_district")
        val BLOCK = stringPreferencesKey("loc_block")
        val PANCHAYAT = stringPreferencesKey("loc_panchayat")
        val VILLAGE = stringPreferencesKey("loc_village")
        val LAT = doublePreferencesKey("loc_lat")
        val LNG = doublePreferencesKey("loc_lng")
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.HI.code
        val lang = AppLanguage.entries.find { it.code == langCode } ?: AppLanguage.HI
        val def = SampleData.defaultLocation
        val loc = VillageLocation(
            state = prefs[Keys.STATE] ?: def.state,
            district = prefs[Keys.DISTRICT] ?: def.district,
            block = prefs[Keys.BLOCK] ?: def.block,
            panchayat = prefs[Keys.PANCHAYAT] ?: def.panchayat,
            village = prefs[Keys.VILLAGE] ?: def.village,
            latitude = prefs[Keys.LAT] ?: def.latitude,
            longitude = prefs[Keys.LNG] ?: def.longitude
        )
        UserSession(
            language = lang,
            hasSelectedLanguage = prefs[Keys.HAS_SELECTED_LANG] ?: false,
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            phoneNumber = prefs[Keys.PHONE_NUMBER] ?: "",
            farmerName = prefs[Keys.FARMER_NAME] ?: "किसान भाई",
            hasCompletedLocation = prefs[Keys.HAS_LOCATION] ?: false,
            location = loc
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
            prefs[Keys.HAS_SELECTED_LANG] = true
        }
    }

    suspend fun completeOtpLogin(phone: String, name: String = "किसान भाई") {
        context.dataStore.edit { prefs ->
            prefs[Keys.PHONE_NUMBER] = phone
            prefs[Keys.FARMER_NAME] = name
            prefs[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun saveLocation(location: VillageLocation) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STATE] = location.state
            prefs[Keys.DISTRICT] = location.district
            prefs[Keys.BLOCK] = location.block
            prefs[Keys.PANCHAYAT] = location.panchayat
            prefs[Keys.VILLAGE] = location.village
            prefs[Keys.LAT] = location.latitude
            prefs[Keys.LNG] = location.longitude
            prefs[Keys.HAS_LOCATION] = true
        }
    }

    suspend fun logout() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
            prefs[Keys.HAS_LOCATION] = false
        }
    }
}
