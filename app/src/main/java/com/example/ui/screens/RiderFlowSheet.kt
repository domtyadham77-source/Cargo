package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LastRideSnapshot
import com.example.data.OFFER_DURATION_MS
import com.example.data.OfferSortMode
import com.example.data.PaymentMethod
import com.example.data.Ride
import com.example.data.RideOffer
import com.example.data.RideStatus
import com.example.data.VehicleType
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.ServiceArea
import com.example.ui.RideDraft
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CancelReasonDialog
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.MapPickTarget
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.RatingInline
import com.example.ui.components.RouteSummaryBlock
import com.example.ui.components.StatusPill
import com.example.ui.components.VehiclePhotoThumb
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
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
import com.example.ui.theme.LocalMotionConfig
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.CargoHapticType
import com.example.ui.theme.pressBounce
import com.example.ui.theme.rememberCargoHaptics
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RiderFlowSheet(
    draft: RideDraft,
    activeRide: Ride?,
    offers: List<RideOffer>,
    offerSort: OfferSortMode,
    nearbyDriverCount: Int,
    unreadChatCount: Int,
    isBusy: Boolean,
    currentAccountName: String = "",
    homePlace: CityPlace? = null,
    workPlace: CityPlace? = null,
    lastRideSnapshot: LastRideSnapshot? = null,
    placeSearchResults: List<CityPlace> = emptyList(),
    isSearchingPlaces: Boolean = false,
    onUpdatePickup: (CityPlace) -> Unit,
    onUpdateDropoff: (CityPlace) -> Unit,
    onSelectVehicleType: (VehicleType) -> Unit = {},
    onSelectPaymentMethod: (PaymentMethod) -> Unit = {},
    onSaveHomePlace: (CityPlace) -> Unit = {},
    onSaveWorkPlace: (CityPlace) -> Unit = {},
    onRebookLastRide: () -> Unit = {},
    onSearchPlaces: (String) -> Unit = {},
    onClearPlaceSearch: () -> Unit = {},
    onPickOnMap: (MapPickTarget) -> Unit = {},
    onUseCurrentLocationAsPickup: () -> Unit = {},
    onUseCurrentLocationAsHome: () -> Unit = {},
    onUseCurrentLocationAsWork: () -> Unit = {},
    onAdjustDraftFare: (Double) -> Unit,
    onToggleAutoAccept: (Boolean) -> Unit = {},
    onToggleRoundTrip: (Boolean) -> Unit = {},
    onUpdateDraftNote: (String) -> Unit,
    nearestCarEtaMin: Int? = null,
    nearestMotoEtaMin: Int? = null,
    openPickupTrigger: Int = 0,
    openDropoffTrigger: Int = 0,
    openCancelTrigger: Int = 0,
    onConsumePickupTrigger: () -> Unit = {},
    onConsumeDropoffTrigger: () -> Unit = {},
    onConsumeCancelTrigger: () -> Unit = {},
    onRequestRide: () -> Unit,
    onBumpActiveFare: (Double) -> Unit,
    onSelectSort: (OfferSortMode) -> Unit,
    onAcceptOffer: (RideOffer) -> Unit,
    onDeclineOffer: (RideOffer) -> Unit,
    showOffersInline: Boolean = true,
    onMarkRiderComing: (String) -> Unit = {},
    onOpenChat: () -> Unit,
    onCancelRide: (accountName: String, reason: String) -> Unit,
    onSubmitRating: (String, Int) -> Unit,
    onDismissCompleted: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    var pickingPickup by remember { mutableStateOf(false) }
    var pickingDropoff by remember { mutableStateOf(false) }
    var pickingHome by remember { mutableStateOf(false) }
    var pickingWork by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openPickupTrigger) {
        if (openPickupTrigger > 0) {
            pickingPickup = true
            onConsumePickupTrigger()
        }
    }
    LaunchedEffect(openDropoffTrigger) {
        if (openDropoffTrigger > 0) {
            pickingDropoff = true
            onConsumeDropoffTrigger()
        }
    }
    LaunchedEffect(openCancelTrigger) {
        if (openCancelTrigger > 0) {
            showCancelDialog = true
            onConsumeCancelTrigger()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (activeRide?.statusEnum) {
            null -> RiderPlanContent(
                draft = draft,
                nearbyDriverCount = nearbyDriverCount,
                nearestCarEtaMin = nearestCarEtaMin,
                nearestMotoEtaMin = nearestMotoEtaMin,
                isBusy = isBusy,
                homePlace = homePlace,
                workPlace = workPlace,
                lastRideSnapshot = lastRideSnapshot,
                onUseOrSetHome = {
                    if (homePlace != null) onUpdateDropoff(homePlace) else pickingHome = true
                },
                onEditHome = { pickingHome = true },
                onUseOrSetWork = {
                    if (workPlace != null) onUpdateDropoff(workPlace) else pickingWork = true
                },
                onEditWork = { pickingWork = true },
                onRebookLastRide = onRebookLastRide,
                onSelectVehicleType = onSelectVehicleType,
                onSelectPaymentMethod = onSelectPaymentMethod,
                onAdjustFare = onAdjustDraftFare,
                onToggleAutoAccept = onToggleAutoAccept,
                onToggleRoundTrip = onToggleRoundTrip,
                onUpdateNote = onUpdateDraftNote,
                onOpenDropoff = { pickingDropoff = true },
                onPickDropoffOnMap = { onPickOnMap(MapPickTarget.DROPOFF) },
                onRequestRide = onRequestRide
            )

            RideStatus.OPEN -> {
                val insideMostakbal = ServiceArea.isTripInsideMostakbalCity(
                    activeRide.pickupLat,
                    activeRide.pickupLng,
                    activeRide.dropoffLat,
                    activeRide.dropoffLng
                )
                val fareMult = if (activeRide.roundTrip) 2.0 else 1.0
                RiderBiddingContent(
                    ride = activeRide,
                    currencyLabel = draft.pricing.currencyLabel,
                    minAllowedFare = draft.pricing.minFareFor(activeRide.vehicleTypeEnum, insideMostakbal) * fareMult,
                    maxAllowedFare = draft.pricing.maxFareFor(activeRide.vehicleTypeEnum, insideMostakbal) * fareMult,
                    nearbyDriverCount = nearbyDriverCount,
                    offers = offers,
                    offerSort = offerSort,
                    isBusy = isBusy,
                    showOffersInline = showOffersInline,
                    onBumpFare = onBumpActiveFare,
                    onSelectSort = onSelectSort,
                    onAcceptOffer = onAcceptOffer,
                    onDeclineOffer = onDeclineOffer,
                    onCancel = { showCancelDialog = true }
                )
            }

            RideStatus.MATCHED, RideStatus.ARRIVED, RideStatus.IN_PROGRESS -> RiderActiveTripContent(
                ride = activeRide,
                currencyLabel = draft.pricing.currencyLabel,
                unreadChatCount = unreadChatCount,
                isBusy = isBusy,
                onMarkComing = { onMarkRiderComing(activeRide.id) },
                onOpenChat = onOpenChat,
                onCancel = { showCancelDialog = true }
            )

            RideStatus.COMPLETED -> RiderCompletedContent(
                ride = activeRide,
                currencyLabel = draft.pricing.currencyLabel,
                isBusy = isBusy,
                onSubmitRating = { stars -> onSubmitRating(activeRide.id, stars) },
                onDismiss = { onDismissCompleted(activeRide.id) }
            )

            RideStatus.CANCELLED -> Unit
        }
    }

    if (showCancelDialog) {
        if (activeRide?.statusEnum == RideStatus.OPEN) {
            QuickSearchCancelDialog(
                hasOffers = offers.isNotEmpty(),
                isAr = isAr,
                isBusy = isBusy,
                onConfirmCancel = { reason ->
                    showCancelDialog = false
                    onCancelRide(currentAccountName, reason)
                },
                onKeepSearching = { showCancelDialog = false }
            )
        } else {
            CancelReasonDialog(
                defaultAccountName = currentAccountName,
                isAr = isAr,
                isBusy = isBusy,
                onConfirm = { name, reason ->
                    showCancelDialog = false
                    onCancelRide(name, reason)
                },
                onDismiss = { showCancelDialog = false }
            )
        }
    }

    if (pickingPickup) {
        PlacePickerDialog(
            title = if (isAr) "اختر مكان الركوب" else "Choose Pickup",
            selectedId = draft.pickup.id,
            showUseMyLocation = true,
            searchResults = placeSearchResults,
            isSearching = isSearchingPlaces,
            onSearch = onSearchPlaces,
            onUseMyLocation = {
                onClearPlaceSearch()
                onUseCurrentLocationAsPickup()
                pickingPickup = false
            },
            onPickOnMap = {
                onClearPlaceSearch()
                pickingPickup = false
                onPickOnMap(MapPickTarget.PICKUP)
            },
            onSelect = {
                onClearPlaceSearch()
                onUpdatePickup(it)
                pickingPickup = false
            },
            onDismiss = {
                onClearPlaceSearch()
                pickingPickup = false
            }
        )
    }
    if (pickingDropoff) {
        PlacePickerDialog(
            title = if (isAr) "اختر الوجهة" else "Choose Destination",
            selectedId = draft.dropoff?.id.orEmpty(),
            showUseMyLocation = false,
            searchResults = placeSearchResults,
            isSearching = isSearchingPlaces,
            onSearch = onSearchPlaces,
            onUseMyLocation = {},
            onPickOnMap = {
                onClearPlaceSearch()
                pickingDropoff = false
                onPickOnMap(MapPickTarget.DROPOFF)
            },
            onSelect = {
                onClearPlaceSearch()
                onUpdateDropoff(it)
                pickingDropoff = false
            },
            onDismiss = {
                onClearPlaceSearch()
                pickingDropoff = false
            }
        )
    }
    if (pickingHome) {
        PlacePickerDialog(
            title = if (isAr) "حدد مكان البيت" else "Set Home Location",
            selectedId = homePlace?.id.orEmpty(),
            showUseMyLocation = true,
            searchResults = placeSearchResults,
            isSearching = isSearchingPlaces,
            onSearch = onSearchPlaces,
            onUseMyLocation = {
                onClearPlaceSearch()
                pickingHome = false
                onUseCurrentLocationAsHome()
            },
            onPickOnMap = {
                onClearPlaceSearch()
                pickingHome = false
                onPickOnMap(MapPickTarget.HOME)
            },
            onSelect = {
                onClearPlaceSearch()
                onSaveHomePlace(it)
                pickingHome = false
            },
            onDismiss = {
                onClearPlaceSearch()
                pickingHome = false
            }
        )
    }
    if (pickingWork) {
        PlacePickerDialog(
            title = if (isAr) "حدد مكان الشغل" else "Set Work Location",
            selectedId = workPlace?.id.orEmpty(),
            showUseMyLocation = true,
            searchResults = placeSearchResults,
            isSearching = isSearchingPlaces,
            onSearch = onSearchPlaces,
            onUseMyLocation = {
                onClearPlaceSearch()
                pickingWork = false
                onUseCurrentLocationAsWork()
            },
            onPickOnMap = {
                onClearPlaceSearch()
                pickingWork = false
                onPickOnMap(MapPickTarget.WORK)
            },
            onSelect = {
                onClearPlaceSearch()
                onSaveWorkPlace(it)
                pickingWork = false
            },
            onDismiss = {
                onClearPlaceSearch()
                pickingWork = false
            }
        )
    }
}

