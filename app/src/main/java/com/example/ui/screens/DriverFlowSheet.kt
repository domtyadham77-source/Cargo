package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.RouteSummaryBlock
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalRed

@Composable
fun DriverFlowSheet(
    profile: UserProfile,
    isOnline: Boolean,
    geohashCell: String,
    radarRides: List<Ride>,
    activeRide: Ride?,
    unreadChatCount: Int,
    isBusy: Boolean,
    onToggleOnline: (Boolean) -> Unit,
    onSendOffer: (Ride, Double) -> Unit,
    onAdvanceTrip: (Ride) -> Unit,
    onOpenChat: () -> Unit,
    onCancelRide: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeRide != null) {
            DriverActiveTripCard(
                ride = activeRide,
                unreadChatCount = unreadChatCount,
                isBusy = isBusy,
                onAdvance = { onAdvanceTrip(activeRide) },
                onOpenChat = onOpenChat,
                onCancel = onCancelRide
            )
            return@Column
        }

        // Online/Offline Dispatch Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, if (isOnline) SignalGreen.copy(alpha = 0.55f) else CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) SignalGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOnline) "Online · Dispatch Radar Active" else "You are Offline",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Sector #$geohashCell · 3×3 cell grid · ${profile.vehicleSummary}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = isOnline,
                    onCheckedChange = onToggleOnline,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SignalGreen,
                        uncheckedTrackColor = CoalElevated
                    ),
                    modifier = Modifier.testTag("driver_online_switch")
                )
            }
        }

        if (!isOnline) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_driver_car),
                        contentDescription = "Driver vehicle",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${profile.vehicleSummary} · ${profile.vehiclePlate}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Go online to receive nearby passenger requests and send your own fare offers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    EmberPrimaryButton(
                        text = "Go Online",
                        onClick = { onToggleOnline(true) },
                        testTag = "driver_go_online_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (radarRides.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = "Scanning nearby requests",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Scanning sector #$geohashCell",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "No open ride requests right now. Switch to Rider mode to post a trip, or wait for nearby passengers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Text(
                text = "${radarRides.size} open request(s) near you",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            radarRides.forEach { ride ->
                DriverRadarRideCard(
                    ride = ride,
                    isBusy = isBusy,
                    onSendOffer = { price -> onSendOffer(ride, price) }
                )
            }
        }
    }
}

@Composable
private fun DriverRadarRideCard(
    ride: Ride,
    isBusy: Boolean,
    onSendOffer: (Double) -> Unit
) {
    var customExpanded by remember { mutableStateOf(false) }
    var customBidText by remember(ride.id) { mutableStateOf("%.2f".format(ride.suggestedFare)) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, CoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("radar_ride_${ride.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarBadge(name = ride.riderName, photoUrl = ride.riderPhotoUrl, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ride.riderName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Suggested $${"%.2f".format(ride.suggestedFare)} · Sector #${ride.pickupGeohash}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$${"%.2f".format(ride.riderOfferFare)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EmberOrangeGlow
                    )
                    Text(
                        text = "Rider bid",
                        style = MaterialTheme.typography.labelSmall,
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

            if (ride.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CoalElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Note: ${ride.note}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Accept at Rider's price
            EmberPrimaryButton(
                text = "Accept for $${"%.2f".format(ride.riderOfferFare)}",
                enabled = !isBusy,
                testTag = "driver_accept_${ride.id}",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSendOffer(ride.riderOfferFare) }
            )

            // Quick Counter-Offer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmberOutlinedButton(
                    text = "+$1",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 1.0) },
                    modifier = Modifier.weight(1f)
                )
                EmberOutlinedButton(
                    text = "+$2",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 2.0) },
                    modifier = Modifier.weight(1f)
                )
                EmberOutlinedButton(
                    text = "+$5",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 5.0) },
                    modifier = Modifier.weight(1f)
                )
                EmberOutlinedButton(
                    text = "Custom",
                    enabled = !isBusy,
                    onClick = { customExpanded = !customExpanded },
                    accentColor = Color.White,
                    modifier = Modifier.weight(1.3f)
                )
            }

            if (customExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customBidText,
                        onValueChange = { customBidText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(7) },
                        label = { Text("Counter ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmberOrange,
                            unfocusedBorderColor = CoalBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    EmberPrimaryButton(
                        text = "Send Bid",
                        enabled = !isBusy && (customBidText.toDoubleOrNull() ?: 0.0) >= 1.0,
                        onClick = {
                            val amount = customBidText.toDoubleOrNull() ?: return@EmberPrimaryButton
                            onSendOffer(amount)
                            customExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverActiveTripCard(
    ride: Ride,
    unreadChatCount: Int,
    isBusy: Boolean,
    onAdvance: () -> Unit,
    onOpenChat: () -> Unit,
    onCancel: () -> Unit
) {
    val actionLabel = when (ride.statusEnum) {
        RideStatus.MATCHED -> "Arrived at Pickup"
        RideStatus.ARRIVED -> "Start Ride"
        RideStatus.IN_PROGRESS -> "Complete Ride"
        else -> "Done"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.6f)),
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
                    containerColor = if (ride.statusEnum == RideStatus.IN_PROGRESS) SignalGreenContainer else EmberOrangeContainer,
                    contentColor = if (ride.statusEnum == RideStatus.IN_PROGRESS) SignalGreen else EmberOrangeGlow
                )
                Text(
                    text = "$${"%.2f".format(ride.displayFare)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SignalGreen
                )
            }

            TripStatusStepper(ride.statusEnum)

            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(name = ride.riderName, photoUrl = ride.riderPhotoUrl, size = 46.dp, accentRing = true)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ride.riderName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = if (ride.note.isNotBlank()) ride.note else "Passenger waiting at pickup",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            RouteSummaryBlock(
                pickupName = ride.pickupName,
                dropoffName = ride.dropoffName,
                distanceKm = ride.distanceKm,
                etaMinutes = ride.etaMinutes.toInt()
            )

            EmberPrimaryButton(
                text = actionLabel,
                loading = isBusy,
                containerColor = if (ride.statusEnum == RideStatus.IN_PROGRESS) SignalGreen else EmberOrange,
                testTag = "driver_advance_status_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = onAdvance
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmberOutlinedButton(
                    text = if (unreadChatCount > 0) "Chat ($unreadChatCount)" else "Chat with Rider",
                    onClick = onOpenChat,
                    testTag = "driver_open_chat_button",
                    modifier = Modifier.weight(1f)
                )
                if (ride.statusEnum != RideStatus.IN_PROGRESS) {
                    EmberOutlinedButton(
                        text = "Cancel",
                        onClick = onCancel,
                        enabled = !isBusy,
                        accentColor = SignalRed,
                        testTag = "driver_cancel_trip_button"
                    )
                }
            }
        }
    }
}
