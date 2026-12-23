package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveDriver
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.ChatMessage
import com.example.data.EmberRepository
import com.example.data.LocationTracker
import com.example.data.OfferSortMode
import com.example.data.OfferStatus
import com.example.data.PricingConfig
import com.example.data.Ride
import com.example.data.RideOffer
import com.example.data.RideStatus
import com.example.data.RolePreferences
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.friendlyFirestoreMessage
import com.example.data.isAdminEmail
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.LatLng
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
    val riderOfferFare: Double = 11.0,
    val note: String = "",
    val pricing: PricingConfig = PricingConfig()
) {
    val distanceKm: Double
        get() = GeoHash.haversineKm(LatLng(pickup.lat, pickup.lng), LatLng(dropoff.lat, dropoff.lng))
    val etaMinutes: Int
        get() = GeoHash.estimateMinutes(distanceKm)
    val suggestedFare: Double
        get() = GeoHash.calculateSuggestedFare(distanceKm, etaMinutes, pricing)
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

    val adminRides: StateFlow<List<Ride>> =
        if (isAdmin) {
            repository.observeAllRidesForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    private var gpsJob: Job? = null
    private var lastGpsPublishMs = 0L
    private var lastGpsPublishLoc: LatLng? = null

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
                    it.riderRatingGiven == null &&
                    it.id != dismissedId
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeDriverRide: StateFlow<Ride?> = driverRidesState.map { state ->
        (state as? UiState.Success)?.data?.firstOrNull { it.statusEnum.isActiveForDriver }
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
        currentLocation
    ) { currentRole, online, loc ->
        if (currentRole == UserRole.DRIVER && online) loc else null
    }.flatMapLatest { loc ->
        if (loc == null) flowOf(emptyList())
        else repository.observeOpenRidesInGeohashWindow(loc).catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val nearbyDrivers: StateFlow<List<ActiveDriver>> = combine(
        role,
        currentLocation
    ) { currentRole, loc ->
        if (currentRole == UserRole.RIDER) loc else null
    }.flatMapLatest { loc ->
        if (loc == null) flowOf(emptyList())
        else repository.observeNearbyDrivers(loc).catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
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
            repository.ensureUserProfile(
                displayName = resolvedName,
                photoUrl = initialPhotoUrl,
                initialRole = savedRole,
                mobileNumber = resolvedMobile,
                vehicleMakeModel = resolvedMake,
                vehicleColor = resolvedColor,
                vehiclePlate = resolvedPlate,
                docsUploadedCount = if (savedRole == UserRole.DRIVER || loadedDocs.count > 0) resolvedDocsCount else 0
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
        }
        viewModelScope.launch {
            pricingConfig.collect { cfg ->
                val current = _draft.value
                val updated = current.copy(pricing = cfg)
                _draft.value = updated.copy(riderOfferFare = updated.suggestedFare)
            }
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
        _role.value = newRole
        viewModelScope.launch {
            rolePreferences.saveRole(newRole)
            repository.updatePreferredRole(newRole)
            if (newRole == UserRole.RIDER && _driverOnline.value) {
                setDriverOnline(false)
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
                    val now = System.currentTimeMillis()
                    val movedKm = lastGpsPublishLoc?.let { GeoHash.haversineKm(it, loc) } ?: 999.0
                    val shouldPublish = (now - lastGpsPublishMs) >= 3800L || movedKm >= 0.015
                    if (shouldPublish) {
                        lastGpsPublishMs = now
                        lastGpsPublishLoc = loc
                        val bearing = GeoHash.bearingDegrees(prev, loc)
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
            _events.tryEmit("GPS centered on your live position.")
        } else {
            _currentLocation.value = GeoHash.DEFAULT_CITY_CENTER
            _events.tryEmit("Centered on city hub. Grant location for live GPS.")
        }
    }

    fun updatePickup(place: CityPlace) {
        val current = _draft.value
        val next = current.copy(pickup = place)
        _draft.value = next.copy(riderOfferFare = next.suggestedFare)
    }

    fun updateDropoff(place: CityPlace) {
        val current = _draft.value
        val next = current.copy(dropoff = place)
        _draft.value = next.copy(riderOfferFare = next.suggestedFare)
    }

    fun adjustDraftFare(delta: Double) {
        val next = round((_draft.value.riderOfferFare + delta) * 2.0) / 2.0
        _draft.value = _draft.value.copy(riderOfferFare = next.coerceIn(4.0, 500.0))
    }

    fun setDraftFare(amount: Double) {
        _draft.value = _draft.value.copy(riderOfferFare = amount.coerceIn(4.0, 500.0))
    }

    fun updateDraftNote(note: String) {
        _draft.value = _draft.value.copy(note = note.take(180))
    }

    fun setOfferSort(mode: OfferSortMode) {
        _offerSort.value = mode
    }

    fun requestRide() {
        val d = _draft.value
        if (d.pickup.id == d.dropoff.id || d.distanceKm < 0.1) {
            _events.tryEmit("Choose a different pickup and drop-off spot.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRideRequest(
                profile = currentProfileOrDefault(),
                pickup = d.pickup,
                dropoff = d.dropoff,
                riderOfferFare = d.riderOfferFare,
                note = d.note
            )
            _isBusy.value = false
            res.onSuccess {
                _dismissedCompletedRideId.value = null
                _events.tryEmit("Broadcast to sector ${GeoHash.encode(d.pickup.lat, d.pickup.lng)}!")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not create ride request."))
            }
        }
    }

    fun bumpActiveRideFare(delta: Double) {
        val ride = activeRiderRide.value ?: return
        if (ride.statusEnum != RideStatus.OPEN) return
        val nextFare = (round((ride.riderOfferFare + delta) * 2.0) / 2.0).coerceIn(4.0, 500.0)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateOpenRideFare(ride.id, nextFare)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Offer updated to $${"%.2f".format(nextFare)}.")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not update fare."))
            }
        }
    }

    fun acceptOffer(offer: RideOffer) {
        val ride = activeRiderRide.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.acceptOfferAtomically(ride, offer)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Matched with ${offer.driverName} at $${"%.2f".format(offer.offerPrice)}!")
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
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitRiderRating(rideId, stars)
            _isBusy.value = false
            res.onSuccess {
                _dismissedCompletedRideId.value = rideId
                _events.tryEmit("Thanks for rating $stars stars!")
            }.onFailure {
                _events.tryEmit(friendlyFirestoreMessage(it, "Could not save rating."))
            }
        }
    }

    fun dismissCompletedCard(rideId: String) {
        _dismissedCompletedRideId.value = rideId
    }

    // --- Driver Mode Actions ---

    fun setDriverOnline(online: Boolean) {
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

    fun submitDriverOffer(ride: Ride, price: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitDriverOffer(
                ride = ride,
                profile = currentProfileOrDefault(),
                offerPrice = price,
                driverLocation = currentLocation.value
            )
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Offer sent: $${"%.2f".format(price)} to ${ride.riderName}")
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
        val targetLoc = when (next) {
            RideStatus.ARRIVED -> LatLng(ride.pickupLat, ride.pickupLng)
            RideStatus.IN_PROGRESS -> LatLng(
                (ride.pickupLat + ride.dropoffLat) / 2.0,
                (ride.pickupLng + ride.dropoffLng) / 2.0
            )
            RideStatus.COMPLETED -> LatLng(ride.dropoffLat, ride.dropoffLng)
            else -> currentLocation.value
        }
        viewModelScope.launch {
            _isBusy.value = true
            val bearing = GeoHash.bearingDegrees(currentLocation.value, targetLoc)
            val res = repository.advanceRideStatus(ride.id, next, targetLoc, bearing)
            _isBusy.value = false
            res.onSuccess {
                _currentLocation.value = targetLoc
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

    fun saveVehicleProfile(displayName: String, mobileNumber: String, makeModel: String, color: String, plate: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateVehicleDetails(makeModel, color, plate, displayName, mobileNumber)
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
                _events.tryEmit("Live pricing saved (${config.currencyLabel} · ${"%.1f".format(config.surgeMultiplier)}x).")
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
