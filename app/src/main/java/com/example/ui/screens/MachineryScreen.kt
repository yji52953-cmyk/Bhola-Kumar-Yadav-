package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ListingCategory
import com.example.data.ListingMode
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.example.data.VillageLocation
import com.example.localization.UiStrings
import com.example.ui.components.MarketplaceGridCard
import com.example.ui.components.launchDialer
import com.example.ui.components.launchWhatsApp

@Composable
fun MachineryScreen(
    allListings: List<MarketplaceListing>,
    userLocation: VillageLocation,
    selectedMode: ListingMode?,
    strings: UiStrings,
    lang: AppLanguage,
    onSelectMode: (ListingMode?) -> Unit,
    onListingClick: (MarketplaceListing) -> Unit,
    onToggleSave: (MarketplaceListing) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val machineryList = allListings
        .filter { !it.isSold && it.moderationStatus == ModerationStatus.APPROVED && it.category == ListingCategory.MACHINERY }
        .filter { selectedMode == null || it.mode == selectedMode }
        .sortedBy { it.distanceKmFrom(userLocation.latitude, userLocation.longitude) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (lang == AppLanguage.EN) "Farm Machinery (Buy & Rent)" else "खेती की मशीनरी (खरीदें या किराए पर लें)",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "ट्रैक्टर, हार्वेस्टर, थ्रेशर, रोटावेटर — घंटे और एकड़ के हिसाब से किराए पर",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedMode == null,
                onClick = { onSelectMode(null) },
                label = { Text(if (lang == AppLanguage.EN) "All" else "सभी", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("machinery_all_chip")
            )
            FilterChip(
                selected = selectedMode == ListingMode.SELL,
                onClick = { onSelectMode(ListingMode.SELL) },
                label = { Text(if (lang == AppLanguage.EN) "Buy" else "खरीदें", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("machinery_buy_chip")
            )
            FilterChip(
                selected = selectedMode == ListingMode.RENT,
                onClick = { onSelectMode(ListingMode.RENT) },
                label = { Text(if (lang == AppLanguage.EN) "Rent (Hr/Acre)" else "किराए पर (घंटा/एकड़)", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("machinery_rent_chip")
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(machineryList, key = { it.id }) { item ->
                MarketplaceGridCard(
                    listing = item,
                    userLat = userLocation.latitude,
                    userLng = userLocation.longitude,
                    strings = strings,
                    lang = lang,
                    onCardClick = { onListingClick(item) },
                    onToggleSave = { onToggleSave(item) },
                    onCall = { launchDialer(context, item.phone) },
                    onWhatsApp = { launchWhatsApp(context, item.phone, item.titleHi) }
                )
            }
        }
    }
}
