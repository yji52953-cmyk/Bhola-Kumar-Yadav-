package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.IndiaStatesDirectory
import com.example.data.ListingMode
import com.example.data.MarketplaceListing
import com.example.data.SampleData
import com.example.data.VillageLocation
import com.example.localization.UiStrings
import com.example.ui.theme.CallGreen
import com.example.ui.theme.PoppinsNumberFont
import com.example.ui.theme.SoldRed
import com.example.ui.theme.WhatsAppGreen
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

fun formatIndianRupees(amount: Long): String {
    val formatter = DecimalFormat("##,##,###", DecimalFormatSymbols(Locale("en", "IN")))
    return "₹${formatter.format(amount)}"
}

fun launchDialer(context: Context, phone: String) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "Phone dialer unavailable", Toast.LENGTH_SHORT).show() }
}

fun launchWhatsApp(context: Context, phone: String, itemTitle: String) {
    val digits = phone.filter { it.isDigit() }.let { if (it.length == 10) "91$it" else it }
    val encodedMsg = Uri.encode("नमस्ते, मुझे किसान बाज़ार पर आपका विज्ञापन '$itemTitle' देखना है।")
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$encodedMsg"))
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "WhatsApp / Browser unavailable", Toast.LENGTH_SHORT).show() }
}

fun launchDirections(context: Context, lat: Double, lng: Double, label: String) {
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
    val intent = Intent(Intent.ACTION_VIEW, uri)
    runCatching { context.startActivity(intent) }.onFailure {
        val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
            .onFailure { Toast.makeText(context, "Maps unavailable", Toast.LENGTH_SHORT).show() }
    }
}

fun launchEmail(context: Context, email: String, subject: String = "Smart Kisan Bazaar Support") {
    val uri = Uri.parse("mailto:$email?subject=${Uri.encode(subject)}")
    val intent = Intent(Intent.ACTION_SENDTO, uri)
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "Email app unavailable: $email", Toast.LENGTH_LONG).show() }
}

