package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ListingCategory
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.example.data.VillageLocation
import com.example.localization.UiStrings
import com.example.ui.theme.CallGreen
import com.example.ui.theme.HarvestGreen
import com.example.ui.theme.PoppinsNumberFont
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.TealCrop
import com.example.ui.theme.WhatsAppGreen
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VillageMapModal(
    listings: List<MarketplaceListing>,
    userLocation: VillageLocation,
    strings: UiStrings,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    var mapFilter by remember { mutableStateOf(ListingCategory.ALL) }
    val activeListings = remember(listings, mapFilter) {
        listings.filter { !it.isSold && it.moderationStatus == ModerationStatus.APPROVED }
            .filter { mapFilter == ListingCategory.ALL || it.category == mapFilter }
    }
    var selectedListing by remember(activeListings) {
        mutableStateOf(
            activeListings.minByOrNull { it.distanceKmFrom(userLocation.latitude, userLocation.longitude) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEDF3E5))
            .safeDrawingPadding()
    ) {
        // Top Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("map_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (lang == AppLanguage.EN) "Nearby Village Live Map" else "आस-पास के गाँव का लाइव मैप",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "केंद्र: ${userLocation.shortLabel()} • ${activeListings.size} सामान उपलब्ध",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val mapCats = listOf(
                        ListingCategory.ALL,
                        ListingCategory.MACHINERY,
                        ListingCategory.LIVESTOCK,
                        ListingCategory.CROPS,
                        ListingCategory.LAND
                    )
                    items(mapCats) { cat ->
                        FilterChip(
                            selected = mapFilter == cat,
                            onClick = { mapFilter = cat },
                            label = {
                                Text(if (lang == AppLanguage.EN) cat.labelEn else cat.labelHi)
                            }
                        )
                    }
                }
            }
        }

        // Interactive Canvas Map
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val centerX = widthPx / 2f
            val centerY = heightPx / 2f
            val maxRadius = minOf(widthPx, heightPx) * 0.43f

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Rural fields subtle grid
                val gridStep = 72f
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = Color(0xFFDDE7D0),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.5f
                    )
                    x += gridStep
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color(0xFFDDE7D0),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f
                    )
                    y += gridStep
                }

                // Rural village roads
                drawLine(
                    color = Color(0xFFDCC9A8),
                    start = Offset(0f, centerY * 0.72f),
                    end = Offset(size.width, centerY * 1.25f),
                    strokeWidth = 10f
                )
                drawLine(
                    color = Color(0xFFDCC9A8),
                    start = Offset(centerX * 0.85f, 0f),
                    end = Offset(centerX * 1.15f, size.height),
                    strokeWidth = 10f
                )

                // Concentric distance rings
                val ringFractions = listOf(0.32f, 0.65f, 0.98f)
                ringFractions.forEach { frac ->
                    drawCircle(
                        color = Color(0xFF2E7D32).copy(alpha = 0.28f),
                        radius = maxRadius * frac,
                        center = Offset(centerX, centerY),
                        style = Stroke(
                            width = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    )
                }
            }

            // Distance labels
            Text(
                text = "2 किमी",
                style = MaterialTheme.typography.labelSmall,
                color = HarvestGreen,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-maxRadius * 0.32f / density.density).dp)
            )
            Text(
                text = "10 किमी",
                style = MaterialTheme.typography.labelSmall,
                color = HarvestGreen,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-maxRadius * 0.65f / density.density).dp)
            )

            // Center Farmer Pin
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(3.dp, Color.White),
                    shadowElevation = 6.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Your village",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = userLocation.village,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Listing Pins positioned radially by real bearing & log-scaled distance
            val pinHalfPx = with(density) { 24.dp.toPx() }
            activeListings.forEachIndexed { index, listing ->
                val distKm = listing.distanceKmFrom(userLocation.latitude, userLocation.longitude)
                val dLat = listing.latitude - userLocation.latitude
                val dLng = listing.longitude - userLocation.longitude
                val angle = if (dLat == 0.0 && dLng == 0.0) {
                    (index * 1.1)
                } else {
                    atan2(dLat, dLng) + (index % 3) * 0.14
                }
                val normDist = ((ln(distKm + 1.0) / ln(60.0)).coerceIn(0.18, 0.94)).toFloat()
                val r = maxRadius * normDist
                val pinX = (centerX + r * cos(angle).toFloat() - pinHalfPx).roundToInt()
                val pinY = (centerY - r * sin(angle).toFloat() - pinHalfPx).roundToInt()

                val isSelected = selectedListing?.id == listing.id
                val pinColor = when (listing.category) {
                    ListingCategory.MACHINERY -> SaffronAccent
                    ListingCategory.LIVESTOCK -> Color(0xFF6D4C41)
                    ListingCategory.CROPS -> HarvestGreen
                    ListingCategory.LAND -> TealCrop
                    else -> MaterialTheme.colorScheme.primary
                }
                val pinIcon = when (listing.category) {
                    ListingCategory.MACHINERY -> Icons.Default.Agriculture
                    ListingCategory.LIVESTOCK -> Icons.Default.Pets
                    ListingCategory.CROPS -> Icons.Default.Grass
                    ListingCategory.LAND -> Icons.Default.Landscape
                    else -> Icons.Default.Storefront
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset { IntOffset(pinX, pinY) }
                        .testTag("map_pin_${listing.id}")
                        .clickable { selectedListing = listing }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pinColor,
                        border = BorderStroke(if (isSelected) 3.dp else 2.dp, if (isSelected) Color.Yellow else Color.White),
                        shadowElevation = if (isSelected) 10.dp else 4.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = pinIcon,
                                contentDescription = listing.titleHi,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) Color(0xFF1B2118) else Color.White,
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = formatIndianRupees(listing.priceRupees),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = PoppinsNumberFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isSelected) Color.White else pinColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Bottom Selected Pin Card
        val current = selectedListing
        if (current != null) {
            val distKm = current.distanceKmFrom(userLocation.latitude, userLocation.longitude)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ListingPhoto(
                            listing = current,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${formatIndianRupees(current.priceRupees)} • ${current.priceUnitHi}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PoppinsNumberFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (lang == AppLanguage.EN) current.titleEn else current.titleHi,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ग्राम ${current.village} (${current.block}) • $distKm ${strings.kmAway}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                launchDirections(context, current.latitude, current.longitude, current.village)
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("map_directions_btn"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (lang == AppLanguage.EN) "Directions" else "रास्ता",
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = { launchDialer(context, current.phone) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (lang == AppLanguage.EN) "Call" else "कॉल", maxLines = 1)
                        }
                        Button(
                            onClick = { launchWhatsApp(context, current.phone, current.titleHi) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WA", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
