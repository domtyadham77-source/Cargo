package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PricingConfig
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.UserProfile
import com.example.geo.GeoHash
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.CoalSurface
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
import com.example.ui.theme.TextSecondary
import kotlin.math.round

private enum class AdminSection(val label: String) {
    PRICING("Pricing"),
    CAPTAINS("Captains"),
    RIDES("Rides")
}

private enum class CaptainFilter(val label: String) {
    PENDING("Pending"),
    VERIFIED("Verified"),
    ALL("All Users")
}

@Composable
fun AdminDashboardScreen(
    pricingConfig: PricingConfig,
    users: List<UserProfile>,
    rides: List<Ride>,
    isBusy: Boolean,
    onSavePricing: (PricingConfig) -> Unit,
    onUpdateVerification: (userId: String, status: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(AdminSection.PRICING) }
    val strings = com.example.ui.i18n.LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CoalVoid)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmberOrangeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = "Admin console",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = strings.adminConsole,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.adminSub,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberOrangeGlow
                    )
                }
            }
            StatusPill(
                text = strings.ownerBadge,
                containerColor = SignalGreenContainer,
                contentColor = SignalGreen
            )
        }

        // KPI Summary Row
        val pendingCount = users.count { it.verificationStatus == "PENDING_REVIEW" }
        val openRidesCount = rides.count { it.statusEnum == RideStatus.OPEN }
        val completedCount = rides.count { it.statusEnum == RideStatus.COMPLETED }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminKpiCard(strings.kpiUsers, "${users.size}", EmberOrangeGlow, Modifier.weight(1f))
            AdminKpiCard(strings.kpiPending, "$pendingCount", if (pendingCount > 0) SignalAmber else TextSecondary, Modifier.weight(1f))
            AdminKpiCard(strings.kpiOpen, "$openRidesCount", EmberOrangeGlow, Modifier.weight(1f))
            AdminKpiCard(strings.kpiDone, "$completedCount", SignalGreen, Modifier.weight(1f))
        }

        // Section Switcher
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                AdminSection.entries.forEach { section ->
                    val selected = activeSection == section
                    val bg by animateColorAsState(if (selected) EmberOrange else Color.Transparent, label = "admBg")
                    val fg by animateColorAsState(if (selected) Color.White else TextSecondary, label = "admFg")
                    val sectionLabel = when (section) {
                        AdminSection.PRICING -> strings.adminTabPricing
                        AdminSection.CAPTAINS -> strings.adminTabCaptains
                        AdminSection.RIDES -> strings.adminTabRides
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .heightIn(min = 48.dp)
                            .clickable { activeSection = section }
                            .testTag("admin_tab_${section.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sectionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        when (activeSection) {
            AdminSection.PRICING -> PricingEditorSection(
                config = pricingConfig,
                isBusy = isBusy,
                onSave = onSavePricing,
                modifier = Modifier.weight(1f)
            )
            AdminSection.CAPTAINS -> CaptainReviewSection(
                users = users,
                onUpdateVerification = onUpdateVerification,
                modifier = Modifier.weight(1f)
            )
            AdminSection.RIDES -> AdminRidesSection(
                rides = rides,
                currencyLabel = pricingConfig.currencyLabel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, CoalBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PricingEditorSection(
    config: PricingConfig,
    isBusy: Boolean,
    onSave: (PricingConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = com.example.ui.i18n.LocalAppStrings.current
    var baseFare by remember(config.baseFare) { mutableStateOf(config.baseFare.toString()) }
    var perKm by remember(config.perKmRate) { mutableStateOf(config.perKmRate.toString()) }
    var perMin by remember(config.perMinRate) { mutableStateOf(config.perMinRate.toString()) }
    var minFare by remember(config.minFare) { mutableStateOf(config.minFare.toString()) }
    var currency by remember(config.currencyLabel) { mutableStateOf(config.currencyLabel) }
    var surge by remember(config.surgeMultiplier) { mutableFloatStateOf(config.surgeMultiplier.toFloat()) }

    val draftConfig = PricingConfig(
        baseFare = baseFare.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: config.baseFare,
        perKmRate = perKm.toDoubleOrNull()?.coerceIn(0.1, 100.0) ?: config.perKmRate,
        perMinRate = perMin.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: config.perMinRate,
        minFare = minFare.toDoubleOrNull()?.coerceIn(1.0, 500.0) ?: config.minFare,
        surgeMultiplier = (round(surge * 10.0) / 10.0).coerceIn(0.5, 5.0),
        currencyLabel = currency.trim().take(8).ifBlank { "$" }
    )
    val previewFare = GeoHash.calculateSuggestedFare(distanceKm = 5.0, etaMinutes = 14, pricing = draftConfig)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AttachMoney,
                        contentDescription = "Ride pricing",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.liveFareFormula,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Quick currency toggle
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("$", "EGP", "SAR").forEach { sym ->
                        val active = currency.equals(sym, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) EmberOrangeContainer else CoalElevated,
                            border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                            onClick = { currency = sym },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = sym,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) EmberOrangeGlow else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                val colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmberOrange,
                    unfocusedBorderColor = CoalBorder
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = baseFare,
                        onValueChange = { baseFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.baseFare) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_base_fare_input")
                    )
                    OutlinedTextField(
                        value = minFare,
                        onValueChange = { minFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.minFare) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_min_fare_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = perKm,
                        onValueChange = { perKm = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.perKm) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_per_km_input")
                    )
                    OutlinedTextField(
                        value = perMin,
                        onValueChange = { perMin = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.perMin) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_per_min_input")
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.surgeMultiplier, style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Text(
                            text = "${"%.1f".format(draftConfig.surgeMultiplier)}x",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (draftConfig.surgeMultiplier > 1.0) SignalAmber else SignalGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = surge,
                        onValueChange = { surge = it },
                        valueRange = 0.8f..3.0f,
                        steps = 21,
                        colors = SliderDefaults.colors(
                            thumbColor = EmberOrangeGlow,
                            activeTrackColor = EmberOrange,
                            inactiveTrackColor = CoalElevated
                        ),
                        modifier = Modifier.testTag("admin_surge_slider")
                    )
                }

                HorizontalDivider(color = CoalBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CoalSurface)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.farePreviewTitle, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(strings.farePreviewSub, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Text(
                        text = "${draftConfig.currencyLabel} ${"%.2f".format(previewFare)}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EmberOrangeGlow,
                        fontWeight = FontWeight.Bold
                    )
                }

                EmberPrimaryButton(
                    text = strings.saveLivePricing,
                    loading = isBusy,
                    testTag = "admin_save_pricing_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSave(draftConfig) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CaptainReviewSection(
    users: List<UserProfile>,
    onUpdateVerification: (userId: String, status: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = com.example.ui.i18n.LocalAppStrings.current
    var filter by remember { mutableStateOf(CaptainFilter.PENDING) }
    val filtered = remember(users, filter) {
        when (filter) {
            CaptainFilter.PENDING -> users.filter { it.verificationStatus == "PENDING_REVIEW" }
            CaptainFilter.VERIFIED -> users.filter { it.verificationStatus == "VERIFIED" }
            CaptainFilter.ALL -> users
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CaptainFilter.entries.forEach { chip ->
                val active = filter == chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) EmberOrangeContainer else CoalCard,
                    border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                    onClick = { filter = chip },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = when (chip) {
                                CaptainFilter.PENDING -> strings.filterPending
                                CaptainFilter.VERIFIED -> strings.filterVerified
                                CaptainFilter.ALL -> strings.filterAll
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) EmberOrangeGlow else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Honest note regarding document image hosting
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CoalCard)
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Info",
                tint = TextSecondary,
                modifier = Modifier.padding(top = 2.dp).size(15.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.storageNote,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        if (filtered.isEmpty()) {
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
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = strings.emptyFilter,
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(strings.emptyFilter, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
                    val statusMeta = when (user.verificationStatus) {
                        "VERIFIED" -> Triple(strings.statusVerified, SignalGreenContainer, SignalGreen)
                        "PENDING_REVIEW" -> Triple(strings.statusPending, SignalAmberContainer, SignalAmber)
                        "REJECTED" -> Triple(strings.statusRejected, SignalRedContainer, SignalRed)
                        else -> Triple(strings.statusNotUploaded, CoalElevated, TextSecondary)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoalCard,
                        border = BorderStroke(1.dp, CoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${user.preferredRole} · ${user.docsUploadedCount}/5",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusPill(
                                    text = statusMeta.first,
                                    containerColor = statusMeta.second,
                                    contentColor = statusMeta.third
                                )
                            }
                            if (user.mobileNumber.isNotBlank() || user.vehicleMakeModel.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = strings.vehicleDetails,
                                        tint = EmberOrangeGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = listOf(user.mobileNumber, user.vehicleSummary, user.vehiclePlate)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EmberPrimaryButton(
                                    text = strings.approve,
                                    containerColor = SignalGreen,
                                    contentColor = Color(0xFF062511),
                                    testTag = "admin_approve_${user.userId}",
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateVerification(user.userId, "VERIFIED") }
                                )
                                EmberOutlinedButton(
                                    text = strings.reject,
                                    accentColor = SignalRed,
                                    testTag = "admin_reject_${user.userId}",
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateVerification(user.userId, "REJECTED") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRidesSection(
    rides: List<Ride>,
    currencyLabel: String,
    modifier: Modifier = Modifier
) {
    val strings = com.example.ui.i18n.LocalAppStrings.current
    val totalVolume = rides.filter { it.statusEnum == RideStatus.COMPLETED }.sumOf { it.displayFare }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.completedVolume, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    text = "$currencyLabel ${"%.2f".format(totalVolume)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = SignalGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (rides.isEmpty()) {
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
                    Text(strings.noRidesYet, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(rides, key = { it.id }) { ride ->
                    val statusColors = when (ride.statusEnum) {
                        RideStatus.COMPLETED -> SignalGreenContainer to SignalGreen
                        RideStatus.CANCELLED -> SignalRedContainer to SignalRed
                        else -> EmberOrangeContainer to EmberOrangeGlow
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoalCard,
                        border = BorderStroke(1.dp, CoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = ride.statusEnum.label,
                                    containerColor = statusColors.first,
                                    contentColor = statusColors.second
                                )
                                Text(
                                    text = "$currencyLabel ${"%.2f".format(ride.displayFare)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${ride.pickupName} → ${ride.dropoffName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Rider: ${ride.riderName}" +
                                    if (ride.driverName.isNotBlank()) " · Captain: ${ride.driverName}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
