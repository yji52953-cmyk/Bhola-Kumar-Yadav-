package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.KisanAiRepository
import com.example.ai.configureAppCheck
import com.example.auth.GoogleAuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutWithCredentialManager
import com.example.data.KisanRepository
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.example.data.VillageLocation
import com.example.data.local.KisanDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.UserSession
import com.example.data.remote.KisanFirestoreRepository
import com.example.localization.AppStrings
import com.example.ui.components.ListingDetailBottomSheet
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.VillageMapModal
import com.example.ui.components.detectCurrentVillageLocation
import com.example.ui.components.launchDialer
import com.example.ui.components.launchDirections
import com.example.ui.components.launchWhatsApp
import com.example.ui.screens.AiDoctorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.MachineryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SeedsFertilizersScreen
import com.example.ui.screens.SellFormScreen
import com.example.ui.screens.VillageLocationSetupScreen
import com.example.ui.theme.KisanBazaarTheme
import com.example.ui.theme.SaffronAccent
import com.example.viewmodel.CloudSyncState
import com.example.viewmodel.KisanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_SEEDS = "seeds"
const val ROUTE_DOCTOR = "doctor"
const val ROUTE_MACHINERY = "machinery"
const val ROUTE_PROFILE = "profile"
const val ROUTE_SELL = "sell"
const val ROUTE_MAP = "map"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            KisanBazaarTheme {
                KisanBazaarApp()
            }
        }
    }
}

