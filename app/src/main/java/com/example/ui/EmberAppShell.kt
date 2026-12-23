package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RideStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.signOutUser
import com.example.geo.LatLng
import com.example.ui.components.CityMapCanvas
import com.example.ui.components.RoleSwitcherPill
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LanguageToggleButton
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ChatBottomSheet
import com.example.ui.screens.DriverFlowSheet
import com.example.ui.screens.RiderFlowSheet
import com.example.ui.screens.TripsHistoryScreen
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalSurface
import com.example.ui.theme.CoalVoid
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow

@Composable
fun EmberAppShell(
    viewModel: EmberViewModel,
    userEmail: String,
    onToggleLanguage: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val appLanguage = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val role by viewModel.role.collectAsStateWithLifecycle()
    val driverOnline by viewModel.driverOnline.collectAsStateWithLifecycle()
    val hasLocationPermission by viewModel.hasLocationPermission.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val offerSort by viewModel.offerSort.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val activeRiderRide by viewModel.activeRiderRide.collectAsStateWithLifecycle()
    val activeDriverRide by viewModel.activeDriverRide.collectAsStateWithLifecycle()
    val activeRideForChat by viewModel.activeRideForChat.collectAsStateWithLifecycle()
    val activeOffers by viewModel.activeOffers.collectAsStateWithLifecycle()
    val openRadarRides by viewModel.openRadarRides.collectAsStateWithLifecycle()
    val nearbyDrivers by viewModel.nearbyDrivers.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val unreadChatCount by viewModel.unreadChatCount.collectAsStateWithLifecycle()
    val isChatOpen by viewModel.isChatOpen.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val history by viewModel.combinedHistory.collectAsStateWithLifecycle()
    val geohashCell by viewModel.currentGeohashCell.collectAsStateWithLifecycle()
    val captainDocs by viewModel.captainDocs.collectAsStateWithLifecycle()
    val pricingConfig by viewModel.pricingConfig.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminRides by viewModel.adminRides.collectAsStateWithLifecycle()
    val visibleTabs = remember(viewModel.isAdmin) {
        if (viewModel.isAdmin) AppTab.entries else AppTab.entries.filter { it != AppTab.ADMIN }
    }

    val profile = (profileState as? UiState.Success)?.data ?: viewModel.currentProfileOrDefault()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onLocationPermissionResult(alreadyGranted)
        if (!alreadyGranted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = isChatOpen || selectedTab != AppTab.MAP) {
        if (isChatOpen) viewModel.closeChat()
        else viewModel.selectTab(AppTab.MAP)
    }

    val pickupLatLng = when {
        role == UserRole.RIDER && activeRiderRide != null ->
            LatLng(activeRiderRide!!.pickupLat, activeRiderRide!!.pickupLng)
        role == UserRole.DRIVER && activeDriverRide != null ->
            LatLng(activeDriverRide!!.pickupLat, activeDriverRide!!.pickupLng)
        role == UserRole.RIDER -> LatLng(draft.pickup.lat, draft.pickup.lng)
        else -> null
    }
    val dropoffLatLng = when {
        role == UserRole.RIDER && activeRiderRide != null ->
            LatLng(activeRiderRide!!.dropoffLat, activeRiderRide!!.dropoffLng)
        role == UserRole.DRIVER && activeDriverRide != null ->
            LatLng(activeDriverRide!!.dropoffLat, activeDriverRide!!.dropoffLng)
        role == UserRole.RIDER -> LatLng(draft.dropoff.lat, draft.dropoff.lng)
        else -> null
    }
    val driverLivePos = when {
        role == UserRole.RIDER && activeRiderRide?.driverLat != null && activeRiderRide?.driverLng != null ->
            LatLng(activeRiderRide!!.driverLat!!, activeRiderRide!!.driverLng!!)
        role == UserRole.DRIVER && activeDriverRide?.driverLat != null && activeDriverRide?.driverLng != null ->
            LatLng(activeDriverRide!!.driverLat!!, activeDriverRide!!.driverLng!!)
        else -> null
    }
    val driverBearing = when (role) {
        UserRole.RIDER -> activeRiderRide?.driverBearing ?: 0.0
        UserRole.DRIVER -> activeDriverRide?.driverBearing ?: 0.0
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(CoalVoid)) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            containerColor = CoalVoid,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = CoalCard,
                        contentColor = Color.White,
                        actionColor = EmberOrangeGlow,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(containerColor = CoalSurface, tonalElevation = 0.dp) {
                        visibleTabs.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab, strings)
                                    )
                                },
                                label = { Text(tabLabel(tab, strings), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmberOrangeGlow,
                                    selectedTextColor = EmberOrangeGlow,
                                    indicatorColor = EmberOrangeContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(containerColor = CoalSurface) {
                        visibleTabs.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(tabIcon(tab, selected), contentDescription = tabLabel(tab, strings))
                                },
                                label = { Text(tabLabel(tab, strings)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmberOrangeGlow,
                                    selectedTextColor = EmberOrangeGlow,
                                    indicatorColor = EmberOrangeContainer
                                )
                            )
                        }
                    }
                }

                when (selectedTab) {
                    AppTab.MAP -> {
                        val mapContent: @Composable (Modifier) -> Unit = { mapMod ->
                            Box(modifier = mapMod) {
                                CityMapCanvas(
                                    pickup = pickupLatLng,
                                    dropoff = dropoffLatLng,
                                    driverPosition = driverLivePos,
                                    driverBearing = driverBearing,
                                    nearbyDrivers = if (role == UserRole.RIDER && activeRiderRide == null) nearbyDrivers else emptyList(),
                                    radarRides = if (role == UserRole.DRIVER && driverOnline && activeDriverRide == null) openRadarRides else emptyList(),
                                    showGeohashGrid = role == UserRole.DRIVER && driverOnline,
                                    userLocation = currentLocation
                                )

                                // Floating Top Bar: Role Switcher + GPS Recenter
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RoleSwitcherPill(
                                        currentRole = role,
                                        onSelectRole = { viewModel.switchRole(it) }
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LanguageToggleButton(
                                            currentLanguage = appLanguage,
                                            onToggle = onToggleLanguage
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = CoalCard.copy(alpha = 0.94f),
                                            border = BorderStroke(1.dp, CoalBorder),
                                            shadowElevation = 4.dp
                                        ) {
                                            IconButton(
                                                onClick = { viewModel.recenterGps() },
                                                modifier = Modifier.testTag("gps_recenter_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MyLocation,
                                                    contentDescription = "Center GPS",
                                                    tint = if (hasLocationPermission) EmberOrangeGlow else Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val sheetContent: @Composable (Modifier) -> Unit = { sheetMod ->
                            Surface(
                                shape = if (isExpanded) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                color = CoalSurface,
                                border = BorderStroke(1.dp, CoalBorder),
                                shadowElevation = 12.dp,
                                modifier = sheetMod
                            ) {
                                if (role == UserRole.RIDER) {
                                    RiderFlowSheet(
                                        draft = draft,
                                        activeRide = activeRiderRide,
                                        offers = activeOffers,
                                        offerSort = offerSort,
                                        nearbyDriverCount = nearbyDrivers.size,
                                        unreadChatCount = unreadChatCount,
                                        isBusy = isBusy,
                                        onUpdatePickup = viewModel::updatePickup,
                                        onUpdateDropoff = viewModel::updateDropoff,
                                        onAdjustDraftFare = viewModel::adjustDraftFare,
                                        onUpdateDraftNote = viewModel::updateDraftNote,
                                        onRequestRide = viewModel::requestRide,
                                        onBumpActiveFare = viewModel::bumpActiveRideFare,
                                        onSelectSort = viewModel::setOfferSort,
                                        onAcceptOffer = viewModel::acceptOffer,
                                        onDeclineOffer = viewModel::declineOffer,
                                        onOpenChat = viewModel::openChat,
                                        onCancelRide = { viewModel.cancelActiveRide(UserRole.RIDER) },
                                        onSubmitRating = viewModel::submitRating,
                                        onDismissCompleted = viewModel::dismissCompletedCard
                                    )
                                } else {
                                    DriverFlowSheet(
                                        profile = profile,
                                        isOnline = driverOnline,
                                        geohashCell = geohashCell,
                                        radarRides = openRadarRides,
                                        activeRide = activeDriverRide,
                                        unreadChatCount = unreadChatCount,
                                        isBusy = isBusy,
                                        onToggleOnline = viewModel::setDriverOnline,
                                        onSendOffer = viewModel::submitDriverOffer,
                                        onAdvanceTrip = viewModel::advanceDriverTrip,
                                        onOpenChat = viewModel::openChat,
                                        onCancelRide = { viewModel.cancelActiveRide(UserRole.DRIVER) }
                                    )
                                }
                            }
                        }

                        if (isExpanded) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                mapContent(Modifier.weight(1.15f).fillMaxHeight())
                                sheetContent(Modifier.width(400.dp).fillMaxHeight())
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                mapContent(Modifier.weight(0.45f).fillMaxWidth())
                                sheetContent(
                                    Modifier
                                        .weight(0.55f)
                                        .fillMaxWidth()
                                        .heightIn(min = 240.dp)
                                )
                            }
                        }
                    }

                    AppTab.TRIPS -> TripsHistoryScreen(
                        history = history,
                        modifier = Modifier.statusBarsPadding()
                    )

                    AppTab.ACCOUNT -> AccountScreen(
                        profile = profile,
                        email = userEmail,
                        hasLocationPermission = hasLocationPermission,
                        isBusy = isBusy,
                        docsStore = viewModel.captainDocsStore,
                        captainDocs = captainDocs,
                        onCaptainDocsChanged = viewModel::onCaptainDocsChanged,
                        onToggleLanguage = onToggleLanguage,
                        onRequestLocation = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        },
                        onSaveVehicle = viewModel::saveVehicleProfile,
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                beforeSignOut = { viewModel.cleanupBeforeSignOut() }
                            )
                        },
                        modifier = Modifier.statusBarsPadding()
                    )

                    AppTab.ADMIN -> if (viewModel.isAdmin) {
                        AdminDashboardScreen(
                            pricingConfig = pricingConfig,
                            users = adminUsers,
                            rides = adminRides,
                            isBusy = isBusy,
                            onSavePricing = viewModel::saveAdminPricing,
                            onUpdateVerification = viewModel::setCaptainVerification,
                            modifier = Modifier.statusBarsPadding()
                        )
                    }
                }
            }
        }
    }

    val chatRide = activeRideForChat
    if (isChatOpen && chatRide != null && chatRide.statusEnum != RideStatus.OPEN) {
        ChatBottomSheet(
            ride = chatRide,
            currentUserId = viewModel.currentUserId,
            role = role,
            messages = chatMessages,
            onSendMessage = viewModel::sendChatMessage,
            onDismiss = viewModel::closeChat
        )
    }
}

private fun tabLabel(tab: AppTab, strings: AppStrings): String = when (tab) {
    AppTab.MAP -> strings.tabRide
    AppTab.TRIPS -> strings.tabTrips
    AppTab.ACCOUNT -> strings.tabAccount
    AppTab.ADMIN -> strings.tabAdmin
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.MAP -> if (selected) Icons.Rounded.Map else Icons.Outlined.Map
    AppTab.TRIPS -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    AppTab.ACCOUNT -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
    AppTab.ADMIN -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
}
