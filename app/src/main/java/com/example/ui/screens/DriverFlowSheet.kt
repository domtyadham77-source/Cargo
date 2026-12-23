package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OFFER_DURATION_MS
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CancelReasonDialog
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.RouteSummaryBlock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.data.VehicleType
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.delay
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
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
fun DriverFlowSheet(
    profile: UserProfile,
    currencyLabel: String = "EGP",
    enforceSubscription: Boolean = false,
    monthlySubscriptionFee: Double = 100.0,
    isOnline: Boolean,
    geohashCell: String,
    radarRides: List<Ride>,
    activeRide: Ride?,
    unreadChatCount: Int,
    isBusy: Boolean,
    offerExpiries: Map<String, Long> = emptyMap(),
    onToggleOnline: (Boolean) -> Unit,
    onAcceptAtRiderFare: (Ride) -> Unit = {},
    onSendOffer: (Ride, Double) -> Unit,
    onAdvanceTrip: (Ride) -> Unit,
    onOpenChat: () -> Unit,
    onCancelRide: (accountName: String, reason: String) -> Unit,
    onSubmitRiderRating: (Ride, Int) -> Unit = { _, _ -> },
    onDismissCompleted: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    var showCancelDialog by remember { mutableStateOf(false) }
    val blockedReason: String? = when {
        profile.accountDisabled -> if (isAr) "تم تعطيل حسابك من قِبل الإدارة." else "Your account has been disabled by Admin."
        profile.isCurrentlyBanned -> if (isAr) "حسابك محظور مؤقتاً — راجع الإدارة." else "Your account is temporarily suspended."
        !profile.isVerifiedCaptain -> if (isAr) "حسابك قيد مراجعة الإدارة — بعد التأكد من بياناتك والبطاقة هتقدر تشتغل فوراً."
        else "Pending Admin approval — once your ID and details are verified, you can go online."
        enforceSubscription && !profile.hasActiveSubscription ->
            if (isAr) "مطلوب تفعيل الاشتراك الشهري (${"%.0f".format(monthlySubscriptionFee)} $currencyLabel) من الإدارة."
            else "Monthly subscription (${"%.0f".format(monthlySubscriptionFee)} $currencyLabel) required. Contact Admin."
        else -> null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeRide?.statusEnum == RideStatus.COMPLETED) {
            DriverCompletedRatingCard(
                ride = activeRide,
                currencyLabel = currencyLabel,
                isBusy = isBusy,
                onSubmitRating = { stars -> onSubmitRiderRating(activeRide, stars) },
                onDismiss = { onDismissCompleted(activeRide.id) }
            )
            return@Column
        }

        if (activeRide != null) {
            DriverActiveTripCard(
                ride = activeRide,
                currencyLabel = currencyLabel,
                unreadChatCount = unreadChatCount,
                isBusy = isBusy,
                onAdvance = { onAdvanceTrip(activeRide) },
                onOpenChat = onOpenChat,
                onCancel = { showCancelDialog = true }
            )
            if (showCancelDialog) {
                CancelReasonDialog(
                    defaultAccountName = profile.displayName,
                    isAr = isAr,
                    isBusy = isBusy,
                    onConfirm = { accountName, reason ->
                        showCancelDialog = false
                        onCancelRide(accountName, reason)
                    },
                    onDismiss = { showCancelDialog = false }
                )
            }
            return@Column
        }

        if (blockedReason != null) {
            val isBan = profile.isCurrentlyBanned || profile.accountDisabled
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isBan) SignalRedContainer else SignalAmberContainer,
                border = BorderStroke(1.dp, if (isBan) SignalRed else SignalAmber),
                modifier = Modifier.fillMaxWidth().testTag("captain_blocked_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isBan) Icons.Rounded.Block else Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (isBan) SignalRed else SignalAmber,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = if (isBan) {
                                if (isAr) "الحساب موقوف" else "Account Suspended"
                            } else {
                                if (isAr) "في انتظار موافقة الأدمن" else "Approval Required"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = blockedReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        } else if (profile.subscriptionExpiresSoon) {
            val daysLeft = profile.subscriptionDaysLeft
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SignalAmberContainer,
                border = BorderStroke(1.dp, SignalAmber),
                modifier = Modifier.fillMaxWidth().testTag("captain_sub_expiring_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = if (isAr) "تنبيه قرب انتهاء الاشتراك" else "Subscription Expiring Soon",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) "باقي $daysLeft يوم على انتهاء اشتراكك — تواصل مع الإدارة للتجديد قبل التوقف."
                            else "$daysLeft day(s) left before your subscription expires. Contact Admin to renew.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        )
                    }
                }
            }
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
                        color = MaterialTheme.colorScheme.onSurface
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
                        checkedThumbColor = MaterialTheme.colorScheme.onSurface,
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Go online to receive nearby passenger requests and send your own fare offers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    EmberPrimaryButton(
                        text = if (isAr) "ابدأ الشغل (أونلاين)" else "Go Online",
                        enabled = blockedReason == null,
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
                        text = if (isAr) "جاري البحث في قطاع #$geohashCell" else "Scanning sector #$geohashCell",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isAr) "مفيش طلبات مفتوحة قريبة دلوقتي — أول ما يجي طلب هيظهر لك هنا فوراً."
                        else "No open ride requests nearby right now. New requests will appear here automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Text(
                text = if (isAr) "${radarRides.size} طلب رحلة قريب منك" else "${radarRides.size} open request(s) near you",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            radarRides.forEach { ride ->
                DriverRadarRideCard(
                    ride = ride,
                    currencyLabel = currencyLabel,
                    isBusy = isBusy,
                    offerExpiresAtMillis = offerExpiries[ride.id] ?: 0L,
                    onAcceptAtRiderFare = { onAcceptAtRiderFare(ride) },
                    onSendOffer = { price -> onSendOffer(ride, price) }
                )
            }
        }
    }
}

