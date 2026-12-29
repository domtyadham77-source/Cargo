package com.example.ui.screens

import com.example.ui.theme.CargoHapticType
import com.example.ui.theme.rememberCargoHaptics
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Repeat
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.CaptainDocsStore
import com.example.data.OFFER_DURATION_MS
import com.example.data.OfferStatus
import com.example.data.Ride
import com.example.data.RideOffer
import com.example.data.RideStatus
import com.example.data.UserProfile
import com.example.data.VehicleType
import com.example.ui.CaptainEarningsStats
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CancelReasonDialog
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.RouteSummaryBlock
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.delay
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.AzureBlueContainer
import com.example.ui.theme.AzureBlueGlow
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
import com.example.ui.theme.TextSecondary

@Composable
fun DriverFlowSheet(
    profile: UserProfile,
    isProfileLoading: Boolean = false,
    dashboardStats: CaptainEarningsStats = CaptainEarningsStats(),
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
    captainOffers: Map<String, RideOffer> = emptyMap(),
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
        isProfileLoading -> null
        profile.accountDisabled -> if (isAr) "تم تعطيل حسابك من قِبل الإدارة." else "Your account has been disabled by Admin."
        profile.isCurrentlyBanned -> if (isAr) "حسابك محظور مؤقتاً — راجع الإدارة." else "Your account is temporarily suspended."
        !profile.isVerifiedCaptain -> if (isAr) "حسابك قيد مراجعة الإدارة — بعد التأكد من بياناتك والبطاقة هتقدر تشتغل فوراً."
        else "Pending Admin approval — once your ID and details are verified, you can go online."
        enforceSubscription && !profile.subscriptionExempt && !profile.hasActiveSubscription ->
            if (isAr) "مطلوب تفعيل الاشتراك الشهري (${"%.0f".format(monthlySubscriptionFee)} $currencyLabel) من الإدارة."
            else "Monthly subscription (${"%.0f".format(monthlySubscriptionFee)} $currencyLabel) required. Contact Admin."
        else -> null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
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
                val toggleHaptics = rememberCargoHaptics()
                Switch(
                    checked = isOnline,
                    onCheckedChange = { checked ->
                        if (checked) toggleHaptics.success() else toggleHaptics.toggle()
                        onToggleOnline(checked)
                    },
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
            val uploadedVehicleBitmap = remember(profile.vehiclePhotoData) {
                CaptainDocsStore.decodeDataUriBitmap(profile.vehiclePhotoData)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, AzureBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (uploadedVehicleBitmap != null) {
                        Image(
                            bitmap = uploadedVehicleBitmap.asImageBitmap(),
                            contentDescription = if (isAr) "صورة مركبة الكابتن" else "Captain vehicle photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AzureBlueContainer,
                            border = BorderStroke(1.dp, AzureBlue.copy(alpha = 0.4f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (profile.vehicleTypeEnum == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                    contentDescription = profile.vehicleSummary,
                                    tint = AzureBlueGlow,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        text = "${profile.vehicleSummary} · ${profile.vehiclePlate}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isAr) "افتح الأونلاين لاستقبال طلبات الركاب القريبة وبعت عروضك فوراً."
                        else "Go online to receive nearby passenger requests and send your own fare offers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    EmberPrimaryButton(
                        text = if (isAr) "ابدأ الشغل (أونلاين)" else "Go Online",
                        enabled = !isProfileLoading && blockedReason == null,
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
                border = BorderStroke(1.dp, AzureBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = "Scanning nearby requests",
                        tint = AzureBlueGlow,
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
                    existingOffer = captainOffers[ride.id],
                    onAcceptAtRiderFare = { onAcceptAtRiderFare(ride) },
                    onSendOffer = { price -> onSendOffer(ride, price) }
                )
            }
        }

        // Captain Daily (resets 12:00 AM) + Lifetime Earnings & Cash/Wallet Dashboard
        CaptainEarningsDashboardCard(
            stats = dashboardStats,
            currencyLabel = currencyLabel,
            isAr = isAr
        )
    }
}

@Composable
private fun DriverRadarRideCard(
    ride: Ride,
    currencyLabel: String,
    isBusy: Boolean,
    offerExpiresAtMillis: Long = 0L,
    existingOffer: RideOffer? = null,
    onAcceptAtRiderFare: () -> Unit,
    onSendOffer: (Double) -> Unit
) {
    val isAr = LocalAppLanguage.current.isRtl
    val vehicleLabel = if (isAr) ride.vehicleTypeEnum.labelAr else ride.vehicleTypeEnum.labelEn
    var customExpanded by remember { mutableStateOf(false) }
    val midpoint = kotlin.math.round((ride.riderOfferFare + ride.suggestedFare) / 2.0).coerceAtLeast(1.0)
    var customBidText by remember(ride.id) { mutableStateOf("%.0f".format(midpoint)) }
    val effectiveExpiry = maxOf(offerExpiresAtMillis, existingOffer?.expiresAtMillis ?: 0L)
    var nowMillis by remember(ride.id, effectiveExpiry) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ride.id, effectiveExpiry) {
        if (effectiveExpiry > 0L) {
            while (true) {
                val cur = System.currentTimeMillis()
                nowMillis = cur
                if (cur >= effectiveExpiry) break
                delay(500L)
            }
        }
    }
    val isDeclined = existingOffer?.statusEnum == OfferStatus.DECLINED
    val hasSentOffer = effectiveExpiry > 0L || existingOffer != null
    val remainingOfferSec = if (effectiveExpiry > 0L) ((effectiveExpiry - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(0) else 0
    val offerActive = !isDeclined && hasSentOffer && remainingOfferSec > 0
    val offerExpired = !isDeclined && hasSentOffer && remainingOfferSec == 0
    val sentPriceText = existingOffer?.let { " (${it.offerPrice.toInt()} $currencyLabel)" }.orEmpty()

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
                        if (ride.roundTrip) {
                            StatusPill(
                                text = if (isAr) "ذهاب وعودة" else "Round Trip",
                                containerColor = EmberOrangeContainer,
                                contentColor = EmberOrangeGlow
                            )
                        }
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
                if (isDeclined) {
                    StatusPill(
                        text = if (isAr) "اترفض$sentPriceText — عدّل سعرك وابعت تاني" else "Declined$sentPriceText — send new price",
                        containerColor = SignalRedContainer,
                        contentColor = SignalRed
                    )
                } else if (offerActive) {
                    StatusPill(
                        text = if (isAr) "وصل للراكب$sentPriceText · متبقي ${remainingOfferSec}ث" else "Live$sentPriceText · ${remainingOfferSec}s left",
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
                haptic = CargoHapticType.SUCCESS,
                modifier = Modifier.fillMaxWidth(),
                onClick = onAcceptAtRiderFare
            )

            // Two-Way Price Convergence Quick Counter-Offers (-5 / Midpoint / +5 / +10 / Custom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ride.riderOfferFare >= 15.0) {
                    EmberOutlinedButton(
                        text = "-5",
                        enabled = !isBusy,
                        onClick = { onSendOffer((ride.riderOfferFare - 5.0).coerceAtLeast(1.0)) }
                    )
                }
                if (kotlin.math.abs(ride.suggestedFare - ride.riderOfferFare) >= 3.0) {
                    EmberOutlinedButton(
                        text = if (isAr) "المقترح ${ride.suggestedFare.toInt()}" else "Mid ${ride.suggestedFare.toInt()}",
                        enabled = !isBusy,
                        onClick = { onSendOffer(ride.suggestedFare) }
                    )
                }
                EmberOutlinedButton(
                    text = "+5",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 5.0) }
                )
                EmberOutlinedButton(
                    text = "+10",
                    enabled = !isBusy,
                    onClick = { onSendOffer(ride.riderOfferFare + 10.0) }
                )
                EmberOutlinedButton(
                    text = if (isAr) "عرض آخر" else "Custom",
                    enabled = !isBusy,
                    onClick = { customExpanded = !customExpanded },
                    accentColor = MaterialTheme.colorScheme.onSurface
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
        RideStatus.IN_PROGRESS -> when {
            ride.roundTrip && !ride.isReturnLeg ->
                if (isAr) "وصلت الوجهة — ابدأ العودة" else "Reached Dropoff — Start Return"
            ride.isReturnLeg ->
                if (isAr) "إنهاء رحلة الذهاب والعودة" else "Complete Round Trip"
            else -> if (isAr) "إنهاء الرحلة" else "Complete Ride"
        }
        else -> "Done"
    }
    val navLat = if (ride.statusEnum == RideStatus.MATCHED || ride.isReturnLeg) ride.pickupLat else ride.dropoffLat
    val navLng = if (ride.statusEnum == RideStatus.MATCHED || ride.isReturnLeg) ride.pickupLng else ride.dropoffLng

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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = ride.statusEnum.label,
                        containerColor = if (ride.statusEnum == RideStatus.IN_PROGRESS) SignalGreenContainer else EmberOrangeContainer,
                        contentColor = if (ride.statusEnum == RideStatus.IN_PROGRESS) SignalGreen else EmberOrangeGlow
                    )
                    if (ride.roundTrip) {
                        StatusPill(
                            text = if (ride.isReturnLeg) {
                                if (isAr) "العودة" else "Return"
                            } else {
                                if (isAr) "ذهاب وعودة" else "Round Trip"
                            },
                            containerColor = EmberOrangeContainer,
                            contentColor = EmberOrangeGlow
                        )
                    }
                }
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
                pickupName = if (ride.isReturnLeg) ride.dropoffName else ride.pickupName,
                dropoffName = if (ride.isReturnLeg) ride.pickupName else ride.dropoffName,
                distanceKm = ride.distanceKm,
                etaMinutes = ride.etaMinutes.toInt()
            )

            PaymentMethodBadge(paymentMethod = ride.paymentMethodEnum, isAr = isAr)

            if (ride.roundTrip) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (ride.isReturnLeg) {
                            if (isAr) "رحلة العودة الآن إلى ${ride.pickupName}"
                            else "Return leg now to ${ride.pickupName}"
                        } else {
                            if (isAr) "بعد الوصول إلى ${ride.dropoffName} ستتحدد العودة تلقائياً"
                            else "After ${ride.dropoffName}, return leg routes back to pickup"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = EmberOrangeGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            EmberPrimaryButton(
                text = actionLabel,
                loading = isBusy,
                containerColor = if (ride.statusEnum == RideStatus.IN_PROGRESS && (!ride.roundTrip || ride.isReturnLeg)) SignalGreen else EmberOrange,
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
                        haptic = CargoHapticType.WARNING,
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
            val methodLabelAr = ride.paymentMethodEnum.labelAr
            val methodLabelEn = ride.paymentMethodEnum.labelEn
            Text(
                text = if (isAr) "المبلغ المطلوب ($methodLabelAr): ${"%.0f".format(ride.displayFare)} $currencyLabel"
                else "Fare ($methodLabelEn): ${"%.0f".format(ride.displayFare)} $currencyLabel",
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

@Composable
private fun CaptainEarningsDashboardCard(
    stats: CaptainEarningsStats,
    currencyLabel: String,
    isAr: Boolean
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CoalCard,
        border = BorderStroke(1.2.dp, AzureBlue.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("captain_earnings_dashboard")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            AzureBlueContainer.copy(alpha = 0.65f),
                            CoalCard,
                            EmberOrangeContainer.copy(alpha = 0.30f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AzureBlueContainer,
                        border = BorderStroke(1.dp, AzureBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Assessment,
                                contentDescription = null,
                                tint = AzureBlueGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isAr) "داش بورد الكابتن" else "Captain Earnings Dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = AzureBlueGlow,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isAr) "اليومية تتجدد تلقائياً ١٢ منتصف الليل" else "Daily shift resets at 12:00 AM",
                                style = MaterialTheme.typography.labelSmall,
                                color = AzureBlueGlow
                            )
                        }
                    }
                }
                StatusPill(
                    text = if (isAr) "اليوم" else "Today",
                    containerColor = AzureBlueContainer,
                    contentColor = AzureBlueGlow
                )
            }

            // Section 1: Today's Shift (Resets at Midnight)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoalElevated.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, AzureBlue.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "شغل النهاردة" else "Today's Earnings",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${"%.0f".format(stats.todayEarnings)} $currencyLabel",
                                style = MaterialTheme.typography.headlineSmall,
                                color = SignalGreen,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmberOrangeContainer,
                            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.45f))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${stats.todayTrips}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = EmberOrangeGlow,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isAr) "رحلة اليوم" else "Trips Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DashboardSplitTile(
                            icon = Icons.Rounded.Payments,
                            label = if (isAr) "كاش اليوم" else "Today Cash",
                            amountText = "${"%.0f".format(stats.todayCash)} $currencyLabel",
                            percentText = "${stats.todayCashPct}%",
                            accent = SignalGreen,
                            container = SignalGreenContainer,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardSplitTile(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = if (isAr) "محفظة / إنستاباي" else "Wallet / InstaPay",
                            amountText = "${"%.0f".format(stats.todayWallet)} $currencyLabel",
                            percentText = "${stats.todayWalletPct}%",
                            accent = AzureBlueGlow,
                            container = AzureBlueContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Section 2: Lifetime Totals (From First Day)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoalElevated.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "إجمالي الشغل من البداية" else "All-Time Summary",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = if (isAr) "${stats.totalTrips} رحلة إجمالاً" else "${stats.totalTrips} total trips",
                            containerColor = CoalCard,
                            contentColor = AzureBlueGlow
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "إجمالي الأرباح" else "Total Revenue",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "${"%.0f".format(stats.totalEarnings)} $currencyLabel",
                                style = MaterialTheme.typography.titleLarge,
                                color = EmberOrangeGlow,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = if (isAr) "كاش ${stats.totalCashPct}% · محفظة ${stats.totalWalletPct}%"
                            else "Cash ${stats.totalCashPct}% · Wallet ${stats.totalWalletPct}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Visual Cash vs Wallet Ratio Bar
                    if (stats.totalEarnings > 0.0) {
                        val cashFraction = (stats.totalCash / stats.totalEarnings).toFloat().coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(AzureBlueGlow)
                        ) {
                            if (cashFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(cashFraction)
                                        .background(SignalGreen)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DashboardSplitTile(
                            icon = Icons.Rounded.Payments,
                            label = if (isAr) "إجمالي الكاش" else "Total Cash",
                            amountText = "${"%.0f".format(stats.totalCash)} $currencyLabel",
                            percentText = "${stats.totalCashPct}%",
                            accent = SignalGreen,
                            container = SignalGreenContainer,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardSplitTile(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = if (isAr) "إجمالي المحفظة" else "Total Wallet",
                            amountText = "${"%.0f".format(stats.totalWallet)} $currencyLabel",
                            percentText = "${stats.totalWalletPct}%",
                            accent = AzureBlueGlow,
                            container = AzureBlueContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSplitTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    amountText: String,
    percentText: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = container
                ) {
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}
