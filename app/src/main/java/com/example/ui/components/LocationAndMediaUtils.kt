package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import com.example.data.AppLanguage
import com.example.data.IndiaStatesDirectory
import com.example.data.SampleData
import com.example.data.VillageLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.coroutines.resume

@SuppressLint("MissingPermission")
suspend fun detectCurrentVillageLocation(
    context: Context,
    language: AppLanguage
): VillageLocation? {
    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    val cts = CancellationTokenSource()
    val location: Location? = try {
        val current = try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        current ?: try {
            fusedClient.lastLocation.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    } finally {
        cts.cancel()
    }

    location ?: return null

    val lat = location.latitude
    val lng = location.longitude
    val address = reverseGeocodeAddress(context, lat, lng, language)
    val nearest = SampleData.nearestVillage(lat, lng)

    if (address == null) {
        return nearest.copy(latitude = lat, longitude = lng)
    }

    val rawState = address.adminArea?.trim().orEmpty()
    val matchedState = IndiaStatesDirectory.findState(rawState)?.nameHi
        ?: rawState.ifBlank { nearest.state }
    val district = address.subAdminArea?.trim()?.ifBlank { null }
        ?: address.locality?.trim()?.ifBlank { null }
        ?: nearest.district
    val block = address.locality?.trim()?.ifBlank { null }
        ?: address.subAdminArea?.trim()?.ifBlank { null }
        ?: nearest.block
    val village = address.subLocality?.trim()?.ifBlank { null }
        ?: address.thoroughfare?.trim()?.ifBlank { null }
        ?: address.featureName?.trim()?.takeIf { it.any { ch -> ch.isLetter() } }
        ?: address.locality?.trim()?.ifBlank { null }
        ?: nearest.village
    val panchayat = address.subLocality?.trim()?.ifBlank { null }
        ?: village

    return VillageLocation(
        state = matchedState,
        district = district,
        block = block,
        panchayat = panchayat,
        village = village,
        latitude = lat,
        longitude = lng
    )
}

@Suppress("DEPRECATION")
private suspend fun reverseGeocodeAddress(
    context: Context,
    lat: Double,
    lng: Double,
    language: AppLanguage
): Address? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    val locale = if (language == AppLanguage.EN) Locale("en", "IN") else Locale("hi", "IN")
    val geocoder = Geocoder(context, locale)
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lng, 1) { addresses ->
                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                }
            }
        } else {
            geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
        }
    } catch (_: Exception) {
        null
    }
}

suspend fun compressImageUriToDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 540) {
                    val sample = (maxSide / 540).coerceAtLeast(1)
                    decoder.setTargetSampleSize(sample)
                }
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }

        val maxDim = 540
        val width = rawBitmap.width
        val height = rawBitmap.height
        val scaled = if (width > maxDim || height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
            val targetW = (width * ratio).toInt().coerceAtLeast(1)
            val targetH = (height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
        } else {
            rawBitmap
        }

        val baos = ByteArrayOutputStream()
        var quality = 65
        do {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            quality -= 12
        } while (baos.size() > 95_000 && quality >= 25)

        if (scaled !== rawBitmap) scaled.recycle()
        rawBitmap.recycle()

        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$b64"
    }.getOrNull()
}

fun decodePhotoModel(uriOrData: String): Any {
    if (uriOrData.startsWith("data:image")) {
        val idx = uriOrData.indexOf(',')
        if (idx > 0 && idx + 1 < uriOrData.length) {
            val encoded = uriOrData.substring(idx + 1)
            val bytes = runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                return bytes
            }
        }
    }
    return uriOrData
}

suspend fun decodeBitmapForModeration(context: Context, uriOrData: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        if (uriOrData.startsWith("data:image")) {
            val idx = uriOrData.indexOf(',')
            if (idx > 0 && idx + 1 < uriOrData.length) {
                val bytes = Base64.decode(uriOrData.substring(idx + 1), Base64.DEFAULT)
                return@runCatching BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            return@runCatching null
        }
        val uri = Uri.parse(uriOrData)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 540) {
                    decoder.setTargetSampleSize((maxSide / 540).coerceAtLeast(1))
                }
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    }.getOrNull()
}