@Composable
private fun RiderPlanContent(
    draft: RideDraft,
    nearbyDriverCount: Int,
    nearestCarEtaMin: Int?,
    nearestMotoEtaMin: Int?,
    isBusy: Boolean,
    homePlace: CityPlace?,
    workPlace: CityPlace?,
    lastRideSnapshot: LastRideSnapshot?,
    onUseOrSetHome: () -> Unit,
    onEditHome: () -> Unit,
    onUseOrSetWork: () -> Unit,
    onEditWork: () -> Unit,
    onRebookLastRide: () -> Unit,
    onSelectVehicleType: (VehicleType) -> Unit,
    onSelectPaymentMethod: (PaymentMethod) -> Unit,
    onAdjustFare: (Double) -> Unit,
    onToggleAutoAccept: (Boolean) -> Unit,
    onToggleRoundTrip: (Boolean) -> Unit,
    onUpdateNote: (String) -> Unit,
    onOpenDropoff: () -> Unit,
    onPickDropoffOnMap: () -> Unit,
    onRequestRide: () -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    val cur = draft.pricing.currencyLabel
    val hasDropoff = draft.dropoff != null
    val haptics = rememberCargoHaptics()
    var showPaymentPicker by remember { mutableStateOf(false) }

    if (!hasDropoff) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = EmberOrangeContainer.copy(alpha = 0.42f),
            border = BorderStroke(1.2.dp, EmberOrange.copy(alpha = 0.55f)),
            onClick = onOpenDropoff,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("choose_destination_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = EmberOrangeGlow,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "إلى أين؟ حدد وجهتك" else "Where are you going?",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAr) "نقطة الركوب من موقعك · اختار الوجهة لما تطلب عربية" else "Pickup uses your location · pick destination to see fare",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onPickDropoffOnMap,
                    modifier = Modifier.testTag("sheet_pick_dropoff_map_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLocationAlt,
                        contentDescription = if (isAr) "تحديد الوجهة على الخريطة" else "Pick destination on map",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Stacked vertical Ride Options (Car + Motorcycle)
    val carPickupText = when {
        nearestCarEtaMin != null -> if (isAr) "$nearestCarEtaMin د" else "$nearestCarEtaMin min"
        nearbyDriverCount > 0 && draft.vehicleType == VehicleType.CAR -> if (isAr) "قريب منك" else "Nearby"
        hasDropoff -> if (isAr) "~${draft.etaMinutes} د مشوار" else "~${draft.etaMinutes} min trip"
        else -> if (isAr) "داخل النطاق" else "In service zone"
    }
    val motoPickupText = when {
        nearestMotoEtaMin != null -> if (isAr) "$nearestMotoEtaMin د" else "$nearestMotoEtaMin min"
        nearbyDriverCount > 0 && draft.vehicleType == VehicleType.MOTORCYCLE -> if (isAr) "قريب منك" else "Nearby"
        hasDropoff -> if (isAr) "~${draft.motoEtaMinutes} د مشوار" else "~${draft.motoEtaMinutes} min trip"
        else -> if (isAr) "داخل النطاق" else "In service zone"
    }

    ScreenshotRideTierCard(
        title = if (isAr) "توصيلة عربية" else "Ride",
        metaText = if (isAr) "4 ركاب · $carPickupText" else "4 · $carPickupText",
        tagline = if (isAr) "أسعار موفرة ومريحة جوا المدينة" else "Affordable everyday fares",
        priceText = if (hasDropoff) "~${"%.0f".format(draft.carSuggestedFare)} $cur" else if (isAr) "حدد الوجهة" else "Set drop-off",
        tripDurationText = if (hasDropoff) {
            if (isAr) "${draft.etaMinutes} د · ${"%.1f".format(draft.distanceKm)} كم"
            else "${draft.etaMinutes} min · ${"%.1f".format(draft.distanceKm)} km"
        } else {
            if (isAr) "يظهر بعد تحديد الوجهة" else "Shown after drop-off"
        },
        icon = Icons.Rounded.DirectionsCar,
        selected = draft.vehicleType == VehicleType.CAR,
        testTag = "select_vehicle_car",
        onClick = { onSelectVehicleType(VehicleType.CAR) }
    )

    ScreenshotRideTierCard(
        title = if (isAr) "موتوسيكل" else "Moto",
        metaText = if (isAr) "راكب 1 · $motoPickupText" else "1 · $motoPickupText",
        tagline = if (isAr) "أسرع وسط الزحمة وأوفر سعر" else "No traffic, lower prices",
        priceText = if (hasDropoff) "~${"%.0f".format(draft.motoSuggestedFare)} $cur" else if (isAr) "حدد الوجهة" else "Set drop-off",
        tripDurationText = if (hasDropoff) {
            if (isAr) "${draft.motoEtaMinutes} د · ${"%.1f".format(draft.distanceKm)} كم"
            else "${draft.motoEtaMinutes} min · ${"%.1f".format(draft.distanceKm)} km"
        } else {
            if (isAr) "يظهر بعد تحديد الوجهة" else "Shown after drop-off"
        },
        icon = Icons.Rounded.TwoWheeler,
        selected = draft.vehicleType == VehicleType.MOTORCYCLE,
        testTag = "select_vehicle_motorcycle",
        onClick = { onSelectVehicleType(VehicleType.MOTORCYCLE) }
    )

    if (hasDropoff) {
        // Centered Bidding Fare Stepper Row (circular - / bold EGP fare / circular +)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val atMin = draft.riderOfferFare <= draft.minFare + 0.01
                val atMax = draft.riderOfferFare >= draft.maxFare - 0.01
                Surface(
                    shape = CircleShape,
                    color = if (atMin) CoalElevated.copy(alpha = 0.45f) else CoalElevated,
                    border = BorderStroke(1.dp, if (atMin) CoalBorder.copy(alpha = 0.45f) else CoalBorder),
                    enabled = !atMin,
                    onClick = { onAdjustFare(-5.0) },
                    modifier = Modifier.testTag("fare_minus_button")
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = if (isAr) "تقليل السعر" else "Decrease offer",
                            tint = if (atMin) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${"%.0f".format(draft.riderOfferFare)} $cur",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val diff = draft.riderOfferFare - draft.suggestedFare
                    val diffCaption = when {
                        diff >= 1.0 -> if (isAr) "+${"%.0f".format(diff)} $cur قبول أسرع" else "+${"%.0f".format(diff)} faster match"
                        diff <= -1.0 -> if (isAr) "أقل من المقترح (${draft.suggestedFare.toInt()})" else "Below suggested (${draft.suggestedFare.toInt()})"
                        else -> if (isAr) "السعر المقترح للمشوار" else "Suggested fare"
                    }
                    Text(
                        text = diffCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (diff >= 0) SignalGreen else SignalAmber
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (atMax) CoalElevated.copy(alpha = 0.45f) else EmberOrangeContainer,
                    border = BorderStroke(1.dp, if (atMax) CoalBorder.copy(alpha = 0.45f) else EmberOrange),
                    enabled = !atMax,
                    onClick = { onAdjustFare(5.0) },
                    modifier = Modifier.testTag("fare_plus_button")
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isAr) "زيادة السعر" else "Increase offer",
                            tint = if (atMax) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f) else EmberOrangeGlow
                        )
                    }
                }
            }
        }

        // Round Trip (ذهاب وعودة) Switch Row
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (draft.roundTrip) EmberOrangeContainer.copy(alpha = 0.52f) else CoalElevated.copy(alpha = 0.6f),
            border = BorderStroke(
                width = if (draft.roundTrip) 1.2.dp else 1.dp,
                color = if (draft.roundTrip) EmberOrange.copy(alpha = 0.72f) else CoalBorder
            ),
            onClick = {
                haptics.perform(CargoHapticType.TOGGLE)
                onToggleRoundTrip(!draft.roundTrip)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("round_trip_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = if (draft.roundTrip) EmberOrangeGlow else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (isAr) "رحلة ذهاب وعودة" else "Round trip",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isAr) "تروح وترجع لنفس مكان الركوب · السعر ×2"
                            else "Return to pickup spot · Fare ×2",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (draft.roundTrip) EmberOrangeGlow else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = draft.roundTrip,
                    onCheckedChange = {
                        haptics.perform(CargoHapticType.TOGGLE)
                        onToggleRoundTrip(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = EmberOrange,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = CoalElevated,
                        uncheckedBorderColor = CoalBorder
                    ),
                    modifier = Modifier.testTag("round_trip_switch")
                )
            }
        }

        // Auto-accept Switch Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleAutoAccept(!draft.autoAccept) }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    tint = if (draft.autoAccept) EmberOrangeGlow else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isAr) {
                        "قبول تلقائي على عرض ${"%.0f".format(draft.riderOfferFare)} $cur"
                    } else {
                        "Auto-accept offer of $cur ${"%.0f".format(draft.riderOfferFare)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = draft.autoAccept,
                onCheckedChange = onToggleAutoAccept,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = EmberOrange,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = CoalElevated,
                    uncheckedBorderColor = CoalBorder
                ),
                modifier = Modifier.testTag("auto_accept_switch")
            )
        }
    }

    // Primary Bottom Action Bar: Payment Method (3 choices) | Choose Destination or Find Drivers CTA
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SignalGreenContainer,
            border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.6f)),
            onClick = { showPaymentPicker = true },
            modifier = Modifier
                .heightIn(min = 52.dp)
                .testTag("payment_method_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = when (draft.paymentMethod) {
                        PaymentMethod.CASH -> Icons.Rounded.Payments
                        PaymentMethod.INSTAPAY -> Icons.Rounded.AccountBalance
                        PaymentMethod.VODAFONE_CASH -> Icons.Rounded.AccountBalanceWallet
                    },
                    contentDescription = if (isAr) draft.paymentMethod.labelAr else draft.paymentMethod.labelEn,
                    tint = SignalGreen,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = when (draft.paymentMethod) {
                        PaymentMethod.CASH -> if (isAr) "كاش" else "Cash"
                        PaymentMethod.INSTAPAY -> if (isAr) "إنستا" else "Insta"
                        PaymentMethod.VODAFONE_CASH -> if (isAr) "محفظة" else "Wallet"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = SignalGreen,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        EmberPrimaryButton(
            text = if (hasDropoff) {
                if (isAr) "دوّر على كابتن" else "Find drivers"
            } else {
                if (isAr) "حدد الوجهة الأول" else "Choose destination"
            },
            loading = isBusy,
            testTag = "request_ride_button",
            modifier = Modifier.weight(1f),
            onClick = { if (hasDropoff) onRequestRide() else onOpenDropoff() }
        )
    }

    // Scrollable Extra Options directly below: Home / Work / Last Ride + Captain Note
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(1.dp)
            .background(CoalBorder)
    )

    Text(
        text = if (isAr) "الأماكن المحفوظة السريعة" else "Saved Quick Places",
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SavedPlaceChip(
            icon = Icons.Rounded.Home,
            label = homePlace?.name?.take(14) ?: (if (isAr) "حدد البيت" else "Set Home"),
            saved = homePlace != null,
            testTag = "quick_place_home",
            onClick = onUseOrSetHome,
            onEdit = onEditHome
        )
        SavedPlaceChip(
            icon = Icons.Rounded.Work,
            label = workPlace?.name?.take(14) ?: (if (isAr) "حدد الشغل" else "Set Work"),
            saved = workPlace != null,
            testTag = "quick_place_work",
            onClick = onUseOrSetWork,
            onEdit = onEditWork
        )
        if (lastRideSnapshot != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.45f)),
                onClick = onRebookLastRide,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quick_rebook_last")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isAr) "آخر مشوار" else "Last Ride",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberOrangeGlow,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }

    OutlinedTextField(
        value = draft.note,
        onValueChange = onUpdateNote,
        label = { Text(if (isAr) "ملاحظة للكابتن" else "Note for captain") },
        placeholder = { Text(if (isAr) "مثال: قدام بوابة العمارة..." else "Gate or landmark note...") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = CoalBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ride_note_input")
    )

    Text(
        text = if (hasDropoff) {
            if (isAr) {
                "كباتن قريبين دلوقتي: $nearbyDriverCount · المدة المتوقعة ${draft.activeVehicleEtaMinutes} د · المسافة ${"%.1f".format(draft.distanceKm)} كم"
            } else {
                "Nearby captains: $nearbyDriverCount · ETA ${draft.activeVehicleEtaMinutes} min · ${"%.1f".format(draft.distanceKm)} km"
            }
        } else {
            if (isAr) {
                "كباتن قريبين دلوقتي: $nearbyDriverCount · اختار الوجهة لحساب المسافة والسعر"
            } else {
                "Nearby captains: $nearbyDriverCount · Choose destination to estimate fare"
            }
        },
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        modifier = Modifier.padding(bottom = 4.dp)
    )

    if (showPaymentPicker) {
        PaymentMethodPickerDialog(
            selectedMethod = draft.paymentMethod,
            onSelect = { method ->
                onSelectPaymentMethod(method)
                showPaymentPicker = false
            },
            onDismiss = { showPaymentPicker = false }
        )
    }
}

