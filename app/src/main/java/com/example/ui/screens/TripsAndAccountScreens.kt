package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.data.CaptainDocSlot
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CaptainDocumentsSection
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.RatingInline
import com.example.ui.components.RouteSummaryBlock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LanguageToggleButton
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalVoid
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer

@Composable
fun TripsHistoryScreen(
    history: List<Pair<Ride, UserRole>>,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CoalVoid)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = strings.yourTrips,
            style = MaterialTheme.typography.displaySmall,
            color = Color.White
        )
        Text(
            text = strings.tripsSub,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))

        if (history.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = strings.noTripsYet,
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.noTripsYet,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.noTripsSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(history, key = { "${it.first.id}_${it.second.name}" }) { (ride, role) ->
                    val statusColor = when (ride.statusEnum) {
                        RideStatus.COMPLETED -> SignalGreen to SignalGreenContainer
                        RideStatus.CANCELLED -> SignalRed to SignalRedContainer
                        else -> EmberOrangeGlow to EmberOrangeContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CoalCard,
                        border = BorderStroke(1.dp, CoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        text = if (role == UserRole.RIDER) strings.rider else strings.driver,
                                        containerColor = EmberOrangeContainer,
                                        contentColor = EmberOrangeGlow
                                    )
                                    StatusPill(
                                        text = ride.statusEnum.label,
                                        containerColor = statusColor.second,
                                        contentColor = statusColor.first
                                    )
                                }
                                Text(
                                    text = "$${"%.2f".format(ride.displayFare)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                            RouteSummaryBlock(
                                pickupName = ride.pickupName,
                                dropoffName = ride.dropoffName,
                                distanceKm = ride.distanceKm,
                                etaMinutes = ride.etaMinutes.toInt()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountScreen(
    profile: UserProfile,
    email: String,
    hasLocationPermission: Boolean,
    isBusy: Boolean,
    docsStore: CaptainDocsStore,
    captainDocs: CaptainDocsSummary,
    onCaptainDocsChanged: (CaptainDocsSummary) -> Unit,
    onRequestLocation: () -> Unit,
    onSaveVehicle: (displayName: String, mobileNumber: String, makeModel: String, color: String, plate: String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleLanguage: () -> Unit = {}
) {
    val appLanguage = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var mobileInput by remember(profile.mobileNumber) { mutableStateOf(profile.mobileNumber) }
    var makeInput by remember(profile.vehicleMakeModel) { mutableStateOf(profile.vehicleMakeModel) }
    var colorInput by remember(profile.vehicleColor) { mutableStateOf(profile.vehicleColor) }
    var plateInput by remember(profile.vehiclePlate) { mutableStateOf(profile.vehiclePlate) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CoalVoid)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.accountTitle,
            style = MaterialTheme.typography.displaySmall,
            color = Color.White
        )

        // User Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val selfieBitmap = captainDocs.previews[CaptainDocSlot.SELFIE]
                if (profile.photoUrl.isBlank() && selfieBitmap != null) {
                    Image(
                        bitmap = selfieBitmap.asImageBitmap(),
                        contentDescription = "Captain selfie avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .border(2.dp, EmberOrange, CircleShape)
                    )
                } else {
                    AvatarBadge(
                        name = profile.displayName,
                        photoUrl = profile.photoUrl,
                        size = 58.dp,
                        accentRing = true
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    RatingInline(profile.ratingAvg)
                }
            }
        }

        // Language / RTL Switcher Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.languageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = strings.languageSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                LanguageToggleButton(
                    currentLanguage = appLanguage,
                    onToggle = onToggleLanguage
                )
            }
        }

        // GPS Status Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, if (hasLocationPermission) SignalGreen.copy(alpha = 0.45f) else CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = strings.gpsActive,
                    tint = if (hasLocationPermission) SignalGreen else EmberOrangeGlow,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasLocationPermission) strings.gpsActive else strings.gpsOff,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (hasLocationPermission) strings.gpsActiveSub else strings.gpsOffSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!hasLocationPermission) {
                    EmberOutlinedButton(text = strings.enableBtn, onClick = onRequestLocation)
                }
            }
        }

        // Driver Vehicle Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = "Driver vehicle",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.driverProfileVehicle,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.img_driver_car),
                    contentDescription = "Cargo sedan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmberOrange,
                    unfocusedBorderColor = CoalBorder
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(80) },
                    label = { Text(strings.fullNameLabel) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobileInput,
                    onValueChange = { mobileInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(24) },
                    label = { Text(strings.mobileNumber) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = makeInput,
                    onValueChange = { makeInput = it.take(60) },
                    label = { Text(strings.carMakeModel) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = colorInput,
                        onValueChange = { colorInput = it.take(30) },
                        label = { Text(strings.carColor) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plateInput,
                        onValueChange = { plateInput = it.take(20) },
                        label = { Text(strings.carPlate) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                EmberPrimaryButton(
                    text = strings.saveProfileVehicle,
                    loading = isBusy,
                    testTag = "save_vehicle_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSaveVehicle(nameInput, mobileInput, makeInput, colorInput, plateInput) }
                )
            }
        }

        // Captain Verification & Documents Card
        val statusPair = when (profile.verificationStatus.uppercase()) {
            "VERIFIED" -> Triple(strings.statusVerified, SignalGreenContainer, SignalGreen)
            "PENDING_REVIEW" -> Triple(strings.statusPending, SignalAmberContainer, SignalAmber)
            "REJECTED" -> Triple(strings.statusRejected, SignalRedContainer, SignalRed)
            else -> Triple(
                if (captainDocs.count > 0) strings.statusPending else strings.statusNotUploaded,
                if (captainDocs.count > 0) SignalAmberContainer else EmberOrangeContainer,
                if (captainDocs.count > 0) SignalAmber else EmberOrangeGlow
            )
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("account_captain_docs_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = strings.captainDocsCardTitle,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.captainDocsCardTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    StatusPill(
                        text = statusPair.first,
                        containerColor = statusPair.second,
                        contentColor = statusPair.third
                    )
                }

                CaptainDocumentsSection(
                    docsStore = docsStore,
                    summary = captainDocs,
                    onSummaryChanged = onCaptainDocsChanged,
                    showHeader = false
                )
            }
        }

        EmberOutlinedButton(
            text = strings.signOut,
            onClick = onSignOut,
            accentColor = SignalRed,
            testTag = "sign_out_button",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))
    }
}
