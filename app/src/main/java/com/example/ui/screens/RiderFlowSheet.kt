package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OfferSortMode
import com.example.data.Ride
import com.example.data.RideOffer
import com.example.data.RideStatus
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.ui.RideDraft
import com.example.ui.components.AvatarBadge
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.RatingInline
import com.example.ui.components.RouteSummaryBlock
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.CoalSurface
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalRed

@Composable
fun RiderFlowSheet(
    draft: RideDraft,
    activeRide: Ride?,
    offers: List<RideOffer>,
    offerSort: OfferSortMode,
    nearbyDriverCount: Int,
    unreadChatCount: Int,
    isBusy: Boolean,
    onUpdatePickup: (CityPlace) -> Unit,
    onUpdateDropoff: (CityPlace) -> Unit,
    onAdjustDraftFare: (Double) -> Unit,
    onUpdateDraftNote: (String) -> Unit,
    onRequestRide: () -> Unit,
    onBumpActiveFare: (Double) -> Unit,
    onSelectSort: (OfferSortMode) -> Unit,
    onAcceptOffer: (RideOffer) -> Unit,
    onDeclineOffer: (RideOffer) -> Unit,
    onOpenChat: () -> Unit,
    onCancelRide: () -> Unit,
    onSubmitRating: (String, Int) -> Unit,
    onDismissCompleted: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pickingPickup by remember { mutableStateOf(false) }
    var pickingDropoff by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (activeRide?.statusEnum) {
            null -> RiderPlanContent(
                draft = draft,
                nearbyDriverCount = nearbyDriverCount,
                isBusy = isBusy,
                onPickPickup = { pickingPickup = true },
                onPickDropoff = { pickingDropoff = true },
                onSwap = {
                    val oldP = draft.pickup
                    onUpdatePickup(draft.dropoff)
                    onUpdateDropoff(oldP)
                },
                onAdjustFare = onAdjustDraftFare,
                onUpdateNote = onUpdateDraftNote,
                onRequestRide = onRequestRide
            )

            RideStatus.OPEN -> RiderBiddingContent(
                ride = activeRide,
                offers = offers,
                offerSort = offerSort,
                isBusy = isBusy,
                onBumpFare = onBumpActiveFare,
                onSelectSort = onSelectSort,
                onAcceptOffer = onAcceptOffer,
                onDeclineOffer = onDeclineOffer,
                onCancel = onCancelRide
            )

            RideStatus.MATCHED, RideStatus.ARRIVED, RideStatus.IN_PROGRESS -> RiderActiveTripContent(
                ride = activeRide,
                unreadChatCount = unreadChatCount,
                isBusy = isBusy,
                onOpenChat = onOpenChat,
                onCancel = onCancelRide
            )

            RideStatus.COMPLETED -> RiderCompletedContent(
                ride = activeRide,
                isBusy = isBusy,
                onSubmitRating = { stars -> onSubmitRating(activeRide.id, stars) },
                onDismiss = { onDismissCompleted(activeRide.id) }
            )

            RideStatus.CANCELLED -> Unit
        }
    }

    if (pickingPickup) {
        PlacePickerDialog(
            title = "Choose Pickup",
            selectedId = draft.pickup.id,
            onSelect = {
                onUpdatePickup(it)
                pickingPickup = false
            },
            onDismiss = { pickingPickup = false }
        )
    }
    if (pickingDropoff) {
        PlacePickerDialog(
            title = "Choose Destination",
            selectedId = draft.dropoff.id,
            onSelect = {
                onUpdateDropoff(it)
                pickingDropoff = false
            },
            onDismiss = { pickingDropoff = false }
        )
    }
}

