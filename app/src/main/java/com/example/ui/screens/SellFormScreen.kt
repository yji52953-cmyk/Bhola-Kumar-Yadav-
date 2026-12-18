package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.ListingCategory
import com.example.data.ListingMode
import com.example.data.ListingModerationResult
import com.example.data.ModerationStatus
import com.example.data.VillageLocation
import com.example.localization.UiStrings
import com.example.ui.components.CascadingRuralLocationPicker
import com.example.ui.components.compressImageUriToDataUri
import com.example.ui.components.decodeBitmapForModeration
import com.example.ui.components.decodePhotoModel
import com.example.ui.components.detectCurrentVillageLocation
import com.example.ui.theme.CallGreen
import com.example.ui.theme.SoldRed
import kotlinx.coroutines.launch
import java.io.File

private data class ModeratedPhotoItem(
    val id: Long = System.nanoTime(),
    val dataUri: String,
    val status: ModerationStatus = ModerationStatus.PENDING,
    val reason: String = "",
    val isChecking: Boolean = true
)

private fun createListingPhotoUri(context: Context): Uri {
    val dir = File(context.filesDir, "listing_photos").apply { mkdirs() }
    val file = File(dir, "ad_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellFormScreen(
    defaultLocation: VillageLocation,
    defaultPhone: String,
    strings: UiStrings,
    lang: AppLanguage,
    onValidatePhoto: suspend (Bitmap, ListingCategory) -> ListingModerationResult,
    onBack: () -> Unit,
    onPublish: (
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
        onComplete: () -> Unit
    ) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val sellCategories = listOf(
        ListingCategory.CROPS,
        ListingCategory.MACHINERY,
        ListingCategory.LIVESTOCK,
        ListingCategory.LAND,
        ListingCategory.SEEDS
    )
    var category by remember { mutableStateOf(ListingCategory.CROPS) }
    var mode by remember { mutableStateOf(ListingMode.SELL) }
    val photoItems = remember { mutableStateListOf<ModeratedPhotoItem>() }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessingPhotos by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isDetectingGps by remember { mutableStateOf(false) }

    var location by remember { mutableStateOf(defaultLocation) }
    var title by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(defaultPhone) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun addAndValidatePhoto(uri: Uri) {
        if (photoItems.size >= 6) return
        scope.launch {
            isProcessingPhotos = true
            val dataUri = compressImageUriToDataUri(context, uri) ?: uri.toString()
            val item = ModeratedPhotoItem(
                dataUri = dataUri,
                status = ModerationStatus.PENDING,
                isChecking = true
            )
            if (photoItems.size < 6) {
                photoItems.add(item)
            }
            isProcessingPhotos = false

            val bmp = decodeBitmapForModeration(context, dataUri)
            val result = if (bmp != null) {
                val res = onValidatePhoto(bmp, category)
                if (!bmp.isRecycled) bmp.recycle()
                res
            } else {
                ListingModerationResult(
                    status = ModerationStatus.REJECTED,
                    reason = if (lang == AppLanguage.EN) "Invalid or unreadable photo." else "फोटो सही नहीं है — कृपया साफ फोटो डालें।"
                )
            }
            val idx = photoItems.indexOfFirst { it.id == item.id }
            if (idx >= 0) {
                photoItems[idx] = item.copy(
                    status = result.status,
                    reason = result.reason,
                    isChecking = false
                )
            }
            if (result.status == ModerationStatus.REJECTED) {
                errorMessage = result.reason
            } else {
                errorMessage = null
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val remaining = 6 - photoItems.size
        uris.take(remaining).forEach { uri ->
            addAndValidatePhoto(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null && photoItems.size < 6) {
            addAndValidatePhoto(uri)
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createListingPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "गैलरी से फोटो चुन सकते हैं", Toast.LENGTH_SHORT).show()
        }
    }

    fun fetchGps() {
        scope.launch {
            isDetectingGps = true
            val detected = detectCurrentVillageLocation(context, lang)
            isDetectingGps = false
            if (detected != null) {
                location = detected
                Toast.makeText(context, "GPS पिन हो गया: ${detected.village}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "GPS सिग्नल नहीं मिला — कृपया गाँव का नाम लिखें", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGps()
        } else {
            Toast.makeText(context, "लोकेशन अनुमति नहीं मिली — कृपया पता खुद लिखें", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("sell_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = strings.sellFormTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Category Selection
            Text(strings.sellStepCategory, style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(sellCategories) { _, cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = {
                            Text(if (lang == AppLanguage.EN) cat.labelEn else cat.labelHi)
                        },
                        modifier = Modifier.testTag("sell_cat_${cat.id}")
                    )
                }
            }

            if (category == ListingCategory.MACHINERY) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == ListingMode.SELL,
                        onClick = { mode = ListingMode.SELL },
                        label = { Text(strings.sellSellMode) }
                    )
                    FilterChip(
                        selected = mode == ListingMode.RENT,
                        onClick = { mode = ListingMode.RENT },
                        label = { Text(strings.sellRentMode) }
                    )
                }
            } else {
                mode = ListingMode.SELL
            }

            // 2. Photos (Min 1, Max 6) + Strict Farmer Item Guard
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${strings.sellStepPhotos} — ${photoItems.size}/6",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (isProcessingPhotos || photoItems.any { it.isChecking }) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (lang == AppLanguage.EN) {
                            "Only genuine farming items (crops, tractors, cattle, seeds, land) are allowed. Wrong photos will be Rejected or marked Pending."
                        } else {
                            "केवल किसान के सामान (फसल, ट्रैक्टर, पशु, खाद-बीज, ज़मीन) की असली फोटो डालें। गलत फोटो पर विज्ञापन तुरंत Reject या Pending होगा।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (photoItems.size >= 6) {
                            Toast.makeText(context, "अधिकतम 6 फोटो ही जोड़ सकते हैं", Toast.LENGTH_SHORT).show()
                        } else {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                val uri = createListingPhotoUri(context)
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sell_camera_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.sellCameraLabel)
                }

                OutlinedButton(
                    onClick = {
                        if (photoItems.size >= 6) {
                            Toast.makeText(context, "अधिकतम 6 फोटो ही जोड़ सकते हैं", Toast.LENGTH_SHORT).show()
                        } else {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sell_gallery_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.sellGalleryLabel)
                }
            }

            if (photoItems.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    itemsIndexed(photoItems, key = { _, item -> item.id }) { index, item ->
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = decodePhotoModel(item.dataUri),
                                contentDescription = "Photo ${index + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = { photoItems.removeAt(index) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.72f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                color = when {
                                    item.isChecking -> Color(0xFF1565C0)
                                    item.status == ModerationStatus.APPROVED -> CallGreen
                                    item.status == ModerationStatus.REJECTED -> SoldRed
                                    else -> Color(0xFFE65100)
                                },
                                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (item.isChecking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(11.dp),
                                            color = Color.White,
                                            strokeWidth = 1.5.dp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (lang == AppLanguage.EN) "Checking" else "जांच...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            imageVector = when (item.status) {
                                                ModerationStatus.APPROVED -> Icons.Default.CheckCircle
                                                ModerationStatus.REJECTED -> Icons.Default.ErrorOutline
                                                ModerationStatus.PENDING -> Icons.Default.HourglassTop
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = when (item.status) {
                                                ModerationStatus.APPROVED -> if (lang == AppLanguage.EN) "OK" else "सही"
                                                ModerationStatus.REJECTED -> "Rejected"
                                                ModerationStatus.PENDING -> "Pending"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val rejectedItem = photoItems.firstOrNull { !it.isChecking && it.status == ModerationStatus.REJECTED }
            if (rejectedItem != null) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_rejected_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lang == AppLanguage.EN) {
                                "Rejected Photo: ${rejectedItem.reason} Please tap X to remove it."
                            } else {
                                "गलत फोटो (Rejected): ${rejectedItem.reason} कृपया X दबाकर इसे हटाएं।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // 3. Rural Address Cascading Dropdowns + GPS
            Text(strings.sellStepAddress, style = MaterialTheme.typography.titleMedium)
            CascadingRuralLocationPicker(
                selectedLocation = location,
                onLocationSelected = { location = it; errorMessage = null },
                onGpsClick = {
                    val hasFine = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    val hasCoarse = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasFine || hasCoarse) {
                        fetchGps()
                    } else {
                        locPermLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                gpsButtonLabel = strings.detectGps,
                isDetectingGps = isDetectingGps,
                strings = strings
            )

            // 4. Item Info
            Text(strings.sellStepInfo, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorMessage = null },
                label = { Text(strings.sellTitleLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sell_title_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() }; errorMessage = null },
                    label = { Text(strings.sellPriceLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sell_price_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text(strings.sellQtyLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.sellDescLabel) },
                minLines = 3,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10); errorMessage = null },
                label = { Text(strings.sellPhoneLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sell_phone_input"),
                shape = RoundedCornerShape(12.dp)
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            val isCheckingAny = isProcessingPhotos || photoItems.any { it.isChecking }
            Button(
                enabled = !isCheckingAny && !isSubmitting,
                onClick = {
                    val priceVal = priceText.toLongOrNull() ?: 0L
                    val hasRejectedPhoto = photoItems.any { it.status == ModerationStatus.REJECTED }
                    when {
                        photoItems.isEmpty() -> {
                            errorMessage = "कृपया कम से कम 1 फोटो अपलोड करें (नियम: Min 1, Max 6)"
                        }
                        hasRejectedPhoto -> {
                            errorMessage = if (lang == AppLanguage.EN) {
                                "Please remove Rejected non-farming photo(s) before publishing."
                            } else {
                                "गलत (Rejected) फोटो हटाएं — केवल किसान के सामान की फोटो ही डाल सकते हैं।"
                            }
                        }
                        location.state.isBlank() || location.district.isBlank() || location.village.isBlank() -> {
                            errorMessage = "कृपया राज्य, ज़िला और गाँव का नाम भरें"
                        }
                        title.isBlank() -> {
                            errorMessage = "कृपया सामान का नाम लिखें"
                        }
                        priceVal <= 0L -> {
                            errorMessage = "कृपया सही कीमत (₹) लिखें"
                        }
                        phone.length != 10 -> {
                            errorMessage = "कृपया 10 अंकों का मोबाइल नंबर लिखें"
                        }
                        else -> {
                            isSubmitting = true
                            val unit = if (mode == ListingMode.RENT) "प्रति घंटा" else "कुल कीमत"
                            val normalizedLoc = location.copy(
                                state = location.state.trim(),
                                district = location.district.trim(),
                                block = location.block.trim().ifBlank { location.district.trim() },
                                panchayat = location.panchayat.trim().ifBlank { location.village.trim() },
                                village = location.village.trim()
                            )
                            onPublish(
                                title.trim(),
                                category,
                                mode,
                                priceVal,
                                unit,
                                quantity.trim(),
                                description.trim().ifBlank { "किसान द्वारा सीधा विज्ञापन" },
                                phone,
                                normalizedLoc,
                                photoItems.map { it.dataUri }
                            ) {
                                isSubmitting = false
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_ad_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isSubmitting || isCheckingAny) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (lang == AppLanguage.EN) "Verifying..." else "AI जांच हो रही है...",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Text(strings.postAdNow, style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