@Composable
fun KisanBazaarApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPreferences = remember(context) { UserPreferences(context.applicationContext) }
    val localSession by userPreferences.sessionFlow.collectAsStateWithLifecycle(initialValue = UserSession())

    if (!localSession.hasSelectedLanguage) {
        LanguageSelectionScreen(
            onSelectLanguage = { lang ->
                scope.launch { userPreferences.setLanguage(lang) }
            }
        )
        return
    }

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    if (currentUser == null) {
        GoogleAuthScreen(
            language = localSession.language,
            onAuthSuccess = {}
        )
        return
    }

    val user = currentUser!!
    key(user.uid) {
        KisanBazaarSignedInContent(
            user = user,
            localSession = localSession
        )
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun KisanBazaarSignedInContent(
    user: FirebaseUser,
    localSession: UserSession
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KisanViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val localRepo = KisanRepository(
                    KisanDatabase.getInstance(app).listingDao(),
                    UserPreferences(app)
                )
                val firestoreRepo = KisanFirestoreRepository(db)
                KisanViewModel(
                    localRepository = localRepo,
                    firestoreRepository = firestoreRepo,
                    aiRepository = KisanAiRepository(),
                    currentUserId = user.uid,
                    initialLanguage = localSession.language,
                    defaultDisplayName = user.displayName ?: "किसान भाई"
                )
            }
        }
    )

    val cloudProfileState by viewModel.cloudProfileState.collectAsStateWithLifecycle()
    val session by viewModel.userSession.collectAsStateWithLifecycle()
    val allListings by viewModel.allListings.collectAsStateWithLifecycle()
    val filteredListings by viewModel.filteredMarketplaceListings.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val typoHint by viewModel.typoCorrectionHint.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val machineryMode by viewModel.machineryModeFilter.collectAsStateWithLifecycle()
    val aiSearchState by viewModel.aiSearchState.collectAsStateWithLifecycle()
    val aiDoctorState by viewModel.aiDoctorState.collectAsStateWithLifecycle()
    val doctorLogs by viewModel.doctorLogs.collectAsStateWithLifecycle()
    val cloudError by viewModel.cloudError.collectAsStateWithLifecycle()

    LaunchedEffect(cloudError) {
        val msg = cloudError
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearCloudError()
        }
    }

    when (val profileState = cloudProfileState) {
        is CloudSyncState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "प्रोफ़ाइल लोड हो रही है...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            return
        }

        is CloudSyncState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .safeDrawingPadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "डेटा लोड करने में समस्या आई",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = profileState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { signOutWithCredentialManager(credentialManager, scope) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("लॉग आउट / पुनः साइन इन करें")
                        }
                    }
                }
            }
            return
        }

        is CloudSyncState.Ready -> {
            if (profileState.data == null) {
                val resolvedInitialPhone = user.phoneNumber
                    ?.filter { it.isDigit() }
                    ?.takeLast(10)
                    ?.ifBlank { localSession.phoneNumber }
                    ?: localSession.phoneNumber
                VillageLocationSetupScreen(
                    strings = AppStrings.get(localSession.language),
                    initialLocation = localSession.location,
                    initialPhone = resolvedInitialPhone,
                    lang = localSession.language,
                    onConfirmLocation = { loc, phone ->
                        viewModel.saveLocationAndPhone(loc, phone)
                    }
                )
                return
            }
        }
    }

    val strings = AppStrings.get(session.language)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    var detailListing by remember { mutableStateOf<MarketplaceListing?>(null) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var pendingGpsCallback by remember { mutableStateOf<((VillageLocation?) -> Unit)?>(null) }

    fun triggerGpsUpdate(onResult: (VillageLocation?) -> Unit) {
        scope.launch {
            isDetectingGps = true
            val detected = detectCurrentVillageLocation(context, session.language)
            isDetectingGps = false
            onResult(detected)
            if (detected != null) {
                Toast.makeText(context, "गाँव की लोकेशन अपडेट हो गई: ${detected.village}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "GPS सिग्नल नहीं मिला — कृपया गाँव खुद लिखें", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val callback = pendingGpsCallback
        pendingGpsCallback = null
        if (granted && callback != null) {
            triggerGpsUpdate(callback)
        } else {
            callback?.invoke(null)
            Toast.makeText(context, "लोकेशन अनुमति नहीं मिली", Toast.LENGTH_SHORT).show()
        }
    }

    val isTopLevelTab = currentRoute in listOf(
        ROUTE_HOME,
        ROUTE_SEEDS,
        ROUTE_DOCTOR,
        ROUTE_MACHINERY,
        ROUTE_PROFILE
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (isTopLevelTab && currentRoute != ROUTE_DOCTOR) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(ROUTE_SELL) },
                    containerColor = SaffronAccent,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    modifier = Modifier.testTag("sell_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.sellFab
                    )
                    Text(
                        text = strings.sellFab.removePrefix("+").trim().let { "+ $it" },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        },
        bottomBar = {
            if (isTopLevelTab) {
                KisanBottomBar(
                    currentRoute = currentRoute,
                    strings = strings,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(ROUTE_HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        val topStatusModifier = if (isTopLevelTab) {
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primary)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = innerPadding.calculateBottomPadding())
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = topStatusModifier) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(ROUTE_HOME) {
                    HomeScreen(
                        listings = filteredListings,
                        userLocation = session.location,
                        searchQuery = searchQuery,
                        typoCorrectionHint = typoHint,
                        selectedCategory = selectedCategory,
                        aiSearchState = aiSearchState,
                        strings = strings,
                        lang = session.language,
                        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                        onCategorySelected = { viewModel.selectCategory(it) },
                        onAskAi = { viewModel.askAiSearch(it) },
                        onClearAi = { viewModel.clearAiSearch() },
                        onOpenLocationPicker = { showLocationSheet = true },
                        onOpenMapView = { navController.navigate(ROUTE_MAP) },
                        onListingClick = { detailListing = it },
                        onToggleSave = { viewModel.toggleSaved(it) }
                    )
                }

                composable(ROUTE_SEEDS) {
                    SeedsFertilizersScreen(
                        userLocation = session.location,
                        strings = strings,
                        lang = session.language
                    )
                }

                composable(ROUTE_MACHINERY) {
                    MachineryScreen(
                        allListings = allListings,
                        userLocation = session.location,
                        selectedMode = machineryMode,
                        strings = strings,
                        lang = session.language,
                        onSelectMode = { viewModel.setMachineryModeFilter(it) },
                        onListingClick = { detailListing = it },
                        onToggleSave = { viewModel.toggleSaved(it) }
                    )
                }

                composable(ROUTE_DOCTOR) {
                    AiDoctorScreen(
                        doctorState = aiDoctorState,
                        pastLogs = doctorLogs,
                        strings = strings,
                        lang = session.language,
                        onAnalyzeBitmap = { bmp, target -> viewModel.diagnoseImage(bmp, target) },
                        onResetDoctor = { viewModel.resetDoctor() }
                    )
                }

                composable(ROUTE_PROFILE) {
                    ProfileScreen(
                        session = session,
                        allListings = allListings,
                        strings = strings,
                        onToggleSold = { viewModel.toggleSold(it) },
                        onDeleteListing = { viewModel.deleteListing(it) },
                        onRecheckModeration = { viewModel.recheckListingModeration(context, it) },
                        onToggleSave = { viewModel.toggleSaved(it) },
                        onChangeLanguage = { viewModel.selectLanguage(it) },
                        onOpenLocationPicker = { showLocationSheet = true },
                        onListingClick = { detailListing = it },
                        onLogout = { signOutWithCredentialManager(credentialManager, scope) }
                    )
                }

                composable(ROUTE_MAP) {
                    VillageMapModal(
                        listings = allListings,
                        userLocation = session.location,
                        strings = strings,
                        lang = session.language,
                        onDismiss = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_SELL) {
                    SellFormScreen(
                        defaultLocation = session.location,
                        defaultPhone = session.phoneNumber,
                        strings = strings,
                        lang = session.language,
                        onValidatePhoto = { bmp, cat -> viewModel.moderatePhoto(bmp, cat) },
                        onBack = { navController.popBackStack() },
                        onPublish = { title, cat, mode, price, unit, qty, desc, phone, loc, photos, onComplete ->
                            viewModel.publishListing(
                                context = context,
                                title = title,
                                category = cat,
                                mode = mode,
                                priceRupees = price,
                                priceUnit = unit,
                                quantity = qty,
                                description = desc,
                                phone = phone,
                                location = loc,
                                photoUris = photos
                            ) { modResult ->
                                onComplete()
                                val feedback = when (modResult.status) {
                                    ModerationStatus.APPROVED ->
                                        "आपका विज्ञापन स्वीकृत होकर प्रकाशित हो गया!"
                                    ModerationStatus.PENDING ->
                                        "विज्ञापन Pending (समीक्षा में) है: ${modResult.reason}"
                                    ModerationStatus.REJECTED ->
                                        "विज्ञापन अस्वीकृत (Rejected): ${modResult.reason}"
                                }
                                Toast.makeText(context, feedback, Toast.LENGTH_LONG).show()
                                navController.popBackStack()
                            }
                        }
                    )
                }
            }
        }
    }

    val activeDetail = detailListing?.let { current ->
        allListings.find { it.id == current.id } ?: current
    }
    if (activeDetail != null) {
        ListingDetailBottomSheet(
            listing = activeDetail,
            userLocation = session.location,
            strings = strings,
            lang = session.language,
            onDismiss = { detailListing = null },
            onToggleSave = { viewModel.toggleSaved(activeDetail) },
            onCall = { launchDialer(context, activeDetail.phone) },
            onWhatsApp = { launchWhatsApp(context, activeDetail.phone, activeDetail.titleHi) },
            onDirections = {
                launchDirections(context, activeDetail.latitude, activeDetail.longitude, activeDetail.village)
            }
        )
    }

    if (showLocationSheet) {
        LocationPickerSheet(
            currentLocation = session.location,
            strings = strings,
            onDismiss = { showLocationSheet = false },
            onConfirm = { loc -> viewModel.saveLocationAndPhone(loc) },
            onGpsDetect = { onResult ->
                val hasFine = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    triggerGpsUpdate(onResult)
                } else {
                    pendingGpsCallback = onResult
                    gpsPermLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            isDetectingGps = isDetectingGps
        )
    }
}

@Composable
private fun KisanBottomBar(
    currentRoute: String,
    strings: com.example.localization.UiStrings,
    onNavigate: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(72.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(
                label = strings.tabHome,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                selected = currentRoute == ROUTE_HOME,
                testTag = "nav_home",
                onClick = { onNavigate(ROUTE_HOME) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = strings.tabSeeds,
                selectedIcon = Icons.Filled.Grass,
                unselectedIcon = Icons.Outlined.Grass,
                selected = currentRoute == ROUTE_SEEDS,
                testTag = "nav_seeds",
                onClick = { onNavigate(ROUTE_SEEDS) },
                modifier = Modifier.weight(1f)
            )

            // Center Big Camera Button (AI Crop & Livestock Doctor)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("nav_doctor")
                    .clickable { onNavigate(ROUTE_DOCTOR) }
                    .padding(vertical = 4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (currentRoute == ROUTE_DOCTOR) SaffronAccent else MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .offset(y = (-2).dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = strings.tabDoctor,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = strings.tabDoctor,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (currentRoute == ROUTE_DOCTOR) SaffronAccent else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BottomNavItem(
                label = strings.tabMachinery,
                selectedIcon = Icons.Filled.Agriculture,
                unselectedIcon = Icons.Outlined.Agriculture,
                selected = currentRoute == ROUTE_MACHINERY,
                testTag = "nav_machinery",
                onClick = { onNavigate(ROUTE_MACHINERY) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = strings.tabProfile,
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                selected = currentRoute == ROUTE_PROFILE,
                testTag = "nav_profile",
                onClick = { onNavigate(ROUTE_PROFILE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
