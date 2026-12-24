package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.AdminNotification
import com.example.data.AppReleaseConfig
import com.example.data.AppReview
import com.example.data.PasswordResetRequest
import com.example.data.PricingConfig
import com.example.data.RecoveryCode
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.geo.GeoHash
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VehiclePhotoThumb
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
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

private enum class AdminSection {
    PRICING,
    CAPTAINS,
    RIDES,
    RECOVERY,
    ALERTS,
    RELEASES,
    REVIEWS
}

private enum class AccountFilter {
    PENDING,
    VERIFIED,
    BANNED,
    ALL
}

@Composable
fun AdminDashboardScreen(
    pricingConfig: PricingConfig,
    users: List<UserProfile>,
    rides: List<Ride>,
    reviews: List<AppReview> = emptyList(),
    recoveryCodes: List<RecoveryCode> = emptyList(),
    passwordResetRequests: List<PasswordResetRequest> = emptyList(),
    sentNotifications: List<AdminNotification> = emptyList(),
    releaseConfig: AppReleaseConfig = AppReleaseConfig(),
    fcmTokenSynced: Boolean = false,
    isBusy: Boolean,
    onSavePricing: (PricingConfig) -> Unit,
    onUpdateVerification: (userId: String, status: String) -> Unit,
    onBanUser: (userId: String, days: Int, reason: String) -> Unit = { _, _, _ -> },
    onDeleteUser: (userId: String) -> Unit = {},
    onGrantSubscription: (userId: String, currentUntilMillis: Long) -> Unit = { _, _ -> },
    onExtendSubscriptionDays: (userId: String, currentUntilMillis: Long, days: Int) -> Unit = { _, _, _ -> },
    onRevokeSubscription: (userId: String) -> Unit = {},
    onSendNotification: (targetUserId: String, targetName: String, title: String, body: String) -> Unit = { _, _, _, _ -> },
    onDeleteNotification: (notifId: String) -> Unit = {},
    onSaveReleaseConfig: (AppReleaseConfig) -> Unit = {},
    onGenerateRecoveryCode: (targetContact: String, targetUserId: String, ttlMinutes: Int, fulfillRequestId: String) -> Unit = { _, _, _, _ -> },
    onRevokeRecoveryCode: (code: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(AdminSection.CAPTAINS) }
    val strings = LocalAppStrings.current
    val isAr = LocalAppLanguage.current.isRtl
    val pendingResetCount = remember(passwordResetRequests) {
        passwordResetRequests.count { it.status == "PENDING" }
    }

    val captainsCount = remember(users) {
        users.count { it.roleEnum == UserRole.DRIVER || it.verificationStatus != "NONE" || it.docsUploadedCount > 0L }
    }
    val ridersCount = remember(users) {
        users.count { it.roleEnum == UserRole.RIDER && it.verificationStatus == "NONE" }
    }
    val pendingCount = remember(users) { users.count { it.verificationStatus == "PENDING_REVIEW" } }
    val completedCount = remember(rides) { rides.count { it.statusEnum == RideStatus.COMPLETED } }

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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
                        text = if (isAr) "أدمن كار جو" else strings.adminConsole,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAr) "إدارة الكباتن · الأسعار · الإشعارات · التقييمات" else strings.adminSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmberOrangeGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            StatusPill(
                text = strings.ownerBadge,
                containerColor = SignalGreenContainer,
                contentColor = SignalGreen
            )
        }

        // KPI Summary Row: Captains, Riders, Pending Review, Completed Trips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminKpiCard(if (isAr) "كباتن" else "Captains", "$captainsCount", EmberOrangeGlow, Modifier.weight(1f))
            AdminKpiCard(if (isAr) "ركاب" else "Riders", "$ridersCount", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            AdminKpiCard(if (isAr) "انتظار" else strings.kpiPending, "$pendingCount", if (pendingCount > 0) SignalAmber else TextSecondary, Modifier.weight(1f))
            AdminKpiCard(if (isAr) "مكتملة" else strings.kpiDone, "$completedCount", SignalGreen, Modifier.weight(1f))
        }

        // Scrollable Section Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AdminSection.entries.forEach { section ->
                val selected = activeSection == section
                val bg by animateColorAsState(if (selected) EmberOrange else CoalCard, label = "admBg")
                val fg by animateColorAsState(if (selected) MaterialTheme.colorScheme.onPrimary else TextSecondary, label = "admFg")
                val sectionLabel = when (section) {
                    AdminSection.PRICING -> strings.adminTabPricing
                    AdminSection.CAPTAINS -> if (isAr) "الحسابات" else "Accounts"
                    AdminSection.RIDES -> strings.adminTabRides
                    AdminSection.RECOVERY -> {
                        val base = if (isAr) "الاستعادة" else "Recovery"
                        if (pendingResetCount > 0) "$base ($pendingResetCount)" else base
                    }
                    AdminSection.ALERTS -> if (isAr) "الإشعارات" else "Alerts"
                    AdminSection.RELEASES -> if (isAr) "التحديثات" else "Updates"
                    AdminSection.REVIEWS -> if (isAr) "تقييمات العملاء" else "Reviews"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    border = BorderStroke(1.dp, if (selected) EmberOrange else CoalBorder),
                    onClick = { activeSection = section },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_tab_${section.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sectionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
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
            AdminSection.CAPTAINS -> AccountModerationSection(
                users = users,
                currencyLabel = pricingConfig.currencyLabel,
                isBusy = isBusy,
                onUpdateVerification = onUpdateVerification,
                onBanUser = onBanUser,
                onDeleteUser = onDeleteUser,
                onGrantSubscription = onGrantSubscription,
                onExtendSubscriptionDays = onExtendSubscriptionDays,
                onRevokeSubscription = onRevokeSubscription,
                modifier = Modifier.weight(1f)
            )
            AdminSection.RIDES -> AdminRidesSection(
                rides = rides,
                currencyLabel = pricingConfig.currencyLabel,
                modifier = Modifier.weight(1f)
            )
            AdminSection.RECOVERY -> AdminRecoveryCodesSection(
                users = users,
                codes = recoveryCodes,
                resetRequests = passwordResetRequests,
                isBusy = isBusy,
                onGenerateCode = onGenerateRecoveryCode,
                onRevokeCode = onRevokeRecoveryCode,
                modifier = Modifier.weight(1f)
            )
            AdminSection.ALERTS -> AdminAlertsSection(
                users = users,
                sentNotifications = sentNotifications,
                isBusy = isBusy,
                onSendNotification = onSendNotification,
                onDeleteNotification = onDeleteNotification,
                modifier = Modifier.weight(1f)
            )
            AdminSection.RELEASES -> AdminReleasesSection(
                config = releaseConfig,
                fcmTokenSynced = fcmTokenSynced,
                isBusy = isBusy,
                onSaveReleaseConfig = onSaveReleaseConfig,
                modifier = Modifier.weight(1f)
            )
            AdminSection.REVIEWS -> AdminReviewsSection(
                reviews = reviews,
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
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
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
                color = TextSecondary,
                maxLines = 1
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
    val strings = LocalAppStrings.current
    val isAr = LocalAppLanguage.current.isRtl

    var baseFare by remember(config.baseFare) { mutableStateOf(config.baseFare.toString()) }
    var perKm by remember(config.perKmRate) { mutableStateOf(config.perKmRate.toString()) }
    var perMin by remember(config.perMinRate) { mutableStateOf(config.perMinRate.toString()) }
    var minFare by remember(config.minFare) { mutableStateOf(config.minFare.toString()) }
    var maxFare by remember(config.maxFare) { mutableStateOf(config.maxFare.toString()) }
    var motoBaseFare by remember(config.motoBaseFare) { mutableStateOf(config.motoBaseFare.toString()) }
    var motoPerKm by remember(config.motoPerKmRate) { mutableStateOf(config.motoPerKmRate.toString()) }
    var motoPerMin by remember(config.motoPerMinRate) { mutableStateOf(config.motoPerMinRate.toString()) }
    var motoMinFare by remember(config.motoMinFare) { mutableStateOf(config.motoMinFare.toString()) }
    var motoMaxFare by remember(config.motoMaxFare) { mutableStateOf(config.motoMaxFare.toString()) }
    var subFee by remember(config.monthlySubscriptionFee) { mutableStateOf(config.monthlySubscriptionFee.toString()) }
    var enforceSub by remember(config.enforceSubscription) { mutableStateOf(config.enforceSubscription) }
    var currency by remember(config.currencyLabel) { mutableStateOf(config.currencyLabel) }
    var surge by remember(config.surgeMultiplier) { mutableFloatStateOf(config.surgeMultiplier.toFloat()) }

    val parsedMinFare = minFare.toDoubleOrNull()?.coerceIn(1.0, 500.0) ?: config.minFare
    val parsedMaxFare = (maxFare.toDoubleOrNull()?.coerceIn(1.0, 10000.0) ?: config.maxFare).coerceAtLeast(parsedMinFare)
    val parsedMotoMin = motoMinFare.toDoubleOrNull()?.coerceIn(1.0, 500.0) ?: config.motoMinFare
    val parsedMotoMax = (motoMaxFare.toDoubleOrNull()?.coerceIn(1.0, 10000.0) ?: config.motoMaxFare).coerceAtLeast(parsedMotoMin)

    val draftConfig = PricingConfig(
        baseFare = baseFare.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: config.baseFare,
        perKmRate = perKm.toDoubleOrNull()?.coerceIn(0.1, 100.0) ?: config.perKmRate,
        perMinRate = perMin.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: config.perMinRate,
        minFare = parsedMinFare,
        maxFare = parsedMaxFare,
        surgeMultiplier = (round(surge * 10.0) / 10.0).coerceIn(0.5, 5.0),
        currencyLabel = currency.trim().take(8).ifBlank { "EGP" },
        motoBaseFare = motoBaseFare.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: config.motoBaseFare,
        motoPerKmRate = motoPerKm.toDoubleOrNull()?.coerceIn(0.1, 100.0) ?: config.motoPerKmRate,
        motoPerMinRate = motoPerMin.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: config.motoPerMinRate,
        motoMinFare = parsedMotoMin,
        motoMaxFare = parsedMotoMax,
        monthlySubscriptionFee = subFee.toDoubleOrNull()?.coerceIn(0.0, 10000.0) ?: config.monthlySubscriptionFee,
        enforceSubscription = enforceSub
    )
    val carPreview = GeoHash.calculateSuggestedFare(5.0, 14, draftConfig, VehicleType.CAR)
    val motoPreview = GeoHash.calculateSuggestedFare(5.0, 14, draftConfig, VehicleType.MOTORCYCLE)

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = CoalBorder
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Captain Monthly Subscription Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAr) "الاشتراك الشهري للكابتن" else "Captain Monthly Subscription",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedTextField(
                    value = subFee,
                    onValueChange = { subFee = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                    label = { Text(if (isAr) "قيمة الاشتراك الشهري (${draftConfig.currencyLabel})" else "Monthly Fee (${draftConfig.currencyLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_subscription_fee_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "إلزام الكباتن بالاشتراك" else "Enforce subscription to work",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isAr) "عند التفعيل، الكابتن اللي اشتراكه منتهي مش هيستقبل طلبات"
                            else "When ON, expired captains cannot go online or accept rides",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = enforceSub,
                        onCheckedChange = { enforceSub = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onSurface,
                            checkedTrackColor = SignalGreen,
                            uncheckedTrackColor = CoalElevated
                        ),
                        modifier = Modifier.testTag("admin_enforce_subscription_switch")
                    )
                }
            }
        }

        // Car & Motorcycle Pricing Card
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
                    Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.liveFareFormula, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }

                // Quick currency toggle
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("EGP", "SAR", "$").forEach { sym ->
                        val active = currency.equals(sym, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) EmberOrangeContainer else CoalElevated,
                            border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                            onClick = { currency = sym },
                            modifier = Modifier.heightIn(min = 48.dp).weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(sym, style = MaterialTheme.typography.labelLarge, color = if (active) EmberOrangeGlow else TextSecondary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Car Rates
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(18.dp))
                    Text(if (isAr) "أسعار العربية" else "Car Rates", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minFare,
                        onValueChange = { minFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(if (isAr) "أدنى سعر" else strings.minFare) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_min_fare_input")
                    )
                    OutlinedTextField(
                        value = maxFare,
                        onValueChange = { maxFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(if (isAr) "أقصى سعر" else "Max Fare") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_max_fare_input")
                    )
                }
                OutlinedTextField(
                    value = baseFare,
                    onValueChange = { baseFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                    label = { Text(strings.baseFare) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_base_fare_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = perKm,
                        onValueChange = { perKm = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.perKm) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_per_km_input")
                    )
                    OutlinedTextField(
                        value = perMin,
                        onValueChange = { perMin = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.perMin) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_per_min_input")
                    )
                }

                HorizontalDivider(color = CoalBorder)

                // Motorcycle Rates
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.TwoWheeler, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(18.dp))
                    Text(if (isAr) "أسعار الموتوسيكل" else "Motorcycle Rates", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = motoMinFare,
                        onValueChange = { motoMinFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(if (isAr) "أدنى سعر" else strings.minFare) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_moto_min_fare_input")
                    )
                    OutlinedTextField(
                        value = motoMaxFare,
                        onValueChange = { motoMaxFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(if (isAr) "أقصى سعر" else "Max Fare") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_moto_max_fare_input")
                    )
                }
                OutlinedTextField(
                    value = motoBaseFare,
                    onValueChange = { motoBaseFare = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                    label = { Text(strings.baseFare) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_moto_base_fare_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = motoPerKm,
                        onValueChange = { motoPerKm = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.perKm) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_moto_per_km_input")
                    )
                    OutlinedTextField(
                        value = motoPerMin,
                        onValueChange = { motoPerMin = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text(strings.perMin) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f).testTag("admin_moto_per_min_input")
                    )
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.surgeMultiplier, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CoalSurface)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(if (isAr) "معاينة 5 كم · 14 د" else "Preview · 5 km / 14 min", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            text = "${if (isAr) "عربية" else "Car"}: ${"%.0f".format(carPreview)} ${draftConfig.currencyLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmberOrangeGlow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${if (isAr) "موتوسيكل" else "Moto"}: ${"%.0f".format(motoPreview)} ${draftConfig.currencyLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SignalGreen,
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
private fun AccountModerationSection(
    users: List<UserProfile>,
    currencyLabel: String,
    isBusy: Boolean,
    onUpdateVerification: (userId: String, status: String) -> Unit,
    onBanUser: (userId: String, days: Int, reason: String) -> Unit,
    onDeleteUser: (userId: String) -> Unit,
    onGrantSubscription: (userId: String, currentUntilMillis: Long) -> Unit,
    onExtendSubscriptionDays: (userId: String, currentUntilMillis: Long, days: Int) -> Unit,
    onRevokeSubscription: (userId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isAr = LocalAppLanguage.current.isRtl
    var filter by remember { mutableStateOf(AccountFilter.PENDING) }
    var userToDelete by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = remember(users, filter) {
        when (filter) {
            AccountFilter.PENDING -> users.filter { it.verificationStatus == "PENDING_REVIEW" }
            AccountFilter.VERIFIED -> users.filter { it.verificationStatus == "VERIFIED" }
            AccountFilter.BANNED -> users.filter { it.isCurrentlyBanned || it.accountDisabled }
            AccountFilter.ALL -> users
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AccountFilter.entries.forEach { chip ->
                val active = filter == chip
                val label = when (chip) {
                    AccountFilter.PENDING -> if (isAr) "انتظار" else "Pending"
                    AccountFilter.VERIFIED -> if (isAr) "موثّق" else "Verified"
                    AccountFilter.BANNED -> if (isAr) "محظور" else "Banned"
                    AccountFilter.ALL -> if (isAr) "الكل" else "All"
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) EmberOrangeContainer else CoalCard,
                    border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                    onClick = { filter = chip },
                    modifier = Modifier.heightIn(min = 48.dp).weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) EmberOrangeGlow else TextSecondary, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(strings.emptyFilter, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
                    val targetId = user.userId.ifBlank { user.id }
                    val statusMeta = when {
                        user.isCurrentlyBanned || user.accountDisabled -> Triple(if (isAr) "محظور" else "Banned", SignalRedContainer, SignalRed)
                        user.verificationStatus == "VERIFIED" -> Triple(strings.statusVerified, SignalGreenContainer, SignalGreen)
                        user.verificationStatus == "PENDING_REVIEW" -> Triple(strings.statusPending, SignalAmberContainer, SignalAmber)
                        user.verificationStatus == "REJECTED" -> Triple(strings.statusRejected, SignalRedContainer, SignalRed)
                        else -> Triple(if (isAr) "راكب" else "Rider", CoalElevated, TextSecondary)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoalCard,
                        border = BorderStroke(1.dp, if (user.isCurrentlyBanned) SignalRed.copy(alpha = 0.55f) else CoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val vt = if (isAr) user.vehicleTypeEnum.labelAr else user.vehicleTypeEnum.labelEn
                                    Text(
                                        text = "${user.preferredRole} · $vt · ${user.docsUploadedCount}/5 · ★${"%.1f".format(user.ratingAvg)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusPill(statusMeta.first, statusMeta.second, statusMeta.third)
                            }
                            if (user.mobileNumber.isNotBlank() || user.vehicleMakeModel.isNotBlank() || user.walletNumber.isNotBlank() || user.vehiclePhotoData.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (user.vehiclePhotoData.isNotBlank()) {
                                        VehiclePhotoThumb(
                                            vehiclePhotoData = user.vehiclePhotoData,
                                            vehicleType = user.vehicleTypeEnum,
                                            width = 62.dp,
                                            height = 42.dp
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (user.vehicleTypeEnum == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                                contentDescription = null,
                                                tint = EmberOrangeGlow,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = listOf(user.mobileNumber, user.vehicleSummary, user.vehiclePlate).filter { it.isNotBlank() }.joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (user.walletNumber.isNotBlank()) {
                                            Text(
                                                text = if (isAr) "محفظة/إنستاباي: ${user.walletNumber}" else "Wallet: ${user.walletNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmberOrangeGlow,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (user.cancellationCount > 0L) {
                                            Text(
                                                text = if (isAr) "إلغاءات مسجلة: ${user.cancellationCount}" else "Cancellations: ${user.cancellationCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SignalRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Captain Verification Row
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EmberPrimaryButton(
                                    text = strings.approve,
                                    enabled = !isBusy,
                                    containerColor = SignalGreen,
                                    contentColor = Color(0xFF062511),
                                    testTag = "admin_approve_$targetId",
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateVerification(targetId, "VERIFIED") }
                                )
                                EmberOutlinedButton(
                                    text = strings.reject,
                                    enabled = !isBusy,
                                    accentColor = SignalRed,
                                    testTag = "admin_reject_$targetId",
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateVerification(targetId, "REJECTED") }
                                )
                            }

                            // Subscription Control Row (+7d / +30d / End)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val subDays = if (user.hasActiveSubscription) {
                                    ((user.subscriptionActiveUntilMillis - System.currentTimeMillis()) / (24L * 3600L * 1000L)).coerceAtLeast(1L)
                                } else 0L
                                Text(
                                    text = if (subDays > 0) (if (isAr) "اشتراك: $subDays يوم" else "Sub: ${subDays}d")
                                    else (if (isAr) "بدون اشتراك" else "No sub"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (subDays > 0) SignalGreen else TextSecondary
                                )
                                EmberOutlinedButton(
                                    text = if (isAr) "+7 يوم" else "+7d",
                                    enabled = !isBusy,
                                    accentColor = SignalGreen,
                                    testTag = "admin_sub_add7_$targetId",
                                    onClick = { onExtendSubscriptionDays(targetId, user.subscriptionActiveUntilMillis, 7) }
                                )
                                EmberOutlinedButton(
                                    text = if (isAr) "+30 يوم" else "+30d",
                                    enabled = !isBusy,
                                    accentColor = SignalGreen,
                                    testTag = "admin_sub_add_$targetId",
                                    onClick = { onGrantSubscription(targetId, user.subscriptionActiveUntilMillis) }
                                )
                                if (subDays > 0) {
                                    EmberOutlinedButton(
                                        text = if (isAr) "إنهاء" else "End",
                                        enabled = !isBusy,
                                        accentColor = SignalAmber,
                                        testTag = "admin_sub_end_$targetId",
                                        onClick = { onRevokeSubscription(targetId) }
                                    )
                                }
                            }

                            // Ban (1 Day / 1 Week / 1 Month / Unban) + Delete Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (user.isCurrentlyBanned) {
                                    EmberOutlinedButton(
                                        text = if (isAr) "فك الحظر" else "Unban",
                                        enabled = !isBusy,
                                        accentColor = SignalGreen,
                                        testTag = "admin_unban_$targetId",
                                        onClick = { onBanUser(targetId, 0, "") }
                                    )
                                } else {
                                    EmberOutlinedButton(
                                        text = if (isAr) "حظر يوم" else "Ban 1d",
                                        enabled = !isBusy,
                                        accentColor = SignalAmber,
                                        testTag = "admin_ban_1d_$targetId",
                                        onClick = { onBanUser(targetId, 1, "Admin 1-day suspension") }
                                    )
                                    EmberOutlinedButton(
                                        text = if (isAr) "حظر أسبوع" else "Ban 7d",
                                        enabled = !isBusy,
                                        accentColor = SignalAmber,
                                        testTag = "admin_ban_7d_$targetId",
                                        onClick = { onBanUser(targetId, 7, "Admin 7-day suspension") }
                                    )
                                    EmberOutlinedButton(
                                        text = if (isAr) "حظر شهر" else "Ban 30d",
                                        enabled = !isBusy,
                                        accentColor = SignalRed,
                                        testTag = "admin_ban_30d_$targetId",
                                        onClick = { onBanUser(targetId, 30, "Admin 30-day suspension") }
                                    )
                                }
                                EmberOutlinedButton(
                                    text = if (isAr) "حذف" else "Delete",
                                    enabled = !isBusy,
                                    accentColor = SignalRed,
                                    testTag = "admin_delete_$targetId",
                                    onClick = { userToDelete = user }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = userToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            containerColor = CoalSurface,
            title = {
                Text(if (isAr) "حذف الحساب؟" else "Delete account?", color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Text(
                    if (isAr) "هيتم حذف بيانات حساب (${pendingDelete.displayName}) وتعطيله داخل التطبيق. متأكد؟"
                    else "This disables and removes (${pendingDelete.displayName})'s profile from Cargo. Continue?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteUser(pendingDelete.userId.ifBlank { pendingDelete.id })
                        userToDelete = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isAr) "تأكيد الحذف" else "Delete", color = SignalRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

@Composable
private fun AdminAlertsSection(
    users: List<UserProfile>,
    sentNotifications: List<AdminNotification>,
    isBusy: Boolean,
    onSendNotification: (targetUserId: String, targetName: String, title: String, body: String) -> Unit,
    onDeleteNotification: (notifId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    var selectedTargetId by remember { mutableStateOf("ALL") }
    var selectedTargetName by remember { mutableStateOf(if (isAr) "الكل" else "Everyone") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = CoalBorder
    )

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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isAr) "إرسال إشعار للكل أو لمستخدم محدد" else "Send Notification (Broadcast or Direct)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Target Chips: ALL + individual users
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = selectedTargetId == "ALL"
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (allSelected) SignalGreenContainer else CoalElevated,
                        border = BorderStroke(1.dp, if (allSelected) SignalGreen else CoalBorder),
                        onClick = {
                            selectedTargetId = "ALL"
                            selectedTargetName = if (isAr) "الكل" else "Everyone"
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_alert_target_all")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(if (isAr) "الكل (جميع المستخدمين)" else "All Users", style = MaterialTheme.typography.labelLarge, color = if (allSelected) SignalGreen else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    users.forEach { u ->
                        val uid = u.userId.ifBlank { u.id }
                        val sel = selectedTargetId == uid
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (sel) EmberOrangeContainer else CoalElevated,
                            border = BorderStroke(1.dp, if (sel) EmberOrange else CoalBorder),
                            onClick = {
                                selectedTargetId = uid
                                selectedTargetName = u.displayName
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(u.displayName, style = MaterialTheme.typography.labelMedium, color = if (sel) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text(if (isAr) "عنوان الإشعار" else "Notification Title") },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_alert_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(300) },
                    label = { Text(if (isAr) "نص الرسالة" else "Message Body") },
                    minLines = 3,
                    maxLines = 5,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_alert_body_input")
                )

                Text(
                    text = if (isAr) {
                        "الإشعار الموجه لشخص محدد بيتحذف تلقائياً أول ما يشوفه. الإشعار العام بيوصل لكل مستخدم مرة واحدة بس وتقدر تحذفه هنا في أي وقت."
                    } else {
                        "Direct messages auto-delete once the recipient sees them. Broadcasts show once per user and can be deleted here anytime."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                EmberPrimaryButton(
                    text = if (isAr) "إرسال الإشعار إلى ($selectedTargetName)" else "Send to ($selectedTargetName)",
                    loading = isBusy,
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    testTag = "admin_send_alert_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onSendNotification(selectedTargetId, selectedTargetName, title, body)
                        title = ""
                        body = ""
                    }
                )
            }
        }

        if (sentNotifications.isNotEmpty()) {
            Text(
                text = if (isAr) "الإشعارات النشطة في قاعدة البيانات (${sentNotifications.size})"
                else "Active Notifications in Database (${sentNotifications.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            sentNotifications.forEach { notif ->
                val isBroadcast = notif.targetUserId == "ALL"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CoalCard,
                    border = BorderStroke(1.dp, CoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                text = if (isBroadcast) {
                                    if (isAr) "إشعار عام للكل" else "Broadcast · All"
                                } else {
                                    if (isAr) "موجه لـ ${notif.targetName.ifBlank { "مستخدم" }} (في انتظار القراءة)"
                                    else "Direct → ${notif.targetName.ifBlank { "User" }} (unread)"
                                },
                                containerColor = if (isBroadcast) SignalGreenContainer else EmberOrangeContainer,
                                contentColor = if (isBroadcast) SignalGreen else EmberOrangeGlow
                            )
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = notif.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { onDeleteNotification(notif.id) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("admin_delete_notif_${notif.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isAr) "حذف الإشعار" else "Delete notification",
                                tint = SignalRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AdminReviewsSection(
    reviews: List<AppReview>,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (reviews.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.RateReview, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isAr) "لسه مفيش تقييمات عملاء — هتظهر بعد كل 5 رحلات"
                        else "No customer reviews yet — prompted after every 5 trips.",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                items(reviews, key = { it.id.ifBlank { "${it.userId}_${it.createdAt}" } }) { review ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoalCard,
                        border = BorderStroke(1.dp, CoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(review.userName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                    StatusPill(
                                        text = if (review.userRole == UserRole.DRIVER.name) (if (isAr) "كابتن" else "Captain") else (if (isAr) "راكب" else "Rider"),
                                        containerColor = CoalElevated,
                                        contentColor = EmberOrangeGlow
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(review.stars.toInt().coerceIn(1, 5)) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            if (review.comment.isNotBlank()) {
                                Text(review.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f))
                            }
                            if (review.ratedOnPlay) {
                                StatusPill(
                                    text = if (isAr) "قيّم على جوجل بلاي" else "Rated on Google Play",
                                    containerColor = SignalGreenContainer,
                                    contentColor = SignalGreen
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
    val strings = LocalAppStrings.current
    val isAr = LocalAppLanguage.current.isRtl
    var rideFilter by remember { mutableStateOf("ALL") } // ALL, CANCELLED, COMPLETED
    val filteredRides = remember(rides, rideFilter) {
        when (rideFilter) {
            "CANCELLED" -> rides.filter { it.statusEnum == RideStatus.CANCELLED }
            "COMPLETED" -> rides.filter { it.statusEnum == RideStatus.COMPLETED }
            else -> rides
        }
    }
    val totalVolume = rides.filter { it.statusEnum == RideStatus.COMPLETED }.sumOf { it.displayFare }
    val cancelledCount = rides.count { it.statusEnum == RideStatus.CANCELLED }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.completedVolume, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("$currencyLabel ${"%.0f".format(totalVolume)}", style = MaterialTheme.typography.titleLarge, color = SignalGreen, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "ALL" to (if (isAr) "الكل (${rides.size})" else "All (${rides.size})"),
                "CANCELLED" to (if (isAr) "ملغاة ($cancelledCount)" else "Cancelled ($cancelledCount)"),
                "COMPLETED" to (if (isAr) "مكتملة" else "Done")
            ).forEach { (key, label) ->
                val active = rideFilter == key
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) EmberOrangeContainer else CoalCard,
                    border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                    onClick = { rideFilter = key },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) EmberOrangeGlow else TextSecondary, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
        if (filteredRides.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.noRidesYet, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(filteredRides, key = { it.id }) { ride ->
                    val statusColors = when (ride.statusEnum) {
                        RideStatus.COMPLETED -> SignalGreenContainer to SignalGreen
                        RideStatus.CANCELLED -> SignalRedContainer to SignalRed
                        else -> EmberOrangeContainer to EmberOrangeGlow
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoalCard,
                        border = BorderStroke(1.dp, if (ride.statusEnum == RideStatus.CANCELLED) SignalRed.copy(alpha = 0.45f) else CoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(ride.statusEnum.label, statusColors.first, statusColors.second)
                                    PaymentMethodBadge(paymentMethod = ride.paymentMethodEnum, isAr = isAr)
                                }
                                Text("$currencyLabel ${"%.0f".format(ride.displayFare)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            }
                            Text("${ride.pickupName} → ${ride.dropoffName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Rider: ${ride.riderName}" + if (ride.driverName.isNotBlank()) " · Captain: ${ride.driverName}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ride.statusEnum == RideStatus.CANCELLED && (ride.cancelReason.isNotBlank() || ride.cancelledByName.isNotBlank())) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SignalRedContainer,
                                    border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val whoRole = if (ride.cancelledByRole == "DRIVER") {
                                            if (isAr) "كابتن" else "Captain"
                                        } else {
                                            if (isAr) "راكب" else "Rider"
                                        }
                                        Text(
                                            text = if (isAr) "تم الإلغاء بواسطة: ${ride.cancelledByName.ifBlank { "غير معروف" }} ($whoRole)"
                                            else "Cancelled by: ${ride.cancelledByName.ifBlank { "Unknown" }} ($whoRole)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SignalRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (ride.cancelReason.isNotBlank()) {
                                            Text(
                                                text = if (isAr) "السبب: ${ride.cancelReason}" else "Reason: ${ride.cancelReason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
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
    }
}

@Composable
private fun AdminRecoveryCodesSection(
    users: List<UserProfile>,
    codes: List<RecoveryCode>,
    resetRequests: List<PasswordResetRequest>,
    isBusy: Boolean,
    onGenerateCode: (targetContact: String, targetUserId: String, ttlMinutes: Int, fulfillRequestId: String) -> Unit,
    onRevokeCode: (code: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    val clipboard = LocalClipboardManager.current
    var targetContact by remember { mutableStateOf("") }
    var targetUserId by remember { mutableStateOf("") }
    var selectedRequestId by remember { mutableStateOf("") }
    var ttlMinutes by remember { mutableStateOf(30) }
    var copiedCode by remember { mutableStateOf<String?>(null) }

    val pendingRequests = remember(resetRequests) { resetRequests.filter { it.status == "PENDING" } }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = CoalBorder
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pendingRequests.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SignalAmberContainer,
                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "طلبات كود تعيين معلقة (${pendingRequests.size})" else "Pending Reset Requests (${pendingRequests.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = SignalAmber,
                        fontWeight = FontWeight.Bold
                    )
                    pendingRequests.forEach { req ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoalCard,
                            border = BorderStroke(1.dp, if (selectedRequestId == req.id) EmberOrange else CoalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = req.userName.ifBlank { "Cargo User" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = req.contact,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                EmberOutlinedButton(
                                    text = if (isAr) "تجهيز كود" else "Fill Code",
                                    accentColor = EmberOrangeGlow,
                                    testTag = "admin_fill_reset_req_${req.id}",
                                    onClick = {
                                        targetContact = req.contact
                                        targetUserId = req.userId
                                        selectedRequestId = req.id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isAr) "أكواد استعادة 15 حرف ورقم" else "15-Char Recovery Codes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (isAr) "بعد ما المستخدم يكلمك على 01031730512 وتتأكد من هويته، اعمله كود مؤقت يستخدم مرة واحدة."
                    else "After verifying identity via 01031730512, issue a short-lived single-use 15-character code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Quick user selector chips
                if (users.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        users.forEach { u ->
                            val uid = u.userId.ifBlank { u.id }
                            val selected = targetUserId == uid
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) EmberOrangeContainer else CoalElevated,
                                border = BorderStroke(1.dp, if (selected) EmberOrange else CoalBorder),
                                onClick = {
                                    targetUserId = uid
                                    targetContact = u.mobileNumber.ifBlank { u.displayName }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        text = u.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = targetContact,
                    onValueChange = {
                        targetContact = it.take(100)
                        if (targetUserId.isNotBlank()) targetUserId = ""
                    },
                    label = { Text(if (isAr) "رقم الموبايل أو الإيميل" else "Phone number or email") },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_recovery_contact_input")
                )

                // TTL Picker: 15m / 30m / 60m
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 60).forEach { mins ->
                        val active = ttlMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) SignalGreenContainer else CoalElevated,
                            border = BorderStroke(1.dp, if (active) SignalGreen else CoalBorder),
                            onClick = { ttlMinutes = mins },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isAr) "$mins دقيقة" else "${mins}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) SignalGreen else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                EmberPrimaryButton(
                    text = if (isAr) "إنشاء كود 15 حرف ورقم" else "Generate 15-Char Code",
                    loading = isBusy,
                    enabled = targetContact.trim().length >= 3,
                    testTag = "admin_generate_recovery_code_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onGenerateCode(targetContact.trim(), targetUserId, ttlMinutes, selectedRequestId)
                        targetContact = ""
                        targetUserId = ""
                        selectedRequestId = ""
                    }
                )
            }
        }

        // Issued codes list
        if (codes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isAr) "مفيش أكواد استعادة منشأة لسه." else "No recovery codes generated yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            codes.forEach { rc ->
                val remainingMins = ((rc.expiresAtMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0L)
                val statusMeta = when {
                    rc.used -> Triple(if (isAr) "مستخدم" else "Used", CoalElevated, TextSecondary)
                    rc.isExpired -> Triple(if (isAr) "منتهي" else "Expired", SignalRedContainer, SignalRed)
                    else -> Triple(if (isAr) "نشط · ${remainingMins}د" else "Active · ${remainingMins}m", SignalGreenContainer, SignalGreen)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CoalCard,
                    border = BorderStroke(1.dp, if (rc.isActive) SignalGreen.copy(alpha = 0.5f) else CoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rc.targetContact,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(statusMeta.first, statusMeta.second, statusMeta.third)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CoalElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rc.code,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                color = EmberOrangeGlow,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmberOutlinedButton(
                                text = if (copiedCode == rc.code) {
                                    if (isAr) "تم النسخ ✓" else "Copied ✓"
                                } else {
                                    if (isAr) "نسخ الكود" else "Copy Code"
                                },
                                accentColor = SignalGreen,
                                testTag = "admin_copy_code_${rc.code}",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    clipboard.setText(AnnotatedString(rc.code))
                                    copiedCode = rc.code
                                }
                            )
                            EmberOutlinedButton(
                                text = if (isAr) "إلغاء وحذف" else "Revoke",
                                enabled = !isBusy,
                                accentColor = SignalRed,
                                testTag = "admin_revoke_code_${rc.code}",
                                onClick = { onRevokeCode(rc.code) }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

