package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveDriver
import com.example.data.AdminNotification
import com.example.data.AppReleaseConfig
import com.example.data.AppReview
import com.example.data.BackgroundTaskQueue
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.ChatMessage
import com.example.data.EmberRepository
import com.example.data.GpsPublishPolicy
import com.example.data.GpsSignalStatus
import com.example.data.LastRideSnapshot
import com.example.data.LocationTracker
import com.example.data.NetworkMonitor
import com.example.data.OfferSortMode
import com.example.data.OfferStatus
import com.example.data.PasswordResetRequest
import com.example.data.PaymentMethod
import com.example.data.PricingConfig
import com.example.data.RecoveryCode
import com.example.data.Ride
import com.example.data.RideOffer
import com.example.data.RideStatus
import com.example.data.RolePreferences
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.data.friendlyFirestoreMessage
import com.example.data.isAdminEmail
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.geo.RoutingAndGeocoding
import com.example.geo.ServiceArea
import com.example.ui.components.MapPickTarget
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.ThemeCache
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Calendar
import kotlin.math.round
import kotlin.math.roundToInt

enum class AppTab { MAP, TRIPS, ACCOUNT, ADMIN }

data class RideDraft(
    val pickup: CityPlace = GeoHash.CITY_LANDMARKS[0],
    val dropoff: CityPlace? = null,
    val vehicleType: VehicleType = VehicleType.CAR,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val riderOfferFare: Double = 0.0,
    val autoAccept: Boolean = false,
    val note: String = "",
    val pricing: PricingConfig = PricingConfig(),
    val routeDistanceKm: Double? = null,
    val routeEtaMinutes: Int? = null,
    val routeMotoEtaMinutes: Int? = null,
    val isStreetRoute: Boolean = false,
    val roundTrip: Boolean = false
) {
    val hasDropoff: Boolean
        get() = dropoff != null
    val tripMultiplier: Double
        get() = if (roundTrip) 2.0 else 1.0
    val oneWayDistanceKm: Double
        get() {
            val dest = dropoff ?: return 0.0
            return routeDistanceKm ?: GeoHash.estimateRoadKm(
                GeoHash.haversineKm(LatLng(pickup.lat, pickup.lng), LatLng(dest.lat, dest.lng))
            )
        }
    val distanceKm: Double
        get() = oneWayDistanceKm * tripMultiplier
    val oneWayEtaMinutes: Int
        get() {
            if (dropoff == null) return 0
            return routeEtaMinutes ?: GeoHash.estimateMinutes(oneWayDistanceKm, VehicleType.CAR)
        }
    val oneWayMotoEtaMinutes: Int
        get() {
            if (dropoff == null) return 0
            return routeMotoEtaMinutes ?: GeoHash.estimateMinutes(oneWayDistanceKm, VehicleType.MOTORCYCLE)
        }
    val oneWayActiveVehicleEtaMinutes: Int
        get() = if (vehicleType == VehicleType.MOTORCYCLE) oneWayMotoEtaMinutes else oneWayEtaMinutes
    val etaMinutes: Int
        get() = oneWayEtaMinutes * (if (roundTrip) 2 else 1)
    val motoEtaMinutes: Int
        get() = oneWayMotoEtaMinutes * (if (roundTrip) 2 else 1)
    val activeVehicleEtaMinutes: Int
        get() = if (vehicleType == VehicleType.MOTORCYCLE) motoEtaMinutes else etaMinutes
    val isInsideMostakbal: Boolean
        get() = dropoff != null && ServiceArea.isTripInsideMostakbalCity(pickup, dropoff)
    val carSuggestedFare: Double
        get() = if (dropoff == null) {
            0.0
        } else {
            GeoHash.calculateSuggestedFare(oneWayDistanceKm, oneWayEtaMinutes, pricing, VehicleType.CAR, isInsideMostakbal) * tripMultiplier
        }
    val motoSuggestedFare: Double
        get() = if (dropoff == null) {
            0.0
        } else {
            GeoHash.calculateSuggestedFare(oneWayDistanceKm, oneWayMotoEtaMinutes, pricing, VehicleType.MOTORCYCLE, isInsideMostakbal) * tripMultiplier
        }
    val suggestedFare: Double
        get() = if (vehicleType == VehicleType.MOTORCYCLE) motoSuggestedFare else carSuggestedFare
    val minFare: Double
        get() = pricing.minFareFor(vehicleType, isInsideMostakbal) * tripMultiplier
    val maxFare: Double
        get() = pricing.maxFareFor(vehicleType, isInsideMostakbal) * tripMultiplier
}

data class CaptainEarningsStats(
    val todayTrips: Int = 0,
    val todayEarnings: Double = 0.0,
    val todayCash: Double = 0.0,
    val todayWallet: Double = 0.0,
    val todayInstaPay: Double = 0.0,
    val todayVodafoneCash: Double = 0.0,
    val todayCashPct: Int = 0,
    val todayWalletPct: Int = 0,
    val totalTrips: Int = 0,
    val totalEarnings: Double = 0.0,
    val totalCash: Double = 0.0,
    val totalWallet: Double = 0.0,
    val totalCashPct: Int = 0,
    val totalWalletPct: Int = 0
)

