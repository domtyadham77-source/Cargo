package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiPeople
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GpsSignalStatus
import com.example.data.RideStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.data.signOutUser
import com.example.geo.LatLng
import com.example.notifications.CargoBackgroundSyncWorker
import com.example.notifications.CargoNotifier
import com.example.service.TripTrackingService
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.LiveOsmMap
import com.example.ui.components.MapPickTarget
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LanguageToggleButton
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ChatBottomSheet
import com.example.ui.screens.CompleteProfileScreen
import com.example.ui.screens.DriverFlowSheet
import com.example.ui.screens.ReleaseUpdateAndMaintenanceGate
import com.example.ui.screens.RiderFloatingOffersStack
import com.example.ui.screens.RiderFlowSheet
import com.example.ui.screens.TripsHistoryScreen
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.AzureBlueContainer
import com.example.ui.theme.AzureBlueGlow
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.CoalSurface
import com.example.ui.theme.CoalVoid
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.LocalMotionConfig
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.pressBounce
import com.example.ui.theme.rememberCargoHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun EmberAppShell(
    viewModel: EmberViewModel,
    userEmail: String,
    splashDismissed: Boolean = true,
    onToggleLanguage: () -> Unit = {},
    onInitialProfileSettled: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var topAlertMessage by remember { mutableStateOf<String?>(null) }
    var topAlertTick by remember { mutableIntStateOf(0) }
    val showTopAlert: (String) -> Unit = { msg ->
        topAlertMessage = msg
        topAlertTick++
    }
    val appLanguage = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val motionConfig = LocalMotionConfig.current
    val haptics = rememberCargoHaptics()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val role by viewModel.role.collectAsStateWithLifecycle()
    val driverOnline by viewModel.driverOnline.collectAsStateWithLifecycle()
    val hasLocationPermission by viewModel.hasLocationPermission.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val gpsSignalStatus by viewModel.gpsSignalStatus.collectAsStateWithLifecycle()
    var dismissedWeakGpsBanner by remember { mutableStateOf(false) }
    LaunchedEffect(gpsSignalStatus) {
        if (gpsSignalStatus is GpsSignalStatus.Locked || gpsSignalStatus is GpsSignalStatus.Searching) {
            dismissedWeakGpsBanner = false
        }
    }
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
    val appReleaseConfig by viewModel.appReleaseConfig.collectAsStateWithLifecycle()
    val activeRemoteTheme by viewModel.activeRemoteTheme.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminRides by viewModel.adminRides.collectAsStateWithLifecycle()
    val adminReviews by viewModel.adminReviews.collectAsStateWithLifecycle()
    val adminRecoveryCodes by viewModel.adminRecoveryCodes.collectAsStateWithLifecycle()
    val adminPasswordResetRequests by viewModel.adminPasswordResetRequests.collectAsStateWithLifecycle()
    val adminSentNotifications by viewModel.adminSentNotifications.collectAsStateWithLifecycle()
    val myAdminNotifications by viewModel.myAdminNotifications.collectAsStateWithLifecycle()
    val adminNotifsLoaded by viewModel.adminNotifsLoaded.collectAsStateWithLifecycle()
    val seenAdminNotifIds by viewModel.seenAdminNotifIds.collectAsStateWithLifecycle()
    val isProfileLoading by viewModel.isProfileLoading.collectAsStateWithLifecycle()
    val captainDashboardStats by viewModel.captainDashboardStats.collectAsStateWithLifecycle()
    val showAppReviewPrompt by viewModel.showAppReviewPrompt.collectAsStateWithLifecycle()
    val mainRoutePoints by viewModel.mainRoutePoints.collectAsStateWithLifecycle()
    val alternativeRoutePoints by viewModel.alternativeRoutePoints.collectAsStateWithLifecycle()
    val approachRoutePoints by viewModel.approachRoutePoints.collectAsStateWithLifecycle()
    val liveApproachEta by viewModel.liveApproachEta.collectAsStateWithLifecycle()
    val mapPickTarget by viewModel.mapPickTarget.collectAsStateWithLifecycle()
    val pendingQuickMapTap by viewModel.pendingQuickMapTap.collectAsStateWithLifecycle()
    val useDarkMapTiles by viewModel.useDarkMapTiles.collectAsStateWithLifecycle()
    val cameraFitTrigger by viewModel.cameraFitTrigger.collectAsStateWithLifecycle()
    val cameraRecenterTrigger by viewModel.cameraRecenterTrigger.collectAsStateWithLifecycle()
    val placeSearchResults by viewModel.placeSearchResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val homePlace by viewModel.homePlace.collectAsStateWithLifecycle()
    val workPlace by viewModel.workPlace.collectAsStateWithLifecycle()
    val lastRideSnapshot by viewModel.lastRideSnapshot.collectAsStateWithLifecycle()
    val driverOfferExpiries by viewModel.driverOfferExpiries.collectAsStateWithLifecycle()
    val myDriverOffers by viewModel.myDriverOffers.collectAsStateWithLifecycle()
    val nearestPickupEtaByVehicle by viewModel.nearestPickupEtaByVehicle.collectAsStateWithLifecycle()
    var openPickupTrigger by remember { mutableIntStateOf(0) }
    var openDropoffTrigger by remember { mutableIntStateOf(0) }
    var openCancelTrigger by remember { mutableIntStateOf(0) }
    val visibleTabs = remember(viewModel.isAdmin) {
        if (viewModel.isAdmin) AppTab.entries else AppTab.entries.filter { it != AppTab.ADMIN }
    }

    val profile = (profileState as? UiState.Success)?.data ?: viewModel.currentProfileOrDefault()
    val needsProfileCompletion = !isProfileLoading && profile.requiresProfileCompletion(viewModel.isAdmin)

    var hasNotificationPermission by remember {
        mutableStateOf(CargoNotifier.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || CargoNotifier.hasNotificationPermission(context)
    }

    var pendingRideAfterLocation by remember { mutableStateOf(false) }
    var showEnableGpsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(appLanguage.code) {
        viewModel.syncLanguageCode(appLanguage.code)
    }

    LaunchedEffect(isProfileLoading) {
        if (!isProfileLoading) {
            onInitialProfileSettled()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
        if (granted && !isDeviceLocationEnabled(context)) {
            showEnableGpsDialog = true
        }
        if (granted && pendingRideAfterLocation) {
            pendingRideAfterLocation = false
            viewModel.requestRide()
        } else if (pendingRideAfterLocation) {
            pendingRideAfterLocation = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !CargoNotifier.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(splashDismissed, needsProfileCompletion) {
        CargoNotifier.ensureChannels(context)
        CargoBackgroundSyncWorker.schedulePeriodic(context)
        hasNotificationPermission = CargoNotifier.hasNotificationPermission(context)
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onLocationPermissionResult(alreadyGranted)
        if (!splashDismissed || needsProfileCompletion) return@LaunchedEffect
        delay(420L)
        if (!alreadyGranted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        } else {
            if (!isDeviceLocationEnabled(context)) {
                showEnableGpsDialog = true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.retryGpsFix()
                }
                Lifecycle.Event.ON_STOP -> {
                    CargoBackgroundSyncWorker.runOnceNow(context, delaySeconds = 10L)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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

    // Real-time system alert: New or updated driver offer for Rider
    val seenOfferKeys = remember { mutableSetOf<String>() }
    var offersSeeded by remember { mutableStateOf(false) }
    LaunchedEffect(activeOffers, activeRiderRide?.id, appLanguage) {
        if (activeRiderRide?.statusEnum != RideStatus.OPEN) {
            seenOfferKeys.clear()
            offersSeeded = false
            return@LaunchedEffect
        }
        val keyFor: (com.example.data.RideOffer) -> String = { "${it.id}_${it.expiresAtMillis}" }
        if (!offersSeeded) {
            seenOfferKeys.addAll(activeOffers.map(keyFor))
            offersSeeded = true
            return@LaunchedEffect
        }
        activeOffers.filter { keyFor(it) !in seenOfferKeys }.forEach { offer ->
            seenOfferKeys.add(keyFor(offer))
            CargoNotifier.notifyNewOffer(
                context = context,
                driverName = offer.driverName.ifBlank { strings.captain },
                priceText = "${pricingConfig.currencyLabel}${"%.2f".format(offer.offerPrice)}",
                etaMinutes = offer.etaMinutes,
                isArabic = appLanguage.isRtl
            )
            showTopAlert(
                if (appLanguage.isRtl) {
                    "عرض جديد من ${offer.driverName.ifBlank { strings.captain }}: ${offer.offerPrice.toInt()} ${pricingConfig.currencyLabel}"
                } else {
                    "New offer from ${offer.driverName.ifBlank { strings.captain }}: ${pricingConfig.currencyLabel} ${offer.offerPrice.toInt()}"
                }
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
    // Direct alerts auto-delete from Firestore once seen; broadcasts sync seen state to both DataStore & user profile.
    val sessionHandledNotifs = remember { mutableSetOf<String>() }
    LaunchedEffect(myAdminNotifications, adminNotifsLoaded, seenAdminNotifIds, isProfileLoading, profile.seenNotificationIds) {
        val persistedSeen = seenAdminNotifIds ?: return@LaunchedEffect
        if (!adminNotifsLoaded || isProfileLoading) return@LaunchedEffect
        val allSeen = persistedSeen + profile.seenNotificationIds
        val unseen = myAdminNotifications.filter { notif ->
            notif.id.isNotBlank() &&
                notif.id !in allSeen &&
                notif.id !in sessionHandledNotifs
        }
        if (unseen.isNotEmpty()) {
            sessionHandledNotifs.addAll(unseen.map { it.id })
            viewModel.markAdminNotificationsSeen(unseen)
            unseen.forEach { notif ->
                CargoNotifier.notifyAdminMessage(
                    context = context,
                    title = notif.title,
                    body = notif.body,
                    notificationIdOffset = notif.id.hashCode()
                )
            }
            val latest = unseen.first()
            showTopAlert("${latest.title}: ${latest.body}")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            showTopAlert(msg)
        }
    }

    LaunchedEffect(topAlertTick) {
        if (topAlertMessage != null) {
            delay(3800L)
            topAlertMessage = null
        }
    }

    BackHandler(enabled = !needsProfileCompletion && (isChatOpen || selectedTab != AppTab.MAP)) {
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
        role == UserRole.RIDER -> draft.dropoff?.let { LatLng(it.lat, it.lng) }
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
        val isLandscape = maxWidth > maxHeight
        val isShortLandscape = isLandscape && maxHeight < 520.dp
        val isExpanded = (maxWidth >= 700.dp && maxHeight >= 480.dp) || (isLandscape && maxWidth >= 540.dp)
        val isTabletExpanded = maxWidth >= 840.dp && maxHeight >= 520.dp
        val sideSheetWidth = if (isTabletExpanded) {
            400.dp
        } else {
            (maxWidth * 0.43f).coerceIn(248.dp, 380.dp)
        }

        if (needsProfileCompletion) {
            CompleteProfileScreen(
                profile = profile,
                email = userEmail,
                docsStore = viewModel.captainDocsStore,
                initialCaptainDocs = captainDocs,
                isBusy = isBusy,
                onToggleLanguage = onToggleLanguage,
                onSubmit = viewModel::completeOnboardingProfile,
                onSignOut = {
                    TripTrackingService.stop(context)
                    CargoBackgroundSyncWorker.cancel(context)
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        beforeSignOut = { viewModel.cleanupBeforeSignOut() }
                    )
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
        Scaffold(
            containerColor = CoalVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = CoalSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                        )
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) haptics.selection()
                                    viewModel.selectTab(tab)
                                },
                                icon = {
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (selected && !motionConfig.isSimplified) 1.12f else 1f,
                                        animationSpec = motionConfig.microSpring(),
                                        label = "navIconScale"
                                    )
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab, strings),
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab, strings),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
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
                    NavigationRail(
                        containerColor = CoalSurface,
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Vertical + WindowInsetsSides.Start
                        )
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) haptics.selection()
                                        viewModel.selectTab(tab)
                                    },
                                    icon = {
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (selected && !motionConfig.isSimplified) 1.12f else 1f,
                                            animationSpec = motionConfig.microSpring(),
                                            label = "railIconScale"
                                        )
                                        Icon(
                                            tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab, strings),
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel(tab, strings),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = EmberOrangeGlow,
                                        selectedTextColor = EmberOrangeGlow,
                                        indicatorColor = EmberOrangeContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                var lastSecondaryTab by remember { mutableStateOf(AppTab.TRIPS) }
                if (selectedTab != AppTab.MAP && (selectedTab != AppTab.ADMIN || viewModel.isAdmin)) {
                    lastSecondaryTab = selectedTab
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Keep the Map tab mounted so returning to it is instantaneous without reloading MapLibre tiles/styles.
                    run {
                        val hasFloatingOffers = !isExpanded && role == UserRole.RIDER &&
                            activeRiderRide?.statusEnum == RideStatus.OPEN &&
                            activeOffers.isNotEmpty()

                        val topHeaderRow: @Composable (Modifier) -> Unit = { rowMod ->
                            Row(
                                modifier = rowMod.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (role == UserRole.DRIVER) AzureBlueContainer.copy(alpha = 0.96f) else CoalSurface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, if (role == UserRole.DRIVER) AzureBlue.copy(alpha = 0.65f) else CoalBorder),
                                    shadowElevation = motionConfig.elevation(6.dp),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .testTag("active_role_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = LocalAppTheme.current.inAppLogoRes),
                                            contentDescription = strings.appName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                        )
                                        Text(
                                            text = if (role == UserRole.RIDER) strings.rider else strings.driver,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (role == UserRole.DRIVER) AzureBlueGlow else EmberOrangeGlow,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(Modifier.width(8.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LanguageToggleButton(
                                        currentLanguage = appLanguage,
                                        onToggle = onToggleLanguage
                                    )
                                    val isGpsWeakOrOff = hasLocationPermission &&
                                        (gpsSignalStatus is GpsSignalStatus.WeakSignal || gpsSignalStatus is GpsSignalStatus.LocationServicesOff)
                                    Surface(
                                        shape = CircleShape,
                                        color = CoalSurface.copy(alpha = 0.96f),
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isGpsWeakOrOff -> SignalAmber.copy(alpha = 0.8f)
                                                hasLocationPermission -> AzureBlue.copy(alpha = 0.55f)
                                                else -> CoalBorder
                                            }
                                        ),
                                        shadowElevation = motionConfig.elevation(6.dp),
                                        modifier = Modifier.pressBounce(pressedScale = 0.90f)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                when {
                                                    !hasLocationPermission -> permissionLauncher.launch(
                                                        arrayOf(
                                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                                            Manifest.permission.ACCESS_FINE_LOCATION
                                                        )
                                                    )
                                                    !isDeviceLocationEnabled(context) -> showEnableGpsDialog = true
                                                    else -> {
                                                        dismissedWeakGpsBanner = false
                                                        viewModel.recenterGps()
                                                    }
                                                }
                                            },
                                            modifier = Modifier.testTag("gps_recenter_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isGpsWeakOrOff) Icons.Rounded.GpsOff else Icons.Rounded.MyLocation,
                                                contentDescription = "Center GPS",
                                                tint = when {
                                                    isGpsWeakOrOff -> SignalAmber
                                                    hasLocationPermission -> AzureBlueGlow
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val topRouteAndOffersBlock: @Composable () -> Unit = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Compact Top Route Summary Card (Pickup + Dropoff + Direct Map Pin Buttons)
                                if (role == UserRole.RIDER && activeRiderRide == null && mapPickTarget == MapPickTarget.NONE) {
                                    val isAr = appLanguage.isRtl
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = CoalSurface.copy(alpha = 0.96f),
                                        border = BorderStroke(1.dp, CoalBorder),
                                        shadowElevation = 6.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 6.dp, end = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { openPickupTrigger++ }
                                                            .testTag("pickup_selector")
                                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.EmojiPeople,
                                                            contentDescription = if (isAr) "مكان الركوب" else "Pickup",
                                                            tint = SignalGreen,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = draft.pickup.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { viewModel.startMapPick(MapPickTarget.PICKUP) },
                                                        modifier = Modifier.testTag("pickup_map_pin_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AddLocationAlt,
                                                            contentDescription = if (isAr) "تحديد مكان الركوب على الخريطة" else "Pick pickup on map",
                                                            tint = SignalGreen,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 32.dp, end = 8.dp)
                                                        .height(0.5.dp)
                                                        .background(CoalBorder)
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { openDropoffTrigger++ }
                                                            .testTag("dropoff_selector")
                                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Flag,
                                                            contentDescription = if (isAr) "الوجهة" else "Drop-off",
                                                            tint = EmberOrangeGlow,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = draft.dropoff?.name
                                                                ?: if (isAr) "إلى أين؟ حدد وجهتك" else "Where to? Choose destination",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = if (draft.dropoff != null) {
                                                                MaterialTheme.colorScheme.onSurface
                                                            } else {
                                                                TextSecondary
                                                            },
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (draft.dropoff != null) {
                                                            Surface(
                                                                shape = RoundedCornerShape(999.dp),
                                                                color = EmberOrangeContainer,
                                                                border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.45f))
                                                            ) {
                                                                Text(
                                                                    text = if (isAr) {
                                                                        "~${draft.activeVehicleEtaMinutes} د · ${"%.1f".format(draft.distanceKm)} كم"
                                                                    } else {
                                                                        "~${draft.activeVehicleEtaMinutes} min · ${"%.1f".format(draft.distanceKm)} km"
                                                                    },
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = EmberOrangeGlow,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { viewModel.startMapPick(MapPickTarget.DROPOFF) },
                                                        modifier = Modifier.testTag("dropoff_map_pin_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AddLocationAlt,
                                                            contentDescription = if (isAr) "تحديد الوجهة على الخريطة" else "Pick drop-off on map",
                                                            tint = EmberOrangeGlow,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                enabled = draft.dropoff != null,
                                                onClick = {
                                                    val currentDropoff = draft.dropoff ?: return@IconButton
                                                    val oldPickup = draft.pickup
                                                    viewModel.updatePickup(currentDropoff)
                                                    viewModel.updateDropoff(oldPickup)
                                                },
                                                modifier = Modifier.testTag("swap_locations_button")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(CoalElevated),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.SwapVert,
                                                        contentDescription = if (isAr) "تبديل الاتجاه" else "Swap pickup and drop-off",
                                                        tint = if (draft.dropoff != null) {
                                                            EmberOrangeGlow
                                                        } else {
                                                            TextSecondary.copy(alpha = 0.45f)
                                                        },
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val mapContent: @Composable (
                            Modifier,
                            Dp,
                            Float,
                            Boolean,
                            (Boolean) -> Unit
                        ) -> Unit = { mapMod, bottomOverlayOffsetDp, overlayAlpha, includeTopChromeInMap, onMapInteractionChanged ->
                            Box(modifier = mapMod) {
                                LiveOsmMap(
                                    pickup = pickupLatLng,
                                    dropoff = dropoffLatLng,
                                    driverPosition = driverLivePos,
                                    driverBearing = driverBearing,
                                    routePoints = mainRoutePoints,
                                    alternativeRoutePoints = if (alternativeRoutePoints.size >= 2) listOf(alternativeRoutePoints) else emptyList(),
                                    approachRoutePoints = approachRoutePoints,
                                    nearbyDrivers = if (role == UserRole.RIDER && (activeRiderRide == null || activeRiderRide?.statusEnum == RideStatus.OPEN)) nearbyDrivers else emptyList(),
                                    radarRides = if (role == UserRole.DRIVER && driverOnline && activeDriverRide == null) openRadarRides else emptyList(),
                                    showGeohashGrid = role == UserRole.DRIVER && driverOnline,
                                    isSearchingDrivers = role == UserRole.RIDER && activeRiderRide?.statusEnum == RideStatus.OPEN,
                                    userLocation = currentLocation,
                                    useDarkTiles = useDarkMapTiles,
                                    pickTarget = mapPickTarget,
                                    canQuickTapMap = role == UserRole.RIDER && activeRiderRide == null,
                                    fitTrigger = cameraFitTrigger,
                                    recenterTrigger = cameraRecenterTrigger,
                                    attributionBottomPadding = if (overlayAlpha > 0.05f) bottomOverlayOffsetDp + 6.dp else 6.dp,
                                    onMapInteractionChanged = onMapInteractionChanged,
                                    onMapTap = { tapped ->
                                        viewModel.onMapPointSelected(tapped, appLanguage.code)
                                    }
                                )

                                if (includeTopChromeInMap) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(
                                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                                )
                                            )
                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        topHeaderRow(Modifier)
                                        topRouteAndOffersBlock()
                                    }
                                }

                                // Floating side controls: Map style toggle + Fit Route (glide cleanly above the bottom sheet)
                                if (!hasFloatingOffers && overlayAlpha > 0.02f) {
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 10.dp, bottom = bottomOverlayOffsetDp + 22.dp)
                                            .graphicsLayer { alpha = overlayAlpha },
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = CoalSurface.copy(alpha = 0.96f),
                                            border = BorderStroke(1.dp, CoalBorder),
                                            shadowElevation = motionConfig.elevation(4.dp),
                                            modifier = Modifier.pressBounce(pressedScale = 0.90f)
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
                                            color = CoalSurface.copy(alpha = 0.96f),
                                            border = BorderStroke(1.dp, CoalBorder),
                                            shadowElevation = motionConfig.elevation(4.dp),
                                            modifier = Modifier.pressBounce(pressedScale = 0.90f)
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
                                }

                                // Live ETA & distance tracking pill during active ride
                                val activeTrip = if (role == UserRole.RIDER) activeRiderRide else activeDriverRide
                                val etaInfo = liveApproachEta
                                if (overlayAlpha > 0.02f &&
                                    mapPickTarget == MapPickTarget.NONE &&
                                    activeTrip != null &&
                                    etaInfo != null &&
                                    activeTrip.statusEnum != RideStatus.OPEN &&
                                    activeTrip.statusEnum != RideStatus.COMPLETED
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
                                        shadowElevation = motionConfig.elevation(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 12.dp, bottom = bottomOverlayOffsetDp + 14.dp)
                                            .graphicsLayer { alpha = overlayAlpha }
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

                                // Weak GPS / location service warning pill (clearly informs user when signal cannot lock)
                                val showWeakGpsPill = overlayAlpha > 0.05f &&
                                    mapPickTarget == MapPickTarget.NONE &&
                                    hasLocationPermission &&
                                    !dismissedWeakGpsBanner &&
                                    (gpsSignalStatus is GpsSignalStatus.WeakSignal || gpsSignalStatus is GpsSignalStatus.LocationServicesOff)
                                if (showWeakGpsPill) {
                                    val isAr = appLanguage.isRtl
                                    val isOff = gpsSignalStatus is GpsSignalStatus.LocationServicesOff
                                    val msg = when {
                                        isOff && isAr -> "الـ GPS مقفول — فعّل خدمة الموقع لتحديد مكانك"
                                        isOff -> "GPS is off — enable location services"
                                        isAr -> "شبكة الـ GPS ضعيفة — مش قادرين نحدد مكانك بدقة، جرب مكان مفتوح"
                                        else -> "Weak GPS/network signal — can't pinpoint your location yet"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = SignalAmberContainer.copy(alpha = 0.96f),
                                        border = BorderStroke(1.2.dp, SignalAmber.copy(alpha = 0.85f)),
                                        shadowElevation = motionConfig.elevation(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(
                                                start = 12.dp,
                                                end = 62.dp,
                                                bottom = bottomOverlayOffsetDp + 14.dp
                                            )
                                            .graphicsLayer { alpha = overlayAlpha }
                                            .testTag("weak_gps_warning_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GpsOff,
                                                contentDescription = msg,
                                                tint = SignalAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = {
                                                    if (isOff) {
                                                        showEnableGpsDialog = true
                                                    } else {
                                                        viewModel.retryGpsFix()
                                                    }
                                                }
                                            ) {
                                                Text(
                                                    text = if (isOff) (if (isAr) "تفعيل" else "Enable") else (if (isAr) "تحديث" else "Retry"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SignalAmber,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            IconButton(onClick = { dismissedWeakGpsBanner = true }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = strings.cancel,
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Interactive tap-on-map picker banner
                                if (mapPickTarget != MapPickTarget.NONE) {
                                    val isAr = appLanguage.isRtl
                                    val bannerLabel = when (mapPickTarget) {
                                        MapPickTarget.PICKUP -> strings.tapMapPickup
                                        MapPickTarget.DROPOFF -> strings.tapMapDropoff
                                        MapPickTarget.HOME -> if (isAr) "اضغط على الخريطة لتحديد مكان البيت" else "Tap anywhere on the map for Home"
                                        MapPickTarget.WORK -> if (isAr) "اضغط على الخريطة لتحديد مكان الشغل" else "Tap anywhere on the map for Work"
                                        MapPickTarget.NONE -> ""
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = CoalCard.copy(alpha = 0.96f),
                                        border = BorderStroke(1.5.dp, EmberOrange),
                                        shadowElevation = motionConfig.elevation(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(
                                                start = 14.dp,
                                                end = 14.dp,
                                                top = 14.dp,
                                                bottom = bottomOverlayOffsetDp + 14.dp
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = bannerLabel,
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

                        val sheetBodyContent: @Composable () -> Unit = {
                            if (role == UserRole.RIDER) {
                                RiderFlowSheet(
                                    draft = draft,
                                    activeRide = activeRiderRide,
                                    offers = activeOffers,
                                    offerSort = offerSort,
                                    nearbyDriverCount = nearbyDrivers.size,
                                    unreadChatCount = unreadChatCount,
                                    isBusy = isBusy,
                                    currentAccountName = profile.displayName,
                                    homePlace = homePlace,
                                    workPlace = workPlace,
                                    lastRideSnapshot = lastRideSnapshot,
                                    placeSearchResults = placeSearchResults,
                                    isSearchingPlaces = isSearchingPlaces,
                                    onUpdatePickup = viewModel::updatePickup,
                                    onUpdateDropoff = viewModel::updateDropoff,
                                    onSelectVehicleType = viewModel::selectDraftVehicleType,
                                    onSelectPaymentMethod = viewModel::selectDraftPaymentMethod,
                                    onSaveHomePlace = viewModel::saveHomePlace,
                                    onSaveWorkPlace = viewModel::saveWorkPlace,
                                    onRebookLastRide = viewModel::rebookLastRide,
                                    onSearchPlaces = { q -> viewModel.searchPlaces(q, appLanguage.code) },
                                    onClearPlaceSearch = viewModel::clearPlaceSearch,
                                    onPickOnMap = viewModel::startMapPick,
                                    onUseCurrentLocationAsPickup = { viewModel.useCurrentLocationAsPickup(appLanguage.code) },
                                    onUseCurrentLocationAsHome = { viewModel.useCurrentLocationAsSavedPlace(isHome = true, languageCode = appLanguage.code) },
                                    onUseCurrentLocationAsWork = { viewModel.useCurrentLocationAsSavedPlace(isHome = false, languageCode = appLanguage.code) },
                                    onAdjustDraftFare = viewModel::adjustDraftFare,
                                    onToggleAutoAccept = viewModel::toggleAutoAcceptOffer,
                                    onToggleRoundTrip = viewModel::toggleRoundTrip,
                                    onUpdateDraftNote = viewModel::updateDraftNote,
                                    nearestCarEtaMin = nearestPickupEtaByVehicle.first,
                                    nearestMotoEtaMin = nearestPickupEtaByVehicle.second,
                                    openPickupTrigger = openPickupTrigger,
                                    openDropoffTrigger = openDropoffTrigger,
                                    openCancelTrigger = openCancelTrigger,
                                    onConsumePickupTrigger = { openPickupTrigger = 0 },
                                    onConsumeDropoffTrigger = { openDropoffTrigger = 0 },
                                    onConsumeCancelTrigger = { openCancelTrigger = 0 },
                                    onRequestRide = {
                                        val grantedNow = hasLocationPermission ||
                                            ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.ACCESS_FINE_LOCATION
                                            ) == PackageManager.PERMISSION_GRANTED ||
                                            ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                                            ) == PackageManager.PERMISSION_GRANTED
                                        if (grantedNow) {
                                            viewModel.onLocationPermissionResult(true)
                                            viewModel.requestRide()
                                        } else {
                                            pendingRideAfterLocation = true
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                    Manifest.permission.ACCESS_FINE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    onBumpActiveFare = viewModel::bumpActiveRideFare,
                                    onSelectSort = viewModel::setOfferSort,
                                    onAcceptOffer = viewModel::acceptOffer,
                                    onDeclineOffer = viewModel::declineOffer,
                                    showOffersInline = isExpanded,
                                    onMarkRiderComing = viewModel::markRiderComing,
                                    onOpenChat = viewModel::openChat,
                                    onCancelRide = { accountName, reason ->
                                        viewModel.cancelActiveRide(UserRole.RIDER, reason, accountName)
                                    },
                                    onSubmitRating = viewModel::submitRating,
                                    onDismissCompleted = viewModel::dismissCompletedCard
                                )
                            } else {
                                DriverFlowSheet(
                                    profile = profile,
                                    isProfileLoading = isProfileLoading,
                                    dashboardStats = captainDashboardStats,
                                    currencyLabel = pricingConfig.currencyLabel,
                                    enforceSubscription = pricingConfig.enforceSubscription,
                                    monthlySubscriptionFee = pricingConfig.monthlySubscriptionFee,
                                    isOnline = driverOnline,
                                    geohashCell = geohashCell,
                                    radarRides = openRadarRides,
                                    activeRide = activeDriverRide,
                                    unreadChatCount = unreadChatCount,
                                    isBusy = isBusy,
                                    offerExpiries = driverOfferExpiries,
                                    captainOffers = myDriverOffers,
                                    onToggleOnline = viewModel::setDriverOnline,
                                    onAcceptAtRiderFare = viewModel::acceptRideAtRiderFare,
                                    onSendOffer = viewModel::submitDriverOffer,
                                    onAdvanceTrip = viewModel::advanceDriverTrip,
                                    onOpenChat = viewModel::openChat,
                                    onCancelRide = { accountName, reason ->
                                        viewModel.cancelActiveRide(UserRole.DRIVER, reason, accountName)
                                    },
                                    onSubmitRiderRating = { ride, stars ->
                                        viewModel.submitAnonymousRating(ride, UserRole.DRIVER, stars)
                                    },
                                    onDismissCompleted = viewModel::dismissDriverCompletedCard
                                )
                            }
                        }

                        if (isExpanded) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                mapContent(
                                    Modifier.weight(1f).fillMaxHeight(),
                                    6.dp,
                                    1f,
                                    true,
                                    {}
                                )
                                Surface(
                                    shape = RoundedCornerShape(0.dp),
                                    color = CoalSurface,
                                    border = BorderStroke(1.dp, CoalBorder),
                                    shadowElevation = motionConfig.elevation(12.dp),
                                    modifier = Modifier
                                        .width(sideSheetWidth)
                                        .fillMaxHeight()
                                        .windowInsetsPadding(
                                            WindowInsets.safeDrawing.only(
                                                WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                                            )
                                        )
                                ) {
                                    sheetBodyContent()
                                }
                            }
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds()) {
                                val density = LocalDensity.current
                                val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                                val topSafePx = WindowInsets.safeDrawing.getTop(density).toFloat()
                                var topRowHeightPx by remember {
                                    mutableIntStateOf(with(density) { 52.dp.toPx() }.toInt())
                                }

                                val collapsedHeightPx = with(density) {
                                    (if (isShortLandscape) 58.dp else 66.dp).toPx()
                                }.coerceAtMost(totalHeightPx * 0.35f)
                                val halfHeightPx = (totalHeightPx * (if (hasFloatingOffers) 0.33f else 0.45f))
                                    .coerceIn(
                                        collapsedHeightPx + with(density) { 80.dp.toPx() },
                                        totalHeightPx * 0.62f
                                    )
                                val expandedTopClearancePx = topSafePx + topRowHeightPx.toFloat() + with(density) { 8.dp.toPx() }
                                val expandedHeightPx = (totalHeightPx - expandedTopClearancePx)
                                    .coerceAtLeast(halfHeightPx + with(density) { 64.dp.toPx() })

                                var sheetDetent by remember { mutableStateOf(PortraitSheetDetent.HALF) }
                                val sheetHeightPx = remember { Animatable(halfHeightPx) }
                                var isDraggingSheet by remember { mutableStateOf(false) }
                                var isMapHeld by remember { mutableStateOf(false) }
                                var detentBeforeMapHold by remember { mutableStateOf<PortraitSheetDetent?>(null) }

                                val currentCollapsed by rememberUpdatedState(collapsedHeightPx)
                                val currentHalf by rememberUpdatedState(halfHeightPx)
                                val currentExpanded by rememberUpdatedState(expandedHeightPx)

                                fun settleSheetWithVelocity(velocityY: Float) {
                                    val c = currentCollapsed
                                    val h = currentHalf
                                    val e = currentExpanded
                                    val cur = sheetHeightPx.value
                                    val targetDetent = when {
                                        velocityY < -750f -> if (cur < h) PortraitSheetDetent.HALF else PortraitSheetDetent.EXPANDED
                                        velocityY > 750f -> if (cur > h) PortraitSheetDetent.HALF else PortraitSheetDetent.COLLAPSED
                                        else -> {
                                            val projected = (cur - velocityY * 0.12f).coerceIn(c, e)
                                            listOf(
                                                PortraitSheetDetent.COLLAPSED to c,
                                                PortraitSheetDetent.HALF to h,
                                                PortraitSheetDetent.EXPANDED to e
                                            ).minByOrNull { abs(it.second - projected) }?.first
                                                ?: PortraitSheetDetent.HALF
                                        }
                                    }
                                    sheetDetent = targetDetent
                                    val targetPx = when (targetDetent) {
                                        PortraitSheetDetent.COLLAPSED -> c
                                        PortraitSheetDetent.HALF -> h
                                        PortraitSheetDetent.EXPANDED -> e
                                    }
                                    scope.launch {
                                        sheetHeightPx.animateTo(
                                            targetValue = targetPx,
                                            initialVelocity = if (motionConfig.isSimplified) 0f else -velocityY,
                                            animationSpec = motionConfig.sheetSpring()
                                        )
                                    }
                                }

                                LaunchedEffect(collapsedHeightPx, halfHeightPx, expandedHeightPx) {
                                    if (!isDraggingSheet && !isMapHeld) {
                                        val target = when (sheetDetent) {
                                            PortraitSheetDetent.COLLAPSED -> collapsedHeightPx
                                            PortraitSheetDetent.HALF -> halfHeightPx
                                            PortraitSheetDetent.EXPANDED -> expandedHeightPx
                                        }
                                        if (abs(sheetHeightPx.value - target) > 1f) {
                                            sheetHeightPx.animateTo(
                                                targetValue = target,
                                                animationSpec = motionConfig.sheetSpring()
                                            )
                                        }
                                    }
                                }

                                LaunchedEffect(isMapHeld) {
                                    if (isMapHeld) {
                                        if (!isDraggingSheet && mapPickTarget == MapPickTarget.NONE && sheetDetent != PortraitSheetDetent.COLLAPSED) {
                                            detentBeforeMapHold = sheetDetent
                                            sheetDetent = PortraitSheetDetent.COLLAPSED
                                            sheetHeightPx.animateTo(
                                                targetValue = currentCollapsed,
                                                animationSpec = motionConfig.sheetSpring()
                                            )
                                        }
                                    } else {
                                        val restoreDetent = detentBeforeMapHold
                                        detentBeforeMapHold = null
                                        if (restoreDetent != null && !isDraggingSheet && mapPickTarget == MapPickTarget.NONE) {
                                            sheetDetent = restoreDetent
                                            val targetPx = when (restoreDetent) {
                                                PortraitSheetDetent.COLLAPSED -> currentCollapsed
                                                PortraitSheetDetent.HALF -> currentHalf
                                                PortraitSheetDetent.EXPANDED -> currentExpanded
                                            }
                                            sheetHeightPx.animateTo(
                                                targetValue = targetPx,
                                                animationSpec = motionConfig.sheetSpring()
                                            )
                                        }
                                    }
                                }

                                var wasPickingOnMap by remember { mutableStateOf(false) }
                                LaunchedEffect(mapPickTarget) {
                                    if (mapPickTarget != MapPickTarget.NONE) {
                                        wasPickingOnMap = true
                                        detentBeforeMapHold = null
                                        sheetDetent = PortraitSheetDetent.COLLAPSED
                                        sheetHeightPx.animateTo(
                                            targetValue = currentCollapsed,
                                            animationSpec = motionConfig.sheetSpring()
                                        )
                                    } else if (wasPickingOnMap) {
                                        wasPickingOnMap = false
                                        sheetDetent = PortraitSheetDetent.HALF
                                        sheetHeightPx.animateTo(
                                            targetValue = currentHalf,
                                            animationSpec = motionConfig.sheetSpring()
                                        )
                                    }
                                }

                                val sheetNestedScroll = remember(scope) {
                                    object : NestedScrollConnection {
                                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                            val dy = available.y
                                            if (dy < 0f && sheetHeightPx.value < currentExpanded - 0.5f) {
                                                isDraggingSheet = true
                                                detentBeforeMapHold = null
                                                val next = (sheetHeightPx.value - dy).coerceIn(currentCollapsed, currentExpanded)
                                                val consumedHeight = next - sheetHeightPx.value
                                                scope.launch { sheetHeightPx.snapTo(next) }
                                                return Offset(0f, -consumedHeight)
                                            }
                                            return Offset.Zero
                                        }

                                        override fun onPostScroll(
                                            consumed: Offset,
                                            available: Offset,
                                            source: NestedScrollSource
                                        ): Offset {
                                            val dy = available.y
                                            if (dy > 0f && sheetHeightPx.value > currentCollapsed + 0.5f) {
                                                isDraggingSheet = true
                                                detentBeforeMapHold = null
                                                val next = (sheetHeightPx.value - dy).coerceIn(currentCollapsed, currentExpanded)
                                                val consumedHeight = next - sheetHeightPx.value
                                                scope.launch { sheetHeightPx.snapTo(next) }
                                                return Offset(0f, -consumedHeight)
                                            }
                                            return Offset.Zero
                                        }

                                        override suspend fun onPreFling(available: Velocity): Velocity {
                                            if (isDraggingSheet && available.y < 0f && sheetHeightPx.value < currentExpanded - 0.5f) {
                                                isDraggingSheet = false
                                                settleSheetWithVelocity(available.y)
                                                return available
                                            }
                                            return Velocity.Zero
                                        }

                                        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                            if (isDraggingSheet) {
                                                isDraggingSheet = false
                                                val atTopResting = abs(sheetHeightPx.value - currentExpanded) < 1f && available.y <= 0f
                                                if (!atTopResting) {
                                                    settleSheetWithVelocity(available.y)
                                                    return available
                                                } else {
                                                    sheetDetent = PortraitSheetDetent.EXPANDED
                                                }
                                            }
                                            return Velocity.Zero
                                        }
                                    }
                                }

                                // Derive settled detent dimensions once per snap instead of recomposing every drag pixel.
                                val settledHeightPx = when (sheetDetent) {
                                    PortraitSheetDetent.COLLAPSED -> collapsedHeightPx
                                    PortraitSheetDetent.HALF -> halfHeightPx
                                    PortraitSheetDetent.EXPANDED -> expandedHeightPx
                                }
                                val settledSheetHeightDp = with(density) { settledHeightPx.toDp() }
                                val expandedHeightDp = with(density) { expandedHeightPx.toDp() }
                                val sheetContentBottomInsetDp = with(density) {
                                    (expandedHeightPx - settledHeightPx).coerceAtLeast(0f).toDp()
                                }
                                val showRouteCard by remember(halfHeightPx, expandedHeightPx) {
                                    derivedStateOf {
                                        val frac = ((sheetHeightPx.value - halfHeightPx) /
                                            (expandedHeightPx - halfHeightPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                        (1f - frac * 1.9f) > 0.02f
                                    }
                                }
                                val showPeekSummary by remember(collapsedHeightPx, halfHeightPx) {
                                    derivedStateOf {
                                        val openFrac = ((sheetHeightPx.value - collapsedHeightPx) /
                                            (halfHeightPx - collapsedHeightPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                        (1f - openFrac * 2.5f) > 0.05f
                                    }
                                }
                                val blockBodyTouches by remember(collapsedHeightPx, halfHeightPx) {
                                    derivedStateOf {
                                        val openFrac = ((sheetHeightPx.value - collapsedHeightPx) /
                                            (halfHeightPx - collapsedHeightPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                        ((openFrac - 0.06f) / 0.34f).coerceIn(0f, 1f) <= 0.05f
                                    }
                                }
                                val settledOverlayAlpha = if (sheetDetent == PortraitSheetDetent.EXPANDED) 0f else 1f

                                // Layer 0: Constant full-bleed map (never re-measures or recomposes during sheet drag)
                                mapContent(
                                    Modifier.fillMaxSize(),
                                    settledSheetHeightDp,
                                    settledOverlayAlpha,
                                    false
                                ) { held ->
                                    isMapHeld = held
                                }

                                // Layer 1: Compact Route Summary Card right below top bar (hidden when focused offers overlay is open)
                                if (showRouteCard && !hasFloatingOffers) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.TopCenter)
                                            .zIndex(1f)
                                            .windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(
                                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                                )
                                            )
                                            .padding(horizontal = 10.dp, vertical = 2.dp)
                                            .graphicsLayer {
                                                val frac = ((sheetHeightPx.value - currentHalf) /
                                                    (currentExpanded - currentHalf).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                alpha = (1f - frac * 1.9f).coerceIn(0f, 1f)
                                            },
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Spacer(Modifier.height(with(density) { topRowHeightPx.toDp() } + 4.dp))
                                        topRouteAndOffersBlock()
                                    }
                                }

                                // Layer 1.5: Focused darkened scrim + stacked live captain offer cards above the compact bottom sheet
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = hasFloatingOffers,
                                    enter = motionConfig.overlayEnter(),
                                    exit = motionConfig.overlayExit(),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(1.5f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(CoalVoid.copy(alpha = 0.60f))
                                            .pointerInput(Unit) {
                                                awaitPointerEventScope {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        event.changes.forEach { it.consume() }
                                                    }
                                                }
                                            }
                                            .windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(
                                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                                )
                                            )
                                            .padding(
                                                start = 12.dp,
                                                end = 12.dp,
                                                top = 8.dp,
                                                bottom = settledSheetHeightDp + 6.dp
                                            )
                                    ) {
                                        val openRide = activeRiderRide
                                        if (openRide != null && activeOffers.isNotEmpty()) {
                                            RiderFloatingOffersStack(
                                                offers = activeOffers,
                                                currencyLabel = pricingConfig.currencyLabel,
                                                riderBudget = openRide.riderOfferFare,
                                                offerSort = offerSort,
                                                isBusy = isBusy,
                                                onSelectSort = viewModel::setOfferSort,
                                                onAcceptOffer = viewModel::acceptOffer,
                                                onDeclineOffer = viewModel::declineOffer,
                                                onCancelRequest = { openCancelTrigger++ }
                                            )
                                        }
                                    }
                                }

                                // Layer 2: GPU-translated Bottom Sheet (constant height = ZERO re-measure during drag!)
                                Surface(
                                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                    color = CoalSurface,
                                    border = BorderStroke(1.dp, CoalBorder),
                                    shadowElevation = motionConfig.elevation(16.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .zIndex(2f)
                                        .fillMaxWidth()
                                        .height(expandedHeightDp)
                                        .graphicsLayer {
                                            val clamped = sheetHeightPx.value.coerceIn(currentCollapsed, currentExpanded)
                                            translationY = (currentExpanded - clamped).coerceAtLeast(0f)
                                        }
                                ) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        // Pinned Interactive Handle Header (always reachable to pull down or pull all the way up)
                                        val isAr = appLanguage.isRtl
                                        val handleDragState = rememberDraggableState { delta ->
                                            val next = (sheetHeightPx.value - delta).coerceIn(currentCollapsed, currentExpanded)
                                            scope.launch { sheetHeightPx.snapTo(next) }
                                        }
                                        val collapsedDotColor = when {
                                            role == UserRole.DRIVER -> if (driverOnline) SignalGreen else TextSecondary
                                            activeRiderRide != null -> SignalGreen
                                            else -> EmberOrangeGlow
                                        }
                                        val collapsedSummaryText = when {
                                            role == UserRole.DRIVER && activeDriverRide != null ->
                                                "${activeDriverRide!!.pickupName} → ${activeDriverRide!!.dropoffName}"
                                            role == UserRole.DRIVER && driverOnline ->
                                                if (isAr) "أونلاين · ${openRadarRides.size} طلب قريب"
                                                else "Online · ${openRadarRides.size} nearby request(s)"
                                            role == UserRole.DRIVER ->
                                                if (isAr) "أوفلاين · اسحب لأعلى للتشغيل"
                                                else "Offline · Pull up to go online"
                                            activeRiderRide != null ->
                                                if (isAr) "رحلة نشطة · ${"%.0f".format(activeRiderRide!!.riderOfferFare)} ${pricingConfig.currencyLabel}"
                                                else "Active trip · ${"%.0f".format(activeRiderRide!!.riderOfferFare)} ${pricingConfig.currencyLabel}"
                                            draft.dropoff == null ->
                                                if (isAr) "موقعك جاهز · حدد وجهتك لطلب عربية"
                                                else "Location ready · Choose destination to ride"
                                            else -> {
                                                val vName = if (draft.vehicleType == VehicleType.CAR) {
                                                    if (isAr) "توصيلة عربية" else "Ride"
                                                } else {
                                                    if (isAr) "موتوسيكل" else "Moto"
                                                }
                                                "$vName · ~${"%.0f".format(draft.riderOfferFare)} ${pricingConfig.currencyLabel}"
                                            }
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .draggable(
                                                    orientation = Orientation.Vertical,
                                                    state = handleDragState,
                                                    onDragStarted = {
                                                        isDraggingSheet = true
                                                        detentBeforeMapHold = null
                                                    },
                                                    onDragStopped = { velocity ->
                                                        isDraggingSheet = false
                                                        settleSheetWithVelocity(velocity)
                                                    }
                                                )
                                                .clickable {
                                                    val next = when (sheetDetent) {
                                                        PortraitSheetDetent.COLLAPSED -> PortraitSheetDetent.HALF
                                                        PortraitSheetDetent.HALF -> PortraitSheetDetent.EXPANDED
                                                        PortraitSheetDetent.EXPANDED -> PortraitSheetDetent.HALF
                                                    }
                                                    sheetDetent = next
                                                    val target = when (next) {
                                                        PortraitSheetDetent.COLLAPSED -> currentCollapsed
                                                        PortraitSheetDetent.HALF -> currentHalf
                                                        PortraitSheetDetent.EXPANDED -> currentExpanded
                                                    }
                                                    scope.launch {
                                                        sheetHeightPx.animateTo(
                                                            targetValue = target,
                                                            animationSpec = motionConfig.sheetSpring()
                                                        )
                                                    }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                                .testTag("sheet_drag_handle"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(44.dp)
                                                    .height(4.5.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        if (isDraggingSheet) EmberOrangeGlow else CoalBorder
                                                    )
                                            )
                                            if (showPeekSummary) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .graphicsLayer {
                                                            val openFrac = ((sheetHeightPx.value - currentCollapsed) /
                                                                (currentHalf - currentCollapsed).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                            alpha = (1f - openFrac * 2.5f).coerceIn(0f, 1f)
                                                        },
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(collapsedDotColor)
                                                        )
                                                        Text(
                                                            text = collapsedSummaryText,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                                        contentDescription = if (isAr) "رفع النافذة" else "Expand sheet",
                                                        tint = EmberOrangeGlow,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            } else {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (sheetDetent == PortraitSheetDetent.EXPANDED) {
                                                            Icons.Rounded.KeyboardArrowDown
                                                        } else {
                                                            Icons.Rounded.KeyboardArrowUp
                                                        },
                                                        contentDescription = if (sheetDetent == PortraitSheetDetent.EXPANDED) {
                                                            if (isAr) "سحب لأسفل" else "Collapse sheet"
                                                        } else {
                                                            if (isAr) "سحب لأعلى" else "Expand sheet"
                                                        },
                                                        tint = TextSecondary.copy(alpha = 0.7f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .padding(bottom = sheetContentBottomInsetDp)
                                                .clipToBounds()
                                                .nestedScroll(sheetNestedScroll)
                                                .graphicsLayer {
                                                    val openFrac = ((sheetHeightPx.value - currentCollapsed) /
                                                        (currentHalf - currentCollapsed).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                    alpha = ((openFrac - 0.06f) / 0.34f).coerceIn(0f, 1f)
                                                }
                                        ) {
                                            sheetBodyContent()
                                            if (blockBodyTouches) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .pointerInput(Unit) {
                                                            awaitPointerEventScope {
                                                                while (true) {
                                                                    awaitPointerEvent(PointerEventPass.Initial)
                                                                        .changes
                                                                        .forEach { it.consume() }
                                                                }
                                                            }
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Layer 3: Pinned Top Header Bar (stays clean at the very top edge; yields to focused offers header)
                                if (!hasFloatingOffers) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.TopCenter)
                                            .zIndex(3f)
                                            .windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(
                                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                                )
                                            )
                                            .padding(horizontal = 10.dp, vertical = 2.dp)
                                    ) {
                                        topHeaderRow(Modifier.onSizeChanged { topRowHeightPx = it.height })
                                    }
                                }
                            }
                        }
                    }

                    // Secondary tabs slide smoothly over the warm Map layer and consume stray taps at Main pass.
                    androidx.compose.animation.AnimatedVisibility(
                        visible = selectedTab != AppTab.MAP,
                        enter = motionConfig.overlayEnter(),
                        exit = motionConfig.overlayExit(),
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(10f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(CoalVoid)
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Main)
                                                .changes
                                                .forEach { it.consume() }
                                        }
                                    }
                                }
                        ) {
                            AnimatedContent(
                                targetState = lastSecondaryTab,
                                transitionSpec = { motionConfig.tabTransform() },
                                label = "secondaryTabSwitch",
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                                when (tab) {
                    AppTab.MAP -> Unit
                    AppTab.TRIPS -> TripsHistoryScreen(
                        history = history,
                        onDeleteTrip = viewModel::deleteTripFromHistory,
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                if (isExpanded) {
                                    WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                                } else {
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                }
                            )
                        )
                    )

                    AppTab.ACCOUNT -> AccountScreen(
                        profile = profile,
                        email = userEmail,
                        activeRole = role,
                        isAdmin = viewModel.isAdmin,
                        homePlace = homePlace,
                        workPlace = workPlace,
                        placeSearchResults = placeSearchResults,
                        isSearchingPlaces = isSearchingPlaces,
                        onSearchPlaces = { q -> viewModel.searchPlaces(q, appLanguage.code) },
                        onClearPlaceSearch = viewModel::clearPlaceSearch,
                        onSaveHomePlace = viewModel::saveHomePlace,
                        onSaveWorkPlace = viewModel::saveWorkPlace,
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
                        hasPasswordProvider = viewModel.hasPasswordAuthProvider(),
                        onRequestPasswordResetCode = viewModel::submitPasswordResetRequest,
                        onChangePasswordWithOld = viewModel::changePasswordWithOldPassword,
                        onResetPasswordWithCode = viewModel::resetPasswordWithAdminCode,
                        onSendPasswordResetEmail = viewModel::sendPasswordResetEmailLink,
                        releaseConfig = appReleaseConfig,
                        onSignOut = {
                            TripTrackingService.stop(context)
                            CargoBackgroundSyncWorker.cancel(context)
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                beforeSignOut = { viewModel.cleanupBeforeSignOut() }
                            )
                        },
                        onDeleteOwnAccount = {
                            viewModel.deleteOwnAccountAndData {
                                TripTrackingService.stop(context)
                                CargoBackgroundSyncWorker.cancel(context)
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    beforeSignOut = {}
                                )
                            }
                        },
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                if (isExpanded) {
                                    WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                                } else {
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                }
                            )
                        )
                    )

                    AppTab.ADMIN -> if (viewModel.isAdmin) {
                        AdminDashboardScreen(
                            pricingConfig = pricingConfig,
                            users = adminUsers,
                            rides = adminRides,
                            reviews = adminReviews,
                            recoveryCodes = adminRecoveryCodes,
                            passwordResetRequests = adminPasswordResetRequests,
                            sentNotifications = adminSentNotifications,
                            releaseConfig = appReleaseConfig,
                            activeTheme = activeRemoteTheme,
                            fcmTokenSynced = profile.fcmToken.isNotBlank(),
                            isBusy = isBusy,
                            onSavePricing = viewModel::saveAdminPricing,
                            onUpdateVerification = viewModel::setCaptainVerification,
                            onBanUser = viewModel::banUser,
                            onDeleteUser = viewModel::deleteUserAccount,
                            onGrantSubscription = viewModel::grantCaptainSubscriptionMonth,
                            onExtendSubscriptionDays = viewModel::extendCaptainSubscriptionDays,
                            onReduceSubscriptionDays = viewModel::reduceCaptainSubscriptionDays,
                            onSetSubscriptionExempt = viewModel::setCaptainSubscriptionExempt,
                            onToggleSubscriptionActive = viewModel::toggleCaptainSubscriptionActive,
                            onRevokeSubscription = viewModel::revokeCaptainSubscription,
                            onSendNotification = viewModel::sendAdminNotification,
                            onDeleteNotification = viewModel::deleteAdminNotification,
                            onSaveReleaseConfig = viewModel::saveAdminReleaseConfig,
                            onSaveTheme = viewModel::saveAdminTheme,
                            onGenerateRecoveryCode = viewModel::generateRecoveryCode,
                            onRevokeRecoveryCode = viewModel::revokeRecoveryCode,
                            modifier = Modifier.windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    if (isExpanded) {
                                        WindowInsetsSides.End + WindowInsetsSides.Bottom
                                    } else {
                                        WindowInsetsSides.Horizontal
                                    }
                                )
                            )
                        )
                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // Animated Top Floating Alert Banner (replaces bottom snackbar so all errors/zone notices show at top)
        val alertText = topAlertMessage
        val isErrorAlert = alertText != null && (
            alertText.contains("خارج") || alertText.contains("برا") || alertText.contains("outside", ignoreCase = true) ||
                alertText.contains("غير متاح") || alertText.contains("could not", ignoreCase = true) ||
                alertText.contains("error", ignoreCase = true) || alertText.contains("failed", ignoreCase = true) ||
                alertText.contains("expired", ignoreCase = true) || alertText.contains("انتهت") ||
                alertText.contains("النت") || alertText.contains("مقطوع") || alertText.contains("قطع") ||
                alertText.contains("اتصال") || alertText.contains("إيقاف") || alertText.contains("انقطع") ||
                alertText.contains("network", ignoreCase = true) || alertText.contains("internet", ignoreCase = true) ||
                alertText.contains("disconnected", ignoreCase = true) || alertText.contains("offline", ignoreCase = true) ||
                alertText.contains("stopped", ignoreCase = true) || alertText.contains("timeout", ignoreCase = true) ||
                alertText.contains("timed out", ignoreCase = true) || alertText.contains("cancelled", ignoreCase = true)
            )
        val isSuccessAlert = alertText != null && !isErrorAlert && (
            alertText.contains("تم ") || alertText.contains("saved", ignoreCase = true) ||
                alertText.contains("updated", ignoreCase = true) || alertText.contains("accepted", ignoreCase = true) ||
                alertText.contains("sent", ignoreCase = true)
            )
        LaunchedEffect(topAlertTick) {
            if (topAlertTick > 0 && alertText != null) {
                when {
                    isErrorAlert -> haptics.reject()
                    isSuccessAlert -> haptics.success()
                    else -> haptics.tap()
                }
            }
        }
        AnimatedVisibility(
            visible = alertText != null,
            enter = motionConfig.toastEnter(),
            exit = motionConfig.toastExit(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    )
                )
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            if (alertText != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isErrorAlert -> SignalRedContainer
                        isSuccessAlert -> SignalGreenContainer
                        else -> CoalCard
                    },
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = when {
                            isErrorAlert -> SignalRed
                            isSuccessAlert -> SignalGreen
                            else -> EmberOrange
                        }
                    ),
                    shadowElevation = motionConfig.elevation(10.dp),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .clickable { topAlertMessage = null }
                        .testTag("top_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = alertText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                isErrorAlert -> SignalRed
                                isSuccessAlert -> SignalGreen
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    val chatRide = activeRideForChat
    if (!needsProfileCompletion && isChatOpen && chatRide != null && chatRide.statusEnum != RideStatus.OPEN) {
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
    if (!needsProfileCompletion && showAppReviewPrompt) {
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

    // Prompt user to turn on device Location Services (GPS) when off
    if (!needsProfileCompletion && showEnableGpsDialog) {
        val isAr = appLanguage.isRtl
        AlertDialog(
            onDismissRequest = { showEnableGpsDialog = false },
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "فعّل خدمة الموقع (GPS)" else "Turn on Location (GPS)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isAr) {
                        "خدمة الموقع (GPS) مقفولة على موبايلك. افتحها عشان نحدد نقطة التحرك بتاعتك تلقائياً على الخريطة."
                    } else {
                        "Device GPS is currently turned off. Enable Location Services so we can auto-set your pickup point on the map."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                EmberPrimaryButton(
                    text = if (isAr) "فتح إعدادات الموقع" else "Open Location Settings",
                    testTag = "open_location_settings_button",
                    onClick = {
                        showEnableGpsDialog = false
                        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                        runCatching { context.startActivity(intent) }
                    }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showEnableGpsDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isAr) "إلغاء" else "Later", color = TextSecondary)
                }
            }
        )
    }

    if (!needsProfileCompletion && pendingQuickMapTap != null) {
        val isAr = appLanguage.isRtl
        AlertDialog(
            onDismissRequest = viewModel::dismissQuickMapTap,
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "تحديد الموقع على الخريطة" else "Use Tapped Map Location",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAr) "عايز تحدد النقطة اللي ضغطت عليها دي كـ إيه؟" else "Choose whether this map point is your pickup or destination.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    EmberPrimaryButton(
                        text = if (isAr) "نقطة الركوب (التحرك من هنا)" else "Set as Pickup",
                        containerColor = SignalGreen,
                        contentColor = Color.Black,
                        testTag = "quick_tap_set_pickup",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.confirmQuickMapTap(MapPickTarget.PICKUP, appLanguage.code) }
                    )
                    EmberPrimaryButton(
                        text = if (isAr) "الوجهة (التوجه إلى هنا)" else "Set as Drop-off",
                        containerColor = EmberOrange,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        testTag = "quick_tap_set_dropoff",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.confirmQuickMapTap(MapPickTarget.DROPOFF, appLanguage.code) }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissQuickMapTap,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }

    ReleaseUpdateAndMaintenanceGate(
        releaseConfig = appReleaseConfig,
        isAdmin = viewModel.isAdmin
    )
}

private fun isDeviceLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        lm.isLocationEnabled
    } else {
        @Suppress("DEPRECATION")
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

private fun tabLabel(tab: AppTab, strings: AppStrings): String = when (tab) {
    AppTab.MAP -> strings.tabRide
    AppTab.TRIPS -> strings.tabTrips
    AppTab.ACCOUNT -> strings.tabAccount
    AppTab.ADMIN -> strings.tabAdmin
}

private enum class PortraitSheetDetent {
    COLLAPSED,
    HALF,
    EXPANDED
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.MAP -> if (selected) Icons.Rounded.Map else Icons.Outlined.Map
    AppTab.TRIPS -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    AppTab.ACCOUNT -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
    AppTab.ADMIN -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
}
