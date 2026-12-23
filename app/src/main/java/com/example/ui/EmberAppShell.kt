package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextSecondary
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.RideStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.signOutUser
import com.example.geo.LatLng
import com.example.notifications.CargoNotifier
import com.example.service.TripTrackingService
import com.example.ui.components.LiveOsmMap
import com.example.ui.components.MapPickTarget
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
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer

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
    val adminReviews by viewModel.adminReviews.collectAsStateWithLifecycle()
    val adminRecoveryCodes by viewModel.adminRecoveryCodes.collectAsStateWithLifecycle()
    val myAdminNotifications by viewModel.myAdminNotifications.collectAsStateWithLifecycle()
    val showAppReviewPrompt by viewModel.showAppReviewPrompt.collectAsStateWithLifecycle()
    val mainRoutePoints by viewModel.mainRoutePoints.collectAsStateWithLifecycle()
    val approachRoutePoints by viewModel.approachRoutePoints.collectAsStateWithLifecycle()
    val liveApproachEta by viewModel.liveApproachEta.collectAsStateWithLifecycle()
    val mapPickTarget by viewModel.mapPickTarget.collectAsStateWithLifecycle()
    val useDarkMapTiles by viewModel.useDarkMapTiles.collectAsStateWithLifecycle()
    val cameraFitTrigger by viewModel.cameraFitTrigger.collectAsStateWithLifecycle()
    val cameraRecenterTrigger by viewModel.cameraRecenterTrigger.collectAsStateWithLifecycle()
    val placeSearchResults by viewModel.placeSearchResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val visibleTabs = remember(viewModel.isAdmin) {
        if (viewModel.isAdmin) AppTab.entries else AppTab.entries.filter { it != AppTab.ADMIN }
    }

    val profile = (profileState as? UiState.Success)?.data ?: viewModel.currentProfileOrDefault()

    var hasNotificationPermission by remember {
        mutableStateOf(CargoNotifier.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || CargoNotifier.hasNotificationPermission(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !CargoNotifier.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        CargoNotifier.ensureChannels(context)
        hasNotificationPermission = CargoNotifier.hasNotificationPermission(context)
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
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Manage Play-compliant Location Foreground Service for background GPS tracking
    LaunchedEffect(
        hasLocationPermission,
        role,
        driverOnline,
        activeDriverRide?.id,
        activeDriverRide?.status,
        activeRiderRide?.id,
        activeRiderRide?.status,
        appLanguage
    ) {
        val activeDriver = activeDriverRide
        val activeRider = activeRiderRide
        val shouldTrackDriver = hasLocationPermission && (
            (role == UserRole.DRIVER && driverOnline) ||
                (activeDriver != null && activeDriver.statusEnum.isActiveForDriver)
            )
        val shouldTrackRider = hasLocationPermission &&
            activeRider != null &&
            activeRider.statusEnum != RideStatus.OPEN &&
            activeRider.statusEnum != RideStatus.COMPLETED &&
            activeRider.statusEnum != RideStatus.CANCELLED

        when {
            shouldTrackDriver -> {
                val body = when (activeDriver?.statusEnum) {
                    RideStatus.MATCHED -> strings.bgToPickup
                    RideStatus.ARRIVED -> strings.bgArrived
                    RideStatus.IN_PROGRESS -> strings.bgInProgress
                    else -> strings.bgOnlineBody
                }
                TripTrackingService.startOrUpdate(
                    context = context,
                    title = if (activeDriver != null) strings.bgTripTitle else strings.bgOnlineTitle,
                    body = body,
                    rideId = activeDriver?.id,
                    isDriverRole = true,
                    publishBeacon = role == UserRole.DRIVER && driverOnline,
                    profile = profile,
                    showStopAction = activeDriver == null,
                    stopLabel = strings.bgStopBtn
                )
            }
            shouldTrackRider -> {
                val body = when (activeRider?.statusEnum) {
                    RideStatus.MATCHED -> strings.bgToPickup
                    RideStatus.ARRIVED -> strings.bgArrived
                    RideStatus.IN_PROGRESS -> strings.bgInProgress
                    else -> strings.bgInProgress
                }
                TripTrackingService.startOrUpdate(
                    context = context,
                    title = strings.bgTripTitle,
                    body = body,
                    rideId = activeRider?.id,
                    isDriverRole = false,
                    publishBeacon = false,
                    profile = profile,
                    showStopAction = false,
                    stopLabel = strings.bgStopBtn
                )
            }
            else -> TripTrackingService.stop(context)
        }
    }

    // Real-time system alert: New driver offer for Rider
    val seenOfferIds = remember { mutableSetOf<String>() }
    var offersSeeded by remember { mutableStateOf(false) }
    LaunchedEffect(activeOffers, activeRiderRide?.id, appLanguage) {
        if (activeRiderRide?.statusEnum != RideStatus.OPEN) {
            seenOfferIds.clear()
            offersSeeded = false
            return@LaunchedEffect
        }
        if (!offersSeeded) {
            seenOfferIds.addAll(activeOffers.map { it.id })
            offersSeeded = true
            return@LaunchedEffect
        }
        activeOffers.filter { it.id !in seenOfferIds }.forEach { offer ->
            seenOfferIds.add(offer.id)
            CargoNotifier.notifyNewOffer(
                context = context,
                driverName = offer.driverName.ifBlank { strings.captain },
                priceText = "${pricingConfig.currencyLabel}${"%.2f".format(offer.offerPrice)}",
                etaMinutes = offer.etaMinutes,
                isArabic = appLanguage.isRtl
            )
        }
    }

    // Real-time system alert: New nearby ride request for Online Captain
    val seenRadarIds = remember { mutableSetOf<String>() }
    var radarSeeded by remember { mutableStateOf(false) }
    LaunchedEffect(openRadarRides, driverOnline, role, appLanguage) {
        if (role != UserRole.DRIVER || !driverOnline) {
            seenRadarIds.clear()
            radarSeeded = false
            return@LaunchedEffect
        }
        if (!radarSeeded) {
            seenRadarIds.addAll(openRadarRides.map { it.id })
            radarSeeded = true
            return@LaunchedEffect
        }
        openRadarRides.filter { it.id !in seenRadarIds }.forEach { ride ->
            seenRadarIds.add(ride.id)
            CargoNotifier.notifyNewNearbyRide(
                context = context,
                pickup = ride.pickupName,
                dropoff = ride.dropoffName,
                priceText = "${pricingConfig.currencyLabel}${"%.2f".format(ride.riderOfferFare)}",
                isArabic = appLanguage.isRtl
            )
        }
    }

    // Real-time system alert: Rider trip status transitions
    var lastRiderRideKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeRiderRide?.id, activeRiderRide?.status, appLanguage) {
        val ride = activeRiderRide ?: run {
            lastRiderRideKey = null
            return@LaunchedEffect
        }
        val key = "${ride.id}_${ride.status}"
        val prev = lastRiderRideKey
        lastRiderRideKey = key
        if (prev != null && prev != key) {
            val body = when (ride.statusEnum) {
                RideStatus.MATCHED -> strings.bgToPickup
                RideStatus.ARRIVED -> strings.bgArrived
                RideStatus.IN_PROGRESS -> strings.bgInProgress
                RideStatus.COMPLETED -> if (appLanguage.isRtl) "وصلت بالسلامة! قيّم الكابتن" else "Trip completed! Rate your captain"
                else -> return@LaunchedEffect
            }
            CargoNotifier.notifyRideStatus(
                context = context,
                title = strings.appName,
                body = body
            )
        }
    }

    // Real-time system alert: Captain offer accepted
    var lastDriverRideId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeDriverRide?.id, appLanguage) {
        val ride = activeDriverRide ?: run {
            lastDriverRideId = null
            return@LaunchedEffect
        }
        val prev = lastDriverRideId
        lastDriverRideId = ride.id
        if (prev != ride.id && ride.statusEnum == RideStatus.MATCHED) {
            CargoNotifier.notifyRideStatus(
                context = context,
                title = strings.offerAcceptedTitle,
                body = "${ride.pickupName} → ${ride.dropoffName}"
            )
        }
    }

    // Real-time system alert: New incoming chat message while chat sheet is closed
    val seenMsgIds = remember { mutableSetOf<String>() }
    var msgsSeeded by remember { mutableStateOf(false) }
    LaunchedEffect(chatMessages, isChatOpen, activeRideForChat?.id, appLanguage) {
        if (activeRideForChat == null) {
            seenMsgIds.clear()
            msgsSeeded = false
            return@LaunchedEffect
        }
        if (!msgsSeeded) {
            seenMsgIds.addAll(chatMessages.map { it.id })
            msgsSeeded = true
            return@LaunchedEffect
        }
        chatMessages.filter { it.id !in seenMsgIds }.forEach { msg ->
            seenMsgIds.add(msg.id)
            if (!isChatOpen && msg.senderId != viewModel.currentUserId) {
                CargoNotifier.notifyChatMessage(
                    context = context,
                    senderName = msg.senderName,
                    messageText = msg.text,
                    isArabic = appLanguage.isRtl
                )
            }
        }
    }

    // Real-time system alert: Admin broadcast or direct message notification
    val seenAdminNotifIds = remember { mutableSetOf<String>() }
    var adminNotifsSeeded by remember { mutableStateOf(false) }
    LaunchedEffect(myAdminNotifications) {
        if (!adminNotifsSeeded) {
            seenAdminNotifIds.addAll(myAdminNotifications.map { it.id })
            adminNotifsSeeded = true
            return@LaunchedEffect
        }
        myAdminNotifications.filter { it.id.isNotBlank() && it.id !in seenAdminNotifIds }.forEach { notif ->
            seenAdminNotifIds.add(notif.id)
            CargoNotifier.notifyAdminMessage(
                context = context,
                title = notif.title,
                body = notif.body,
                notificationIdOffset = notif.id.hashCode()
            )
            snackbarHostState.showSnackbar("${notif.title}: ${notif.body}")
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
                        contentColor = MaterialTheme.colorScheme.onSurface,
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
                                LiveOsmMap(
                                    pickup = pickupLatLng,
                                    dropoff = dropoffLatLng,
                                    driverPosition = driverLivePos,
                                    driverBearing = driverBearing,
                                    routePoints = mainRoutePoints,
                                    approachRoutePoints = approachRoutePoints,
                                    nearbyDrivers = if (role == UserRole.RIDER && activeRiderRide == null) nearbyDrivers else emptyList(),
                                    radarRides = if (role == UserRole.DRIVER && driverOnline && activeDriverRide == null) openRadarRides else emptyList(),
                                    showGeohashGrid = role == UserRole.DRIVER && driverOnline,
                                    userLocation = currentLocation,
                                    useDarkTiles = useDarkMapTiles,
                                    pickTarget = mapPickTarget,
                                    fitTrigger = cameraFitTrigger,
                                    recenterTrigger = cameraRecenterTrigger,
                                    onMapTap = { tapped ->
                                        viewModel.onMapPointSelected(tapped, appLanguage.code)
                                    }
                                )

                                // Floating Top Bar: Brand + Active Mode Badge + Language + GPS Recenter
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = CoalCard.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, CoalBorder),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.testTag("active_role_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_cargo_icon_art_1797992455647),
                                                contentDescription = strings.appName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                            )
                                            Text(
                                                text = if (role == UserRole.RIDER) strings.rider else strings.driver,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmberOrangeGlow,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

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
                                                    tint = if (hasLocationPermission) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Floating side controls: Map style toggle + Fit Route
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 12.dp, bottom = 30.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = CoalCard.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, CoalBorder),
                                        shadowElevation = 4.dp
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.toggleMapTileStyle() },
                                            modifier = Modifier.testTag("map_style_toggle_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Layers,
                                                contentDescription = strings.toggleMapStyle,
                                                tint = if (useDarkMapTiles) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = CoalCard.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, CoalBorder),
                                        shadowElevation = 4.dp
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.requestFitRoute() },
                                            modifier = Modifier.testTag("map_fit_route_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ZoomOutMap,
                                                contentDescription = strings.fitRoute,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                // Live ETA & distance tracking pill during active ride
                                val activeTrip = if (role == UserRole.RIDER) activeRiderRide else activeDriverRide
                                val etaInfo = liveApproachEta
                                if (mapPickTarget == MapPickTarget.NONE && activeTrip != null && etaInfo != null &&
                                    activeTrip.statusEnum != RideStatus.OPEN && activeTrip.statusEnum != RideStatus.COMPLETED
                                ) {
                                    val label = if (activeTrip.statusEnum == RideStatus.IN_PROGRESS) {
                                        strings.liveEtaToDropoff
                                    } else {
                                        strings.liveEtaCaptainToPickup
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = SignalGreenContainer.copy(alpha = 0.95f),
                                        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.7f)),
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 12.dp, bottom = 14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NearMe,
                                                contentDescription = label,
                                                tint = SignalGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "$label · ${"%.1f".format(etaInfo.first)} ${strings.kmShort} · ${etaInfo.second} ${strings.minShort}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // Interactive tap-on-map picker banner
                                if (mapPickTarget != MapPickTarget.NONE) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = CoalCard.copy(alpha = 0.96f),
                                        border = BorderStroke(1.5.dp, EmberOrange),
                                        shadowElevation = 8.dp,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(horizontal = 14.dp, vertical = 14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (mapPickTarget == MapPickTarget.PICKUP) strings.tapMapPickup else strings.tapMapDropoff,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmberOrangeGlow,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            TextButton(
                                                onClick = { viewModel.cancelMapPick() },
                                                modifier = Modifier.testTag("cancel_map_pick_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = strings.cancel,
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(18.dp)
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
                                        placeSearchResults = placeSearchResults,
                                        isSearchingPlaces = isSearchingPlaces,
                                        onUpdatePickup = viewModel::updatePickup,
                                        onUpdateDropoff = viewModel::updateDropoff,
                                        onSelectVehicleType = viewModel::selectDraftVehicleType,
                                        onSearchPlaces = { q -> viewModel.searchPlaces(q, appLanguage.code) },
                                        onClearPlaceSearch = viewModel::clearPlaceSearch,
                                        onPickOnMap = viewModel::startMapPick,
                                        onUseCurrentLocationAsPickup = { viewModel.useCurrentLocationAsPickup(appLanguage.code) },
                                        onAdjustDraftFare = viewModel::adjustDraftFare,
                                        onUpdateDraftNote = viewModel::updateDraftNote,
                                        onRequestRide = viewModel::requestRide,
                                        onBumpActiveFare = viewModel::bumpActiveRideFare,
                                        onSelectSort = viewModel::setOfferSort,
                                        onAcceptOffer = viewModel::acceptOffer,
                                        onDeclineOffer = viewModel::declineOffer,
                                        onMarkRiderComing = viewModel::markRiderComing,
                                        onOpenChat = viewModel::openChat,
                                        onCancelRide = { viewModel.cancelActiveRide(UserRole.RIDER) },
                                        onSubmitRating = viewModel::submitRating,
                                        onDismissCompleted = viewModel::dismissCompletedCard
                                    )
                                } else {
                                    DriverFlowSheet(
                                        profile = profile,
                                        currencyLabel = pricingConfig.currencyLabel,
                                        enforceSubscription = pricingConfig.enforceSubscription,
                                        monthlySubscriptionFee = pricingConfig.monthlySubscriptionFee,
                                        isOnline = driverOnline,
                                        geohashCell = geohashCell,
                                        radarRides = openRadarRides,
                                        activeRide = activeDriverRide,
                                        unreadChatCount = unreadChatCount,
                                        isBusy = isBusy,
                                        onToggleOnline = viewModel::setDriverOnline,
                                        onAcceptAtRiderFare = viewModel::acceptRideAtRiderFare,
                                        onSendOffer = viewModel::submitDriverOffer,
                                        onAdvanceTrip = viewModel::advanceDriverTrip,
                                        onOpenChat = viewModel::openChat,
                                        onCancelRide = { viewModel.cancelActiveRide(UserRole.DRIVER) },
                                        onSubmitRiderRating = { ride, stars ->
                                            viewModel.submitAnonymousRating(ride, UserRole.DRIVER, stars)
                                        },
                                        onDismissCompleted = viewModel::dismissDriverCompletedCard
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
                        activeRole = role,
                        isAdmin = viewModel.isAdmin,
                        onOpenAdmin = { viewModel.selectTab(AppTab.ADMIN) },
                        onSwitchRole = viewModel::switchRole,
                        onCreateRiderAccount = viewModel::createLinkedRiderAccount,
                        onSubmitCaptainUpgrade = viewModel::submitLinkedCaptainUpgrade,
                        hasLocationPermission = hasLocationPermission,
                        isBusy = isBusy,
                        docsStore = viewModel.captainDocsStore,
                        captainDocs = captainDocs,
                        onCaptainDocsChanged = viewModel::onCaptainDocsChanged,
                        onToggleLanguage = onToggleLanguage,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                hasNotificationPermission = CargoNotifier.hasNotificationPermission(context)
                            }
                        },
                        onRequestLocation = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        },
                        onSaveVehicle = viewModel::saveVehicleProfile,
                        currencyLabel = pricingConfig.currencyLabel,
                        monthlySubscriptionFee = pricingConfig.monthlySubscriptionFee,
                        onSignOut = {
                            TripTrackingService.stop(context)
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
                            reviews = adminReviews,
                            recoveryCodes = adminRecoveryCodes,
                            isBusy = isBusy,
                            onSavePricing = viewModel::saveAdminPricing,
                            onUpdateVerification = viewModel::setCaptainVerification,
                            onBanUser = viewModel::banUser,
                            onDeleteUser = viewModel::deleteUserAccount,
                            onGrantSubscription = viewModel::grantCaptainSubscriptionMonth,
                            onRevokeSubscription = viewModel::revokeCaptainSubscription,
                            onSendNotification = viewModel::sendAdminNotification,
                            onGenerateRecoveryCode = viewModel::generateRecoveryCode,
                            onRevokeRecoveryCode = viewModel::revokeRecoveryCode,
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

    // 5-Trip Customer App Review Modal with Google Play link
    if (showAppReviewPrompt) {
        val isAr = appLanguage.isRtl
        var reviewStars by remember { mutableIntStateOf(5) }
        var reviewComment by remember { mutableStateOf("") }
        var tappedPlay by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = viewModel::dismissAppReviewPrompt,
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "قيّم تطبيق كار جو" else "Rate Cargo App",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAr) "بعد 5 رحلات معانا، يهمنا رأيك عشان نطوّر الخدمة أكتر!"
                        else "After 5 trips with Cargo, share your feedback to help us improve!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(
                                onClick = { reviewStars = star },
                                modifier = Modifier.testTag("app_review_star_$star")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Rate $star stars",
                                    tint = if (star <= reviewStars) SignalAmber else CoalBorder,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it.take(500) },
                        label = { Text(if (isAr) "اكتب رأيك في التطبيق" else "Write your review") },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmberOrange,
                            unfocusedBorderColor = CoalBorder
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("app_review_comment_input")
                    )
                    EmberOutlinedButton(
                        text = if (tappedPlay) {
                            if (isAr) "تم فتح جوجل بلاي ✓" else "Opened Google Play ✓"
                        } else {
                            if (isAr) "قيّمنا على جوجل بلاي" else "Rate on Google Play"
                        },
                        accentColor = SignalGreen,
                        testTag = "app_review_play_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            tappedPlay = true
                            val pkg = context.packageName
                            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                            runCatching { context.startActivity(marketIntent) }
                                .onFailure { runCatching { context.startActivity(webIntent) } }
                        }
                    )
                }
            },
            confirmButton = {
                EmberPrimaryButton(
                    text = if (isAr) "إرسال" else "Submit",
                    loading = isBusy,
                    testTag = "app_review_submit_button",
                    onClick = { viewModel.submitAppReview(reviewStars, reviewComment, tappedPlay) }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissAppReviewPrompt,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isAr) "لاحقاً" else "Later", color = TextSecondary)
                }
            }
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
