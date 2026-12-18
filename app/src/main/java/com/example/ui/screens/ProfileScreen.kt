package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.example.data.local.UserSession
import com.example.localization.UiStrings
import com.example.ui.components.ListingPhoto
import com.example.ui.components.formatIndianRupees
import com.example.ui.components.launchDialer
import com.example.ui.components.launchEmail
import com.example.ui.components.launchWhatsApp
import com.example.ui.theme.CallGreen
import com.example.ui.theme.PoppinsNumberFont
import com.example.ui.theme.SoldRed
import com.example.ui.theme.WhatsAppGreen

@Composable
fun ProfileScreen(
    session: UserSession,
    allListings: List<MarketplaceListing>,
    strings: UiStrings,
    onToggleSold: (MarketplaceListing) -> Unit,
    onDeleteListing: (String) -> Unit,
    onRecheckModeration: (MarketplaceListing) -> Unit = {},
    onToggleSave: (MarketplaceListing) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onListingClick: (MarketplaceListing) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showMyAds by remember { mutableStateOf(true) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val myAds = remember(allListings) { allListings.filter { it.isUserCreated } }
    val savedAds = remember(allListings) { allListings.filter { it.isSaved } }
    val displayed = if (showMyAds) myAds else savedAds

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.changeLanguage) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (session.language == lang) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChangeLanguage(lang)
                                    showLanguageDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${lang.nativeLabel} (${lang.subtitle})", style = MaterialTheme.typography.titleSmall)
                                if (session.language == lang) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(if (session.language == AppLanguage.EN) "Close" else "बंद करें")
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = {
                Text(
                    text = if (session.language == AppLanguage.EN) "Terms & Conditions" else "नियम एवं शर्तें (Terms & Conditions)",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (session.language == AppLanguage.EN) {
                            """
                            1. Farmer-Only Marketplace: Smart Kisan Bazaar is strictly for genuine agricultural items — crops, grains, vegetables, tractors/farm machinery, livestock (cow, buffalo, goat), farmland, and certified seeds/fertilizers.
                            2. No Inappropriate or Fake Content: Uploading non-farming photos, random selfies, spam, abusive words, misleading prices, or inappropriate images is strictly prohibited. Such ads are automatically Rejected or placed in Pending review.
                            3. Direct Farmer Trade: Buyers and sellers communicate and verify goods directly before payment or delivery.
                            4. AI Crop & Livestock Doctor Disclaimer: AI Doctor advice is supportive guidance; for critical crop loss or severe animal illness, please consult your nearest Krishi Vigyan Kendra or Government Veterinary Officer (1962).
                            5. Privacy & Security: Your mobile number and village location are used only to show nearby listings and enable buyer calls/WhatsApp.
                            """.trimIndent()
                        } else {
                            """
                            1. केवल किसान बाज़ार नियम: स्मार्ट किसान बाज़ार में सिर्फ खेती से जुड़ा सामान (फसल, अनाज, ट्रैक्टर/मशीनरी, गाय-भैंस-बकरी, खेत की ज़मीन और खाद-बीज) ही बेचा या किराए पर दिया जा सकता है।
                            2. गलत फोटो व सामग्री पर रोक: गैर-कृषि सामान, अश्लील/गलत फोटो, फर्जी विज्ञापन या गलत जानकारी डालना सख्त मना है। ऐसा करने पर विज्ञापन तुरंत अस्वीकृत (Rejected) या समीक्षा (Pending) में डाल दिया जाएगा और बाज़ार में नहीं दिखेगा।
                            3. सीधी खरीद-बिक्री की जिम्मेदारी: खरीदार और विक्रेता आपसी बातचीत व सामान की जांच के बाद ही लेन-देन करें।
                            4. AI डॉक्टर सलाह: AI फसल और पशु डॉक्टर प्रारंभिक मार्गदर्शन देते हैं। गंभीर स्थिति में नजदीकी कृषि विज्ञान केंद्र (KVK) या पशु चिकित्सक (1962) से अवश्य मिलें।
                            5. गोपनीयता व सुरक्षा: आपका मोबाइल नंबर व गाँव का पता केवल पास के खरीदारों को दिखाने और संपर्क के लिए उपयोग होता है।
                            """.trimIndent()
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showTermsDialog = false }) {
                    Text(if (session.language == AppLanguage.EN) "I Understand" else "मैं सहमत हूँ")
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = {
                Text(
                    text = if (session.language == AppLanguage.EN) "Help & Support Guide" else "सहायता केंद्र (Help & FAQ)",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (session.language == AppLanguage.EN) {
                            """
                            • Why is my ad Pending or Rejected?
                              Only farming-related photos and genuine descriptions are approved. If a photo is unclear or unrelated, please delete it and upload a clear farm photo.
                            • How to set Current Location?
                              Tap the Village bar at the top -> Tap 'Auto-Detect Current Location (GPS)' or type your State, District, Block, Panchayat, and Village manually.
                            • Need direct assistance? Contact us anytime:
                            """.trimIndent()
                        } else {
                            """
                            • मेरा विज्ञापन Pending या Rejected क्यों दिखा रहा है?
                              ऐप में केवल किसान के सामान (फसल, ट्रैक्टर, पशु, खाद-बीज, ज़मीन) की असली फोटो ही स्वीकृत होती हैं। गलत या धुंधली फोटो होने पर विज्ञापन Pending/Rejected दिखता है।
                            • अपने गाँव की सही लोकेशन कैसे बदलें?
                              ऊपर गाँव के नाम पर दबाएं -> 'वर्तमान लोकेशन' बॉक्स से GPS चलाएं या अपना राज्य, ज़िला, ब्लॉक व गाँव खुद लिखें।
                            • सीधी सहायता के लिए संपर्क करें:
                            """.trimIndent()
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = { launchDialer(context, "9572356537") },
                        colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call Help Desk: 9572356537")
                    }
                    Button(
                        onClick = { launchWhatsApp(context, "9572356537", "स्मार्ट किसान बाज़ार सहायता") },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp: 9572356537")
                    }
                    OutlinedButton(
                        onClick = { launchEmail(context, "bahaigamarbhola@gmail.com") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("bahaigamarbhola@gmail.com")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(if (session.language == AppLanguage.EN) "Close" else "बंद करें")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.farmerName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = if (session.phoneNumber.isNotBlank()) {
                                "+91 ${session.phoneNumber}"
                            } else {
                                "Kisan Bazaar Cloud Account"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clickable(onClick = onOpenLocationPicker)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = session.location.shortLabel(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFFD54F)
                            )
                        }
                    }
                }
            }
        }

        // Quick Settings & Helpline Cards
        item {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("change_language_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Translate, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.changeLanguage, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("logout_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logoutLabel)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.logoutLabel)
                    }
                }

                // Kisan Helpline Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.helplineTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { launchDialer(context, "18001801551") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("किसान कॉल 1551", maxLines = 1)
                            }
                            Button(
                                onClick = { launchDialer(context, "1962") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("पशु सेवा 1962", maxLines = 1)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.helpDeskLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { launchDialer(context, "9572356537") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("helpline_call_custom"),
                                colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "Call Helpline 9572356537", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("9572356537", maxLines = 1)
                            }
                            Button(
                                onClick = { launchWhatsApp(context, "9572356537", "किसान बाज़ार सहायता") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("helpline_whatsapp_custom"),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = "WhatsApp Helpline 9572356537", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("WhatsApp", maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { launchEmail(context, "bahaigamarbhola@gmail.com") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("helpline_email_support"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = "Email Support", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("bahaigamarbhola@gmail.com", maxLines = 1)
                        }
                    }
                }

                // Tabs: My Ads / Saved Ads
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = showMyAds,
                        onClick = { showMyAds = true },
                        label = { Text("${strings.myAds} (${myAds.size})", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("profile_my_ads_tab")
                    )
                    FilterChip(
                        selected = !showMyAds,
                        onClick = { showMyAds = false },
                        label = { Text("${strings.savedAds} (${savedAds.size})", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("profile_saved_ads_tab")
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (showMyAds) strings.noMyAdsText else strings.noSavedAdsText,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (showMyAds) strings.noMyAdsSubtext else strings.noSavedAdsSubtext,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(displayed, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { onListingClick(item) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ListingPhoto(
                                listing = item,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = formatIndianRupees(item.priceRupees),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = PoppinsNumberFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (item.isSold) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SoldRed
                                        ) {
                                            Text(
                                                text = strings.soldTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (item.isUserCreated) {
                                        val (badgeColor, badgeText, badgeIcon) = when (item.moderationStatus) {
                                            ModerationStatus.APPROVED -> Triple(
                                                CallGreen,
                                                if (session.language == AppLanguage.EN) "Approved" else "स्वीकृत",
                                                Icons.Default.CheckCircle
                                            )
                                            ModerationStatus.PENDING -> Triple(
                                                Color(0xFFE65100),
                                                if (session.language == AppLanguage.EN) "Pending" else "Pending / जांच",
                                                Icons.Default.HourglassTop
                                            )
                                            ModerationStatus.REJECTED -> Triple(
                                                SoldRed,
                                                if (session.language == AppLanguage.EN) "Rejected" else "Rejected / अस्वीकृत",
                                                Icons.Default.ErrorOutline
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = badgeColor,
                                            modifier = Modifier.testTag("ad_mod_badge_${item.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = badgeIcon,
                                                    contentDescription = badgeText,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = badgeText,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(item.titleHi, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${item.village}, ${item.block}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.isUserCreated && item.moderationStatus != ModerationStatus.APPROVED && item.moderationReason.isNotBlank()) {
                                    Text(
                                        text = item.moderationReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.moderationStatus == ModerationStatus.REJECTED) SoldRed else Color(0xFFE65100),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        if (showMyAds) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (item.moderationStatus == ModerationStatus.APPROVED) {
                                    OutlinedButton(
                                        onClick = { onToggleSold(item) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("mark_sold_${item.id}"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (item.isSold) strings.markUnsold else strings.markSold)
                                    }
                                } else if (item.moderationStatus == ModerationStatus.PENDING) {
                                    OutlinedButton(
                                        onClick = { onRecheckModeration(item) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("recheck_ad_${item.id}"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (session.language == AppLanguage.EN) "Re-check AI" else "AI जांच करें")
                                    }
                                }
                                Button(
                                    onClick = { onDeleteListing(item.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("delete_ad_${item.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SoldRed),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.deleteAd)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onToggleSave(item) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Favorite, contentDescription = null, tint = SoldRed)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.removeSavedLabel)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Footer: Terms & Conditions and Help
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider()
                Text(
                    text = if (session.language == AppLanguage.EN) {
                        "Legal & Assistance"
                    } else {
                        "नियम, शर्तें और सहायता (Terms & Help)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showTermsDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("profile_terms_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Terms and Conditions",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (session.language == AppLanguage.EN) "Terms & Rules" else "नियम एवं शर्तें",
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("profile_help_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Help and Support",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (session.language == AppLanguage.EN) "Help & FAQ" else "सहायता (Help)",
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
