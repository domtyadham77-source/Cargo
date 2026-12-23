package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveDriver
import com.example.data.AdminNotification
import com.example.data.AppReview
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.ChatMessage
import com.example.data.EmberRepository
import com.example.data.LocationTracker
import com.example.data.OfferSortMode
import com.example.data.OfferStatus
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
import com.example.ui.components.MapPickTarget
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.round

enum class AppTab { MAP, TRIPS, ACCOUNT, ADMIN }

data class RideDraft(
    val pickup: CityPlace = GeoHash.CITY_LANDMARKS[0],
    val dropoff: CityPlace = GeoHash.CITY_LANDMARKS[1],
    val vehicleType: VehicleType = VehicleType.CAR,
    val riderOfferFare: Double = 55.0,
    val note: String = "",
    val pricing: PricingConfig = PricingConfig(),
    val routeDistanceKm: Double? = null,
    val routeEtaMinutes: Int? = null,
    val isStreetRoute: Boolean = false
) {
    val distanceKm: Double
        get() = routeDistanceKm ?: GeoHash.haversineKm(LatLng(pickup.lat, pickup.lng), LatLng(dropoff.lat, dropoff.lng))
    val etaMinutes: Int
        get() = routeEtaMinutes ?: GeoHash.estimateMinutes(distanceKm)
    val carSuggestedFare: Double
        get() = GeoHash.calculateSuggestedFare(distanceKm, etaMinutes, pricing, VehicleType.CAR)
    val motoSuggestedFare: Double
        get() = GeoHash.calculateSuggestedFare(distanceKm, etaMinutes, pricing, VehicleType.MOTORCYCLE)
    val suggestedFare: Double
        get() = if (vehicleType == VehicleType.MOTORCYCLE) motoSuggestedFare else carSuggestedFare
    val minFare: Double
        get() = pricing.minFareFor(vehicleType)
    val maxFare: Double
        get() = pricing.maxFareFor(vehicleType)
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
    val captainDocsStore: CaptainDocsStore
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

    // Live Real Map & Routing State
    private val _mainRoutePoints = MutableStateFlow<List<LatLng>>(emptyList())
    val mainRoutePoints: StateFlow<List<LatLng>> = _mainRoutePoints.asStateFlow()

    private val _approachRoutePoints = MutableStateFlow<List<LatLng>>(emptyList())
    val approachRoutePoints: StateFlow<List<LatLng>> = _approachRoutePoints.asStateFlow()

    private val _liveApproachEta = MutableStateFlow<Pair<Double, Int>?>(null)
    val liveApproachEta: StateFlow<Pair<Double, Int>?> = _liveApproachEta.asStateFlow()

    private val _mapPickTarget = MutableStateFlow(MapPickTarget.NONE)
    val mapPickTarget: StateFlow<MapPickTarget> = _mapPickTarget.asStateFlow()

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

    val myAdminNotifications: StateFlow<List<AdminNotification>> =
        repository.observeMyAdminNotifications(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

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

    private var gpsJob: Job? = null
    private var mainRouteJob: Job? = null
    private var approachRouteJob: Job? = null
    private var searchJob: Job? = null
    private var hasReceivedFirstRealGps = false
    private var lastApproachOrigin: LatLng? = null
    private var lastApproachTargetKey: String = ""
    private var lastGpsPublishMs = 0L
    private var lastGpsPublishLoc: LatLng? = null
    private var userManuallySwitchedRole = false

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Unable to load profile.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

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

    val activeRiderRide: StateFlow<Ride?> = combine(
        riderRidesState,
        _dismissedCompletedRideId
    ) { state, dismissedId ->
        val rides = (state as? UiState.Success)?.data.orEmpty()
        rides.firstOrNull { it.statusEnum.isActiveForRider }
            ?: rides.firstOrNull {
                it.statusEnum == RideStatus.COMPLETED &&
                    !it.riderRated &&
                    it.riderRatingGiven == null &&
                    it.id != dismissedId
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeDriverRide: StateFlow<Ride?> = combine(
        driverRidesState,
        _dismissedDriverCompletedRideId
    ) { state, dismissedId ->
        val rides = (state as? UiState.Success)?.data.orEmpty()
        rides.firstOrNull { it.statusEnum.isActiveForDriver }
            ?: rides.firstOrNull {
                it.statusEnum == RideStatus.COMPLETED &&
                    !it.driverRated &&
                    it.id != dismissedId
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
            loc to vt
        } else null
    }.flatMapLatest { spec ->
        if (spec == null) flowOf(emptyList())
        else {
            val (loc, captainVehicleType) = spec
            repository.observeOpenRidesInGeohashWindow(loc)
                .map { rides ->
                    // Strict vehicle-type dispatch: Car -> Car captains, Motorcycle -> Motorcycle captains
                    rides.filter { it.vehicleTypeEnum == captainVehicleType }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val nearbyDrivers: StateFlow<List<ActiveDriver>> = combine(
        role,
        currentLocation,
        draft,
        activeRiderRide
    ) { currentRole, loc, d, activeRide ->
        if (currentRole == UserRole.RIDER) {
            val targetVehicle = activeRide?.vehicleTypeEnum ?: d.vehicleType
            loc to targetVehicle
        } else null
    }.flatMapLatest { spec ->
        if (spec == null) flowOf(emptyList())
        else {
            val (loc, targetVehicle) = spec
            repository.observeNearbyDrivers(loc)
                .map { drivers -> drivers.filter { it.vehicleTypeEnum == targetVehicle } }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeOffers: StateFlow<List<RideOffer>> = combine(
        role,
        activeRiderRide,
        openRadarRides
    ) { currentRole, riderRide, radar ->
        if (currentRole == UserRole.RIDER && riderRide?.statusEnum == RideStatus.OPEN) riderRide else null
    }.flatMapLatest { openRide ->
        if (openRide == null) flowOf(emptyList())
        else repository.observeRideOffers(openRide.id, openRide.riderId).catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
    }.combine(_offerSort) { offers, sortMode ->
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

    val chatMessages: StateFlow<List<ChatMessage>> = activeRideForChat.flatMapLatest { ride ->
        if (ride == null) flowOf(emptyList())
        else repository.observeRideMessages(ride).catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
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

    val combinedHistory: StateFlow<List<Pair<Ride, UserRole>>> = combine(
        riderRidesState,
        driverRidesState
    ) { riderState, driverState ->
        val r = (riderState as? UiState.Success)?.data.orEmpty().map { it to UserRole.RIDER }
        val d = (driverState as? UiState.Success)?.data.orEmpty().map { it to UserRole.DRIVER }
        (r + d).distinctBy { "${it.first.id}_${it.second.name}" }
            .sortedByDescending { it.first.createdAt?.toDate()?.time ?: 0L }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val currentGeohashCell: StateFlow<String> = currentLocation.map {
        GeoHash.encode(it.lat, it.lng, precision = 6)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GeoHash.encode(GeoHash.DEFAULT_CITY_CENTER.lat, GeoHash.DEFAULT_CITY_CENTER.lng, 6))

    init {
        viewModelScope.launch {
            val loadedDocs = captainDocsStore.loadSummary()
            _captainDocs.value = loadedDocs
            val pending = rolePreferences.pendingDraftFlow.firstOrNull()
            val savedRole = pending?.preferredRole ?: rolePreferences.roleFlow.firstOrNull() ?: UserRole.RIDER
            _role.value = savedRole
            val resolvedName = pending?.fullName?.takeIf { it.isNotBlank() } ?: initialDisplayName
            val resolvedMobile = pending?.mobileNumber.orEmpty()
            val resolvedMake = pending?.vehicleMakeModel.orEmpty()
            val resolvedColor = pending?.vehicleColor.orEmpty()
            val resolvedPlate = pending?.vehiclePlate.orEmpty()
            val resolvedDocsCount = maxOf(pending?.docsUploadedCount ?: 0, loadedDocs.count)
            val resolvedVehicleType = pending?.vehicleType ?: VehicleType.CAR
            repository.ensureUserProfile(
                displayName = resolvedName,
                photoUrl = initialPhotoUrl,
                initialRole = savedRole,
                mobileNumber = resolvedMobile,
                vehicleMakeModel = resolvedMake,
                vehicleColor = resolvedColor,
                vehiclePlate = resolvedPlate,
                docsUploadedCount = if (savedRole == UserRole.DRIVER || loadedDocs.count > 0) resolvedDocsCount else 0,
                vehicleType = resolvedVehicleType
            )
            if (pending != null && (
                    pending.fullName.isNotBlank() ||
                        pending.mobileNumber.isNotBlank() ||
                        pending.vehicleMakeModel.isNotBlank() ||
                        pending.docsUploadedCount > 0
                    )
            ) {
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
        }
        viewModelScope.launch {
            pricingConfig.collect { cfg ->
                val current = _draft.value
                val updated = current.copy(pricing = cfg)
                _draft.value = updated.copy(riderOfferFare = updated.suggestedFare)
            }
        }
        // Automatically refresh OSRM main street route for active ride or rider draft
        viewModelScope.launch {
            combine(role, activeRiderRide, activeDriverRide, draft) { currentRole, riderRide, driverRide, d ->
                when {
                    currentRole == UserRole.RIDER && riderRide != null ->
                        Pair(LatLng(riderRide.pickupLat, riderRide.pickupLng), LatLng(riderRide.dropoffLat, riderRide.dropoffLng)) to false
                    currentRole == UserRole.DRIVER && driverRide != null ->
                        Pair(LatLng(driverRide.pickupLat, driverRide.pickupLng), LatLng(driverRide.dropoffLat, driverRide.dropoffLng)) to false
                    currentRole == UserRole.RIDER ->
                        Pair(LatLng(d.pickup.lat, d.pickup.lng), LatLng(d.dropoff.lat, d.dropoff.lng)) to true
                    else -> null
                }
            }.collect { spec ->
                if (spec == null) {
                    _mainRoutePoints.value = emptyList()
                    return@collect
                }
                val (endpoints, updateDraftFare) = spec
                fetchMainRouteIfNeeded(endpoints.first, endpoints.second, updateDraftFare)
            }
        }
        // Automatically refresh live approach route (Captain -> Pickup or Captain -> Drop-off)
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
                val target = if (ride.statusEnum == RideStatus.IN_PROGRESS) {
                    LatLng(ride.dropoffLat, ride.dropoffLng)
                } else {
                    LatLng(ride.pickupLat, ride.pickupLng)
                }
                val targetKey = "${ride.id}_${ride.status}"
                val movedKm = lastApproachOrigin?.let { GeoHash.haversineKm(it, origin) } ?: 999.0
                if (targetKey != lastApproachTargetKey || movedKm >= 0.08) {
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
    }

    private var lastMainRouteKey = ""
    private fun fetchMainRouteIfNeeded(from: LatLng, to: LatLng, updateDraftMetrics: Boolean) {
        val key = "%.4f,%.4f->%.4f,%.4f".format(from.lat, from.lng, to.lat, to.lng)
        if (key == lastMainRouteKey && _mainRoutePoints.value.size >= 2) return
        lastMainRouteKey = key
        mainRouteJob?.cancel()
        mainRouteJob = viewModelScope.launch {
            val result = RoutingAndGeocoding.fetchDrivingRoute(from, to)
            _mainRoutePoints.value = result.points
            if (updateDraftMetrics) {
                val current = _draft.value
                val next = current.copy(
                    routeDistanceKm = result.distanceKm,
                    routeEtaMinutes = result.etaMinutes,
                    isStreetRoute = result.isStreetRoute
                )
                _draft.value = next.copy(riderOfferFare = next.suggestedFare)
            }
            _cameraFitTrigger.value++
        }
    }

    private fun createInitialDraft(): RideDraft {
        val p = GeoHash.CITY_LANDMARKS[0]
        val d = GeoHash.CITY_LANDMARKS[1]
        val dist = GeoHash.haversineKm(LatLng(p.lat, p.lng), LatLng(d.lat, d.lng))
        val suggested = GeoHash.calculateSuggestedFare(dist, GeoHash.estimateMinutes(dist))
        return RideDraft(pickup = p, dropoff = d, riderOfferFare = suggested)
    }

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
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.activateLinkedRiderAccount()
            _isBusy.value = false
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
        plate: String
    ) {
        val docsCount = _captainDocs.value.count
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitLinkedCaptainApplication(
                vehicleType = vehicleType,
                makeModel = makeModel,
                color = color,
                plate = plate,
                docsCount = docsCount
            )
            _isBusy.value = false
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

    private fun startLocationUpdates() {
        if (gpsJob?.isActive == true) return
        gpsJob = viewModelScope.launch {
            locationTracker.observeLocation()
                .catch { /* Keep last known or default city center gracefully */ }
                .collect { loc ->
                    val prev = _currentLocation.value
                    _currentLocation.value = loc
                    if (!hasReceivedFirstRealGps) {
                        hasReceivedFirstRealGps = true
                        _cameraRecenterTrigger.value++
                    }
                    val now = System.currentTimeMillis()
                    val movedKm = lastGpsPublishLoc?.let { GeoHash.haversineKm(it, loc) } ?: 999.0
                    val shouldPublish = (now - lastGpsPublishMs) >= 3500L || movedKm >= 0.015
                    if (shouldPublish) {
                        lastGpsPublishMs = now
                        lastGpsPublishLoc = loc
                        val bearing = if (GeoHash.haversineKm(prev, loc) >= 0.005) {
                            GeoHash.bearingDegrees(prev, loc)
                        } else 0.0
                        val activeDriver = activeDriverRide.value
                        if (activeDriver != null && activeDriver.driverId == currentUserId) {
                            repository.updateDriverGps(activeDriver.id, loc, bearing)
                        }
                        if (_role.value == UserRole.DRIVER && _driverOnline.value) {
                            repository.publishDriverBeacon(true, loc, bearing, currentProfileOrDefault())
                        }
                    }
                }
        }
    }

    fun recenterGps() {
        if (_hasLocationPermission.value) {
            startLocationUpdates()
            _cameraRecenterTrigger.value++
            _events.tryEmit("GPS centered on your live position.")
        } else {
            _currentLocation.value = GeoHash.DEFAULT_CITY_CENTER
            _cameraRecenterTrigger.value++
            _events.tryEmit("Centered on Cairo. Grant location for live GPS.")
        }
    }

    fun requestFitRoute() {
        _cameraFitTrigger.value++
    }

    fun toggleMapTileStyle() {
        _useDarkMapTiles.value = !_useDarkMapTiles.value
    }

    fun startMapPick(target: MapPickTarget) {
        _mapPickTarget.value = target
    }

    fun cancelMapPick() {
        _mapPickTarget.value = MapPickTarget.NONE
    }

    fun onMapPointSelected(latLng: LatLng, languageCode: String) {
        val target = _mapPickTarget.value
        if (target == MapPickTarget.NONE) return
        _mapPickTarget.value = MapPickTarget.NONE
        viewModelScope.launch {
            val place = RoutingAndGeocoding.reverseGeocode(latLng, languageCode)
            if (target == MapPickTarget.PICKUP) {
                updatePickup(place)
            } else {
                updateDropoff(place)
            }
            _cameraFitTrigger.value++
        }
    }

    fun useCurrentLocationAsPickup(languageCode: String) {
        val loc = _currentLocation.value
        viewModelScope.launch {
            val place = RoutingAndGeocoding.reverseGeocode(loc, languageCode)
            updatePickup(place)
            _cameraFitTrigger.value++
        }
    }

    fun searchPlaces(query: String, languageCode: String) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _placeSearchResults.value = emptyList()
            _isSearchingPlaces.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearchingPlaces.value = true
            delay(320L)
            val results = RoutingAndGeocoding.searchPlaces(query, _currentLocation.value, languageCode)
            _placeSearchResults.value = results
            _isSearchingPlaces.value = false
        }
    }

    fun clearPlaceSearch() {
        searchJob?.cancel()
        _placeSearchResults.value = emptyList()
        _isSearchingPlaces.value = false
    }

    fun updatePickup(place: CityPlace) {
        val current = _draft.value
        val next = current.copy(
            pickup = place,
            routeDistanceKm = null,
            routeEtaMinutes = null,
            isStreetRoute = false
        )
        _draft.value = next.copy(riderOfferFare = next.suggestedFare)
    }

    fun updateDropoff(place: CityPlace) {
        val current = _draft.value
        val next = current.copy(
            dropoff = place,
            routeDistanceKm = null,
            routeEtaMinutes = null,
            isStreetRoute = false
        )
        _draft.value = next.copy(riderOfferFare = next.suggestedFare)
    }

    fun adjustDraftFare(delta: Double) {
        val current = _draft.value
        val next = round((current.riderOfferFare + delta) * 2.0) / 2.0
        val clamped = next.coerceIn(current.minFare, current.maxFare)
        _draft.value = current.copy(riderOfferFare = clamped)
    }

    fun setDraftFare(amount: Double) {
        val current = _draft.value
        _draft.value = current.copy(riderOfferFare = amount.coerceIn(current.minFare, current.maxFare))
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
        _draft.value = next.copy(riderOfferFare = next.suggestedFare)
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
        if (d.pickup.id == d.dropoff.id || d.distanceKm < 0.1) {
            _events.tryEmit("Choose a different pickup and drop-off spot.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRideRequest(
                profile = profile,
                pickup = d.pickup,
                dropoff = d.dropoff,
                riderOfferFare = d.riderOfferFare,
                note = d.note,
                routeDistanceKm = d.routeDistanceKm,
                routeEtaMinutes = d.routeEtaMinutes,
                pricing = d.pricing,
                vehicleType = d.vehicleType
            )
            _isBusy.value = false
            res.onSuccess {
                _dismissedCompletedRideId.value = null
                _events.tryEmit("Broadcast to nearby ${d.vehicleType.labelEn} captains!")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not create ride request."))
            }
        }
    }

    fun bumpActiveRideFare(delta: Double) {
        val ride = activeRiderRide.value ?: return
        if (ride.statusEnum != RideStatus.OPEN) return
        val cfg = pricingConfig.value
        val minF = cfg.minFareFor(ride.vehicleTypeEnum)
        val maxF = cfg.maxFareFor(ride.vehicleTypeEnum)
        val nextFare = (round((ride.riderOfferFare + delta))).coerceIn(minF, maxF)
        if (nextFare <= ride.riderOfferFare + 0.01 && delta > 0) {
            _events.tryEmit("Maximum fare limit reached (${cfg.currencyLabel} ${maxF.toInt()}).")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateOpenRideFare(ride.id, nextFare)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Offer updated to ${cfg.currencyLabel} ${nextFare.toInt()}.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update fare."))
            }
        }
    }

    fun markRiderComing(rideId: String) {
        viewModelScope.launch {
            repository.markRiderComing(rideId)
                .onSuccess { _events.tryEmit("Captain notified that you're on your way!") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not update status.")) }
        }
    }

    fun acceptOffer(offer: RideOffer) {
        val ride = activeRiderRide.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.acceptOfferAtomically(ride, offer)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Matched with ${offer.driverName} at ${pricingConfig.value.currencyLabel} ${"%.0f".format(offer.offerPrice)}!")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Offer is no longer available."))
            }
        }
    }

    fun declineOffer(offer: RideOffer) {
        val ride = activeRiderRide.value ?: return
        viewModelScope.launch {
            repository.declineOffer(ride.id, offer.id)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not decline offer.")) }
        }
    }

    fun cancelActiveRide(asRole: UserRole) {
        val ride = if (asRole == UserRole.RIDER) activeRiderRide.value else activeDriverRide.value
        if (ride == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelRide(ride.id)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Ride cancelled.") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not cancel ride.")) }
        }
    }

    fun submitRating(rideId: String, stars: Int) {
        val ride = activeRiderRide.value ?: return
        submitAnonymousRating(ride, UserRole.RIDER, stars)
    }

    fun submitAnonymousRating(ride: Ride, asRole: UserRole, stars: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitAnonymousRating(ride, asRole, stars)
            _isBusy.value = false
            res.onSuccess {
                if (asRole == UserRole.RIDER) _dismissedCompletedRideId.value = ride.id
                else _dismissedDriverCompletedRideId.value = ride.id
                _events.tryEmit("Anonymous rating saved — thank you!")
                checkFiveTripReviewMilestone()
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not save rating."))
            }
        }
    }

    private fun checkFiveTripReviewMilestone() {
        viewModelScope.launch {
            repository.incrementOwnCompletedTrips()
            val completedCount = combinedHistory.value.count { it.first.statusEnum == RideStatus.COMPLETED }
                .coerceAtLeast(currentProfileOrDefault().totalTrips.toInt() + 1)
            val lastMilestone = rolePreferences.lastReviewMilestoneFlow.firstOrNull() ?: 0
            if (completedCount >= 5 && completedCount / 5 > lastMilestone / 5) {
                rolePreferences.saveLastReviewMilestone(completedCount)
                _showAppReviewPrompt.value = true
            }
        }
    }

    fun submitAppReview(stars: Int, comment: String, ratedOnPlay: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitAppReview(currentProfileOrDefault(), role.value, stars, comment, ratedOnPlay)
            _isBusy.value = false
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

    // --- Driver Mode Actions ---

    private fun checkCaptainEligibility(profile: UserProfile): String? {
        if (profile.accountDisabled) return "Your account has been disabled by Admin."
        if (profile.isCurrentlyBanned) return "Your account is suspended until further notice."
        if (!profile.isVerifiedCaptain) return "Waiting for Admin approval before going online or accepting rides."
        if (pricingConfig.value.enforceSubscription && !profile.hasActiveSubscription) {
            return "Monthly subscription (${pricingConfig.value.currencyLabel} ${"%.0f".format(pricingConfig.value.monthlySubscriptionFee)}) required. Contact Admin."
        }
        return null
    }

    fun setDriverOnline(online: Boolean) {
        if (online) {
            val blockedMsg = checkCaptainEligibility(currentProfileOrDefault())
            if (blockedMsg != null) {
                _driverOnline.value = false
                _events.tryEmit(blockedMsg)
                return
            }
        }
        _driverOnline.value = online
        viewModelScope.launch {
            val res = repository.publishDriverBeacon(online, currentLocation.value, 0.0, currentProfileOrDefault())
            res.onSuccess {
                val msg = if (online) "You're online — listening to sector ${currentGeohashCell.value}" else "You're now offline."
                _events.tryEmit(msg)
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update driver status."))
            }
        }
    }

    fun acceptRideAtRiderFare(ride: Ride) {
        val profile = currentProfileOrDefault()
        val blockedMsg = checkCaptainEligibility(profile)
        if (blockedMsg != null) {
            _events.tryEmit(blockedMsg)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.acceptRideAtRiderFareAtomically(ride, profile, currentLocation.value)
            _isBusy.value = false
            res.onSuccess {
                _dismissedDriverCompletedRideId.value = null
                _cameraFitTrigger.value++
                _events.tryEmit("Ride accepted at ${pricingConfig.value.currencyLabel} ${"%.0f".format(ride.riderOfferFare)}!")
            }.onFailure {
                _events.tryEmit("This ride was already taken by another captain.")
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
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitDriverOffer(
                ride = ride,
                profile = profile,
                offerPrice = price,
                driverLocation = currentLocation.value
            )
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Offer sent: ${pricingConfig.value.currencyLabel} ${"%.0f".format(price)} to ${ride.riderName}")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not send offer."))
            }
        }
    }

    fun advanceDriverTrip(ride: Ride) {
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
                RideStatus.COMPLETED -> LatLng(ride.dropoffLat, ride.dropoffLng)
                else -> currentLocation.value
            }
        }
        viewModelScope.launch {
            _isBusy.value = true
            val bearing = GeoHash.bearingDegrees(currentLocation.value, targetLoc)
            val res = repository.advanceRideStatus(ride.id, next, targetLoc, bearing)
            _isBusy.value = false
            res.onSuccess {
                _currentLocation.value = targetLoc
                _cameraFitTrigger.value++
                _events.tryEmit("Trip status: ${next.label}")
            }.onFailure {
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
        viewModelScope.launch {
            val res = repository.sendMessage(ride, currentProfileOrDefault().displayName, text)
            res.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Message failed to send."))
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
        vehicleType: VehicleType = VehicleType.CAR
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateVehicleDetails(makeModel, color, plate, displayName, mobileNumber, vehicleType)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Profile updated.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not save profile."))
            }
        }
    }

    fun onCaptainDocsChanged(updated: CaptainDocsSummary) {
        _captainDocs.value = updated
        viewModelScope.launch {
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
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.savePricingConfig(config)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Live pricing & subscription saved (${config.currencyLabel}).")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update live pricing."))
            }
        }
    }

    fun setCaptainVerification(targetUserId: String, status: String) {
        if (!isAdmin || targetUserId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateCaptainVerificationStatus(targetUserId, status)
            _isBusy.value = false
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
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserBan(targetUserId, until, reason)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(if (days <= 0) "User unbanned." else "User suspended for $days day(s).")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update ban status."))
            }
        }
    }

    fun deleteUserAccount(targetUserId: String) {
        if (!isAdmin || targetUserId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.setUserDisabled(targetUserId, true)
            val res = repository.deleteUserProfile(targetUserId)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("User profile removed.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not remove user profile."))
            }
        }
    }

    fun grantCaptainSubscriptionMonth(targetUserId: String, currentUntilMillis: Long) {
        if (!isAdmin || targetUserId.isBlank()) return
        val base = maxOf(System.currentTimeMillis(), currentUntilMillis)
        val next = base + 30L * 24L * 60L * 60L * 1000L
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateCaptainSubscription(targetUserId, next)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Captain subscription extended +30 days!") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not update subscription.")) }
        }
    }

    fun revokeCaptainSubscription(targetUserId: String) {
        if (!isAdmin || targetUserId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateCaptainSubscription(targetUserId, 0L)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Captain subscription ended.") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not update subscription.")) }
        }
    }

    fun sendAdminNotification(targetUserId: String, targetName: String, title: String, body: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sendAdminNotification(targetUserId, targetName, title, body)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Notification sent!") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not send notification.")) }
        }
    }

    fun generateRecoveryCode(targetContact: String, targetUserId: String, ttlMinutes: Int) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.generateRecoveryCode(targetContact, targetUserId, ttlMinutes)
            _isBusy.value = false
            res.onSuccess { created ->
                _events.tryEmit("Recovery code created: ${created.code}")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not generate recovery code."))
            }
        }
    }

    fun revokeRecoveryCode(code: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.revokeRecoveryCode(code)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Recovery code revoked.") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it, "Could not revoke code.")) }
        }
    }

    suspend fun cleanupBeforeSignOut() {
        gpsJob?.cancel()
        if (_driverOnline.value) {
            _driverOnline.value = false
            repository.publishDriverBeacon(false, currentLocation.value, 0.0, currentProfileOrDefault())
        }
        delay(50)
    }

    override fun onCleared() {
        gpsJob?.cancel()
        super.onCleared()
    }
}