@Composable
private fun RiderPlanContent(
    draft: RideDraft,
    nearbyDriverCount: Int,
    isBusy: Boolean,
    onPickPickup: () -> Unit,
    onPickDropoff: () -> Unit,
    onSwap: () -> Unit,
    onAdjustFare: (Double) -> Unit,
    onUpdateNote: (String) -> Unit,
    onRequestRide: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Where are you going?",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (nearbyDriverCount > 0) "$nearbyDriverCount drivers online nearby" else "Broadcast to drivers in your sector",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatusPill(
            text = "Sector #${GeoHash.encode(draft.pickup.lat, draft.pickup.lng, 6)}",
            containerColor = CoalElevated,
            contentColor = EmberOrangeGlow
        )
    }

    // Pickup / Drop-off selector card
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, CoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LocationRow(
                    dotColor = SignalGreen,
                    label = "PICKUP",
                    value = draft.pickup.name,
                    testTag = "pickup_selector",
                    onClick = onPickPickup
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(1.dp)
                        .background(CoalBorder)
                )
                LocationRow(
                    dotColor = EmberOrange,
                    label = "DROP-OFF",
                    value = draft.dropoff.name,
                    testTag = "dropoff_selector",
                    onClick = onPickDropoff
                )
            }
            IconButton(
                onClick = onSwap,
                modifier = Modifier.testTag("swap_locations_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Swap pickup and drop-off",
                    tint = EmberOrangeGlow,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }

    // Fare Bidding Stepper Card
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, CoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Your Offer Fare",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Suggested $${"%.2f".format(draft.suggestedFare)} · ${"%.1f".format(draft.distanceKm)} km · ${draft.etaMinutes} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val diff = draft.riderOfferFare - draft.suggestedFare
                StatusPill(
                    text = when {
                        diff >= 0.5 -> "+$${"%.2f".format(diff)} Fast"
                        diff <= -0.5 -> "Saving"
                        else -> "Fair Rate"
                    },
                    containerColor = if (diff >= 0) SignalGreenContainer else SignalAmberContainer,
                    contentColor = if (diff >= 0) SignalGreen else SignalAmber
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = CoalElevated,
                    border = BorderStroke(1.dp, CoalBorder),
                    onClick = { onAdjustFare(-1.0) },
                    modifier = Modifier.testTag("fare_minus_button")
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease offer", tint = Color.White)
                    }
                }

                Text(
                    text = "$${"%.2f".format(draft.riderOfferFare)}",
                    style = MaterialTheme.typography.displaySmall,
                    color = EmberOrangeGlow
                )

                Surface(
                    shape = CircleShape,
                    color = EmberOrangeContainer,
                    border = BorderStroke(1.dp, EmberOrange),
                    onClick = { onAdjustFare(1.0) },
                    modifier = Modifier.testTag("fare_plus_button")
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase offer", tint = EmberOrangeGlow)
                    }
                }
            }
        }
    }

    OutlinedTextField(
        value = draft.note,
        onValueChange = onUpdateNote,
        placeholder = { Text("Note for driver (optional)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = CoalBorder,
            focusedContainerColor = CoalCard,
            unfocusedContainerColor = CoalCard
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ride_note_input")
    )

    EmberPrimaryButton(
        text = "Find Drivers · $${"%.2f".format(draft.riderOfferFare)}",
        loading = isBusy,
        testTag = "request_ride_button",
        modifier = Modifier.fillMaxWidth(),
        onClick = onRequestRide
    )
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
private fun RiderBiddingContent(
    ride: Ride,
    offers: List<RideOffer>,
    offerSort: OfferSortMode,
    isBusy: Boolean,
    onBumpFare: (Double) -> Unit,
    onSelectSort: (OfferSortMode) -> Unit,
    onAcceptOffer: (RideOffer) -> Unit,
    onDeclineOffer: (RideOffer) -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = EmberOrange,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (offers.isEmpty()) "Waiting for driver offers" else "${offers.size} live offer(s)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    text = "$${"%.2f".format(ride.riderOfferFare)}",
                    containerColor = EmberOrangeContainer,
                    contentColor = EmberOrangeGlow
                )
            }

            RouteSummaryBlock(
                pickupName = ride.pickupName,
                dropoffName = ride.dropoffName,
                distanceKm = ride.distanceKm,
                etaMinutes = ride.etaMinutes.toInt()
            )

            // Quick budget raise controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Raise offer:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EmberOutlinedButton(
                    text = "+$1",
                    onClick = { onBumpFare(1.0) },
                    enabled = !isBusy,
                    testTag = "raise_offer_1"
                )
                EmberOutlinedButton(
                    text = "+$2",
                    onClick = { onBumpFare(2.0) },
                    enabled = !isBusy,
                    testTag = "raise_offer_2"
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_open_ride")
                ) {
                    Text("Cancel", color = SignalRed)
                }
            }
        }
    }

    // Sort chips
    if (offers.isNotEmpty()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfferSortMode.entries.forEach { mode ->
                FilterChip(
                    selected = offerSort == mode,
                    onClick = { onSelectSort(mode) },
                    label = { Text(mode.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmberOrangeContainer,
                        selectedLabelColor = EmberOrangeGlow
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }

    // Live Driver Offers Deck
    if (offers.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Broadcasting in sector #${ride.pickupGeohash}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Switch to Driver mode at the top anytime to send yourself a live counter-offer and test the full match flow.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        offers.forEach { offer ->
            AnimatedVisibility(visible = true) {
                DriverOfferCard(
                    offer = offer,
                    riderBudget = ride.riderOfferFare,
                    isBusy = isBusy,
                    onAccept = { onAcceptOffer(offer) },
                    onDecline = { onDeclineOffer(offer) }
                )
            }
        }
    }
}

@Composable
private fun DriverOfferCard(
    offer: RideOffer,
    riderBudget: Double,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val matchesBudget = offer.offerPrice <= riderBudget + 0.01
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(
            width = if (matchesBudget) 1.5.dp else 1.dp,
            color = if (matchesBudget) SignalGreen.copy(alpha = 0.65f) else CoalBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offer_card_${offer.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarBadge(name = offer.driverName, photoUrl = offer.driverPhotoUrl, accentRing = matchesBudget)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = offer.driverName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        RatingInline(offer.driverRating)
                    }
                    Text(
                        text = "${offer.vehicleSummary} · ${offer.vehiclePlate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$${"%.2f".format(offer.offerPrice)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (matchesBudget) SignalGreen else EmberOrangeGlow
                    )
                    Text(
                        text = "${offer.etaMinutes} min away",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (matchesBudget) "Matches Offer" else "Counter-Offer",
                    containerColor = if (matchesBudget) SignalGreenContainer else SignalAmberContainer,
                    contentColor = if (matchesBudget) SignalGreen else SignalAmber
                )
                Spacer(Modifier.weight(1f))
                EmberOutlinedButton(
                    text = "Decline",
                    onClick = onDecline,
                    enabled = !isBusy,
                    accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    testTag = "decline_offer_${offer.id}"
                )
                EmberPrimaryButton(
                    text = "Accept",
                    onClick = onAccept,
                    enabled = !isBusy,
                    containerColor = EmberOrange,
                    testTag = "accept_offer_${offer.id}"
                )
            }
        }
    }
}