@Composable
private fun ScreenshotRideTierCard(
    title: String,
    metaText: String,
    tagline: String,
    priceText: String,
    tripDurationText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) EmberOrangeContainer.copy(alpha = 0.78f) else CoalCard,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) EmberOrange else CoalBorder
        ),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) EmberOrange.copy(alpha = 0.18f) else CoalElevated,
                border = BorderStroke(1.dp, if (selected) EmberOrange.copy(alpha = 0.45f) else CoalBorder),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (selected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Text(
                    text = tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = tripDurationText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PaymentMethodPickerDialog(
    selectedMethod: PaymentMethod,
    onSelect: (PaymentMethod) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoalSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "اختر طريقة الدفع" else "Choose Payment Method",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isAr) "إغلاق" else "Close",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    val selected = selectedMethod == method
                    val title = if (isAr) method.labelAr else method.labelEn
                    val subtitle = when (method) {
                        PaymentMethod.CASH -> if (isAr) "الدفع نقداً للكابتن عند الوصول" else "Pay cash directly to Captain"
                        PaymentMethod.INSTAPAY -> if (isAr) "تحويل لحظي عبر إنستاباي" else "Instant transfer via InstaPay"
                        PaymentMethod.VODAFONE_CASH -> if (isAr) "تحويل عبر محفظة فودافون / إلكترونية" else "Vodafone Cash / mobile wallet"
                    }
                    val icon = when (method) {
                        PaymentMethod.CASH -> Icons.Rounded.Payments
                        PaymentMethod.INSTAPAY -> Icons.Rounded.AccountBalance
                        PaymentMethod.VODAFONE_CASH -> Icons.Rounded.AccountBalanceWallet
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) SignalGreenContainer else CoalCard,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) SignalGreen else CoalBorder
                        ),
                        onClick = { onSelect(method) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag("payment_method_${method.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = if (selected) SignalGreen else EmberOrangeGlow,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) SignalGreen else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = if (isAr) "محدد" else "Selected",
                                    tint = SignalGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isAr) "إغلاق" else "Close", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun SavedPlaceChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    saved: Boolean,
    testTag: String,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (saved) SignalGreenContainer.copy(alpha = 0.72f) else CoalCard,
        border = BorderStroke(1.dp, if (saved) SignalGreen.copy(alpha = 0.65f) else CoalBorder),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onClick)
                    .testTag(testTag)
                    .padding(end = 6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (saved) SignalGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (saved) SignalGreen else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (saved) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("${testTag}_edit")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Composable
private fun LocationRow(
    dotColor: Color,
    label: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(if (label == "PICKUP") CircleShape else RoundedCornerShape(2.dp))
                .background(dotColor)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RiderFloatingOffersStack(
    offers: List<RideOffer>,
    currencyLabel: String,
    riderBudget: Double,
    offerSort: OfferSortMode,
    isBusy: Boolean,
    onSelectSort: (OfferSortMode) -> Unit,
    onAcceptOffer: (RideOffer) -> Unit,
    onDeclineOffer: (RideOffer) -> Unit,
    onCancelRequest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    val motionConfig = LocalMotionConfig.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Focused offer selection header: Cancel request + Verified captains trust badge + live count
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onCancelRequest != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CoalSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.45f)),
                    onClick = onCancelRequest,
                    enabled = !isBusy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressBounce(enabled = !isBusy, pressedScale = 0.95f)
                        .testTag("offers_header_cancel_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isAr) "إلغاء الطلب" else "Cancel request",
                            tint = SignalRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isAr) "إلغاء الطلب" else "Cancel request",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = AzureBlueContainer.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, AzureBlue.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = AzureBlueGlow,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isAr) "كباتن موثّقين" else "Verified captains",
                        style = MaterialTheme.typography.labelMedium,
                        color = AzureBlueGlow,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Title & Sort Bar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CoalSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = if (isAr) "اختار كابتن" else "Choose a captain",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = if (isAr) "${offers.size} عرض متاح دلوقتي" else "${offers.size} live offer(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalGreen,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OfferSortMode.entries.forEach { mode ->
                        val chipLabel = when (mode) {
                            OfferSortMode.BEST -> if (isAr) "الأفضل" else "Best"
                            OfferSortMode.PRICE -> if (isAr) "الأرخص" else "Lowest"
                            OfferSortMode.ETA -> if (isAr) "الأقرب" else "Fastest"
                        }
                        FilterChip(
                            selected = offerSort == mode,
                            onClick = { onSelectSort(mode) },
                            label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmberOrangeContainer,
                                selectedLabelColor = EmberOrangeGlow
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressBounce(pressedScale = 0.94f)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(offers, key = { "${it.id}_${it.expiresAtMillis}" }) { offer ->
                Box(
                    modifier = if (motionConfig.isSimplified) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier.fillMaxWidth().animateItem()
                    }
                ) {
                    DriverOfferCard(
                        offer = offer,
                        currencyLabel = currencyLabel,
                        riderBudget = riderBudget,
                        isBusy = isBusy,
                        onAccept = { onAcceptOffer(offer) },
                        onDecline = { onDeclineOffer(offer) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RiderBiddingContent(
    ride: Ride,
    currencyLabel: String,
    minAllowedFare: Double,
    maxAllowedFare: Double,
    nearbyDriverCount: Int,
    offers: List<RideOffer>,
    offerSort: OfferSortMode,
    isBusy: Boolean,
    showOffersInline: Boolean,
    onBumpFare: (Double) -> Unit,
    onSelectSort: (OfferSortMode) -> Unit,
    onAcceptOffer: (RideOffer) -> Unit,
    onDeclineOffer: (RideOffer) -> Unit,
    onCancel: () -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    val motionConfig = LocalMotionConfig.current

    var elapsedSec by remember(ride.id) { mutableIntStateOf(0) }
    var nextCheckInSec by remember(ride.id) { mutableIntStateOf(45) }
    var showLongSearchPrompt by remember(ride.id) { mutableStateOf(false) }

    // Reset long-search prompt if offers arrive
    LaunchedEffect(offers.isNotEmpty()) {
        if (offers.isNotEmpty()) {
            showLongSearchPrompt = false
        }
    }

    LaunchedEffect(ride.id) {
        while (true) {
            delay(1000L)
            elapsedSec++
            if (offers.isEmpty() && !showLongSearchPrompt && elapsedSec >= nextCheckInSec) {
                showLongSearchPrompt = true
            }
        }
    }

    var targetFare by remember(ride.id, ride.riderOfferFare) { mutableDoubleStateOf(ride.riderOfferFare) }
    val pendingDelta = targetFare - ride.riderOfferFare
    val hasPendingFareChange = kotlin.math.abs(pendingDelta) >= 1.0

    val timerText = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60)
    val vehicleLabel = if (isAr) ride.vehicleTypeEnum.labelAr else ride.vehicleTypeEnum.labelEn

    val statusPhase = (elapsedSec / 6) % 3
    val searchHeadline = when {
        offers.isNotEmpty() -> if (isAr) "اختار عرض من الكباتن (${offers.size})" else "Choose a captain (${offers.size})"
        statusPhase == 0 -> if (isAr) "بنعرض سعرك على الكباتن" else "Sharing your fare with captains"
        statusPhase == 1 -> if (isAr) "في انتظار ردود الكباتن" else "Waiting for captain offers"
        else -> if (isAr) "بنوسّع نطاق البحث في منطقتك" else "Expanding search radius nearby"
    }
    val searchSubtitle = when {
        offers.isNotEmpty() -> "${ride.pickupName} → ${ride.dropoffName}"
        nearbyDriverCount > 0 -> if (isAr) "$nearbyDriverCount كابتن متصل قريب منك دلوقتي"
        else "$nearbyDriverCount online captain(s) nearby"
        else -> if (isAr) "أول ما كابتن قريب يتصل هيوصلك عرضه فوراً"
        else "You'll see offers as soon as a nearby captain responds"
    }

    if (showOffersInline && offers.isNotEmpty()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfferSortMode.entries.forEach { mode ->
                val chipLabel = when (mode) {
                    OfferSortMode.BEST -> if (isAr) "الأفضل" else "Best"
                    OfferSortMode.PRICE -> if (isAr) "الأرخص" else "Lowest"
                    OfferSortMode.ETA -> if (isAr) "الأقرب" else "Fastest"
                }
                FilterChip(
                    selected = offerSort == mode,
                    onClick = { onSelectSort(mode) },
                    label = { Text(chipLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmberOrangeContainer,
                        selectedLabelColor = EmberOrangeGlow
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressBounce(pressedScale = 0.94f)
                )
            }
        }
        offers.forEach { offer ->
            DriverOfferCard(
                offer = offer,
                currencyLabel = currencyLabel,
                riderBudget = ride.riderOfferFare,
                isBusy = isBusy,
                onAccept = { onAcceptOffer(offer) },
                onDecline = { onDeclineOffer(offer) }
            )
        }
    }

    val compactBottomMode = !showOffersInline && offers.isNotEmpty()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, if (offers.isNotEmpty()) SignalGreen.copy(alpha = 0.5f) else EmberOrange.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Live Header + Elapsed Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (offers.isNotEmpty()) SignalGreenContainer else EmberOrangeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (ride.vehicleTypeEnum == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                            contentDescription = vehicleLabel,
                            tint = if (offers.isNotEmpty()) SignalGreen else EmberOrangeGlow,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = searchHeadline,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = searchSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (offers.isEmpty() && nearbyDriverCount > 0) SignalGreen else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusPill(
                        text = timerText,
                        containerColor = CoalElevated,
                        contentColor = if (offers.isNotEmpty()) SignalGreen else EmberOrangeGlow
                    )
                    if (ride.roundTrip) {
                        StatusPill(
                            text = if (isAr) "ذهاب وعودة ×2" else "Round Trip ×2",
                            containerColor = EmberOrangeContainer,
                            contentColor = EmberOrangeGlow
                        )
                    }
                }
            }

            // Lightweight linear search progress bar (static subtle bar in Battery Saver / Reduce Motion)
            if (offers.isEmpty()) {
                if (motionConfig.isSimplified) {
                    LinearProgressIndicator(
                        progress = { ((elapsedSec % 12) / 12f).coerceIn(0.15f, 1f) },
                        color = EmberOrange,
                        trackColor = CoalElevated,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        color = EmberOrange,
                        trackColor = CoalElevated,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }

            // Interactive Fare Adjuster (-5 | bold target fare | +5) + Confirm button
            val canDecrease = (targetFare - minAllowedFare) >= 1.0 && !isBusy
            val canIncrease = (maxAllowedFare - targetFare) >= 1.0 && !isBusy
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoalElevated,
                border = BorderStroke(1.dp, if (hasPendingFareChange) EmberOrange.copy(alpha = 0.65f) else CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (canDecrease) CoalCard else CoalCard.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (canDecrease) CoalBorder else CoalBorder.copy(alpha = 0.35f)),
                        enabled = canDecrease,
                        onClick = {
                            targetFare = (targetFare - 5.0).coerceAtLeast(minAllowedFare)
                        },
                        modifier = Modifier
                            .pressBounce(enabled = canDecrease, pressedScale = 0.90f)
                            .testTag("lower_offer_5")
                    ) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = if (isAr) "تقليل السعر" else "Decrease fare",
                                tint = if (canDecrease) MaterialTheme.colorScheme.onSurface else TextSecondary.copy(alpha = 0.4f)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${targetFare.toInt()} $currencyLabel",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (hasPendingFareChange) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = when {
                                pendingDelta >= 1.0 -> if (isAr) "زيادة +${pendingDelta.toInt()} لقبول أسرع" else "+${pendingDelta.toInt()} for faster match"
                                pendingDelta <= -1.0 -> if (isAr) "تعديل السعر ${pendingDelta.toInt()}" else "Fare change ${pendingDelta.toInt()}"
                                else -> if (isAr) "سعرك الحالي المعروض" else "Current offered fare"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                pendingDelta >= 1.0 -> SignalGreen
                                pendingDelta <= -1.0 -> SignalAmber
                                else -> TextSecondary
                            }
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (canIncrease) EmberOrangeContainer else CoalCard.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (canIncrease) EmberOrange else CoalBorder.copy(alpha = 0.35f)),
                        enabled = canIncrease,
                        onClick = {
                            targetFare = (targetFare + 5.0).coerceAtMost(maxAllowedFare)
                        },
                        modifier = Modifier
                            .pressBounce(enabled = canIncrease, pressedScale = 0.90f)
                            .testTag("raise_offer_5")
                    ) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = if (isAr) "زيادة السعر" else "Increase fare",
                                tint = if (canIncrease) EmberOrangeGlow else TextSecondary.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }

            if (hasPendingFareChange) {
                EmberPrimaryButton(
                    text = if (isAr) "تأكيد السعر الجديد (${targetFare.toInt()} $currencyLabel)"
                    else "Confirm ${targetFare.toInt()} $currencyLabel",
                    loading = isBusy,
                    testTag = "confirm_updated_fare_button",
                    onClick = { onBumpFare(pendingDelta) }
                )
            }

            // Route + Payment summary (compact when floating offers cover map)
            if (!compactBottomMode) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoalElevated.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${ride.pickupName} → ${ride.dropoffName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$vehicleLabel · ${"%.1f".format(ride.distanceKm)} ${if (isAr) "كم" else "km"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        PaymentMethodBadge(paymentMethod = ride.paymentMethodEnum, isAr = isAr)
                    }
                }
            }

            // Clear bottom Cancel action
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CoalElevated,
                border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.45f)),
                enabled = !isBusy,
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .pressBounce(enabled = !isBusy, pressedScale = 0.97f)
                    .testTag("cancel_open_ride")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "إلغاء الطلب" else "Cancel request",
                        style = MaterialTheme.typography.labelLarge,
                        color = SignalRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showLongSearchPrompt) {
        LongSearchPromptDialog(
            elapsedSeconds = elapsedSec,
            nearbyDriverCount = nearbyDriverCount,
            isAr = isAr,
            onKeepSearching = {
                showLongSearchPrompt = false
                nextCheckInSec = elapsedSec + 60
            },
            onCancelRequest = {
                showLongSearchPrompt = false
                onCancel()
            }
        )
    }
}