@Composable
fun ListingPhoto(
    listing: MarketplaceListing,
    modifier: Modifier = Modifier,
    photoIndex: Int = 0
) {
    val uri = listing.photoUris.getOrNull(photoIndex)
    if (uri != null) {
        AsyncImage(
            model = decodePhotoModel(uri),
            contentDescription = listing.titleHi,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        val resId = when (listing.drawableKey) {
            "img_tractor_sample" -> R.drawable.img_tractor_sample
            "img_livestock_cow" -> R.drawable.img_livestock_cow
            "img_seeds_fertilizer" -> R.drawable.img_seeds_fertilizer
            else -> R.drawable.img_crop_wheat
        }
        Image(
            painter = painterResource(id = resId),
            contentDescription = listing.titleHi,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun MarketplaceGridCard(
    listing: MarketplaceListing,
    userLat: Double,
    userLng: Double,
    strings: UiStrings,
    lang: AppLanguage,
    onCardClick: () -> Unit,
    onToggleSave: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val distKm = remember(listing.latitude, listing.longitude, userLat, userLng) {
        listing.distanceKmFrom(userLat, userLng)
    }
    val title = if (lang == AppLanguage.EN) listing.titleEn else listing.titleHi

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("listing_card_${listing.id}")
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.22f)
            ) {
                ListingPhoto(
                    listing = listing,
                    modifier = Modifier.fillMaxSize()
                )
                // Category / Rent pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = if (listing.mode == ListingMode.RENT) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                    }
                ) {
                    Text(
                        text = if (listing.mode == ListingMode.RENT) {
                            if (lang == AppLanguage.EN) "RENT" else "किराया"
                        } else {
                            if (lang == AppLanguage.EN) listing.category.labelEn else listing.category.labelHi
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Heart save icon with full 48dp touch target
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("save_btn_${listing.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.88f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (listing.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Save listing",
                            tint = if (listing.isSaved) SoldRed else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = formatIndianRupees(listing.priceRupees),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = PoppinsNumberFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
                Text(
                    text = listing.priceUnitHi,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${listing.village} • $distKm ${strings.kmAway}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onCall,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("call_btn_${listing.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = strings.callSeller,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (lang == AppLanguage.EN) "Call" else "कॉल",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onWhatsApp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("whatsapp_btn_${listing.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = strings.whatsappChat,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "WA",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailBottomSheet(
    listing: MarketplaceListing,
    userLocation: VillageLocation,
    strings: UiStrings,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onToggleSave: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onDirections: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val distKm = listing.distanceKmFrom(userLocation.latitude, userLocation.longitude)
    val pageCount = if (listing.photoUris.isNotEmpty()) listing.photoUris.size else 1
    val pagerState = rememberPagerState(pageCount = { pageCount })

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    ListingPhoto(
                        listing = listing,
                        photoIndex = page,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (pageCount > 1) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/$pageCount",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.9f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (listing.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Save",
                            tint = if (listing.isSaved) SoldRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatIndianRupees(listing.priceRupees)} (${listing.priceUnitHi})",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PoppinsNumberFont),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (lang == AppLanguage.EN) listing.titleEn else listing.titleHi,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "$distKm ${strings.kmAway}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "मात्रा / स्थिति: ${listing.quantityHi}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = listing.descriptionHi,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "विक्रेता: ${listing.sellerName} (+91 ${listing.phone})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "ग्राम ${listing.village}, पंचायत ${listing.panchayat}, ब्लॉक ${listing.block}, ${listing.district}, ${listing.state}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onDirections,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.directionsBtn)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCall,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.callSeller, style = MaterialTheme.typography.titleSmall)
                }
                Button(
                    onClick = onWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.whatsappChat, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CascadingRuralLocationPicker(
    selectedLocation: VillageLocation,
    onLocationSelected: (VillageLocation) -> Unit,
    onGpsClick: () -> Unit,
    gpsButtonLabel: String,
    modifier: Modifier = Modifier,
    isDetectingGps: Boolean = false,
    strings: UiStrings? = null
) {
    val allStates = remember { IndiaStatesDirectory.allStateNames() }
    val districts = remember(selectedLocation.state) {
        IndiaStatesDirectory.districtsForState(selectedLocation.state)
    }
    val blocks = remember(selectedLocation.state, selectedLocation.district) {
        SampleData.blocks(selectedLocation.state, selectedLocation.district)
    }
    val panchayats = remember(selectedLocation.state, selectedLocation.district, selectedLocation.block) {
        SampleData.panchayats(selectedLocation.state, selectedLocation.district, selectedLocation.block)
    }
    val villages = remember(
        selectedLocation.state,
        selectedLocation.district,
        selectedLocation.block,
        selectedLocation.panchayat
    ) {
        SampleData.villages(
            selectedLocation.state,
            selectedLocation.district,
            selectedLocation.block,
            selectedLocation.panchayat
        )
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Dedicated Current Location Box
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("current_location_box")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings?.currentLocationBoxTitle ?: "वर्तमान लोकेशन (Current Location)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings?.currentLocationBoxSubtitle
                                ?: "ऐप अपने आप GPS से आपका राज्य, ज़िला, ब्लॉक और गाँव भर देगा",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isDetectingGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings?.currentLocationDetecting ?: "आपकी वर्तमान लोकेशन खोजी जा रही है...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedLocation.fullLabel().ifBlank {
                                    strings?.currentLocationTapToDetect ?: "नीचे बटन दबाकर ऑटो लोकेशन लें"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onGpsClick,
                    enabled = !isDetectingGps,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("gps_detect_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(gpsButtonLabel, style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        Text(
            text = strings?.orSelectManual ?: "या अपना राज्य, ज़िला, ब्लॉक, पंचायत व गाँव लिखें / चुनें",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        EditableRuralLocationField(
            label = strings?.stateLabel ?: "राज्य / केंद्र शासित प्रदेश (State)",
            value = selectedLocation.state,
            options = allStates,
            onValueChange = { typedState ->
                val (lat, lng) = IndiaStatesDirectory.coordinatesForStateOrNearest(
                    stateName = typedState,
                    districtName = selectedLocation.district,
                    fallbackLat = selectedLocation.latitude,
                    fallbackLng = selectedLocation.longitude
                )
                onLocationSelected(
                    selectedLocation.copy(
                        state = typedState,
                        latitude = lat,
                        longitude = lng
                    )
                )
            },
            onOptionSelected = { pickedState ->
                val d = IndiaStatesDirectory.districtsForState(pickedState).firstOrNull().orEmpty()
                val sampleVillage = SampleData.indianVillages.firstOrNull { it.state == pickedState }
                if (sampleVillage != null) {
                    onLocationSelected(sampleVillage)
                } else {
                    val (lat, lng) = IndiaStatesDirectory.coordinatesForStateOrNearest(
                        stateName = pickedState,
                        districtName = d,
                        fallbackLat = selectedLocation.latitude,
                        fallbackLng = selectedLocation.longitude
                    )
                    onLocationSelected(
                        selectedLocation.copy(
                            state = pickedState,
                            district = d,
                            block = "",
                            panchayat = "",
                            village = "",
                            latitude = lat,
                            longitude = lng
                        )
                    )
                }
            },
            modifier = Modifier.testTag("location_state_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditableRuralLocationField(
                label = strings?.districtLabel ?: "ज़िला (District)",
                value = selectedLocation.district,
                options = districts,
                onValueChange = { typedDist ->
                    onLocationSelected(selectedLocation.copy(district = typedDist))
                },
                onOptionSelected = { pickedDist ->
                    val sampleVillage = SampleData.indianVillages.firstOrNull {
                        it.state == selectedLocation.state && it.district == pickedDist
                    }
                    if (sampleVillage != null) {
                        onLocationSelected(sampleVillage)
                    } else {
                        val (lat, lng) = IndiaStatesDirectory.coordinatesForStateOrNearest(
                            stateName = selectedLocation.state,
                            districtName = pickedDist,
                            fallbackLat = selectedLocation.latitude,
                            fallbackLng = selectedLocation.longitude
                        )
                        onLocationSelected(
                            selectedLocation.copy(
                                district = pickedDist,
                                block = "",
                                panchayat = "",
                                village = "",
                                latitude = lat,
                                longitude = lng
                            )
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("location_district_input")
            )

            EditableRuralLocationField(
                label = strings?.blockLabel ?: "ब्लॉक / तहसील (Block)",
                value = selectedLocation.block,
                options = blocks,
                onValueChange = { typedBlock ->
                    onLocationSelected(selectedLocation.copy(block = typedBlock))
                },
                onOptionSelected = { pickedBlock ->
                    val sampleVillage = SampleData.indianVillages.firstOrNull {
                        it.state == selectedLocation.state &&
                            it.district == selectedLocation.district &&
                            it.block == pickedBlock
                    }
                    if (sampleVillage != null) {
                        onLocationSelected(sampleVillage)
                    } else {
                        onLocationSelected(selectedLocation.copy(block = pickedBlock))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("location_block_input")
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditableRuralLocationField(
                label = strings?.panchayatLabel ?: "ग्राम पंचायत (Panchayat)",
                value = selectedLocation.panchayat,
                options = panchayats,
                onValueChange = { typedPanchayat ->
                    onLocationSelected(selectedLocation.copy(panchayat = typedPanchayat))
                },
                onOptionSelected = { pickedPanchayat ->
                    val sampleVillage = SampleData.indianVillages.firstOrNull {
                        it.state == selectedLocation.state &&
                            it.district == selectedLocation.district &&
                            it.block == selectedLocation.block &&
                            it.panchayat == pickedPanchayat
                    }
                    if (sampleVillage != null) {
                        onLocationSelected(sampleVillage)
                    } else {
                        onLocationSelected(selectedLocation.copy(panchayat = pickedPanchayat))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("location_panchayat_input")
            )

            EditableRuralLocationField(
                label = strings?.villageLabel ?: "गाँव / शहर (Village)",
                value = selectedLocation.village,
                options = villages.map { it.village },
                onValueChange = { typedVillage ->
                    onLocationSelected(selectedLocation.copy(village = typedVillage))
                },
                onOptionSelected = { pickedVillage ->
                    val match = villages.find { it.village == pickedVillage }
                    if (match != null) {
                        onLocationSelected(match)
                    } else {
                        onLocationSelected(selectedLocation.copy(village = pickedVillage))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("location_village_input")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditableRuralLocationField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val filteredOptions = remember(value, options) {
        val q = value.trim()
        if (q.isBlank()) {
            options
        } else {
            val matched = options.filter { it.contains(q, ignoreCase = true) }
            matched.ifEmpty { options }
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded && filteredOptions.isNotEmpty(),
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
            },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = {
                if (options.isNotEmpty()) {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable)
        )
        if (filteredOptions.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                filteredOptions.take(40).forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, style = MaterialTheme.typography.bodyMedium) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    currentLocation: VillageLocation,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onConfirm: (VillageLocation) -> Unit,
    onGpsDetect: (onResult: (VillageLocation?) -> Unit) -> Unit,
    isDetectingGps: Boolean = false
) {
    var draft by remember(currentLocation) { mutableStateOf(currentLocation) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.locationSetupTitle,
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            CascadingRuralLocationPicker(
                selectedLocation = draft,
                onLocationSelected = { draft = it },
                onGpsClick = {
                    onGpsDetect { detected ->
                        if (detected != null) {
                            draft = detected
                        }
                    }
                },
                gpsButtonLabel = strings.detectGps,
                isDetectingGps = isDetectingGps,
                strings = strings
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (draft.state.isNotBlank() && draft.district.isNotBlank() && draft.village.isNotBlank()) {
                        val normalized = draft.copy(
                            block = draft.block.ifBlank { draft.district },
                            panchayat = draft.panchayat.ifBlank { draft.village }
                        )
                        onConfirm(normalized)
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sheet_confirm_location_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.confirmLocation, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