@Composable
private fun RiderActiveTripContent(
    ride: Ride,
    unreadChatCount: Int,
    isBusy: Boolean,
    onOpenChat: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = ride.statusEnum.label,
                    containerColor = if (ride.statusEnum == RideStatus.ARRIVED) SignalGreenContainer else EmberOrangeContainer,
                    contentColor = if (ride.statusEnum == RideStatus.ARRIVED) SignalGreen else EmberOrangeGlow
                )
                Text(
                    text = "$${"%.2f".format(ride.displayFare)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EmberOrangeGlow
                )
            }

            // Progress stepper bar
            TripStatusStepper(ride.statusEnum)

            // Driver Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarBadge(name = ride.driverName, photoUrl = ride.driverPhotoUrl, size = 48.dp, accentRing = true)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ride.driverName.ifBlank { "Assigned Driver" },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${ride.vehicleSummary} · ${ride.vehiclePlate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            RouteSummaryBlock(
                pickupName = ride.pickupName,
                dropoffName = ride.dropoffName,
                distanceKm = ride.distanceKm,
                etaMinutes = ride.etaMinutes.toInt()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmberPrimaryButton(
                    text = if (unreadChatCount > 0) "Chat ($unreadChatCount)" else "Chat with Driver",
                    onClick = onOpenChat,
                    testTag = "rider_open_chat_button",
                    modifier = Modifier.weight(1f)
                )
                if (ride.statusEnum != RideStatus.IN_PROGRESS) {
                    EmberOutlinedButton(
                        text = "Cancel",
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
private fun RiderCompletedContent(
    ride: Ride,
    isBusy: Boolean,
    onSubmitRating: (Int) -> Unit,
    onDismiss: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Trip completed",
                tint = SignalGreen,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "You've arrived!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Final fare $${"%.2f".format(ride.displayFare)} with ${ride.driverName}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmberOutlinedButton(
                    text = "Skip",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                EmberPrimaryButton(
                    text = "Submit Rating",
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
private fun PlacePickerDialog(
    title: String,
    selectedId: String,
    onSelect: (CityPlace) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoalSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GeoHash.CITY_LANDMARKS.forEach { place ->
                    val isSelected = place.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) EmberOrangeContainer else CoalCard,
                        border = BorderStroke(1.dp, if (isSelected) EmberOrange else CoalBorder),
                        onClick = { onSelect(place) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = place.name,
                                tint = if (isSelected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = place.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = place.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}