@Composable
private fun LongSearchPromptDialog(
    elapsedSeconds: Int,
    nearbyDriverCount: Int,
    isAr: Boolean,
    onKeepSearching: () -> Unit,
    onCancelRequest: () -> Unit
) {
    val timeText = "%d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
    Dialog(
        onDismissRequest = onKeepSearching,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CoalVoid.copy(alpha = 0.55f))
                .clickable(onClick = onKeepSearching)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CoalSurface,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clickable(enabled = false) {}
                    .testTag("long_search_prompt_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(EmberOrangeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = if (isAr) "لسه بتدور على رحلة؟" else "Still searching for a ride?",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isAr) {
                            "بقالك $timeText بتدور${if (nearbyDriverCount > 0) " وفيه $nearbyDriverCount كابتن متصل قريب" else ""}. ممكن تزود السعر 5 أو 10 جنيه لقبول أسرع أو تكمل بحث."
                        } else {
                            "You've been searching for $timeText${if (nearbyDriverCount > 0) " with $nearbyDriverCount online captain(s) nearby" else ""}. You can bump your fare slightly for faster matches or keep waiting."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    EmberPrimaryButton(
                        text = if (isAr) "كمّل البحث" else "Keep searching",
                        testTag = "long_search_keep_button",
                        onClick = onKeepSearching
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoalCard,
                        border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.45f)),
                        onClick = onCancelRequest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .pressBounce(pressedScale = 0.97f)
                            .testTag("long_search_cancel_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isAr) "إلغاء الطلب" else "Cancel this request",
                                style = MaterialTheme.typography.titleSmall,
                                color = SignalRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSearchCancelDialog(
    hasOffers: Boolean,
    isAr: Boolean,
    isBusy: Boolean,
    onConfirmCancel: (reason: String) -> Unit,
    onKeepSearching: () -> Unit
) {
    val reasons = if (isAr) {
        listOf(
            "الكباتن بعيدة عني",
            "السعر عالي عليّا",
            "طلبت بالخطأ",
            "مفيش عروض بتوصل",
            "لقيت وسيلة تانية"
        )
    } else {
        listOf(
            "Captains are too far",
            "Fare feels too high",
            "Requested by mistake",
            "No offers arriving",
            "Found another ride"
        )
    }
    var selectedReason by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onKeepSearching,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CoalVoid.copy(alpha = 0.6f))
                .clickable(onClick = onKeepSearching)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CoalSurface,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .clickable(enabled = false) {}
                    .testTag("quick_cancel_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "ليه عايز تلغي الطلب؟" else "Why do you want to cancel?",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (hasOffers) {
                                    if (isAr) "عندك عروض كباتن متاحة دلوقتي — متأكد إنك عايز تلغي؟"
                                    else "You already have live captain offers — sure you want to cancel?"
                                } else {
                                    if (isAr) "اختار سبب سريع عشان نحسّن الخدمة ليك"
                                    else "Pick a quick reason to help us improve"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasOffers) SignalAmber else TextSecondary
                            )
                        }
                        IconButton(onClick = onKeepSearching) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isAr) "إغلاق" else "Close",
                                tint = TextSecondary
                            )
                        }
                    }

                    reasons.forEach { reason ->
                        val active = selectedReason == reason
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) SignalRedContainer else CoalCard,
                            border = BorderStroke(1.dp, if (active) SignalRed else CoalBorder),
                            onClick = { selectedReason = reason },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressBounce(pressedScale = 0.98f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) SignalRed else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SignalRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(180) },
                        singleLine = true,
                        label = { Text(if (isAr) "سبب تاني (اختياري)" else "Other reason (optional)") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmberOrange,
                            unfocusedBorderColor = CoalBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CoalElevated,
                            border = BorderStroke(1.dp, CoalBorder),
                            onClick = onKeepSearching,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .pressBounce(pressedScale = 0.96f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isAr) "كمّل البحث" else "Keep searching",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        val chosenReason = when {
                            note.trim().isNotBlank() -> note.trim()
                            selectedReason.isNotBlank() -> selectedReason
                            else -> if (isAr) "تخطى السبب أثناء البحث" else "Cancelled during search"
                        }
                        EmberPrimaryButton(
                            text = if (selectedReason.isNotBlank() || note.isNotBlank()) {
                                if (isAr) "تأكيد الإلغاء" else "Cancel ride"
                            } else {
                                if (isAr) "تخطي وإلغاء" else "Skip & cancel"
                            },
                            loading = isBusy,
                            containerColor = SignalRed,
                            contentColor = Color.White,
                            testTag = "quick_cancel_confirm_button",
                            modifier = Modifier.weight(1.1f),
                            onClick = { onConfirmCancel(chosenReason) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverOfferCard(
    offer: RideOffer,
    currencyLabel: String,
    riderBudget: Double,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    val motionConfig = LocalMotionConfig.current
    val matchesBudget = offer.offerPrice <= riderBudget + 0.01

    // Live countdown progress bar draining cleanly across the Accept button
    var nowMillis by remember(offer.id, offer.expiresAtMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(offer.id, offer.expiresAtMillis, motionConfig.isSimplified) {
        if (offer.expiresAtMillis > 0L) {
            val stepMs = if (motionConfig.isSimplified) 1000L else 120L
            while (true) {
                val cur = System.currentTimeMillis()
                nowMillis = cur
                if (cur >= offer.expiresAtMillis) break
                delay(stepMs)
            }
        }
    }
    val hasExpiry = offer.expiresAtMillis > 0L
    val remainingMs = if (hasExpiry) (offer.expiresAtMillis - nowMillis).coerceAtLeast(0L) else OFFER_DURATION_MS
    val remainingSec = ((remainingMs + 999L) / 1000L).toInt()
    val progress = if (hasExpiry) (remainingMs.toFloat() / OFFER_DURATION_MS.toFloat()).coerceIn(0f, 1f) else 1f
    val isExpired = hasExpiry && remainingMs <= 0L

    val vehicleLabel = if (isAr) offer.vehicleTypeEnum.labelAr else offer.vehicleTypeEnum.labelEn
    val acceptFillColor = if (matchesBudget) SignalGreen else EmberOrange
    val acceptTrackColor = if (matchesBudget) SignalGreen.copy(alpha = 0.28f) else EmberOrange.copy(alpha = 0.28f)
    val acceptTextColor = if (matchesBudget) Color(0xFF0A240E) else Color.White

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CoalCard.copy(alpha = if (isExpired) 0.56f else 0.98f),
        border = BorderStroke(
            width = if (matchesBudget && !isExpired) 1.5.dp else 1.dp,
            color = when {
                isExpired -> CoalBorder
                matchesBudget -> SignalGreen.copy(alpha = 0.72f)
                else -> EmberOrange.copy(alpha = 0.45f)
            }
        ),
        shadowElevation = motionConfig.elevation(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offer_card_${offer.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top prominent price + ETA + Match badge (Cargo's clean hierarchy)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${"%.0f".format(offer.offerPrice)} $currencyLabel",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = when {
                                isExpired -> if (isAr) "انتهت المدة" else "Expired"
                                offer.offerPrice < riderBudget - 0.5 ->
                                    if (isAr) "أوفر بـ ${(riderBudget - offer.offerPrice).toInt()} $currencyLabel"
                                    else "Saves ${(riderBudget - offer.offerPrice).toInt()} $currencyLabel"
                                matchesBudget -> if (isAr) "نفس سعرك" else "Your fare"
                                else -> if (isAr) "+${(offer.offerPrice - riderBudget).toInt()} $currencyLabel"
                                else "+${(offer.offerPrice - riderBudget).toInt()} $currencyLabel"
                            },
                            containerColor = when {
                                isExpired -> CoalElevated
                                matchesBudget -> SignalGreenContainer
                                else -> SignalAmberContainer
                            },
                            contentColor = when {
                                isExpired -> MaterialTheme.colorScheme.onSurfaceVariant
                                matchesBudget -> SignalGreen
                                else -> SignalAmber
                            }
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmberOrangeContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (offer.vehicleTypeEnum == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                    contentDescription = vehicleLabel,
                                    tint = EmberOrangeGlow,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = vehicleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmberOrangeGlow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isAr) "${offer.etaMinutes} د" else "${offer.etaMinutes} min",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${"%.1f".format(offer.distanceToPickupKm)} ${if (isAr) "كم" else "km"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Middle row: Captain avatar + Name/Rating/Trips/Car + Optional car photo thumb
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarBadge(
                    name = offer.driverName,
                    photoUrl = offer.driverPhotoUrl,
                    size = 46.dp,
                    accentRing = matchesBudget && !isExpired
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = offer.driverName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(14.dp))
                        Text(
                            text = buildString {
                                append("%.2f".format(offer.driverRating))
                                if (offer.driverTripsCount > 0L) {
                                    append(if (isAr) " (${offer.driverTripsCount})" else " (${offer.driverTripsCount})")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = listOf(offer.vehicleSummary, offer.vehicleColor, offer.vehiclePlate)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (offer.driverWalletNumber.isNotBlank()) {
                        Text(
                            text = if (isAr) "محفظة/إنستاباي: ${offer.driverWalletNumber}" else "Wallet: ${offer.driverWalletNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmberOrangeGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (offer.vehiclePhotoData.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    VehiclePhotoThumb(
                        vehiclePhotoData = offer.vehiclePhotoData,
                        vehicleType = offer.vehicleTypeEnum,
                        width = 76.dp,
                        height = 48.dp
                    )
                }
            }

            // Action Buttons: Decline | Accept with smooth horizontal countdown fill bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoalElevated,
                    border = BorderStroke(1.dp, CoalBorder),
                    enabled = !isBusy,
                    onClick = onDecline,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .pressBounce(enabled = !isBusy, pressedScale = 0.95f, haptic = CargoHapticType.WARNING)
                        .testTag("decline_offer_${offer.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isAr) "رفض" else "Decline",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .pressBounce(enabled = !isBusy && !isExpired, pressedScale = 0.96f, haptic = CargoHapticType.SUCCESS)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isExpired) CoalElevated else acceptTrackColor)
                        .clickable(enabled = !isBusy && !isExpired, onClick = onAccept)
                        .testTag("accept_offer_${offer.id}")
                ) {
                    if (!isExpired) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(acceptFillColor)
                                .align(Alignment.CenterStart)
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isExpired -> if (isAr) "انتهت المدة" else "Expired"
                                hasExpiry -> if (isAr) "قبول (${remainingSec}ث)" else "Accept (${remainingSec}s)"
                                else -> if (isAr) "قبول" else "Accept"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isExpired) MaterialTheme.colorScheme.onSurfaceVariant else acceptTextColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RiderActiveTripContent(
    ride: Ride,
    currencyLabel: String,
    unreadChatCount: Int,
    isBusy: Boolean,
    onMarkComing: () -> Unit,
    onOpenChat: () -> Unit,
    onCancel: () -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    var waitSec by remember(ride.id, ride.status) { mutableIntStateOf(0) }
    LaunchedEffect(ride.id, ride.status) {
        if (ride.statusEnum == RideStatus.ARRIVED) {
            while (true) {
                delay(1000L)
                waitSec++
            }
        }
    }
    val waitTimer = "%d:%02d".format(waitSec / 60, waitSec % 60)
    val arrivalEstimate = remember(ride.etaMinutes) {
        SimpleDateFormat("h:mm a", Locale.getDefault())
            .format(Date(System.currentTimeMillis() + ride.etaMinutes * 60_000L))
    }

    val headerText = when (ride.statusEnum) {
        RideStatus.MATCHED -> if (isAr) "سواقك في الطريق" else "Captain on the way"
        RideStatus.ARRIVED -> if (isAr) "سواقك وصل" else "Captain has arrived"
        RideStatus.IN_PROGRESS -> if (ride.isReturnLeg) {
            if (isAr) "في رحلة العودة لنقطة البداية" else "Returning to pickup"
        } else {
            if (isAr) "أنت في الطريق للوجهة" else "Trip in progress"
        }
        else -> ride.statusEnum.label
    }
    val subtitleText = when {
        ride.statusEnum == RideStatus.ARRIVED && ride.riderIsComing ->
            if (isAr) "الكابتن عرف إنك جاي" else "Captain knows you're coming"
        ride.statusEnum == RideStatus.ARRIVED ->
            if (isAr) "مستنيك عند ${ride.pickupName}" else "Waiting at ${ride.pickupName}"
        ride.statusEnum == RideStatus.MATCHED ->
            if (isAr) "هيوصل لك قريب" else "Heading to pickup"
        ride.isReturnLeg -> "${ride.dropoffName} → ${ride.pickupName}"
        else -> "${ride.pickupName} → ${ride.dropoffName}"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, if (ride.statusEnum == RideStatus.ARRIVED) SignalGreen.copy(alpha = 0.65f) else EmberOrange.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ride.statusEnum == RideStatus.ARRIVED) SignalGreen else EmberOrangeGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (ride.statusEnum == RideStatus.ARRIVED) {
                    StatusPill(
                        text = if (isAr) "انتظار $waitTimer" else "Wait $waitTimer",
                        containerColor = SignalGreenContainer,
                        contentColor = SignalGreen
                    )
                } else {
                    StatusPill(
                        text = "${"%.0f".format(ride.displayFare)} $currencyLabel",
                        containerColor = EmberOrangeContainer,
                        contentColor = EmberOrangeGlow
                    )
                }
            }

            TripStatusStepper(ride.statusEnum)

            if (ride.roundTrip) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmberOrangeContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (ride.isReturnLeg) {
                                if (isAr) "رحلة ذهاب وعودة · راجع إلى ${ride.pickupName}"
                                else "Round trip · Returning to ${ride.pickupName}"
                            } else {
                                if (isAr) "رحلة ذهاب وعودة · المرحلة الأولى (ذهاب)"
                                else "Round trip · Outbound leg"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberOrangeGlow,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val context = LocalContext.current
            val clipboard = LocalClipboardManager.current

            // Driver Card with Photo, Car Photo, Color, Rating, Trips, Wallet & Plate pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoalElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(name = ride.driverName, photoUrl = ride.driverPhotoUrl, size = 48.dp, accentRing = true)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = ride.driverName.ifBlank { if (isAr) "الكابتن" else "Assigned Captain" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "%.1f".format(ride.driverRatingAvg),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = ride.vehicleSummary.ifBlank { if (isAr) ride.vehicleTypeEnum.labelAr else ride.vehicleTypeEnum.labelEn },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ride.vehiclePlate.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SignalAmberContainer,
                                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = ride.vehiclePlate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SignalAmber,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        VehiclePhotoThumb(
                            vehiclePhotoData = ride.driverVehiclePhotoData,
                            vehicleType = ride.vehicleTypeEnum,
                            width = 82.dp,
                            height = 54.dp
                        )
                    }

                    // Payment method & Captain Wallet / InstaPay row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaymentMethodBadge(paymentMethod = ride.paymentMethodEnum, isAr = isAr)
                        if (ride.driverWalletNumber.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CoalCard,
                                border = BorderStroke(1.dp, CoalBorder),
                                onClick = { clipboard.setText(AnnotatedString(ride.driverWalletNumber)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy wallet", tint = EmberOrangeGlow, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = ride.driverWalletNumber,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmberOrangeGlow,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Direct Call / WhatsApp / Share Trip Safety Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (ride.driverPhone.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CoalCard,
                                border = BorderStroke(1.dp, CoalBorder),
                                onClick = {
                                    val dialUri = Uri.parse("tel:${ride.driverPhone.filter { it.isDigit() || it == '+' }}")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, dialUri)) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("rider_call_captain_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call", tint = SignalGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (isAr) "اتصال" else "Call", style = MaterialTheme.typography.labelMedium, color = SignalGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SignalGreenContainer,
                                border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.55f)),
                                onClick = {
                                    val digits = ride.driverPhone.filter { it.isDigit() }
                                    val waDigits = if (digits.startsWith("0")) "2$digits" else digits
                                    val waUri = Uri.parse("https://wa.me/$waDigits")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, waUri)) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("rider_whatsapp_captain_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.ChatBubble, contentDescription = "WhatsApp", tint = SignalGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (isAr) "واتساب" else "WhatsApp", style = MaterialTheme.typography.labelMedium, color = SignalGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmberOrangeContainer,
                            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.55f)),
                            onClick = {
                                val lat = ride.driverLat ?: ride.pickupLat
                                val lng = ride.driverLng ?: ride.pickupLng
                                val mapLink = "https://maps.google.com/?q=$lat,$lng"
                                val shareText = if (isAr) {
                                    "أنا في رحلة مع كار جو\nالكابتن: ${ride.driverName}\nالمركبة: ${ride.vehicleSummary} · لوحة: ${ride.vehiclePlate}\nمن: ${ride.pickupName} إلى: ${ride.dropoffName}\nالموقع المباشر: $mapLink"
                                } else {
                                    "I'm on a Cargo ride\nCaptain: ${ride.driverName}\nVehicle: ${ride.vehicleSummary} · Plate: ${ride.vehiclePlate}\nRoute: ${ride.pickupName} -> ${ride.dropoffName}\nLive Location: $mapLink"
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, if (isAr) "مشاركة الرحلة" else "Share Trip")) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("rider_share_trip_button")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share Trip", tint = EmberOrangeGlow, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (isAr) "مشاركة" else "Share", style = MaterialTheme.typography.labelMedium, color = EmberOrangeGlow, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Screenshot-inspired "I'm Coming" button when Captain arrived
            if (ride.statusEnum == RideStatus.ARRIVED) {
                if (ride.riderIsComing) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SignalGreenContainer,
                        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "تمام، قولناله إنك جاي" else "Got it — captain notified you're coming",
                                style = MaterialTheme.typography.titleSmall,
                                color = SignalGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    EmberPrimaryButton(
                        text = if (isAr) "أنا جاي" else "I'm Coming",
                        onClick = onMarkComing,
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.background,
                        testTag = "rider_im_coming_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Screenshot-inspired 2x2 Trip Summary Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TripMetricTile(
                    icon = Icons.Rounded.Route,
                    label = if (isAr) "المسافة" else "Distance",
                    value = "${"%.1f".format(ride.distanceKm)} ${if (isAr) "كم" else "km"}",
                    modifier = Modifier.weight(1f)
                )
                TripMetricTile(
                    icon = Icons.Rounded.AccessTime,
                    label = if (isAr) "مدة الرحلة" else "Duration",
                    value = "${ride.etaMinutes} ${if (isAr) "دقيقة" else "min"}",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TripMetricTile(
                    icon = Icons.Rounded.LocationOn,
                    label = if (isAr) "الوصول المتوقع" else "Est. Arrival",
                    value = arrivalEstimate,
                    modifier = Modifier.weight(1f)
                )
                TripMetricTile(
                    icon = Icons.Rounded.Payments,
                    label = if (isAr) "الدفع · ${ride.paymentMethodEnum.labelAr}" else "Fare · ${ride.paymentMethodEnum.labelEn}",
                    value = "${"%.0f".format(ride.displayFare)} $currencyLabel",
                    accentColor = SignalGreen,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmberPrimaryButton(
                    text = if (unreadChatCount > 0) {
                        if (isAr) "رسائل ($unreadChatCount)" else "Chat ($unreadChatCount)"
                    } else {
                        if (isAr) "ابعت رسالة للكابتن" else "Message Captain"
                    },
                    onClick = onOpenChat,
                    testTag = "rider_open_chat_button",
                    modifier = Modifier.weight(1f)
                )
                if (ride.statusEnum != RideStatus.IN_PROGRESS) {
                    EmberOutlinedButton(
                        text = if (isAr) "إلغاء" else "Cancel",
                        onClick = onCancel,
                        enabled = !isBusy,
                        accentColor = SignalRed,
                        testTag = "rider_cancel_trip_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun TripMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CoalElevated,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = EmberOrangeGlow, modifier = Modifier.size(16.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(value, style = MaterialTheme.typography.labelLarge, color = accentColor, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun RiderCompletedContent(
    ride: Ride,
    currencyLabel: String,
    isBusy: Boolean,
    onSubmitRating: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    var selectedStars by remember { mutableIntStateOf(5) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Trip completed",
                tint = SignalGreen,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (isAr) "وصلت بالسلامة!" else "You've arrived!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isAr) "الأجرة النهائية ${"%.0f".format(ride.displayFare)} $currencyLabel مع ${ride.driverName}"
                else "Final fare ${"%.0f".format(ride.displayFare)} $currencyLabel with ${ride.driverName}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(14.dp))
                Text(
                    text = if (isAr) "تقييمك سري تماماً — الكابتن مش هيعرف مين قيّمه"
                    else "Anonymous rating — the captain won't see your individual score",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberOrangeGlow,
                    textAlign = TextAlign.Center
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { star ->
                    IconButton(
                        onClick = { selectedStars = star },
                        modifier = Modifier.testTag("rate_star_$star")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Rate $star stars",
                            tint = if (star <= selectedStars) SignalAmber else CoalBorder,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmberOutlinedButton(
                    text = if (isAr) "تخطي" else "Skip",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                EmberPrimaryButton(
                    text = if (isAr) "إرسال التقييم" else "Submit Rating",
                    loading = isBusy,
                    onClick = { onSubmitRating(selectedStars) },
                    testTag = "submit_rating_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun TripStatusStepper(status: RideStatus) {
    val steps = listOf(RideStatus.MATCHED, RideStatus.ARRIVED, RideStatus.IN_PROGRESS, RideStatus.COMPLETED)
    val currentIndex = steps.indexOf(status).coerceAtLeast(0)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEachIndexed { idx, _ ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (idx <= currentIndex) EmberOrange else CoalElevated)
            )
        }
    }
}

@Composable
fun PlacePickerDialog(
    title: String,
    selectedId: String,
    showUseMyLocation: Boolean,
    searchResults: List<CityPlace>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onUseMyLocation: () -> Unit,
    onPickOnMap: () -> Unit,
    onSelect: (CityPlace) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var selectedSector by remember { mutableStateOf<ServiceArea.BuildingSector?>(null) }
    var sectorGroups by remember { mutableStateOf(ServiceArea.sectorGroups()) }

    LaunchedEffect(Unit) {
        ServiceArea.loadBuildings(context)
        sectorGroups = ServiceArea.sectorGroups()
    }

    val activeSector = selectedSector
    val activeSectorPlaces = remember(activeSector, sectorGroups, query) {
        if (activeSector == null) {
            emptyList()
        } else {
            val allInSector = sectorGroups.firstOrNull { it.sector == activeSector }?.places.orEmpty()
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                allInSector
            } else {
                com.example.geo.ArabicSearchEngine.searchAndRank(
                    rawQuery = trimmed,
                    candidates = allInSector,
                    limit = 100
                )
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (selectedSector != null) {
                selectedSector = null
                query = ""
                onSearch("")
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CoalSurface,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(min = 460.dp, max = 660.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header with step context + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val stepSubtitle = when {
                            activeSector != null -> if (isAr) {
                                "٢ / ٢ · ${activeSector.titleAr} (${activeSectorPlaces.size} عمارة)"
                            } else {
                                "2 / 2 · ${activeSector.titleEn} (${activeSectorPlaces.size})"
                            }
                            query.trim().isNotEmpty() -> if (isAr) {
                                "نتائج البحث (${searchResults.size})"
                            } else {
                                "Search results (${searchResults.size})"
                            }
                            else -> if (isAr) {
                                "١ / ٢ · اختار القطاع الأول (${ServiceArea.buildingCount()} عمارة)"
                            } else {
                                "1 / 2 · Choose sector first (${ServiceArea.buildingCount()} buildings)"
                            }
                        }
                        Text(
                            text = stepSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberOrangeGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_place_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Search bar (filters inside chosen sector or searches all 692 buildings + map)
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        if (selectedSector == null) {
                            onSearch(it)
                        }
                    },
                    placeholder = {
                        val hintText = if (activeSector != null) {
                            if (isAr) "ابحث جوا ${activeSector.titleAr} (مثلاً رقم العمارة)..." else "Filter inside ${activeSector.titleEn}..."
                        } else {
                            strings.searchAddressHint
                        }
                        Text(hintText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = EmberOrangeGlow)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    query = ""
                                    if (selectedSector == null) onSearch("")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isAr) "مسح البحث" else "Clear search",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmberOrange,
                        unfocusedBorderColor = CoalBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_search_input")
                )

                // Quick actions: Pick directly on the live map + Use My GPS Location
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmberOrangeContainer,
                        border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.6f)),
                        onClick = onPickOnMap,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_on_map_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = strings.pickOnMap, tint = EmberOrangeGlow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pickOnMap, style = MaterialTheme.typography.labelMedium, color = EmberOrangeGlow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (showUseMyLocation) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SignalGreenContainer,
                            border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.6f)),
                            onClick = onUseMyLocation,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("use_my_gps_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = strings.useMyLocation, tint = SignalGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.useMyLocation, style = MaterialTheme.typography.labelMedium, color = SignalGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Back bar when inside a sector
                if (activeSector != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoalCard,
                            border = BorderStroke(1.dp, CoalBorder),
                            onClick = {
                                selectedSector = null
                                query = ""
                                onSearch("")
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("back_to_sectors_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = if (isAr) "رجوع للقطاعات" else "Back to sectors",
                                    tint = EmberOrangeGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isAr) "كل القطاعات" else "All Sectors",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmberOrangeContainer,
                            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isAr) activeSector.titleAr else activeSector.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmberOrangeGlow,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeSector.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmberOrangeGlow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Content Grid
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        // Step 2: Building cards inside the chosen sector
                        activeSector != null -> {
                            if (activeSectorPlaces.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (isAr) "مفيش عماير بالرقم ده جوا ${activeSector.titleAr}" else "No matching buildings inside ${activeSector.titleEn}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    TextButton(
                                        onClick = {
                                            val currentQuery = query
                                            selectedSector = null
                                            onSearch(currentQuery)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = if (isAr) "ابحث في كل القطاعات" else "Search all sectors",
                                            color = EmberOrangeGlow
                                        )
                                    }
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(activeSectorPlaces, key = { it.id }) { place ->
                                        BuildingPlaceCard(
                                            place = place,
                                            isSelected = place.id == selectedId,
                                            isAr = isAr,
                                            onClick = { onSelect(place) }
                                        )
                                    }
                                }
                            }
                        }

                        // Global Search Results when typing in Step 1
                        query.trim().isNotEmpty() -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (isSearching) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = EmberOrangeGlow)
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.searchingPlaces, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (searchResults.isEmpty() && !isSearching) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isAr) "مفيش نتائج مطابقة، جرب رقم العمارة أو اختار القطاع من الأول" else "No matching places found.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(2),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(searchResults, key = { it.id }) { place ->
                                            BuildingPlaceCard(
                                                place = place,
                                                isSelected = place.id == selectedId,
                                                isAr = isAr,
                                                onClick = { onSelect(place) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Step 1: Organized Sector Cards (بلوك 900، 800، 700، T، U، S ...)
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(sectorGroups, key = { it.sector.id }) { group ->
                                    SectorPickerCard(
                                        group = group,
                                        isAr = isAr,
                                        onClick = {
                                            selectedSector = group.sector
                                            query = ""
                                            onSearch("")
                                        }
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

@Composable
private fun SectorPickerCard(
    group: ServiceArea.SectorGroup,
    isAr: Boolean,
    onClick: () -> Unit
) {
    val sector = group.sector
    val isLandmarkSector = sector in setOf(
        ServiceArea.BuildingSector.MADINATY,
        ServiceArea.BuildingSector.HUBS,
        ServiceArea.BuildingSector.LANDMARKS_MALLS,
        ServiceArea.BuildingSector.LANDMARKS_EDU,
        ServiceArea.BuildingSector.LANDMARKS_HEALTH_CLUBS
    )
    val isFeaturedSector = sector in setOf(
        ServiceArea.BuildingSector.MADINATY,
        ServiceArea.BuildingSector.BLOCK_900,
        ServiceArea.BuildingSector.BLOCK_800,
        ServiceArea.BuildingSector.BLOCK_700,
        ServiceArea.BuildingSector.BLOCK_T,
        ServiceArea.BuildingSector.BLOCK_U,
        ServiceArea.BuildingSector.BLOCK_S
    )
    val countLabel = if (isLandmarkSector) {
        if (isAr) "${group.places.size} موقع" else "${group.places.size} places"
    } else {
        if (isAr) "${group.places.size} عمارة" else "${group.places.size} bldgs"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CoalCard,
        border = BorderStroke(
            width = if (isFeaturedSector || isLandmarkSector) 1.2.dp else 1.dp,
            color = when {
                isLandmarkSector -> SignalGreen.copy(alpha = 0.50f)
                isFeaturedSector -> EmberOrange.copy(alpha = 0.45f)
                else -> CoalBorder
            }
        ),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .testTag("sector_card_${sector.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isFeaturedSector) EmberOrangeContainer else CoalElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isFeaturedSector) EmberOrange.copy(alpha = 0.55f) else CoalBorder
                    )
                ) {
                    Text(
                        text = sector.badgeText,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isFeaturedSector) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isAr) sector.titleAr else sector.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isAr) sector.subtitleAr else sector.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BuildingPlaceCard(
    place: CityPlace,
    isSelected: Boolean,
    isAr: Boolean,
    onClick: () -> Unit
) {
    val isBuilding = place.id.startsWith("bldg_")
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) EmberOrangeContainer else CoalCard,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) EmberOrange else CoalBorder
        ),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .testTag("building_card_${place.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) EmberOrange.copy(alpha = 0.2f) else CoalElevated
                ) {
                    Icon(
                        imageVector = if (isBuilding) Icons.Rounded.Apartment else Icons.Rounded.Domain,
                        contentDescription = place.name,
                        tint = if (isSelected) EmberOrangeGlow else EmberOrange,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = if (isAr) "محدد" else "Selected",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = place.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = place.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

