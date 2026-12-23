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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.VehicleType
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
            color = MaterialTheme.colorScheme.onSurface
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
                        color = MaterialTheme.colorScheme.onSurface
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
                                    text = "${"%.0f".format(ride.displayFare)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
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
    onSaveVehicle: (displayName: String, mobileNumber: String, makeModel: String, color: String, plate: String, vehicleType: VehicleType) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    activeRole: UserRole = profile.roleEnum,
    isAdmin: Boolean = false,
    onOpenAdmin: () -> Unit = {},
    onSwitchRole: (UserRole) -> Unit = {},
    onCreateRiderAccount: () -> Unit = {},
    onSubmitCaptainUpgrade: (VehicleType, String, String, String) -> Unit = { _, _, _, _ -> },
    onToggleLanguage: () -> Unit = {},
    hasNotificationPermission: Boolean = true,
    onRequestNotifications: () -> Unit = {},
    currencyLabel: String = "EGP",
    monthlySubscriptionFee: Double = 100.0
) {
    val appLanguage = LocalAppLanguage.current
    val isAr = appLanguage.isRtl
    val strings = LocalAppStrings.current

    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var mobileInput by remember(profile.mobileNumber) { mutableStateOf(profile.mobileNumber) }
    var selectedVehicleType by remember(profile.vehicleType) { mutableStateOf(profile.vehicleTypeEnum) }
    var makeInput by remember(profile.vehicleMakeModel, profile.captainAccountEnabled) {
        mutableStateOf(if (profile.captainAccountEnabled) profile.vehicleMakeModel else "")
    }
    var colorInput by remember(profile.vehicleColor, profile.captainAccountEnabled) {
        mutableStateOf(if (profile.captainAccountEnabled) profile.vehicleColor else "")
    }
    var plateInput by remember(profile.vehiclePlate, profile.captainAccountEnabled) {
        mutableStateOf(if (profile.captainAccountEnabled) profile.vehiclePlate else "")
    }
    var showCaptainUpgradeForm by remember(profile.captainAccountEnabled) { mutableStateOf(false) }
    var upgradeError by remember { mutableStateOf<String?>(null) }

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
            color = MaterialTheme.colorScheme.onSurface
        )

        // User Identity Card (same photo & info shared across Rider & Captain accounts)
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
                        contentDescription = "User avatar",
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RatingInline(profile.ratingAvg)
                        StatusPill(
                            text = if (activeRole == UserRole.RIDER) {
                                if (isAr) "نشط: راكب" else "Active: Rider"
                            } else {
                                if (isAr) "نشط: كابتن" else "Active: Captain"
                            },
                            containerColor = EmberOrangeContainer,
                            contentColor = EmberOrangeGlow
                        )
                    }
                }
            }
        }

        // Admin Quick-Access Card (visible only to signed-in Admin)
        if (isAdmin) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EmberOrangeContainer,
                border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = strings.tabAdmin,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isAr) "لوحة تحكم الأدمن (كار جو)" else "Cargo Admin Console",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isAr) "إدارة الكباتن، تفعيل الاشتراكات، تعديل الأسعار، الحظر، وأكواد الاستعادة."
                        else "Approve captains, manage subscriptions, adjust live pricing, bans & recovery codes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EmberPrimaryButton(
                        text = if (isAr) "فتح لوحة تحكم الأدمن" else "Open Admin Dashboard",
                        onClick = onOpenAdmin,
                        testTag = "account_open_admin_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Linked Dual Accounts & Role Switcher Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("linked_dual_accounts_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = if (isAr) "حساباتك" else "Linked Accounts",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isAr) "حساباتك في كار جو" else "Your Cargo Accounts",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = if (isAr) "نفس الصورة والبيانات الشخصية — تقدر تملك حساب راكب وحساب كابتن مع بعض وتبدّل بينهم من هنا."
                    else "Same photo and personal details — hold both a Rider and a Captain account and switch here anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when {
                    // Both accounts enabled and Captain approved by Admin -> Free switching inside Account
                    profile.canSwitchDualAccounts -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val riderSelected = activeRole == UserRole.RIDER
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (riderSelected) EmberOrangeContainer else CoalVoid,
                                border = BorderStroke(1.5.dp, if (riderSelected) EmberOrange else CoalBorder),
                                onClick = { onSwitchRole(UserRole.RIDER) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 64.dp)
                                    .testTag("account_switch_rider")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = strings.rider,
                                        tint = if (riderSelected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isAr) "حساب الراكب" else "Rider Account",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (riderSelected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (riderSelected) {
                                        Text(
                                            text = if (isAr) "مفعّل الآن ✓" else "Active ✓",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalGreen
                                        )
                                    }
                                }
                            }

                            val driverSelected = activeRole == UserRole.DRIVER
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (driverSelected) EmberOrangeContainer else CoalVoid,
                                border = BorderStroke(1.5.dp, if (driverSelected) EmberOrange else CoalBorder),
                                onClick = { onSwitchRole(UserRole.DRIVER) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 64.dp)
                                    .testTag("account_switch_captain")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (profile.vehicleTypeEnum == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                        contentDescription = strings.driver,
                                        tint = if (driverSelected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isAr) "حساب الكابتن" else "Captain Account",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (driverSelected) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (driverSelected) {
                                        Text(
                                            text = if (isAr) "مفعّل الآن ✓" else "Active ✓",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalGreen
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Captain account exists, Rider account not created yet
                    profile.captainAccountEnabled && !profile.riderAccountEnabled -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoalVoid,
                            border = BorderStroke(1.dp, CoalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (profile.isVerifiedCaptain) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = if (profile.isVerifiedCaptain) SignalGreen else SignalAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (profile.isVerifiedCaptain) {
                                        if (isAr) "حساب الكابتن مفعّل — تقدر تعمل حساب راكب بنفس بياناتك وصورتك فوراً."
                                        else "Captain account verified — create a linked Rider account with the same details instantly."
                                    } else {
                                        if (isAr) "حساب الكابتن قيد المراجعة — تقدر تعمل حساب راكب بنفس بياناتك دلوقتي وتستخدمه فوراً."
                                        else "Captain account is under review — you can create a linked Rider account and ride right away."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        EmberPrimaryButton(
                            text = if (isAr) "إنشاء حساب راكب بنفس بياناتي" else "Create Rider Account with My Info",
                            loading = isBusy,
                            onClick = onCreateRiderAccount,
                            testTag = "create_linked_rider_account_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Both exist, Captain still awaiting Admin review or rejected
                    profile.riderAccountEnabled && profile.captainAccountEnabled && !profile.isVerifiedCaptain -> {
                        val isRejected = profile.verificationStatus.equals("REJECTED", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isRejected) SignalRedContainer else SignalAmberContainer,
                            border = BorderStroke(1.dp, if (isRejected) SignalRed.copy(alpha = 0.5f) else SignalAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRejected) Icons.Rounded.Block else Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = if (isRejected) SignalRed else SignalAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = when {
                                        isRejected -> if (isAr) "تم رفض طلب حساب الكابتن — راجع بيانات المركبة والـ 5 صور بالأسفل وأعد الإرسال للأدمن." else "Captain application rejected — update vehicle details & docs below and resubmit."
                                        captainDocs.count < 5 -> if (isAr) "أكمل بيانات المركبة وارفع الـ 5 صور بالأسفل لإرسال طلب الكابتن للأدمن." else "Complete vehicle info and upload all 5 docs below to submit to Admin."
                                        else -> if (isAr) "طلب حساب الكابتن في انتظار موافقة الأدمن — بعد الموافقة هتقدر تبدّل بين الحسابين من هنا." else "Captain account pending Admin approval — switching unlocks automatically once approved."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (activeRole != UserRole.RIDER) {
                            EmberOutlinedButton(
                                text = if (isAr) "الرجوع لحساب الراكب" else "Switch to Rider Account",
                                onClick = { onSwitchRole(UserRole.RIDER) },
                                testTag = "account_switch_rider",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Rider only -> Button to apply for a linked Captain account
                    else -> {
                        EmberPrimaryButton(
                            text = if (showCaptainUpgradeForm) {
                                if (isAr) "إخفاء نموذج حساب الكابتن" else "Hide Captain Application Form"
                            } else {
                                if (isAr) "إنشاء حساب كابتن بنفس بياناتي" else "Create Captain Account with My Info"
                            },
                            onClick = {
                                upgradeError = null
                                showCaptainUpgradeForm = !showCaptainUpgradeForm
                            },
                            testTag = "open_captain_upgrade_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Account Ban or Captain Subscription Status Banner
        if (profile.isCurrentlyBanned || profile.accountDisabled) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SignalRedContainer,
                border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = SignalRed, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = if (appLanguage.isRtl) "الحساب موقوف مؤقتاً" else "Account Suspended",
                            style = MaterialTheme.typography.titleMedium,
                            color = SignalRed
                        )
                        val untilText = if (profile.bannedUntilMillis > 0L) {
                            val daysLeft = ((profile.bannedUntilMillis - System.currentTimeMillis()) / (24L * 3600L * 1000L)).coerceAtLeast(1L)
                            if (appLanguage.isRtl) "متبقي حوالي $daysLeft يوم" else "Approx. $daysLeft day(s) remaining"
                        } else if (appLanguage.isRtl) "تواصل مع الإدارة" else "Contact Admin"
                        Text(text = untilText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        } else if (profile.roleEnum == UserRole.DRIVER || profile.verificationStatus != "NONE") {
            val subActive = profile.hasActiveSubscription
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (subActive) SignalGreenContainer else CoalCard,
                border = BorderStroke(1.dp, if (subActive) SignalGreen.copy(alpha = 0.5f) else CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = if (subActive) SignalGreen else EmberOrangeGlow,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (appLanguage.isRtl) "اشتراك الكابتن الشهري" else "Captain Monthly Subscription",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val subDesc = if (subActive) {
                            val daysLeft = ((profile.subscriptionActiveUntilMillis - System.currentTimeMillis()) / (24L * 3600L * 1000L)).coerceAtLeast(1L)
                            if (appLanguage.isRtl) "مفعّل · متبقي $daysLeft يوم" else "Active · $daysLeft day(s) left"
                        } else {
                            if (appLanguage.isRtl) "${"%.0f".format(monthlySubscriptionFee)} $currencyLabel / شهر · للتفعيل تواصل مع الأدمن"
                            else "${"%.0f".format(monthlySubscriptionFee)} $currencyLabel / month · Contact Admin to activate"
                        }
                        Text(text = subDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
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
                        color = MaterialTheme.colorScheme.onSurface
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
                        color = MaterialTheme.colorScheme.onSurface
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

        // Notifications Status Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, if (hasNotificationPermission) SignalGreen.copy(alpha = 0.45f) else CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (hasNotificationPermission) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = strings.notificationsActive,
                    tint = if (hasNotificationPermission) SignalGreen else EmberOrangeGlow,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasNotificationPermission) strings.notificationsActive else strings.notificationsOff,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (hasNotificationPermission) strings.notificationsActiveSub else strings.notificationsOffSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!hasNotificationPermission) {
                    EmberOutlinedButton(
                        text = strings.enableBtn,
                        onClick = onRequestNotifications,
                        testTag = "enable_notifications_button"
                    )
                }
            }
        }

        // Personal / Driver Vehicle Card + Captain Documents
        val showCaptainForm = profile.captainAccountEnabled || showCaptainUpgradeForm
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = CoalBorder
        )

        if (!showCaptainForm) {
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
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Personal info",
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAr) "بياناتي الشخصية" else "Personal Info",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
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
                    EmberPrimaryButton(
                        text = if (isAr) "حفظ بياناتي" else "Save Personal Info",
                        loading = isBusy,
                        testTag = "save_personal_info_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onSaveVehicle(
                                nameInput,
                                mobileInput,
                                profile.vehicleMakeModel,
                                profile.vehicleColor,
                                profile.vehiclePlate,
                                profile.vehicleTypeEnum
                            )
                        }
                    )
                }
            }
        } else {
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
                            imageVector = if (selectedVehicleType == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                            contentDescription = "Driver vehicle",
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!profile.captainAccountEnabled) {
                                if (isAr) "بيانات حساب الكابتن الإضافية" else "Extra Captain Details"
                            } else strings.driverProfileVehicle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (!profile.captainAccountEnabled) {
                        Text(
                            text = if (isAr) "هيتم استخدام اسمك (${nameInput.ifBlank { profile.displayName }}) ورقمك وصورتك الحالية تلقائياً — حدد نوع المركبة وبياناتها وارفع الـ 5 صور تحت."
                            else "Your name, phone & photo carry over automatically — add your vehicle details and upload the 5 required docs below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

                    // Vehicle Type Selector: Car vs Motorcycle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehicleType.entries.forEach { vt ->
                            val active = selectedVehicleType == vt
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) EmberOrangeContainer else CoalVoid,
                                border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                                onClick = { selectedVehicleType = vt },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("account_vehicle_type_${vt.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (vt == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                        contentDescription = if (appLanguage.isRtl) vt.labelAr else vt.labelEn,
                                        tint = if (active) EmberOrangeGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (appLanguage.isRtl) vt.labelAr else vt.labelEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) EmberOrangeGlow else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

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

                    if (profile.captainAccountEnabled) {
                        EmberPrimaryButton(
                            text = strings.saveProfileVehicle,
                            loading = isBusy,
                            testTag = "save_vehicle_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSaveVehicle(nameInput, mobileInput, makeInput, colorInput, plateInput, selectedVehicleType) }
                        )
                    }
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
                                color = MaterialTheme.colorScheme.onSurface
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

                    if (!profile.isVerifiedCaptain) {
                        if (upgradeError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SignalRedContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = upgradeError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SignalRed,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        EmberPrimaryButton(
                            text = if (isAr) "إرسال طلب الكابتن لمراجعة الأدمن" else "Submit Captain Application for Admin Review",
                            loading = isBusy,
                            testTag = "submit_captain_upgrade_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                when {
                                    makeInput.trim().length < 3 || colorInput.trim().length < 2 || plateInput.trim().length < 3 -> {
                                        upgradeError = if (isAr) "أدخل نوع ولون ورقم لوحة العربية أو الموتوسيكل أولاً."
                                        else "Enter vehicle make/model, color, and plate number first."
                                    }
                                    !captainDocs.allUploaded -> {
                                        upgradeError = if (isAr) "ارفع الـ 5 صور المطلوبة (سيلفي، بطاقة، رخصة، مركبة) أولاً."
                                        else "Upload all 5 required Captain verification photos first."
                                    }
                                    else -> {
                                        upgradeError = null
                                        onSubmitCaptainUpgrade(selectedVehicleType, makeInput, colorInput, plateInput)
                                    }
                                }
                            }
                        )
                    }
                }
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