@Composable
private fun DriverRadarRideCard(
    ride: Ride,
    currencyLabel: String,
    isBusy: Boolean,
    offerExpiresAtMillis: Long = 0L,
    onAcceptAtRiderFare: () -> Unit,
    onSendOffer: (Double) -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    val vehicleLabel = if (isAr) ride.vehicleTypeEnum.labelAr else ride.vehicleTypeEnum.labelEn
    var customExpanded by remember { mutableStateOf(false) }
    var customBidText by remember(ride.id) { mutableStateOf("%.0f".format(ride.suggestedFare)) }
    var nowMillis by remember(ride.id, offerExpiresAtMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ride.id, offerExpiresAtMillis) {
        if (offerExpiresAtMillis > 0L) {
            while (true) {
                val cur = System.currentTimeMillis()
                nowMillis = cur
                if (cur >= offerExpiresAtMillis) break
                delay(500L)
            }
        }
    }
    val hasSentOffer = offerExpiresAtMillis > 0L
    val remainingOfferSec = if (hasSentOffer) ((offerExpiresAtMillis - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(0) else 0
    val offerActive = hasSentOffer && remainingOfferSec > 0
    val offerExpired = hasSentOffer && remainingOfferSec == 0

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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = ride.riderName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = vehicleLabel,
                            containerColor = CoalElevated,
                            contentColor = EmberOrangeGlow
                        )
                    }
                    Text(
                        text = if (isAr) "المقترح ${"%.0f".format(ride.suggestedFare)} $currencyLabel"
                        else "Suggested ${"%.0f".format(ride.suggestedFare)} $currencyLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${"%.0f".format(ride.riderOfferFare)} $currencyLabel",
                        style = MaterialTheme.typography.titleLarge,
                        color = EmberOrangeGlow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAr) "عرض الراكب" else "Rider bid",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentMethodBadge(paymentMethod = ride.paymentMethodEnum, isAr = isAr)
                if (offerActive) {
                    StatusPill(
                        text = if (isAr) "تم إرسال العرض · متبقي ${remainingOfferSec}ث" else "Offer sent · ${remainingOfferSec}s left",
                        containerColor = SignalAmberContainer,
                        contentColor = SignalAmber
                    )
                } else if (offerExpired) {
                    StatusPill(
                        text = if (isAr) "انتهت المدة — ابعت عرض جديد" else "Expired — send new offer",
                        containerColor = SignalRedContainer,
                        contentColor = SignalRed
                    )
                }
            }

            if (ride.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CoalElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${if (isAr) "ملاحظة: " else "Note: "}${ride.note}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Atomic first-captain-wins Accept at Rider's price
            EmberPrimaryButton(
                text = if (isAr) "اقبل فوراً بـ ${"%.0f".format(ride.riderOfferFare)} $currencyLabel"
                else "Accept now · ${"%.0f".format(ride.riderOfferFare)} $currencyLabel",
                enabled = !isBusy,
                containerColor = SignalGreen,
                contentColor = Color(0xFF062511),
                testTag = "driver_accept_${ride.id}",
                modifier = Modifier.fillMaxWidth(),
                onClick = onAcceptAtRiderFare
            )

            // Quick Counter-Offer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmberOutlinedButton(
                    text = "+5",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 5.0) },
                    modifier = Modifier.weight(1f)
                )
                EmberOutlinedButton(
                    text = "+10",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 10.0) },
                    modifier = Modifier.weight(1f)
                )
                EmberOutlinedButton(
                    text = "+20",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 20.0) },
                    modifier = Modifier.weight(1f)
                )
                EmberOutlinedButton(
                    text = if (isAr) "عرض آخر" else "Custom",
                    enabled = !isBusy,
                    onClick = { customExpanded = !customExpanded },
                    accentColor = MaterialTheme.colorScheme.onSurface,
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
                        label = { Text(if (isAr) "سعرك ($currencyLabel)" else "Counter ($currencyLabel)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmberOrange,
                            unfocusedBorderColor = CoalBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    EmberPrimaryButton(
                        text = if (isAr) "إرسال" else "Send Bid",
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
    currencyLabel: String,
    unreadChatCount: Int,
    isBusy: Boolean,
    onAdvance: () -> Unit,
    onOpenChat: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isAr = LocalAppLanguage.current.isRtl
    val actionLabel = when (ride.statusEnum) {
        RideStatus.MATCHED -> if (isAr) "وصلت لمكان الركوب" else "Arrived at Pickup"
        RideStatus.ARRIVED -> if (isAr) "ابدأ الرحلة" else "Start Ride"
        RideStatus.IN_PROGRESS -> if (isAr) "إنهاء الرحلة" else "Complete Ride"
        else -> "Done"
    }
    val navLat = if (ride.statusEnum == RideStatus.MATCHED) ride.pickupLat else ride.dropoffLat
    val navLng = if (ride.statusEnum == RideStatus.MATCHED) ride.pickupLng else ride.dropoffLng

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
                    text = "${"%.0f".format(ride.displayFare)} $currencyLabel",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SignalGreen,
                    fontWeight = FontWeight.Bold
                )
            }

            if (ride.riderIsComing && ride.statusEnum == RideStatus.ARRIVED) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SignalGreenContainer,
                    border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isAr) "الراكب ضغط (أنا جاي) — في طريقه لك" else "Rider tapped I'm Coming!",
                            style = MaterialTheme.typography.labelLarge,
                            color = SignalGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            TripStatusStepper(ride.statusEnum)

            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(name = ride.riderName, photoUrl = ride.riderPhotoUrl, size = 46.dp, accentRing = true)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ride.riderName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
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

            PaymentMethodBadge(paymentMethod = ride.paymentMethodEnum, isAr = isAr)

            EmberPrimaryButton(
                text = actionLabel,
                loading = isBusy,
                containerColor = if (ride.statusEnum == RideStatus.IN_PROGRESS) SignalGreen else EmberOrange,
                testTag = "driver_advance_status_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = onAdvance
            )

            EmberOutlinedButton(
                text = strings.navigateBtn,
                onClick = {
                    val navUri = Uri.parse("google.navigation:q=$navLat,$navLng&mode=d")
                    val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                        setPackage("com.google.android.apps.maps")
                    }
                    try {
                        context.startActivity(navIntent)
                    } catch (_: Exception) {
                        val geoUri = Uri.parse("geo:$navLat,$navLng?q=$navLat,$navLng")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geoUri)) }
                    }
                },
                accentColor = SignalGreen,
                testTag = "driver_navigate_button",
                modifier = Modifier.fillMaxWidth()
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

@Composable
private fun DriverCompletedRatingCard(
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
        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(44.dp))
            Text(
                text = if (isAr) "تم إنهاء الرحلة!" else "Trip Completed!",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isAr) "المبلغ المطلوب كاش: ${"%.0f".format(ride.displayFare)} $currencyLabel"
                else "Collect cash: ${"%.0f".format(ride.displayFare)} $currencyLabel",
                style = MaterialTheme.typography.titleMedium,
                color = SignalGreen
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(14.dp))
                Text(
                    text = if (isAr) "تقييم الراكب سري تماماً — مش هيعرف مين قيّمه"
                    else "Anonymous rating for ${ride.riderName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberOrangeGlow,
                    textAlign = TextAlign.Center
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { star ->
                    IconButton(
                        onClick = { selectedStars = star },
                        modifier = Modifier.testTag("driver_rate_star_$star")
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
                    text = if (isAr) "تقييم الراكب" else "Submit Rating",
                    loading = isBusy,
                    onClick = { onSubmitRating(selectedStars) },
                    testTag = "driver_submit_rating_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