object CaptainEarningsCalculator {
    fun midnightStartMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun nextMidnightMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }

    fun compute(rides: List<Ride>, nowMillis: Long = System.currentTimeMillis()): CaptainEarningsStats {
        val todayStart = midnightStartMillis(nowMillis)
        val completed = rides.filter { it.statusEnum == RideStatus.COMPLETED }

        var todayTrips = 0
        var todayCash = 0.0
        var todayInsta = 0.0
        var todayVoda = 0.0

        var totalCash = 0.0
        var totalWallet = 0.0

        completed.forEach { ride ->
            val fare = ride.displayFare.coerceAtLeast(0.0)
            val method = ride.paymentMethodEnum
            if (method == PaymentMethod.CASH) {
                totalCash += fare
            } else {
                totalWallet += fare
            }
            val rideTime = (ride.updatedAt ?: ride.createdAt)?.toDate()?.time ?: 0L
            if (rideTime >= todayStart) {
                todayTrips++
                when (method) {
                    PaymentMethod.CASH -> todayCash += fare
                    PaymentMethod.INSTAPAY -> todayInsta += fare
                    PaymentMethod.VODAFONE_CASH -> todayVoda += fare
                }
            }
        }

        val todayWallet = todayInsta + todayVoda
        val todayTotal = todayCash + todayWallet
        val todayCashPct = if (todayTotal > 0.0) ((todayCash / todayTotal) * 100.0).roundToInt().coerceIn(0, 100) else 0
        val todayWalletPct = if (todayTotal > 0.0) (100 - todayCashPct).coerceIn(0, 100) else 0

        val totalEarnings = totalCash + totalWallet
        val totalCashPct = if (totalEarnings > 0.0) ((totalCash / totalEarnings) * 100.0).roundToInt().coerceIn(0, 100) else 0
        val totalWalletPct = if (totalEarnings > 0.0) (100 - totalCashPct).coerceIn(0, 100) else 0

        return CaptainEarningsStats(
            todayTrips = todayTrips,
            todayEarnings = todayTotal,
            todayCash = todayCash,
            todayWallet = todayWallet,
            todayInstaPay = todayInsta,
            todayVodafoneCash = todayVoda,
            todayCashPct = todayCashPct,
            todayWalletPct = todayWalletPct,
            totalTrips = completed.size,
            totalEarnings = totalEarnings,
            totalCash = totalCash,
            totalWallet = totalWallet,
            totalCashPct = totalCashPct,
            totalWalletPct = totalWalletPct
        )
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EmberViewModel(
    val currentUserId: String,
    val userEmail: String,
    private val initialDisplayName: String,
    private val initialPhotoUrl: String,
    private val repository: EmberRepository,
    private val locationTracker: LocationTracker,
    private val rolePreferences: RolePreferences,
    val captainDocsStore: CaptainDocsStore,
    private val networkMonitor: NetworkMonitor,
    private val themeCache: ThemeCache
) : ViewModel() {

    val isAdmin: Boolean = isAdminEmail(userEmail)

    private val _selectedTab = MutableStateFlow(AppTab.MAP)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _role = MutableStateFlow(UserRole.RIDER)
    val role: StateFlow<UserRole> = _role.asStateFlow()

    private val _driverOnline = MutableStateFlow(false)
    val driverOnline: StateFlow<Boolean> = _driverOnline.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(false)
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _currentLocation = MutableStateFlow(GeoHash.DEFAULT_CITY_CENTER)
    val currentLocation: StateFlow<LatLng> = _currentLocation.asStateFlow()

    private val _gpsSignalStatus = MutableStateFlow<GpsSignalStatus>(GpsSignalStatus.Idle)
    val gpsSignalStatus: StateFlow<GpsSignalStatus> = _gpsSignalStatus.asStateFlow()

    private var lastLanguageCode: String =
        if (java.util.Locale.getDefault().language == "ar") "ar" else "en"

    private val _draft = MutableStateFlow(createInitialDraft())
    val draft: StateFlow<RideDraft> = _draft.asStateFlow()

    private val _offerSort = MutableStateFlow(OfferSortMode.BEST)
    val offerSort: StateFlow<OfferSortMode> = _offerSort.asStateFlow()

    private val _isChatOpen = MutableStateFlow(false)
    val isChatOpen: StateFlow<Boolean> = _isChatOpen.asStateFlow()

    private val _lastSeenMessageCount = MutableStateFlow(0)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _dismissedCompletedRideId = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _captainDocs = MutableStateFlow(CaptainDocsSummary())
    val captainDocs: StateFlow<CaptainDocsSummary> = _captainDocs.asStateFlow()

    private val _driverOfferExpiries = MutableStateFlow<Map<String, Long>>(emptyMap())
    val driverOfferExpiries: StateFlow<Map<String, Long>> = _driverOfferExpiries.asStateFlow()

    val homePlace: StateFlow<CityPlace?> = rolePreferences.homePlaceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val workPlace: StateFlow<CityPlace?> = rolePreferences.workPlaceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val lastRideSnapshot: StateFlow<LastRideSnapshot?> = rolePreferences.lastRideFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // Live Real Map & Routing State
    private val _mainRoutePoints = MutableStateFlow<List<LatLng>>(emptyList())
    val mainRoutePoints: StateFlow<List<LatLng>> = _mainRoutePoints.asStateFlow()

    private val _alternativeRoutePoints = MutableStateFlow<List<LatLng>>(emptyList())
    val alternativeRoutePoints: StateFlow<List<LatLng>> = _alternativeRoutePoints.asStateFlow()

    private val _approachRoutePoints = MutableStateFlow<List<LatLng>>(emptyList())
    val approachRoutePoints: StateFlow<List<LatLng>> = _approachRoutePoints.asStateFlow()

    private val _liveApproachEta = MutableStateFlow<Pair<Double, Int>?>(null)
    val liveApproachEta: StateFlow<Pair<Double, Int>?> = _liveApproachEta.asStateFlow()

    private val _mapPickTarget = MutableStateFlow(MapPickTarget.NONE)
    val mapPickTarget: StateFlow<MapPickTarget> = _mapPickTarget.asStateFlow()

    private val _pendingQuickMapTap = MutableStateFlow<LatLng?>(null)
    val pendingQuickMapTap: StateFlow<LatLng?> = _pendingQuickMapTap.asStateFlow()

    private val _useDarkMapTiles = MutableStateFlow(true)
    val useDarkMapTiles: StateFlow<Boolean> = _useDarkMapTiles.asStateFlow()

    private val _cameraFitTrigger = MutableStateFlow(1)
    val cameraFitTrigger: StateFlow<Int> = _cameraFitTrigger.asStateFlow()

    private val _cameraRecenterTrigger = MutableStateFlow(0)
    val cameraRecenterTrigger: StateFlow<Int> = _cameraRecenterTrigger.asStateFlow()

    private val _placeSearchResults = MutableStateFlow<List<CityPlace>>(emptyList())
    val placeSearchResults: StateFlow<List<CityPlace>> = _placeSearchResults.asStateFlow()

    private val _isSearchingPlaces = MutableStateFlow(false)
    val isSearchingPlaces: StateFlow<Boolean> = _isSearchingPlaces.asStateFlow()

    val pricingConfig: StateFlow<PricingConfig> = repository.observePricingConfig()
        .catch { emit(PricingConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PricingConfig())

    val appReleaseConfig: StateFlow<AppReleaseConfig> = repository.observeAppReleaseConfig()
        .catch { emit(AppReleaseConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppReleaseConfig())

    val activeRemoteTheme: StateFlow<AppThemeId> = repository.observeThemeConfig()
        .onEach { theme -> themeCache.saveCachedTheme(theme) }
        .catch { emit(themeCache.readCachedTheme()) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            themeCache.readCachedTheme()
        )

    val adminUsers: StateFlow<List<UserProfile>> =
        if (isAdmin) {
            repository.observeAllUsersForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    private val _dismissedDriverCompletedRideId = MutableStateFlow<String?>(null)
    private val _showAppReviewPrompt = MutableStateFlow(false)
    val showAppReviewPrompt: StateFlow<Boolean> = _showAppReviewPrompt.asStateFlow()

    val adminReviews: StateFlow<List<AppReview>> =
        if (isAdmin) {
            repository.observeAppReviewsForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    private val _adminNotifsLoaded = MutableStateFlow(false)
    val adminNotifsLoaded: StateFlow<Boolean> = _adminNotifsLoaded.asStateFlow()

    val myAdminNotifications: StateFlow<List<AdminNotification>> =
        repository.observeMyAdminNotifications(currentUserId)
            .onEach { _adminNotifsLoaded.value = true }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val seenAdminNotifIds: StateFlow<Set<String>?> =
        rolePreferences.seenAdminNotificationIdsFlow(currentUserId)
            .map<Set<String>, Set<String>?> { it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun markAdminNotificationsSeen(notifications: List<AdminNotification>) {
        val ids = notifications.map { it.id.trim() }.filter { it.isNotBlank() }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            rolePreferences.markAdminNotificationsSeen(currentUserId, ids)
            val directIds = notifications
                .filter { it.targetUserId == currentUserId && it.id.isNotBlank() }
                .map { it.id }
            val broadcastIds = notifications
                .filter { it.targetUserId == "ALL" && it.id.isNotBlank() }
                .map { it.id }
            if (broadcastIds.isNotEmpty()) {
                repository.markBroadcastNotificationsSeen(broadcastIds)
            }
            directIds.forEach { id ->
                repository.deleteAdminNotification(id)
            }
        }
    }

    val adminSentNotifications: StateFlow<List<AdminNotification>> =
        if (isAdmin) {
            repository.observeAllAdminNotificationsForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    val adminRides: StateFlow<List<Ride>> =
        if (isAdmin) {
            repository.observeAllRidesForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    val adminRecoveryCodes: StateFlow<List<RecoveryCode>> =
        if (isAdmin) {
            repository.observeRecoveryCodesForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    val adminPasswordResetRequests: StateFlow<List<PasswordResetRequest>> =
        if (isAdmin) {
            repository.observePasswordResetRequestsForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    private class OfflineAbortCancellation : CancellationException("Internet disconnected")

    private var gpsJob: Job? = null
    private var mainRouteJob: Job? = null
    private var approachRouteJob: Job? = null
    private var searchJob: Job? = null
    private var activeMutationJob: Job? = null
    private var chatSendJob: Job? = null
    private val postTripQueue = BackgroundTaskQueue()
    private var hasReceivedFirstRealGps = false
    private var hasAutoSetPickupFromGps = false
    private var hasWarnedOutsideGps = false
    private var hasNotifiedWeakGpsThisEpisode = false
    private var lastApproachOrigin: LatLng? = null
    private var lastApproachTargetKey: String = ""
    private var lastGpsPublishMs = 0L
    private var lastGpsPublishLoc: LatLng? = null
    private var userManuallySwitchedRole = false
    private var autoAcceptRideId: String? = null
    private var lastMainRouteKey = ""
    private var lastMetricsRouteKey = ""

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Unable to load profile.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val isProfileLoading: StateFlow<Boolean> = profileState
        .map { it is UiState.Loading }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val riderRidesState: StateFlow<UiState<List<Ride>>> = repository.observeRiderRides(currentUserId)
        .map<List<Ride>, UiState<List<Ride>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Unable to load your rides.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val driverRidesState: StateFlow<UiState<List<Ride>>> = repository.observeDriverRides(currentUserId)
        .map<List<Ride>, UiState<List<Ride>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Unable to load driver trips.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _midnightDayEpoch = MutableStateFlow(CaptainEarningsCalculator.midnightStartMillis())

    val captainDashboardStats: StateFlow<CaptainEarningsStats> = combine(
        driverRidesState,
        _midnightDayEpoch
    ) { state, dayEpoch ->
        val rides = (state as? UiState.Success)?.data.orEmpty()
        CaptainEarningsCalculator.compute(rides, maxOf(System.currentTimeMillis(), dayEpoch))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CaptainEarningsStats())

    private val _optimisticRiderFareOverride = MutableStateFlow<Pair<String, Double>?>(null)
    private val _optimisticRiderComingIds = MutableStateFlow<Set<String>>(emptySet())
    private val _optimisticDriverStatusOverride = MutableStateFlow<Pair<String, RideStatus>?>(null)
    private val _optimisticDriverReturnLegIds = MutableStateFlow<Set<String>>(emptySet())
    private val _optimisticDeclinedOfferIds = MutableStateFlow<Set<String>>(emptySet())
    private val _optimisticChatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())

    val activeRiderRide: StateFlow<Ride?> = combine(
        riderRidesState,
        _dismissedCompletedRideId,
        _optimisticRiderFareOverride,
        _optimisticRiderComingIds
    ) { state, dismissedId, fareOverride, comingIds ->
        val rides = (state as? UiState.Success)?.data.orEmpty()
        val base = rides.firstOrNull { it.statusEnum.isActiveForRider }
            ?: rides.firstOrNull {
                it.statusEnum == RideStatus.COMPLETED &&
                    !it.riderRated &&
                    it.riderRatingGiven == null &&
                    it.id != dismissedId
            }
        base?.let { ride ->
            var next = ride
            if (fareOverride != null && fareOverride.first == ride.id && ride.statusEnum == RideStatus.OPEN) {
                next = next.copy(riderOfferFare = fareOverride.second)
            }
            if (ride.id in comingIds && ride.statusEnum == RideStatus.ARRIVED) {
                next = next.copy(riderIsComing = true)
            }
            next
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeDriverRide: StateFlow<Ride?> = combine(
        driverRidesState,
        _dismissedDriverCompletedRideId,
        _optimisticDriverStatusOverride,
        _optimisticDriverReturnLegIds
    ) { state, dismissedId, statusOverride, returnLegIds ->
        val rides = (state as? UiState.Success)?.data.orEmpty()
        val base = rides.firstOrNull { it.statusEnum.isActiveForDriver }
            ?: rides.firstOrNull {
                it.statusEnum == RideStatus.COMPLETED &&
                    !it.driverRated &&
                    it.id != dismissedId
            }
        base?.let { ride ->
            var next = ride
            if (statusOverride != null && statusOverride.first == ride.id) {
                next = next.copy(status = statusOverride.second.name)
            }
            if (ride.id in returnLegIds && ride.roundTrip && next.statusEnum == RideStatus.IN_PROGRESS) {
                next = next.copy(tripLeg = "RETURN")
            }
            next
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeRideForChat: StateFlow<Ride?> = combine(
        role,
        activeRiderRide,
        activeDriverRide
    ) { currentRole, riderRide, driverRide ->
        val candidate = if (currentRole == UserRole.RIDER) riderRide else driverRide
        candidate?.takeIf { it.statusEnum.isChatAvailable && it.driverId.isNotBlank() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val openRadarRides: StateFlow<List<Ride>> = combine(
        role,
        driverOnline,
        currentLocation,
        profileState
    ) { currentRole, online, loc, pState ->
        if (currentRole == UserRole.DRIVER && online) {
            val vt = (pState as? UiState.Success)?.data?.vehicleTypeEnum ?: VehicleType.CAR
            Triple(GeoHash.encode(loc.lat, loc.lng, precision = 6), loc, vt)
        } else null
    }
        .distinctUntilChanged { a, b ->
            if (a == null && b == null) true
            else if (a == null || b == null) false
            else a.first == b.first && a.third == b.third
        }
        .flatMapLatest { spec ->
        if (spec == null) flowOf(emptyList())
        else {
            val (_, loc, captainVehicleType) = spec
            repository.observeOpenRidesInGeohashWindow(loc)
                .map { rides ->
                    // Strict vehicle-type dispatch + sort nearest pickups first inside the 7-hex cluster
                    rides.filter { it.vehicleTypeEnum == captainVehicleType }
                        .sortedBy { GeoHash.haversineKm(loc, LatLng(it.pickupLat, it.pickupLng)) }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val allHexNearbyDrivers: StateFlow<Pair<LatLng, List<ActiveDriver>>> = combine(
        role,
        draft,
        activeRiderRide
    ) { currentRole, d, activeRide ->
        if (currentRole == UserRole.RIDER) {
            if (activeRide != null) {
                LatLng(activeRide.pickupLat, activeRide.pickupLng)
            } else {
                LatLng(d.pickup.lat, d.pickup.lng)
            }
        } else null
    }
        .distinctUntilChanged { a, b ->
            if (a == null && b == null) true
            else if (a == null || b == null) false
            else GeoHash.encode(a.lat, a.lng, precision = 6) == GeoHash.encode(b.lat, b.lng, precision = 6)
        }
        .flatMapLatest { pickupCenter ->
        if (pickupCenter == null) flowOf(pickupCenterFallback() to emptyList())
        else {
            repository.observeNearbyDrivers(pickupCenter)
                .map { drivers ->
                    val sorted = drivers.sortedBy {
                        GeoHash.haversineKm(pickupCenter, LatLng(it.lat, it.lng))
                    }
                    pickupCenter to sorted
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(pickupCenter to emptyList())
                }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        pickupCenterFallback() to emptyList()
    )

    private fun pickupCenterFallback(): LatLng =
        LatLng(_draft.value.pickup.lat, _draft.value.pickup.lng)

    val nearbyDrivers: StateFlow<List<ActiveDriver>> = combine(
        allHexNearbyDrivers,
        draft,
        activeRiderRide
    ) { (_, drivers), d, activeRide ->
        val targetVehicle = activeRide?.vehicleTypeEnum ?: d.vehicleType
        drivers.filter { it.vehicleTypeEnum == targetVehicle }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    /** Live pickup ETA in minutes for closest Car & Moto captains in the 7-hex pickup cluster. */
    val nearestPickupEtaByVehicle: StateFlow<Pair<Int?, Int?>> = allHexNearbyDrivers
        .map { (pickupCenter, drivers) ->
            val nearestCar = drivers.firstOrNull { it.vehicleTypeEnum == VehicleType.CAR }
            val nearestMoto = drivers.firstOrNull { it.vehicleTypeEnum == VehicleType.MOTORCYCLE }
            val carEta = nearestCar?.let {
                val roadKm = GeoHash.estimateRoadKm(GeoHash.haversineKm(pickupCenter, LatLng(it.lat, it.lng)))
                GeoHash.estimateMinutes(roadKm, VehicleType.CAR)
            }
            val motoEta = nearestMoto?.let {
                val roadKm = GeoHash.estimateRoadKm(GeoHash.haversineKm(pickupCenter, LatLng(it.lat, it.lng)))
                GeoHash.estimateMinutes(roadKm, VehicleType.MOTORCYCLE)
            }
            carEta to motoEta
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null to null)

    val activeOffers: StateFlow<List<RideOffer>> = combine(
        role,
        activeRiderRide
    ) { currentRole, riderRide ->
        if (currentRole == UserRole.RIDER && riderRide?.statusEnum == RideStatus.OPEN) {
            riderRide.id to riderRide.riderId
        } else null
    }
        .distinctUntilChanged()
        .flatMapLatest { spec ->
            if (spec == null) flowOf(emptyList())
            else repository.observeRideOffers(spec.first, spec.second).catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
        }
        .combine(_optimisticDeclinedOfferIds) { offers, declinedIds ->
            if (declinedIds.isEmpty()) offers else offers.filter { it.id !in declinedIds }
        }
        .combine(_offerSort) { offers, sortMode ->
            val pending = offers.filter { it.statusEnum == OfferStatus.PENDING }
            when (sortMode) {
                OfferSortMode.PRICE -> pending.sortedBy { it.offerPrice }
                OfferSortMode.ETA -> pending.sortedBy { it.etaMinutes }
                OfferSortMode.BEST -> pending.sortedBy {
                    // Composite score weighting fare competitiveness, ETA, and rating
                    (it.offerPrice * 1.1) + (it.etaMinutes * 0.65) - (it.driverRating * 0.8)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    /** Real-time status of this Captain's submitted offers on nearby open rides (PENDING / DECLINED). */
    val myDriverOffers: StateFlow<Map<String, RideOffer>> = openRadarRides
        .map { rides -> rides.map { it.id }.take(8) }
        .distinctUntilChanged()
        .flatMapLatest { rideIds ->
            if (rideIds.isEmpty()) flowOf(emptyMap())
            else repository.observeCaptainOffersForRides(rideIds).catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(emptyMap())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val chatMessages: StateFlow<List<ChatMessage>> = activeRideForChat.flatMapLatest { ride ->
        if (ride == null) flowOf(emptyList())
        else repository.observeRideMessages(ride).catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
    }.combine(_optimisticChatMessages) { remote, pending ->
        if (pending.isEmpty()) remote
        else {
            val activeRideId = remote.firstOrNull()?.rideId ?: activeRideForChat.value?.id
            val unmatched = pending.filter { p ->
                p.rideId == activeRideId && remote.none { r ->
                    r.senderId == p.senderId && r.text == p.text
                }
            }
            if (unmatched.isEmpty()) remote else remote + unmatched
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val unreadChatCount: StateFlow<Int> = combine(
        chatMessages,
        _isChatOpen,
        _lastSeenMessageCount
    ) { messages, open, lastSeen ->
        if (open) {
            _lastSeenMessageCount.value = messages.size
            0
        } else {
            val unreadFromOther = messages.drop(lastSeen).count { it.senderId != currentUserId }
            unreadFromOther.coerceAtLeast(0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _optimisticallyHiddenHistoryKeys = MutableStateFlow<Set<String>>(emptySet())

    val combinedHistory: StateFlow<List<Pair<Ride, UserRole>>> = combine(
        riderRidesState,
        driverRidesState,
        _optimisticallyHiddenHistoryKeys
    ) { riderState, driverState, hiddenKeys ->
        val r = (riderState as? UiState.Success)?.data.orEmpty()
            .filter { !it.hiddenByRider && "${it.id}_${UserRole.RIDER.name}" !in hiddenKeys }
            .map { it to UserRole.RIDER }
        val d = (driverState as? UiState.Success)?.data.orEmpty()
            .filter { !it.hiddenByDriver && "${it.id}_${UserRole.DRIVER.name}" !in hiddenKeys }
            .map { it to UserRole.DRIVER }
        (r + d).distinctBy { "${it.first.id}_${it.second.name}" }
            .sortedByDescending { it.first.createdAt?.toDate()?.time ?: 0L }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val currentGeohashCell: StateFlow<String> = currentLocation.map {
        GeoHash.encode(it.lat, it.lng, precision = 6)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GeoHash.encode(GeoHash.DEFAULT_CITY_CENTER.lat, GeoHash.DEFAULT_CITY_CENTER.lng, 6))

    private fun offlineBlockedMessage(): String =
        if (lastLanguageCode == "ar") {
            "النت مقطوع — اتأكد من الاتصال قبل ما تنفذ الطلب."
        } else {
            "Internet disconnected — reconnect before sending your request."
        }

    private fun offlineAbortedMessage(): String =
        if (lastLanguageCode == "ar") {
            "النت قطع! تم إيقاف الطلب فوراً عشان ما يحصلش تحميل أو يتكرر."
        } else {
            "Connection lost! Request stopped immediately so it won't hang or repeat."
        }

    private fun timeoutAbortedMessage(): String =
        if (lastLanguageCode == "ar") {
            "الاتصال ضعيف أو اتقطع — تم إيقاف الطلب، حاول تاني بعد ما الشبكة تستقر."
        } else {
            "Network timed out — request stopped so it won't repeat. Please try again."
        }

    private fun launchOnlineMutation(
        guardDuplicate: Boolean = true,
        showAbortedOnCancel: Boolean = true,
        timeoutMs: Long = 12_000L,
        onAbortedOrTimeout: (() -> Unit)? = null,
        block: suspend () -> Unit
    ) {
        if (guardDuplicate && (activeMutationJob?.isActive == true || _isBusy.value)) {
            return
        }
        if (!networkMonitor.isCurrentlyConnected()) {
            onAbortedOrTimeout?.invoke()
            _events.tryEmit(offlineBlockedMessage())
            return
        }
        val job = viewModelScope.launch {
            _isBusy.value = true
            try {
                withTimeout(timeoutMs) {
                    block()
                }
            } catch (_: TimeoutCancellationException) {
                onAbortedOrTimeout?.invoke()
                _events.tryEmit(timeoutAbortedMessage())
            } catch (ce: CancellationException) {
                onAbortedOrTimeout?.invoke()
                if (showAbortedOnCancel && (ce is OfflineAbortCancellation || !networkMonitor.isCurrentlyConnected())) {
                    _events.tryEmit(offlineAbortedMessage())
                }
                throw ce
            } finally {
                _isBusy.value = false
            }
        }
        activeMutationJob = job
        job.invokeOnCompletion {
            if (activeMutationJob === job) {
                activeMutationJob = null
            }
        }
    }

    init {
        // Immediately stop any in-flight mutation or chat send if internet drops
        viewModelScope.launch {
            networkMonitor.isOnlineFlow.collect { online ->
                if (!online) {
                    val currentJob = activeMutationJob
                    if (currentJob?.isActive == true) {
                        currentJob.cancel(OfflineAbortCancellation())
                    }
                    val currentChatJob = chatSendJob
                    if (currentChatJob?.isActive == true) {
                        currentChatJob.cancel(OfflineAbortCancellation())
                    }
                    if (_isBusy.value) {
                        _isBusy.value = false
                    }
                }
            }
        }
        // Automatic midnight (12:00 AM) rollover for Captain's daily shift stats
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _midnightDayEpoch.value = CaptainEarningsCalculator.midnightStartMillis(now)
                val waitMs = (CaptainEarningsCalculator.nextMidnightMillis(now) - now + 500L)
                    .coerceIn(1_000L, 24L * 3600L * 1000L + 5_000L)
                delay(waitMs)
            }
        }
        viewModelScope.launch {
            val loadedDocs = captainDocsStore.loadSummary()
            _captainDocs.value = loadedDocs
            val pending = rolePreferences.pendingDraftFlow.firstOrNull()
            val savedRole = pending?.preferredRole ?: rolePreferences.roleFlow.firstOrNull() ?: UserRole.RIDER
            _role.value = savedRole
            val hasPendingDraft = pending != null && (
                pending.fullName.isNotBlank() ||
                    pending.mobileNumber.isNotBlank() ||
                    pending.walletNumber.isNotBlank() ||
                    pending.vehicleMakeModel.isNotBlank() ||
                    pending.vehiclePhotoData.isNotBlank() ||
                    pending.docsUploadedCount > 0
                )
            val resolvedName = pending?.fullName?.takeIf { it.isNotBlank() } ?: initialDisplayName
            val resolvedMobile = pending?.mobileNumber.orEmpty()
            val resolvedMake = pending?.vehicleMakeModel.orEmpty()
            val resolvedColor = pending?.vehicleColor.orEmpty()
            val resolvedPlate = pending?.vehiclePlate.orEmpty()
            val resolvedWallet = pending?.walletNumber.orEmpty()
            val resolvedVehiclePhoto = pending?.vehiclePhotoData.orEmpty()
            val resolvedDocsCount = if (hasPendingDraft) maxOf(pending?.docsUploadedCount ?: 0, loadedDocs.count) else 0
            val resolvedVehicleType = pending?.vehicleType ?: VehicleType.CAR
            repository.ensureUserProfile(
                displayName = resolvedName,
                photoUrl = initialPhotoUrl,
                initialRole = savedRole,
                mobileNumber = resolvedMobile,
                vehicleMakeModel = resolvedMake,
                vehicleColor = resolvedColor,
                vehiclePlate = resolvedPlate,
                docsUploadedCount = if (hasPendingDraft && (savedRole == UserRole.DRIVER || resolvedDocsCount > 0)) resolvedDocsCount else 0,
                vehicleType = resolvedVehicleType,
                walletNumber = resolvedWallet,
                vehiclePhotoData = resolvedVehiclePhoto
            )
            if (hasPendingDraft) {
                rolePreferences.clearPendingProfile()
            }
            val loaded = profileState
                .map { (it as? UiState.Success)?.data }
                .firstOrNull { it != null }
            if (loaded != null && !userManuallySwitchedRole) {
                val targetRole = when {
                    loaded.roleEnum == UserRole.DRIVER && loaded.captainAccountEnabled -> UserRole.DRIVER
                    loaded.roleEnum == UserRole.RIDER && loaded.riderAccountEnabled -> UserRole.RIDER
                    loaded.captainAccountEnabled -> UserRole.DRIVER
                    else -> UserRole.RIDER
                }
                if (_role.value != targetRole) {
                    _role.value = targetRole
                    rolePreferences.saveRole(targetRole)
                }
            }
            val savedDriverOnline = rolePreferences.bgDriverOnlineFlow(currentUserId).firstOrNull() == true
            if (_role.value == UserRole.DRIVER && savedDriverOnline && loaded != null) {
                val liveCfg = runCatching { repository.observePricingConfig().firstOrNull() }.getOrNull() ?: pricingConfig.value
                val allowed = !loaded.accountDisabled &&
                    !loaded.isCurrentlyBanned &&
                    loaded.isVerifiedCaptain &&
                    (!liveCfg.enforceSubscription || loaded.subscriptionExempt || loaded.hasActiveSubscription)
                if (allowed) {
                    _driverOnline.value = true
                    repository.publishDriverBeacon(true, _currentLocation.value, 0.0, loaded)
                } else {
                    rolePreferences.saveBgDriverOnline(currentUserId, false)
                    _driverOnline.value = false
                }
            }
            syncFcmToken()
        }
        viewModelScope.launch {
            pricingConfig.collect { cfg ->
                val current = _draft.value
                val updated = current.copy(pricing = cfg)
                _draft.value = if (updated.dropoff != null) {
                    updated.copy(riderOfferFare = updated.suggestedFare)
                } else {
                    updated.copy(riderOfferFare = 0.0)
                }
                if (_driverOnline.value && _role.value == UserRole.DRIVER) {
                    val loadedProfile = (profileState.value as? UiState.Success)?.data
                    if (loadedProfile != null && checkCaptainEligibility(loadedProfile) != null) {
                        _driverOnline.value = false
                        rolePreferences.saveBgDriverOnline(currentUserId, false)
                        repository.publishDriverBeacon(false, _currentLocation.value, 0.0, loadedProfile)
                    }
                }
            }
        }
        // Automatically refresh Valhalla/OSRM main street route for active ride or rider draft
        viewModelScope.launch {
            combine(role, activeRiderRide, activeDriverRide, draft) { currentRole, riderRide, driverRide, d ->
                when {
                    currentRole == UserRole.RIDER && riderRide != null ->
                        Triple(
                            if (riderRide.isReturnLeg) {
                                LatLng(riderRide.dropoffLat, riderRide.dropoffLng) to LatLng(riderRide.pickupLat, riderRide.pickupLng)
                            } else {
                                LatLng(riderRide.pickupLat, riderRide.pickupLng) to LatLng(riderRide.dropoffLat, riderRide.dropoffLng)
                            },
                            false,
                            riderRide.vehicleTypeEnum
                        )
                    currentRole == UserRole.DRIVER && driverRide != null ->
                        Triple(
                            if (driverRide.isReturnLeg) {
                                LatLng(driverRide.dropoffLat, driverRide.dropoffLng) to LatLng(driverRide.pickupLat, driverRide.pickupLng)
                            } else {
                                LatLng(driverRide.pickupLat, driverRide.pickupLng) to LatLng(driverRide.dropoffLat, driverRide.dropoffLng)
                            },
                            false,
                            driverRide.vehicleTypeEnum
                        )
                    currentRole == UserRole.RIDER && d.dropoff != null ->
                        Triple(
                            LatLng(d.pickup.lat, d.pickup.lng) to LatLng(d.dropoff.lat, d.dropoff.lng),
                            true,
                            d.vehicleType
                        )
                    else -> null
                }
            }.collect { spec ->
                if (spec == null) {
                    mainRouteJob?.cancel()
                    lastMainRouteKey = ""
                    lastMetricsRouteKey = ""
                    _mainRoutePoints.value = emptyList()
                    _alternativeRoutePoints.value = emptyList()
                    return@collect
                }
                val (endpoints, updateDraftFare, vType) = spec
                fetchMainRouteIfNeeded(endpoints.first, endpoints.second, updateDraftFare, vType)
            }
        }
        // Automatically refresh live approach route (Captain -> Pickup, Drop-off, or Return to Pickup)
        viewModelScope.launch {
            combine(role, activeRiderRide, activeDriverRide) { currentRole, riderRide, driverRide ->
                val ride = if (currentRole == UserRole.RIDER) riderRide else driverRide
                ride?.takeIf {
                    it.statusEnum == RideStatus.MATCHED ||
                        it.statusEnum == RideStatus.ARRIVED ||
                        it.statusEnum == RideStatus.IN_PROGRESS
                }
            }.collect { ride ->
                if (ride == null || ride.driverLat == null || ride.driverLng == null) {
                    _approachRoutePoints.value = emptyList()
                    _liveApproachEta.value = null
                    lastApproachOrigin = null
                    lastApproachTargetKey = ""
                    return@collect
                }
                val origin = LatLng(ride.driverLat, ride.driverLng)
                val target = if (ride.statusEnum == RideStatus.IN_PROGRESS && !ride.isReturnLeg) {
                    LatLng(ride.dropoffLat, ride.dropoffLng)
                } else {
                    LatLng(ride.pickupLat, ride.pickupLng)
                }
                val targetKey = "${ride.id}_${ride.status}_${ride.tripLeg}"
                val movedKm = lastApproachOrigin?.let { GeoHash.haversineKm(it, origin) } ?: 999.0
                if (targetKey != lastApproachTargetKey || movedKm >= 0.20) {
                    lastApproachTargetKey = targetKey
                    lastApproachOrigin = origin
                    approachRouteJob?.cancel()
                    approachRouteJob = viewModelScope.launch {
                        val route = RoutingAndGeocoding.fetchDrivingRoute(origin, target)
                        _approachRoutePoints.value = route.points
                        _liveApproachEta.value = route.distanceKm to route.etaMinutes
                    }
                }
            }
        }
        // Auto-accept matching driver offer when Rider enabled "Auto-accept offer"
        viewModelScope.launch {
            combine(activeRiderRide, activeOffers) { ride, offers -> ride to offers }
                .collect { (ride, offers) ->
                    val targetRideId = autoAcceptRideId ?: return@collect
                    if (ride == null || ride.id != targetRideId || ride.statusEnum != RideStatus.OPEN) {
                        if (ride != null && ride.id == targetRideId && ride.statusEnum != RideStatus.OPEN) {
                            autoAcceptRideId = null
                        }
                        return@collect
                    }
                    if (_isBusy.value) return@collect
                    val now = System.currentTimeMillis()
                    val match = offers.firstOrNull { offer ->
                        offer.statusEnum == OfferStatus.PENDING &&
                            (offer.expiresAtMillis <= 0L || offer.expiresAtMillis > now) &&
                            offer.offerPrice <= ride.riderOfferFare + 0.01
                    }
                    if (match != null) {
                        autoAcceptRideId = null
                        acceptOffer(match)
                    }
                }
        }
    }

    private fun fetchMainRouteIfNeeded(
        from: LatLng,
        to: LatLng,
        updateDraftMetrics: Boolean,
        vehicleType: VehicleType = VehicleType.CAR
    ) {
        val pairKey = "%.4f,%.4f->%.4f,%.4f".format(from.lat, from.lng, to.lat, to.lng)
        val routeKey = "${vehicleType.name}:$pairKey"
        if (routeKey == lastMainRouteKey && _mainRoutePoints.value.size >= 2) return
        val isNewPair = pairKey != lastMetricsRouteKey
        lastMainRouteKey = routeKey
        mainRouteJob?.cancel()
        mainRouteJob = viewModelScope.launch {
            val result = RoutingAndGeocoding.fetchDrivingRoute(from, to, vehicleType)
            _mainRoutePoints.value = result.points
            _alternativeRoutePoints.value = result.alternativePoints
            if (!result.isStreetRoute) {
                lastMainRouteKey = ""
            }
            if (updateDraftMetrics && (isNewPair || result.isStreetRoute)) {
                val current = _draft.value
                val next = current.copy(
                    routeDistanceKm = result.distanceKm,
                    routeEtaMinutes = result.etaMinutes,
                    routeMotoEtaMinutes = result.motoEtaMinutes,
                    isStreetRoute = result.isStreetRoute
                )
                _draft.value = if (isNewPair) {
                    lastMetricsRouteKey = pairKey
                    next.copy(riderOfferFare = next.suggestedFare)
                } else {
                    next
                }
            }
            _cameraFitTrigger.value++
        }
    }

    private fun createInitialDraft(): RideDraft = RideDraft(
        pickup = GeoHash.CITY_LANDMARKS[0],
        dropoff = null,
        riderOfferFare = 0.0
    )

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun currentProfileOrDefault(): UserProfile {
        val loaded = (profileState.value as? UiState.Success)?.data
        return loaded ?: UserProfile(
            userId = currentUserId,
            displayName = initialDisplayName.ifBlank { "Cargo User" },
            photoUrl = initialPhotoUrl,
            preferredRole = role.value.name
        )
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun switchRole(newRole: UserRole) {
        if (_role.value == newRole) return
        val profile = currentProfileOrDefault()
        if (newRole == UserRole.DRIVER) {
            if (!profile.captainAccountEnabled) {
                _events.tryEmit("Create your Captain account from the Account tab first.")
                return
            }
            if (!profile.isVerifiedCaptain) {
                _events.tryEmit("Captain account is waiting for Admin approval before switching.")
                return
            }
        } else {
            if (!profile.riderAccountEnabled) {
                _events.tryEmit("Create your Rider account from the Account tab first.")
                return
            }
        }
        userManuallySwitchedRole = true
        _role.value = newRole
        viewModelScope.launch {
            rolePreferences.saveRole(newRole)
            repository.updatePreferredRole(newRole)
            if (newRole == UserRole.RIDER && _driverOnline.value) {
                setDriverOnline(false)
            }
        }
    }

    fun createLinkedRiderAccount() {
        val profile = currentProfileOrDefault()
        userManuallySwitchedRole = true
        launchOnlineMutation {
            val res = repository.activateLinkedRiderAccount()
            res.onSuccess {
                _role.value = UserRole.RIDER
                rolePreferences.saveRole(UserRole.RIDER)
                if (_driverOnline.value) setDriverOnline(false)
                _selectedTab.value = AppTab.MAP
                _events.tryEmit(
                    if (profile.isVerifiedCaptain) "Rider account activated! Switch accounts anytime from Account."
                    else "Rider account activated with your same info!"
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not create Rider account."))
            }
        }
    }

    fun submitLinkedCaptainUpgrade(
        vehicleType: VehicleType,
        makeModel: String,
        color: String,
        plate: String,
        walletNumber: String = "",
        vehiclePhotoData: String = ""
    ) {
        val docsCount = _captainDocs.value.count
        launchOnlineMutation {
            val res = repository.submitLinkedCaptainApplication(
                vehicleType = vehicleType,
                makeModel = makeModel,
                color = color,
                plate = plate,
                docsCount = docsCount,
                walletNumber = walletNumber,
                vehiclePhotoData = vehiclePhotoData
            )
            res.onSuccess {
                _events.tryEmit("Captain application sent! Wait for Admin approval to switch between Rider & Captain.")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Complete vehicle details and all 5 photos first.")
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _hasLocationPermission.value = granted
        if (granted) startLocationUpdates()
    }

    fun syncLanguageCode(code: String) {
        lastLanguageCode = code
    }

    private fun startLocationUpdates() {
        if (gpsJob?.isActive == true) return
        gpsJob = viewModelScope.launch {
            locationTracker.observeLocationWithStatus()
                .catch { /* Keep last known or default city center gracefully */ }
                .collect { telemetry ->
                    _gpsSignalStatus.value = telemetry.status
                    when (telemetry.status) {
                        is GpsSignalStatus.WeakSignal -> {
                            if (!hasNotifiedWeakGpsThisEpisode) {
                                hasNotifiedWeakGpsThisEpisode = true
                                _events.tryEmit(
                                    if (lastLanguageCode == "ar") {
                                        "إشارة الـ GPS أو الشبكة ضعيفة — مش قادرين نحدد مكانك بدقة، جرب التحرك لمكان مفتوح أو اختار من الخريطة."
                                    } else {
                                        "Weak GPS or network signal — unable to determine your exact location. Move to an open area or pick on the map."
                                    }
                                )
                            }
                        }
                        GpsSignalStatus.Locked -> {
                            hasNotifiedWeakGpsThisEpisode = false
                        }
                        else -> Unit
                    }

                    val loc = telemetry.location ?: return@collect
                    val prev = _currentLocation.value
                    val insideZone = ServiceArea.contains(loc)
                    _currentLocation.value = loc
                    if (!hasReceivedFirstRealGps) {
                        hasReceivedFirstRealGps = true
                        if (insideZone) {
                            _cameraRecenterTrigger.value++
                        } else if (!hasWarnedOutsideGps) {
                            hasWarnedOutsideGps = true
                            _events.tryEmit(
                                if (lastLanguageCode == "ar") {
                                    "موقعك الحالي خارج نطاق الخدمة (المستقبل / الشروق / العبور / مدينتي) — فعّل الموقع الحقيقي أو حدد نقطة التحرك داخل الخريطة."
                                } else {
                                    "Your GPS location is outside the service zone (El-Mostakbal / Shorouk / Obour / Madinaty). Pick a point inside the zone."
                                }
                            )
                        }
                    }
                    if (insideZone && !hasAutoSetPickupFromGps && activeRiderRide.value == null && _role.value == UserRole.RIDER) {
                        hasAutoSetPickupFromGps = true
                        val lang = lastLanguageCode
                        launch {
                            val place = RoutingAndGeocoding.reverseGeocode(loc, lang)
                            if (activeRiderRide.value == null && updatePickup(place)) {
                                _cameraRecenterTrigger.value++
                                _events.tryEmit(
                                    if (lang == "ar") {
                                        "تم تحديد نقطة التحرك من موقعك الحالي — اختار وجهتك دلوقتي"
                                    } else {
                                        "Pickup set to your current location — now choose your destination"
                                    }
                                )
                            }
                        }
                    }
                    val now = System.currentTimeMillis()
                    val elapsedMs = if (lastGpsPublishMs == 0L) Long.MAX_VALUE else (now - lastGpsPublishMs)
                    val movedKm = lastGpsPublishLoc?.let { GeoHash.haversineKm(it, loc) } ?: 999.0
                    val shouldPublish = GpsPublishPolicy.shouldPublish(
                        elapsedMs = elapsedMs,
                        movedKm = movedKm,
                        forceImmediate = lastGpsPublishLoc == null
                    )
                    if (shouldPublish && networkMonitor.isCurrentlyConnected()) {
                        lastGpsPublishMs = now
                        lastGpsPublishLoc = loc
                        val bearing = if (GeoHash.exactHaversineMeters(prev, loc) >= 5.0) {
                            GeoHash.bearingDegrees(prev, loc)
                        } else 0.0
                        val activeDriver = activeDriverRide.value
                        if (activeDriver != null && activeDriver.driverId == currentUserId) {
                            postTripQueue.enqueue {
                                if (networkMonitor.isCurrentlyConnected()) {
                                    repository.updateDriverGps(activeDriver.id, loc, bearing)
                                }
                            }
                        }
                        if (_role.value == UserRole.DRIVER && _driverOnline.value) {
                            val snapshotProfile = currentProfileOrDefault()
                            postTripQueue.enqueue {
                                if (networkMonitor.isCurrentlyConnected()) {
                                    repository.publishDriverBeacon(true, loc, bearing, snapshotProfile)
                                }
                            }
                        }
                    }
                }
        }
    }

    fun retryGpsFix() {
        if (!_hasLocationPermission.value) return
        gpsJob?.cancel()
        gpsJob = null
        hasNotifiedWeakGpsThisEpisode = false
        startLocationUpdates()
    }

    fun recenterGps() {
        if (_hasLocationPermission.value) {
            if (!locationTracker.isLocationEnabled()) {
                _gpsSignalStatus.value = GpsSignalStatus.LocationServicesOff
                _events.tryEmit(
                    if (lastLanguageCode == "ar") {
                        "خدمة الموقع (GPS) مقفولة — فعّلها لتحديد مكانك."
                    } else {
                        "Location services (GPS) are off — enable GPS to locate you."
                    }
                )
                return
            }
            val currentStatus = _gpsSignalStatus.value
            if (currentStatus is GpsSignalStatus.WeakSignal || !hasReceivedFirstRealGps) {
                retryGpsFix()
                _events.tryEmit(
                    if (lastLanguageCode == "ar") {
                        "الشبكة ضعيفة والـ GPS لسه مش قادر يوصل لمكانك بدقة — جرب التحرك لمكان مفتوح أو اختار على الخريطة."
                    } else {
                        "Weak GPS/network signal — still trying to lock your location. Move to an open area or pick on the map."
                    }
                )
                return
            }
            startLocationUpdates()
            _cameraRecenterTrigger.value++
            val inside = ServiceArea.contains(_currentLocation.value)
            _events.tryEmit(
                if (inside) {
                    if (lastLanguageCode == "ar") "تم تحديد موقعك الحالي على الخريطة" else "GPS centered on your live position."
                } else {
                    if (lastLanguageCode == "ar") {
                        "موقعك الحالي خارج نطاق الخدمة — تم التركيز على مدينة المستقبل."
                    } else {
                        "Your GPS is outside the service zone — centered on El-Mostakbal City."
                    }
                }
            )
        } else {
            _currentLocation.value = GeoHash.DEFAULT_CITY_CENTER
            _cameraRecenterTrigger.value++
            _events.tryEmit(
                if (lastLanguageCode == "ar") {
                    "تم التركيز على مدينة المستقبل. فعّل الموقع لـ GPS مباشر."
                } else {
                    "Centered on El-Mostakbal City. Grant location for live GPS."
                }
            )
        }
    }

    fun requestFitRoute() {
        _cameraFitTrigger.value++
    }

    fun toggleMapTileStyle() {
        _useDarkMapTiles.value = !_useDarkMapTiles.value
    }

    fun startMapPick(target: MapPickTarget) {
        _pendingQuickMapTap.value = null
        _mapPickTarget.value = target
    }

    fun cancelMapPick() {
        _mapPickTarget.value = MapPickTarget.NONE
    }

    fun dismissQuickMapTap() {
        _pendingQuickMapTap.value = null
    }

    fun confirmQuickMapTap(target: MapPickTarget, languageCode: String) {
        val latLng = _pendingQuickMapTap.value ?: return
        _pendingQuickMapTap.value = null
        applyMapPointForTarget(latLng, target, languageCode)
    }

    fun onMapPointSelected(latLng: LatLng, languageCode: String) {
        lastLanguageCode = languageCode
        val target = _mapPickTarget.value
        if (target == MapPickTarget.NONE) {
            if (_role.value == UserRole.RIDER && activeRiderRide.value == null) {
                if (!ServiceArea.contains(latLng)) {
                    _events.tryEmit(ServiceArea.outsideZoneMessage(languageCode == "ar"))
                    return
                }
                _pendingQuickMapTap.value = latLng
            }
            return
        }
        _mapPickTarget.value = MapPickTarget.NONE
        applyMapPointForTarget(latLng, target, languageCode)
    }

    private fun applyMapPointForTarget(latLng: LatLng, target: MapPickTarget, languageCode: String) {
        lastLanguageCode = languageCode
        if (!ServiceArea.contains(latLng)) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(languageCode == "ar"))
            return
        }
        viewModelScope.launch {
            val place = RoutingAndGeocoding.reverseGeocode(latLng, languageCode)
            when (target) {
                MapPickTarget.PICKUP -> if (updatePickup(place)) _cameraFitTrigger.value++
                MapPickTarget.DROPOFF -> if (updateDropoff(place)) _cameraFitTrigger.value++
                MapPickTarget.HOME -> saveHomePlace(place)
                MapPickTarget.WORK -> saveWorkPlace(place)
                MapPickTarget.NONE -> Unit
            }
        }
    }

    fun useCurrentLocationAsPickup(languageCode: String) {
        lastLanguageCode = languageCode
        val loc = _currentLocation.value
        if (!ServiceArea.contains(loc)) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(languageCode == "ar"))
            return
        }
        viewModelScope.launch {
            val place = RoutingAndGeocoding.reverseGeocode(loc, languageCode)
            if (updatePickup(place)) _cameraFitTrigger.value++
        }
    }

    fun useCurrentLocationAsSavedPlace(isHome: Boolean, languageCode: String) {
        lastLanguageCode = languageCode
        val loc = _currentLocation.value
        if (!ServiceArea.contains(loc)) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(languageCode == "ar"))
            return
        }
        viewModelScope.launch {
            val place = RoutingAndGeocoding.reverseGeocode(loc, languageCode)
            if (isHome) saveHomePlace(place) else saveWorkPlace(place)
        }
    }

    fun searchPlaces(query: String, languageCode: String) {
        lastLanguageCode = languageCode
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _placeSearchResults.value = emptyList()
            _isSearchingPlaces.value = false
            return
        }
        val bias = _currentLocation.value
        val localMatches = ServiceArea.matchingLandmarks(trimmed, bias)
        _placeSearchResults.value = localMatches

        val normalizedQuery = com.example.geo.ArabicTextNormalizer.stripNoiseTokens(
            com.example.geo.ArabicTextNormalizer.normalize(trimmed)
        )
        val hasExactLocalBuilding = localMatches.any { place ->
            place.id.startsWith("bldg_") &&
                com.example.geo.ArabicTextNormalizer.stripNoiseTokens(
                    com.example.geo.ArabicTextNormalizer.normalize(place.name)
                ) == normalizedQuery
        }
        if (trimmed.length < 2 || hasExactLocalBuilding) {
            _isSearchingPlaces.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearchingPlaces.value = true
            kotlinx.coroutines.delay(280L)
            val remoteResults = RoutingAndGeocoding
                .searchPlaces(trimmed, bias, languageCode)
                .filter { ServiceArea.contains(it.lat, it.lng) }
            val merged = com.example.geo.ArabicSearchEngine.searchAndRank(
                rawQuery = trimmed,
                candidates = localMatches + remoteResults,
                biasLocation = bias,
                limit = 60
            )
            _placeSearchResults.value = merged
            _isSearchingPlaces.value = false
        }
    }

    fun clearPlaceSearch() {
        searchJob?.cancel()
        _placeSearchResults.value = emptyList()
        _isSearchingPlaces.value = false
    }

    fun updatePickup(place: CityPlace): Boolean {
        if (!ServiceArea.contains(place.lat, place.lng)) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(lastLanguageCode == "ar"))
            return false
        }
        val current = _draft.value
        val next = current.copy(
            pickup = place,
            routeDistanceKm = null,
            routeEtaMinutes = null,
            routeMotoEtaMinutes = null,
            isStreetRoute = false
        )
        _draft.value = if (next.dropoff != null) {
            next.copy(riderOfferFare = next.suggestedFare)
        } else {
            next.copy(riderOfferFare = 0.0)
        }
        return true
    }

    fun updateDropoff(place: CityPlace): Boolean {
        if (!ServiceArea.contains(place.lat, place.lng)) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(lastLanguageCode == "ar"))
            return false
        }
        val current = _draft.value
        val next = current.copy(
            dropoff = place,
            routeDistanceKm = null,
            routeEtaMinutes = null,
            routeMotoEtaMinutes = null,
            isStreetRoute = false
        )
        _draft.value = next.copy(riderOfferFare = next.suggestedFare)
        return true
    }

    fun adjustDraftFare(delta: Double) {
        val current = _draft.value
        if (current.dropoff == null) return
        val next = round((current.riderOfferFare + delta) * 2.0) / 2.0
        val clamped = next.coerceIn(current.minFare, current.maxFare)
        _draft.value = current.copy(riderOfferFare = clamped)
    }

    fun updateDraftNote(note: String) {
        _draft.value = _draft.value.copy(note = note.take(180))
    }

    fun setOfferSort(mode: OfferSortMode) {
        _offerSort.value = mode
    }

    fun selectDraftVehicleType(vehicleType: VehicleType) {
        val current = _draft.value
        val next = current.copy(vehicleType = vehicleType)
        _draft.value = if (next.dropoff != null) {
            next.copy(riderOfferFare = next.suggestedFare)
        } else {
            next.copy(riderOfferFare = 0.0)
        }
    }

    fun selectDraftPaymentMethod(paymentMethod: PaymentMethod) {
        _draft.value = _draft.value.copy(paymentMethod = paymentMethod)
    }

    fun toggleAutoAcceptOffer(enabled: Boolean) {
        _draft.value = _draft.value.copy(autoAccept = enabled)
    }

    fun toggleRoundTrip(enabled: Boolean) {
        val current = _draft.value
        val next = current.copy(roundTrip = enabled)
        _draft.value = if (next.dropoff != null) {
            next.copy(riderOfferFare = next.suggestedFare)
        } else {
            next.copy(riderOfferFare = 0.0)
        }
    }

    fun saveHomePlace(place: CityPlace) {
        if (!ServiceArea.contains(place.lat, place.lng)) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(lastLanguageCode == "ar"))
            return
        }
        viewModelScope.launch {
            rolePreferences.saveHomePlace(place)
            _events.tryEmit(if (lastLanguageCode == "ar") "تم حفظ مكان البيت: ${place.name}" else "Home saved: ${place.name}")
        }
    }

    fun saveWorkPlace(place: CityPlace) {
        if (!ServiceArea.contains(place.lat, place.lng)) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(lastLanguageCode == "ar"))
            return
        }
        viewModelScope.launch {
            rolePreferences.saveWorkPlace(place)
            _events.tryEmit(if (lastLanguageCode == "ar") "تم حفظ مكان الشغل: ${place.name}" else "Work saved: ${place.name}")
        }
    }

    fun rebookLastRide() {
        val last = lastRideSnapshot.value ?: return
        if (!ServiceArea.contains(last.pickup.lat, last.pickup.lng) ||
            !ServiceArea.contains(last.dropoff.lat, last.dropoff.lng)
        ) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(lastLanguageCode == "ar"))
            return
        }
        val current = _draft.value
        val next = current.copy(
            pickup = last.pickup,
            dropoff = last.dropoff,
            vehicleType = last.vehicleType,
            paymentMethod = last.paymentMethod,
            routeDistanceKm = null,
            routeEtaMinutes = null,
            isStreetRoute = false
        )
        _draft.value = next.copy(riderOfferFare = next.suggestedFare)
        _cameraFitTrigger.value++
        _events.tryEmit(if (lastLanguageCode == "ar") "تم استرجاع آخر مشوار!" else "Last ride loaded!")
    }

    fun requestRide() {
        val profile = currentProfileOrDefault()
        if (profile.accountDisabled) {
            _events.tryEmit("Your account has been disabled by Admin.")
            return
        }
        if (profile.isCurrentlyBanned) {
            _events.tryEmit("Your account is temporarily suspended.")
            return
        }
        val d = _draft.value
        val dropoff = d.dropoff
        if (dropoff == null) {
            _events.tryEmit(
                if (lastLanguageCode == "ar") "حدد الوجهة اللي عايز تروحلها الأول"
                else "Choose your destination first"
            )
            return
        }
        if (!ServiceArea.contains(d.pickup.lat, d.pickup.lng) ||
            !ServiceArea.contains(dropoff.lat, dropoff.lng)
        ) {
            _events.tryEmit(ServiceArea.outsideZoneMessage(lastLanguageCode == "ar"))
            return
        }
        if (d.pickup.id == dropoff.id || d.distanceKm < 0.1) {
            _events.tryEmit(
                if (lastLanguageCode == "ar") "اختار نقطة وصول مختلفة عن نقطة الركوب."
                else "Choose a different pickup and drop-off spot."
            )
            return
        }
        launchOnlineMutation {
            val res = repository.createRideRequest(
                profile = profile,
                pickup = d.pickup,
                dropoff = dropoff,
                riderOfferFare = d.riderOfferFare,
                note = d.note,
                routeDistanceKm = d.routeDistanceKm,
                routeEtaMinutes = d.oneWayActiveVehicleEtaMinutes,
                pricing = d.pricing,
                vehicleType = d.vehicleType,
                paymentMethod = d.paymentMethod,
                roundTrip = d.roundTrip
            )
            res.onSuccess { rideId ->
                autoAcceptRideId = if (d.autoAccept) rideId else null
                _dismissedCompletedRideId.value = null
                rolePreferences.saveLastRide(
                    LastRideSnapshot(
                        pickup = d.pickup,
                        dropoff = dropoff,
                        vehicleType = d.vehicleType,
                        paymentMethod = d.paymentMethod
                    )
                )
                _events.tryEmit(
                    if (lastLanguageCode == "ar") {
                        if (d.roundTrip) "تم إرسال طلب ذهاب وعودة لأقرب كباتن ${d.vehicleType.labelAr}!"
                        else "تم إرسال طلبك لأقرب كباتن ${d.vehicleType.labelAr}!"
                    } else {
                        if (d.roundTrip) "Round trip broadcast to nearby ${d.vehicleType.labelEn} captains!"
                        else "Broadcast to nearby ${d.vehicleType.labelEn} captains!"
                    }
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not create ride request."))
            }
        }
    }

    fun bumpActiveRideFare(delta: Double) {
        val ride = activeRiderRide.value ?: return
        if (ride.statusEnum != RideStatus.OPEN) return
        val cfg = pricingConfig.value
        val insideMostakbal = ServiceArea.isTripInsideMostakbalCity(
            ride.pickupLat,
            ride.pickupLng,
            ride.dropoffLat,
            ride.dropoffLng
        )
        val multiplier = if (ride.roundTrip) 2.0 else 1.0
        val minF = cfg.minFareFor(ride.vehicleTypeEnum, insideMostakbal) * multiplier
        val maxF = cfg.maxFareFor(ride.vehicleTypeEnum, insideMostakbal) * multiplier
        val nextFare = (round((ride.riderOfferFare + delta))).coerceIn(minF, maxF)
        if (delta > 0 && nextFare <= ride.riderOfferFare + 0.01) {
            _events.tryEmit(
                if (lastLanguageCode == "ar") "وصلت للحد الأقصى للسعر (${maxF.toInt()} ${cfg.currencyLabel})."
                else "Maximum fare limit reached (${cfg.currencyLabel} ${maxF.toInt()})."
            )
            return
        }
        if (delta < 0 && nextFare >= ride.riderOfferFare - 0.01) {
            _events.tryEmit(
                if (lastLanguageCode == "ar") "وصلت لأقل سعر مسموح (${minF.toInt()} ${cfg.currencyLabel})."
                else "Minimum fare limit reached (${cfg.currencyLabel} ${minF.toInt()})."
            )
            return
        }
        _optimisticRiderFareOverride.value = ride.id to nextFare
        launchOnlineMutation {
            val res = repository.updateOpenRideFare(ride.id, nextFare)
            res.onSuccess {
                _optimisticRiderFareOverride.value = null
                _events.tryEmit(
                    if (lastLanguageCode == "ar") "تم تحديث عرضك إلى ${nextFare.toInt()} ${cfg.currencyLabel}."
                    else "Offer updated to ${cfg.currencyLabel} ${nextFare.toInt()}."
                )
            }.onFailure {
                _optimisticRiderFareOverride.value = null
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update fare."))
            }
        }
    }

    fun markRiderComing(rideId: String) {
        _optimisticRiderComingIds.value = _optimisticRiderComingIds.value + rideId
        launchOnlineMutation {
            repository.markRiderComing(rideId)
                .onSuccess { _events.tryEmit("Captain notified that you're on your way!") }
                .onFailure {
                    _optimisticRiderComingIds.value = _optimisticRiderComingIds.value - rideId
                    _events.tryEmit(friendlyFirestoreMessage(it, "Could not update status."))
                }
        }
    }

    fun acceptOffer(offer: RideOffer) {
        val ride = activeRiderRide.value ?: return
        if (offer.expiresAtMillis > 0L && System.currentTimeMillis() > offer.expiresAtMillis) {
            _events.tryEmit(if (lastLanguageCode == "ar") "انتهت مدة العرض ده — اطلب من الكابتن يبعت عرض جديد." else "This offer has expired.")
            return
        }
        launchOnlineMutation {
            val res = repository.acceptOfferAtomically(ride, offer)
            res.onSuccess {
                _events.tryEmit("Matched with ${offer.driverName} at ${pricingConfig.value.currencyLabel} ${"%.0f".format(offer.offerPrice)}!")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Offer is no longer available."))
            }
        }
    }

    fun declineOffer(offer: RideOffer) {
        val ride = activeRiderRide.value ?: return
        _optimisticDeclinedOfferIds.value = _optimisticDeclinedOfferIds.value + offer.id
        launchOnlineMutation {
            repository.declineOffer(ride.id, offer.id)
                .onFailure {
                    _optimisticDeclinedOfferIds.value = _optimisticDeclinedOfferIds.value - offer.id
                    _events.tryEmit(friendlyFirestoreMessage(it, "Could not decline offer."))
                }
        }
    }

    fun cancelActiveRide(
        asRole: UserRole,
        reason: String = "",
        confirmedAccountName: String = ""
    ) {
        val ride = if (asRole == UserRole.RIDER) activeRiderRide.value else activeDriverRide.value
        if (ride == null) return
        val cleanName = confirmedAccountName.trim().ifBlank { currentProfileOrDefault().displayName }
        val cleanReason = reason.trim()
        if (cleanReason.isBlank()) {
            _events.tryEmit(if (lastLanguageCode == "ar") "اكتب سبب الإلغاء الأول." else "Please enter a cancellation reason.")
            return
        }
        launchOnlineMutation {
            val res = repository.cancelRide(ride.id, cleanReason, cleanName, asRole)
            res.onSuccess {
                postTripQueue.enqueue {
                    if (networkMonitor.isCurrentlyConnected()) {
                        repository.incrementOwnCancellationCount()
                    }
                }
                _events.tryEmit(
                    if (lastLanguageCode == "ar") "تم إلغاء الرحلة وإرسال السبب للإدارة."
                    else "Ride cancelled and reported to Admin."
                )
            }.onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not cancel ride.")) }
        }
    }

    fun submitRating(rideId: String, stars: Int) {
        val ride = activeRiderRide.value ?: return
        submitAnonymousRating(ride, UserRole.RIDER, stars)
    }

    fun submitAnonymousRating(ride: Ride, asRole: UserRole, stars: Int) {
        val targetUserId = if (asRole == UserRole.RIDER) ride.driverId else ride.riderId
        launchOnlineMutation {
            val res = repository.submitAnonymousRating(ride, asRole, stars)
            res.onSuccess {
                if (asRole == UserRole.RIDER) _dismissedCompletedRideId.value = ride.id
                else _dismissedDriverCompletedRideId.value = ride.id
                _events.tryEmit("Anonymous rating saved — thank you!")
                // Run heavy aggregate rating & 5-trip counter tasks asynchronously via BackgroundTaskQueue
                postTripQueue.enqueue {
                    if (networkMonitor.isCurrentlyConnected()) {
                        if (targetUserId.isNotBlank()) {
                            repository.syncTargetAggregateRating(targetUserId, stars)
                        }
                        checkFiveTripReviewMilestone()
                    }
                }
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not save rating."))
            }
        }
    }

    private suspend fun checkFiveTripReviewMilestone() {
        repository.incrementOwnCompletedTrips()
        val completedCount = combinedHistory.value.count { it.first.statusEnum == RideStatus.COMPLETED }
            .coerceAtLeast(currentProfileOrDefault().totalTrips.toInt() + 1)
        val lastMilestone = rolePreferences.lastReviewMilestoneFlow.firstOrNull() ?: 0
        if (completedCount >= 5 && completedCount / 5 > lastMilestone / 5) {
            rolePreferences.saveLastReviewMilestone(completedCount)
            _showAppReviewPrompt.value = true
        }
    }

    fun submitAppReview(stars: Int, comment: String, ratedOnPlay: Boolean) {
        launchOnlineMutation {
            val res = repository.submitAppReview(currentProfileOrDefault(), role.value, stars, comment, ratedOnPlay)
            _showAppReviewPrompt.value = false
            res.onSuccess { _events.tryEmit("Thank you for reviewing Cargo!") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not submit review.")) }
        }
    }

    fun dismissAppReviewPrompt() {
        _showAppReviewPrompt.value = false
    }

    fun dismissCompletedCard(rideId: String) {
        _dismissedCompletedRideId.value = rideId
    }

    fun dismissDriverCompletedCard(rideId: String) {
        _dismissedDriverCompletedRideId.value = rideId
    }

    fun deleteTripFromHistory(ride: Ride, asRole: UserRole) {
        if (ride.statusEnum != RideStatus.COMPLETED && ride.statusEnum != RideStatus.CANCELLED) {
            _events.tryEmit(
                if (lastLanguageCode == "ar") "تقدر تمسح الرحلات المكتملة أو الملغاة بس."
                else "Only completed or cancelled trips can be removed."
            )
            return
        }
        if (!networkMonitor.isCurrentlyConnected()) {
            _events.tryEmit(offlineBlockedMessage())
            return
        }
        val key = "${ride.id}_${asRole.name}"
        _optimisticallyHiddenHistoryKeys.value = _optimisticallyHiddenHistoryKeys.value + key
        launchOnlineMutation(
            onAbortedOrTimeout = {
                _optimisticallyHiddenHistoryKeys.value = _optimisticallyHiddenHistoryKeys.value - key
            }
        ) {
            val res = repository.hideRideFromHistory(ride, asRole)
            res.onSuccess {
                _events.tryEmit(
                    if (lastLanguageCode == "ar") "تم حذف الرحلة من السجل."
                    else "Trip removed from history."
                )
            }.onFailure { err ->
                _optimisticallyHiddenHistoryKeys.value = _optimisticallyHiddenHistoryKeys.value - key
                _events.tryEmit(friendlyFirestoreMessage(err, "Could not remove trip from history."))
            }
        }
    }

    // --- Driver Mode Actions ---

    private fun checkCaptainEligibility(profile: UserProfile): String? {
        if (profile.accountDisabled) return "Your account has been disabled by Admin."
        if (profile.isCurrentlyBanned) return "Your account is suspended until further notice."
        if (!profile.isVerifiedCaptain) return "Waiting for Admin approval before going online or accepting rides."
        if (pricingConfig.value.enforceSubscription && !profile.subscriptionExempt && !profile.hasActiveSubscription) {
            return "Monthly subscription (${pricingConfig.value.currencyLabel} ${"%.0f".format(pricingConfig.value.monthlySubscriptionFee)}) required. Contact Admin."
        }
        return null
    }

    fun setDriverOnline(online: Boolean) {
        if (online) {
            if (!networkMonitor.isCurrentlyConnected()) {
                _driverOnline.value = false
                _events.tryEmit(offlineBlockedMessage())
                return
            }
            val blockedMsg = checkCaptainEligibility(currentProfileOrDefault())
            if (blockedMsg != null) {
                _driverOnline.value = false
                _events.tryEmit(blockedMsg)
                return
            }
            launchOnlineMutation {
                _driverOnline.value = true
                rolePreferences.saveBgDriverOnline(currentUserId, true)
                val res = repository.publishDriverBeacon(true, currentLocation.value, 0.0, currentProfileOrDefault())
                res.onSuccess {
                    _events.tryEmit("You're online — listening to sector ${currentGeohashCell.value}")
                }.onFailure {
                    _driverOnline.value = false
                    rolePreferences.saveBgDriverOnline(currentUserId, false)
                    _events.tryEmit(friendlyFirestoreMessage(it, "Could not update driver status."))
                }
            }
            return
        }
        _driverOnline.value = false
        viewModelScope.launch {
            rolePreferences.saveBgDriverOnline(currentUserId, false)
            if (networkMonitor.isCurrentlyConnected()) {
                runCatching {
                    withTimeout(6_000L) {
                        repository.publishDriverBeacon(false, currentLocation.value, 0.0, currentProfileOrDefault())
                    }
                }
            }
            _events.tryEmit("You're now offline.")
        }
    }

    fun acceptRideAtRiderFare(ride: Ride) {
        val profile = currentProfileOrDefault()
        val blockedMsg = checkCaptainEligibility(profile)
        if (blockedMsg != null) {
            _events.tryEmit(blockedMsg)
            return
        }
        launchOnlineMutation {
            val res = repository.acceptRideAtRiderFareAtomically(ride, profile, currentLocation.value)
            res.onSuccess {
                _dismissedDriverCompletedRideId.value = null
                _cameraFitTrigger.value++
                _events.tryEmit("Ride accepted at ${pricingConfig.value.currencyLabel} ${"%.0f".format(ride.riderOfferFare)}!")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "This ride was already taken by another captain."))
            }
        }
    }

    fun submitDriverOffer(ride: Ride, price: Double) {
        val profile = currentProfileOrDefault()
        val blockedMsg = checkCaptainEligibility(profile)
        if (blockedMsg != null) {
            _events.tryEmit(blockedMsg)
            return
        }
        launchOnlineMutation {
            val res = repository.submitDriverOffer(
                ride = ride,
                profile = profile,
                offerPrice = price,
                driverLocation = currentLocation.value
            )
            res.onSuccess { expiresAt ->
                _driverOfferExpiries.value = _driverOfferExpiries.value + (ride.id to expiresAt)
                _events.tryEmit("Offer sent: ${pricingConfig.value.currencyLabel} ${"%.0f".format(price)} to ${ride.riderName} (30s)")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not send offer."))
            }
        }
    }

    fun advanceDriverTrip(ride: Ride) {
        if (ride.roundTrip && ride.statusEnum == RideStatus.IN_PROGRESS && !ride.isReturnLeg) {
            val targetLoc = if (_hasLocationPermission.value) {
                currentLocation.value
            } else {
                LatLng(ride.dropoffLat, ride.dropoffLng)
            }
            _optimisticDriverReturnLegIds.value = _optimisticDriverReturnLegIds.value + ride.id
            launchOnlineMutation {
                val bearing = GeoHash.bearingDegrees(
                    targetLoc,
                    LatLng(ride.pickupLat, ride.pickupLng)
                )
                val res = repository.startReturnLeg(ride.id, targetLoc, bearing)
                res.onSuccess {
                    _optimisticDriverReturnLegIds.value = _optimisticDriverReturnLegIds.value - ride.id
                    _currentLocation.value = targetLoc
                    _cameraFitTrigger.value++
                    _events.tryEmit(
                        if (lastLanguageCode == "ar") "بدأت رحلة العودة لنقطة الركوب!"
                        else "Return leg started — heading back to pickup!"
                    )
                }.onFailure {
                    _optimisticDriverReturnLegIds.value = _optimisticDriverReturnLegIds.value - ride.id
                    _events.tryEmit(friendlyFirestoreMessage(it, "Could not start return leg."))
                }
            }
            return
        }
        val next = when (ride.statusEnum) {
            RideStatus.MATCHED -> RideStatus.ARRIVED
            RideStatus.ARRIVED -> RideStatus.IN_PROGRESS
            RideStatus.IN_PROGRESS -> RideStatus.COMPLETED
            else -> return
        }
        val targetLoc = if (_hasLocationPermission.value) {
            currentLocation.value
        } else {
            when (next) {
                RideStatus.ARRIVED -> LatLng(ride.pickupLat, ride.pickupLng)
                RideStatus.IN_PROGRESS -> LatLng(
                    (ride.pickupLat + ride.dropoffLat) / 2.0,
                    (ride.pickupLng + ride.dropoffLng) / 2.0
                )
                RideStatus.COMPLETED -> if (ride.isReturnLeg) {
                    LatLng(ride.pickupLat, ride.pickupLng)
                } else {
                    LatLng(ride.dropoffLat, ride.dropoffLng)
                }
                else -> currentLocation.value
            }
        }
        _optimisticDriverStatusOverride.value = ride.id to next
        launchOnlineMutation {
            val bearing = GeoHash.bearingDegrees(currentLocation.value, targetLoc)
            val res = repository.advanceRideStatus(ride.id, next, targetLoc, bearing)
            res.onSuccess {
                _optimisticDriverStatusOverride.value = null
                _currentLocation.value = targetLoc
                _cameraFitTrigger.value++
                _events.tryEmit("Trip status: ${next.label}")
            }.onFailure {
                _optimisticDriverStatusOverride.value = null
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update trip status."))
            }
        }
    }

    // --- Chat ---

    fun openChat() {
        _isChatOpen.value = true
        _lastSeenMessageCount.value = chatMessages.value.size
    }

    fun closeChat() {
        _isChatOpen.value = false
        _lastSeenMessageCount.value = chatMessages.value.size
    }

    fun sendChatMessage(text: String) {
        val ride = activeRideForChat.value ?: return
        val cleanText = text.trim()
        if (cleanText.isEmpty() || chatSendJob?.isActive == true) return
        if (!networkMonitor.isCurrentlyConnected()) {
            _events.tryEmit(offlineBlockedMessage())
            return
        }
        val tempId = "opt_${System.currentTimeMillis()}"
        val optimisticMsg = ChatMessage(
            id = tempId,
            rideId = ride.id,
            riderId = ride.riderId,
            driverId = ride.driverId,
            senderId = currentUserId,
            senderName = currentProfileOrDefault().displayName,
            text = cleanText
        )
        _optimisticChatMessages.value = _optimisticChatMessages.value + optimisticMsg
        val job = viewModelScope.launch {
            try {
                withTimeout(8_000L) {
                    val res = repository.sendMessage(ride, currentProfileOrDefault().displayName, cleanText)
                    res.onSuccess {
                        _optimisticChatMessages.value = _optimisticChatMessages.value.filterNot { it.id == tempId }
                    }.onFailure {
                        _optimisticChatMessages.value = _optimisticChatMessages.value.filterNot { it.id == tempId }
                        _events.tryEmit(friendlyFirestoreMessage(it, "Message failed to send."))
                    }
                }
            } catch (_: TimeoutCancellationException) {
                _optimisticChatMessages.value = _optimisticChatMessages.value.filterNot { it.id == tempId }
                _events.tryEmit(timeoutAbortedMessage())
            } catch (ce: CancellationException) {
                _optimisticChatMessages.value = _optimisticChatMessages.value.filterNot { it.id == tempId }
                if (ce is OfflineAbortCancellation || !networkMonitor.isCurrentlyConnected()) {
                    _events.tryEmit(offlineAbortedMessage())
                }
                throw ce
            }
        }
        chatSendJob = job
        job.invokeOnCompletion {
            if (chatSendJob === job) {
                chatSendJob = null
            }
        }
    }

    // --- Profile ---

    fun saveVehicleProfile(
        displayName: String,
        mobileNumber: String,
        makeModel: String,
        color: String,
        plate: String,
        vehicleType: VehicleType = VehicleType.CAR,
        walletNumber: String = "",
        vehiclePhotoData: String = ""
    ) {
        launchOnlineMutation {
            val res = repository.updateVehicleDetails(
                makeModel = makeModel,
                color = color,
                plate = plate,
                displayName = displayName,
                mobileNumber = mobileNumber,
                vehicleType = vehicleType,
                walletNumber = walletNumber,
                vehiclePhotoData = vehiclePhotoData
            )
            res.onSuccess {
                _events.tryEmit("Profile updated.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not save profile."))
            }
        }
    }

    fun completeOnboardingProfile(
        displayName: String,
        mobileNumber: String,
        selectedRole: UserRole,
        vehicleType: VehicleType,
        makeModel: String,
        color: String,
        plate: String,
        walletNumber: String,
        vehiclePhotoData: String,
        docsSummary: CaptainDocsSummary,
        onError: (String) -> Unit
    ) {
        launchOnlineMutation {
            val res = repository.completeOnboardingProfile(
                displayName = displayName,
                mobileNumber = mobileNumber,
                selectedRole = selectedRole,
                vehicleType = vehicleType,
                makeModel = makeModel,
                color = color,
                plate = plate,
                walletNumber = walletNumber,
                vehiclePhotoData = vehiclePhotoData,
                docsCount = docsSummary.count
            )
            res.onSuccess {
                _role.value = selectedRole
                _captainDocs.value = docsSummary
                rolePreferences.saveRole(selectedRole)
                _events.tryEmit(
                    if (lastLanguageCode == "ar") {
                        if (selectedRole == UserRole.DRIVER) "تم حفظ بيانات الكابتن ومستنداتك بنجاح ✓"
                        else "تم إكمال بيانات حسابك بنجاح ✓"
                    } else {
                        if (selectedRole == UserRole.DRIVER) "Captain profile and documents saved ✓"
                        else "Profile completed successfully ✓"
                    }
                )
            }.onFailure {
                val msg = friendlyFirestoreMessage(
                    it,
                    if (lastLanguageCode == "ar") "تعذّر حفظ البيانات، حاول مرة أخرى." else "Could not save your details. Please try again."
                )
                onError(msg)
                _events.tryEmit(msg)
            }
        }
    }

    fun onCaptainDocsChanged(updated: CaptainDocsSummary) {
        _captainDocs.value = updated
        if (!networkMonitor.isCurrentlyConnected()) {
            _events.tryEmit(
                if (lastLanguageCode == "ar") "تم حفظ المستندات على الجهاز (${updated.count}/5) — وصّل النت لمزامنة المراجعة."
                else "Documents saved on device (${updated.count}/5) — reconnect to sync review status."
            )
            return
        }
        launchOnlineMutation(guardDuplicate = false) {
            val res = repository.updateVerificationMetadata(updated.count)
            res.onSuccess {
                val msg = if (updated.allUploaded) {
                    "All 5 Captain documents saved (${updated.count}/5) — Pending review."
                } else {
                    "Documents updated (${updated.count}/5 uploaded)."
                }
                _events.tryEmit(msg)
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Saved on device, but failed to sync status."))
            }
        }
    }

    // --- Admin Actions ---

    fun saveAdminPricing(config: PricingConfig) {
        if (!isAdmin) return
        launchOnlineMutation {
            val res = repository.savePricingConfig(config)
            res.onSuccess {
                _events.tryEmit("Live pricing & subscription saved (${config.currencyLabel}).")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update live pricing."))
            }
        }
    }

    fun saveAdminReleaseConfig(config: AppReleaseConfig) {
        if (!isAdmin) return
        launchOnlineMutation {
            val res = repository.saveAppReleaseConfig(config)
            res.onSuccess {
                _events.tryEmit(
                    if (lastLanguageCode == "ar") "تم حفظ إعدادات التحديث والإصدار (${config.latestVersionName}) ✓"
                    else "Release & update settings saved (v${config.latestVersionName}) ✓"
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not save release settings."))
            }
        }
    }

    fun saveAdminTheme(theme: AppThemeId) {
        if (!isAdmin) return
        launchOnlineMutation {
            val res = repository.saveThemeConfig(theme)
            res.onSuccess {
                themeCache.saveCachedTheme(theme)
                _events.tryEmit(
                    if (lastLanguageCode == "ar") {
                        "تم حفظ ثيم التطبيق (${theme.labelAr}) — سيُطبَّق من التشغيل القادم ✓"
                    } else {
                        "App theme saved (${theme.labelEn}) — applies on next launch ✓"
                    }
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not save app theme."))
            }
        }
    }

    private fun syncFcmToken() {
        viewModelScope.launch {
            val liveToken = runCatching { Firebase.messaging.token.await() }.getOrNull().orEmpty().trim()
            val tokenToSave = liveToken.ifBlank { rolePreferences.pendingFcmTokenFlow.firstOrNull().orEmpty().trim() }
            if (tokenToSave.isNotBlank()) {
                rolePreferences.savePendingFcmToken(tokenToSave)
                repository.updateFcmToken(tokenToSave)
            }
        }
    }

    fun setCaptainVerification(targetUserId: String, status: String) {
        if (!isAdmin || targetUserId.isBlank()) return
        launchOnlineMutation {
            val res = repository.updateCaptainVerificationStatus(targetUserId, status)
            res.onSuccess {
                _events.tryEmit("Captain status set to $status.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update Captain status."))
            }
        }
    }

    fun banUser(targetUserId: String, days: Int, reason: String = "") {
        if (!isAdmin || targetUserId.isBlank()) return
        val until = if (days <= 0) 0L else System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L
        launchOnlineMutation {
            val res = repository.updateUserBan(targetUserId, until, reason)
            res.onSuccess {
                _events.tryEmit(if (days <= 0) "User unbanned." else "User suspended for $days day(s).")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update ban status."))
            }
        }
    }

    fun deleteUserAccount(targetUserId: String) {
        if (!isAdmin || targetUserId.isBlank()) return
        launchOnlineMutation {
            repository.setUserDisabled(targetUserId, true)
            val res = repository.deleteUserProfile(targetUserId)
            res.onSuccess {
                _events.tryEmit("User profile removed.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not remove user profile."))
            }
        }
    }

    fun deleteOwnAccountAndData(onComplete: () -> Unit) {
        launchOnlineMutation {
            activeMutationJob?.cancel()
            chatSendJob?.cancel()
            gpsJob?.cancel()
            _driverOnline.value = false
            rolePreferences.saveBgDriverOnline(currentUserId, false)

            val res = repository.deleteUserProfile(currentUserId)
            if (res.isFailure) {
                val err = res.exceptionOrNull() ?: IllegalStateException("Could not delete account.")
                _events.tryEmit(
                    friendlyFirestoreMessage(
                        err,
                        if (lastLanguageCode == "ar") "تعذّر حذف الحساب حالياً." else "Could not delete your account right now."
                    )
                )
                return@launchOnlineMutation
            }

            captainDocsStore.clearAll()
            // Best-effort Firebase Auth record removal; if recent login is required, Firestore data is already deleted.
            runCatching { Firebase.auth.currentUser?.delete()?.await() }
            _events.tryEmit(
                if (lastLanguageCode == "ar") "تم حذف حسابك وبياناتك الشخصية بنجاح."
                else "Your account and personal data have been deleted."
            )
            onComplete()
        }
    }

    fun grantCaptainSubscriptionMonth(targetUserId: String, currentUntilMillis: Long) {
        extendCaptainSubscriptionDays(targetUserId, currentUntilMillis, 30)
    }

    fun extendCaptainSubscriptionDays(targetUserId: String, currentUntilMillis: Long, days: Int) {
        if (!isAdmin || targetUserId.isBlank()) return
        val safeDays = days.coerceIn(1, 365)
        val base = maxOf(System.currentTimeMillis(), currentUntilMillis)
        val next = base + safeDays * 24L * 60L * 60L * 1000L
        launchOnlineMutation {
            val res = repository.updateCaptainSubscription(targetUserId, next)
            res.onSuccess { _events.tryEmit("Captain subscription extended +$safeDays days!") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not update subscription.")) }
        }
    }

    fun revokeCaptainSubscription(targetUserId: String) {
        if (!isAdmin || targetUserId.isBlank()) return
        launchOnlineMutation {
            val res = repository.updateCaptainSubscription(targetUserId, 0L)
            res.onSuccess {
                _events.tryEmit(if (lastLanguageCode == "ar") "تم إنهاء اشتراك الكابتن." else "Captain subscription ended.")
            }.onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not update subscription.")) }
        }
    }

    fun reduceCaptainSubscriptionDays(targetUserId: String, currentUntilMillis: Long, days: Int) {
        if (!isAdmin || targetUserId.isBlank()) return
        val safeDays = days.coerceIn(1, 3650)
        val now = System.currentTimeMillis()
        val reduced = currentUntilMillis - safeDays * 24L * 60L * 60L * 1000L
        val next = if (reduced <= now) 0L else reduced
        launchOnlineMutation {
            val res = repository.updateCaptainSubscription(targetUserId, next)
            res.onSuccess {
                _events.tryEmit(
                    if (next == 0L) {
                        if (lastLanguageCode == "ar") "تم إنهاء الاشتراك بعد خصم $safeDays يوم." else "Subscription ended (-$safeDays d)."
                    } else {
                        if (lastLanguageCode == "ar") "تم خصم $safeDays يوم من الاشتراك." else "Reduced subscription by -$safeDays days."
                    }
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update subscription."))
            }
        }
    }

    fun setCaptainSubscriptionExempt(targetUserId: String, exempt: Boolean) {
        if (!isAdmin || targetUserId.isBlank()) return
        launchOnlineMutation {
            val res = repository.updateCaptainSubscriptionExempt(targetUserId, exempt)
            res.onSuccess {
                _events.tryEmit(
                    if (exempt) {
                        if (lastLanguageCode == "ar") "تم إعفاء الكابتن من شرط الاشتراك." else "Captain exempted from subscription requirement."
                    } else {
                        if (lastLanguageCode == "ar") "تم تفعيل شرط الاشتراك على الكابتن." else "Subscription requirement enabled for this Captain."
                    }
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update captain subscription setting."))
            }
        }
    }

    fun toggleCaptainSubscriptionActive(targetUserId: String, activate: Boolean, currentUntilMillis: Long) {
        if (!isAdmin || targetUserId.isBlank()) return
        if (activate) {
            val now = System.currentTimeMillis()
            if (currentUntilMillis > now) return
            extendCaptainSubscriptionDays(targetUserId, now, 30)
        } else {
            revokeCaptainSubscription(targetUserId)
        }
    }

    fun sendAdminNotification(targetUserId: String, targetName: String, title: String, body: String) {
        if (!isAdmin) return
        launchOnlineMutation {
            val res = repository.sendAdminNotification(targetUserId, targetName, title, body)
            res.onSuccess { _events.tryEmit("Notification sent!") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not send notification.")) }
        }
    }

    fun deleteAdminNotification(notifId: String) {
        if (!isAdmin || notifId.isBlank()) return
        launchOnlineMutation {
            val res = repository.deleteAdminNotification(notifId)
            res.onSuccess {
                _events.tryEmit(if (lastLanguageCode == "ar") "تم حذف الإشعار." else "Notification deleted.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not delete notification."))
            }
        }
    }

    fun generateRecoveryCode(
        targetContact: String,
        targetUserId: String,
        ttlMinutes: Int,
        fulfillRequestId: String = ""
    ) {
        if (!isAdmin) return
        launchOnlineMutation {
            val res = repository.generateRecoveryCode(targetContact, targetUserId, ttlMinutes)
            if (res.isSuccess && fulfillRequestId.isNotBlank()) {
                repository.markPasswordResetRequestFulfilled(fulfillRequestId)
            }
            res.onSuccess { created ->
                _events.tryEmit(
                    if (lastLanguageCode == "ar") "تم إنشاء كود التعيين: ${created.code}"
                    else "Recovery code created: ${created.code}"
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not generate recovery code."))
            }
        }
    }

    fun revokeRecoveryCode(code: String) {
        if (!isAdmin) return
        launchOnlineMutation {
            val res = repository.revokeRecoveryCode(code)
            res.onSuccess { _events.tryEmit("Recovery code revoked.") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not revoke code.")) }
        }
    }

    fun hasPasswordAuthProvider(): Boolean =
        Firebase.auth.currentUser?.providerData?.any { it.providerId == "password" } == true

    fun submitPasswordResetRequest(
        contact: String,
        onResult: (Result<String>) -> Unit = {}
    ) {
        launchOnlineMutation(
            onAbortedOrTimeout = {
                onResult(Result.failure(IllegalStateException(offlineAbortedMessage())))
            }
        ) {
            val profileName = currentProfileOrDefault().displayName
            val res = repository.submitPasswordResetRequest(profileName, contact)
            res.onSuccess {
                _events.tryEmit(
                    if (lastLanguageCode == "ar") {
                        "تم إرسال طلب كود التعيين للأدمن — هيراجع الطلب ويبعتلك الكود."
                    } else {
                        "Reset code request sent to Admin."
                    }
                )
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not send reset request."))
            }
            onResult(res)
        }
    }

    fun changePasswordWithOldPassword(
        oldPassword: String,
        newPassword: String,
        onResult: (Result<String>) -> Unit
    ) {
        val cleanOld = oldPassword.trim()
        val cleanNew = newPassword.trim()
        val user = Firebase.auth.currentUser
        if (user == null) {
            onResult(Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً.")))
            return
        }
        if (!hasPasswordAuthProvider()) {
            onResult(
                Result.failure(
                    IllegalStateException(
                        if (lastLanguageCode == "ar") {
                            "حسابك مسجل بدخول Google فقط — كلمة المرور تُدار من حساب Google. تقدر تستخدم تبويب (كود التعيين من الأدمن) أو إرسال رابط لإيميلك."
                        } else {
                            "This account uses Google Sign-In only. Manage your password in Google or use an Admin reset code."
                        }
                    )
                )
            )
            return
        }
        if (cleanOld.isEmpty() || cleanNew.length < 6) {
            onResult(
                Result.failure(
                    IllegalArgumentException(
                        if (lastLanguageCode == "ar") "أدخل كلمة المرور القديمة وكلمة مرور جديدة 6 أحرف على الأقل."
                        else "Enter your old password and a new password (6+ characters)."
                    )
                )
            )
            return
        }
        val email = user.email.orEmpty()
        if (email.isBlank()) {
            onResult(Result.failure(IllegalStateException("لا يوجد بريد إلكتروني مرتبط بهذا الحساب.")))
            return
        }
        launchOnlineMutation(
            onAbortedOrTimeout = {
                onResult(Result.failure(IllegalStateException(offlineAbortedMessage())))
            }
        ) {
            try {
                val credential = EmailAuthProvider.getCredential(email, cleanOld)
                user.reauthenticate(credential).await()
                user.updatePassword(cleanNew).await()
                val msg = if (lastLanguageCode == "ar") "تم تحديث كلمة المرور بنجاح ✓" else "Password updated successfully ✓"
                _events.tryEmit(msg)
                onResult(Result.success(msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(
                    Result.failure(
                        IllegalStateException(
                            if (lastLanguageCode == "ar") "كلمة المرور القديمة غير صحيحة أو تعذّر التحديث."
                            else (e.localizedMessage ?: "Could not update password.")
                        )
                    )
                )
            }
        }
    }

    fun resetPasswordWithAdminCode(
        code: String,
        contact: String,
        newPassword: String,
        onResult: (Result<String>) -> Unit
    ) {
        val cleanNew = newPassword.trim()
        val user = Firebase.auth.currentUser
        if (user == null) {
            onResult(Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً.")))
            return
        }
        if (cleanNew.length < 6) {
            onResult(
                Result.failure(
                    IllegalArgumentException(
                        if (lastLanguageCode == "ar") "كلمة المرور الجديدة لازم تكون 6 أحرف على الأقل."
                        else "New password must be at least 6 characters."
                    )
                )
            )
            return
        }
        launchOnlineMutation(
            onAbortedOrTimeout = {
                onResult(Result.failure(IllegalStateException(offlineAbortedMessage())))
            }
        ) {
            val redeemRes = repository.redeemRecoveryCode(code, contact)
            if (redeemRes.isFailure) {
                onResult(Result.failure(redeemRes.exceptionOrNull() ?: IllegalStateException("كود التعيين غير صالح.")))
                return@launchOnlineMutation
            }
            if (!hasPasswordAuthProvider()) {
                val honestMsg = if (lastLanguageCode == "ar") {
                    "تم التحقق من كود الأدمن واستهلاكه بنجاح ✓ — حسابك مرتبط بدخول Google فقط حالياً، لذلك تغيير كلمة المرور الفعلي يتم تلقائياً بمجرد تفعيل/ربط دخول البريد وكلمة المرور في Firebase أو عبر Google."
                } else {
                    "Admin code verified and redeemed ✓ — your account currently uses Google Sign-In only, so password updates apply directly once Email/Password is linked in Firebase or via Google."
                }
                _events.tryEmit(honestMsg)
                onResult(Result.success(honestMsg))
                return@launchOnlineMutation
            }
            try {
                user.updatePassword(cleanNew).await()
                val msg = if (lastLanguageCode == "ar") {
                    "تم التحقق من الكود وتحديث كلمة المرور الجديدة بنجاح ✓"
                } else {
                    "Admin code verified and your password was updated ✓"
                }
                _events.tryEmit(msg)
                onResult(Result.success(msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(
                    Result.failure(
                        IllegalStateException(
                            if (lastLanguageCode == "ar") {
                                "تم التحقق من الكود لكن Firebase طلب إعادة تسجيل الدخول قبل تحديث كلمة المرور."
                            } else {
                                "Code verified, please re-authenticate before updating password."
                            }
                        )
                    )
                )
            }
        }
    }

    fun sendPasswordResetEmailLink(onResult: (Result<String>) -> Unit) {
        val email = Firebase.auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: userEmail
        if (email.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("لا يوجد بريد إلكتروني مسجل.")))
            return
        }
        launchOnlineMutation(
            onAbortedOrTimeout = {
                onResult(Result.failure(IllegalStateException(offlineAbortedMessage())))
            }
        ) {
            try {
                Firebase.auth.sendPasswordResetEmail(email).await()
                val msg = if (lastLanguageCode == "ar") "تم إرسال رابط تعيين كلمة المرور إلى $email" else "Password reset email sent to $email"
                _events.tryEmit(msg)
                onResult(Result.success(msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    suspend fun cleanupBeforeSignOut() {
        activeMutationJob?.cancel()
        chatSendJob?.cancel()
        gpsJob?.cancel()
        rolePreferences.saveBgDriverOnline(currentUserId, false)
        if (_driverOnline.value) {
            _driverOnline.value = false
            if (networkMonitor.isCurrentlyConnected()) {
                runCatching {
                    withTimeout(4_000L) {
                        repository.publishDriverBeacon(false, currentLocation.value, 0.0, currentProfileOrDefault())
                    }
                }
            }
        }
        delay(50)
    }

    override fun onCleared() {
        activeMutationJob?.cancel()
        chatSendJob?.cancel()
        gpsJob?.cancel()
        postTripQueue.close()
        super.onCleared()
    }
}
