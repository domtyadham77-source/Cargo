package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.R
import com.example.data.ADMIN_SUPPORT_PHONE
import com.example.data.AppReleaseConfig
import com.example.data.CaptainDocSlot
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.geo.CityPlace
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CaptainDocumentsSection
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.RatingInline
import com.example.ui.components.RouteSummaryBlock
import com.example.ui.components.StatusPill
import com.example.ui.components.VehiclePhotoThumb
import kotlinx.coroutines.launch
import com.example.ui.i18n.LanguageToggleButton
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.AzureBlueContainer
import com.example.ui.theme.AzureBlueGlow
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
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

@Composable
fun TripsHistoryScreen(
    history: List<Pair<Ride, UserRole>>,
    modifier: Modifier = Modifier,
    onDeleteTrip: (Ride, UserRole) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current
    val isAr = LocalAppLanguage.current.isRtl
    var pendingDelete by remember { mutableStateOf<Pair<Ride, UserRole>?>(null) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CoalVoid),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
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
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    StatusPill(
                                        text = if (role == UserRole.RIDER) strings.rider else strings.driver,
                                        containerColor = if (role == UserRole.DRIVER) AzureBlueContainer else EmberOrangeContainer,
                                        contentColor = if (role == UserRole.DRIVER) AzureBlueGlow else EmberOrangeGlow
                                    )
                                    StatusPill(
                                        text = ride.statusEnum.label,
                                        containerColor = statusColor.second,
                                        contentColor = statusColor.first
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = EmberOrange
                                    ) {
                                        Text(
                                            text = "${"%.0f".format(ride.displayFare)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (ride.statusEnum == RideStatus.COMPLETED || ride.statusEnum == RideStatus.CANCELLED) {
                                        IconButton(
                                            onClick = { pendingDelete = ride to role },
                                            modifier = Modifier.testTag("delete_trip_history_${ride.id}_${role.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = if (isAr) "حذف الرحلة من السجل" else "Remove trip from history",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            RouteSummaryBlock(
                                pickupName = ride.pickupName,
                                dropoffName = ride.dropoffName,
                                distanceKm = ride.distanceKm,
                                etaMinutes = ride.etaMinutes.toInt()
                            )
                            PaymentMethodBadge(paymentMethod = ride.paymentMethodEnum, isAr = isAr)
                            if (ride.statusEnum == RideStatus.CANCELLED && ride.cancelReason.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SignalRedContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isAr) "سبب الإلغاء: ${ride.cancelReason}" else "Cancelled: ${ride.cancelReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SignalRed,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

    val confirmTarget = pendingDelete
    if (confirmTarget != null) {
        val (rideToDelete, roleToDelete) = confirmTarget
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "حذف الرحلة من السجل؟" else "Remove trip from history?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isAr) {
                        "هل تريد حذف رحلة (${rideToDelete.pickupName} → ${rideToDelete.dropoffName}) من سجل رحلاتك؟"
                    } else {
                        "Remove (${rideToDelete.pickupName} → ${rideToDelete.dropoffName}) from your trip history?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTrip(rideToDelete, roleToDelete)
                        pendingDelete = null
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_delete_trip_history")
                ) {
                    Text(
                        text = if (isAr) "حذف" else "Remove",
                        color = SignalRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (isAr) "إلغاء" else "Cancel",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )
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
    onSaveVehicle: (displayName: String, mobileNumber: String, makeModel: String, color: String, plate: String, vehicleType: VehicleType, walletNumber: String, vehiclePhotoData: String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    activeRole: UserRole = profile.roleEnum,
    isAdmin: Boolean = false,
    homePlace: CityPlace? = null,
    workPlace: CityPlace? = null,
    placeSearchResults: List<CityPlace> = emptyList(),
    isSearchingPlaces: Boolean = false,
    onSearchPlaces: (String) -> Unit = {},
    onClearPlaceSearch: () -> Unit = {},
    onSaveHomePlace: (CityPlace) -> Unit = {},
    onSaveWorkPlace: (CityPlace) -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    onSwitchRole: (UserRole) -> Unit = {},
    onCreateRiderAccount: () -> Unit = {},
    onSubmitCaptainUpgrade: (VehicleType, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onToggleLanguage: () -> Unit = {},
    hasNotificationPermission: Boolean = true,
    onRequestNotifications: () -> Unit = {},
    currencyLabel: String = "EGP",
    monthlySubscriptionFee: Double = 100.0,
    hasPasswordProvider: Boolean = false,
    onRequestPasswordResetCode: (contact: String, onResult: (Result<String>) -> Unit) -> Unit = { _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
    onChangePasswordWithOld: (oldPassword: String, newPassword: String, onResult: (Result<String>) -> Unit) -> Unit = { _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
    onResetPasswordWithCode: (code: String, contact: String, newPassword: String, onResult: (Result<String>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
    onSendPasswordResetEmail: (onResult: (Result<String>) -> Unit) -> Unit = { cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
    releaseConfig: AppReleaseConfig = AppReleaseConfig(),
    onDeleteOwnAccount: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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
    var walletInput by remember(profile.walletNumber) { mutableStateOf(profile.walletNumber) }
    var vehiclePhotoData by remember(profile.vehiclePhotoData) { mutableStateOf(profile.vehiclePhotoData) }
    var editingSavedPlace by remember { mutableStateOf<String?>(null) } // "HOME" or "WORK"
    var showCaptainUpgradeForm by remember(profile.captainAccountEnabled) { mutableStateOf(false) }
    var upgradeError by remember { mutableStateOf<String?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val vehiclePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                docsStore.encodeVehiclePhotoFromUri(context, uri)
                    .onSuccess { encoded ->
                        if (encoded.isNotBlank()) vehiclePhotoData = encoded
                    }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CoalVoid),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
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
            color = Color.Transparent,
            border = BorderStroke(1.dp, AzureBlue.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF1E3A8A), Color(0xFF1E1E24))
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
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

        // Saved Places (Home / Work) Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth().testTag("account_saved_places_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "الأماكن المحفوظة (البيت والشغل)" else "Saved Places (Home & Work)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoalVoid,
                        border = BorderStroke(1.dp, if (homePlace != null) EmberOrange.copy(alpha = 0.55f) else CoalBorder),
                        onClick = { editingSavedPlace = "HOME" },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .testTag("account_edit_home_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "البيت" else "Home",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = homePlace?.name ?: (if (isAr) "اضغط للتحديد" else "Tap to set"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoalVoid,
                        border = BorderStroke(1.dp, if (workPlace != null) SignalGreen.copy(alpha = 0.55f) else CoalBorder),
                        onClick = { editingSavedPlace = "WORK" },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .testTag("account_edit_work_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Work, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "الشغل" else "Work",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = workPlace?.name ?: (if (isAr) "اضغط للتحديد" else "Tap to set"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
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
                    Text(
                        text = if (isAr) "تقدر تعدّل بياناتك في أي وقت" else "You can edit your details anytime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                profile.vehicleTypeEnum,
                                profile.walletNumber,
                                profile.vehiclePhotoData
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
                    Text(
                        text = if (!profile.captainAccountEnabled) {
                            if (isAr) "هيتم استخدام اسمك (${nameInput.ifBlank { profile.displayName }}) ورقمك وصورتك الحالية تلقائياً — حدد نوع المركبة وبياناتها وارفع الـ 5 صور تحت."
                            else "Your name, phone & photo carry over automatically — add your vehicle details and upload the 5 required docs below."
                        } else {
                            if (isAr) "تقدر تعدّل بياناتك وبيانات المركبة والمحفظة في أي وقت"
                            else "You can edit your profile, vehicle, and wallet details anytime"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val uploadedVehicleBitmap = remember(vehiclePhotoData) {
                        CaptainDocsStore.decodeDataUriBitmap(vehiclePhotoData)
                    }
                    if (uploadedVehicleBitmap != null) {
                        Image(
                            bitmap = uploadedVehicleBitmap.asImageBitmap(),
                            contentDescription = if (isAr) "صورة مركبتك" else "Your vehicle photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }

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
                    OutlinedTextField(
                        value = walletInput,
                        onValueChange = { walletInput = it.take(40) },
                        label = { Text(if (isAr) "رقم المحفظة / إنستاباي" else "Wallet / InstaPay number") },
                        leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = EmberOrangeGlow) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("account_wallet_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VehiclePhotoThumb(
                            vehiclePhotoData = vehiclePhotoData,
                            vehicleType = selectedVehicleType,
                            width = 88.dp,
                            height = 56.dp
                        )
                        EmberOutlinedButton(
                            text = if (vehiclePhotoData.isNotBlank()) {
                                if (isAr) "تغيير صورة المركبة ✓" else "Change vehicle photo ✓"
                            } else {
                                if (isAr) "رفع صورة المركبة للراكب" else "Upload vehicle photo"
                            },
                            onClick = {
                                vehiclePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            testTag = "account_vehicle_photo_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (profile.captainAccountEnabled) {
                        EmberPrimaryButton(
                            text = strings.saveProfileVehicle,
                            loading = isBusy,
                            testTag = "save_vehicle_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onSaveVehicle(
                                    nameInput,
                                    mobileInput,
                                    makeInput,
                                    colorInput,
                                    plateInput,
                                    selectedVehicleType,
                                    walletInput.trim(),
                                    vehiclePhotoData
                                )
                            }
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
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
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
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
                                        onSubmitCaptainUpgrade(
                                            selectedVehicleType,
                                            makeInput,
                                            colorInput,
                                            plateInput,
                                            walletInput.trim(),
                                            vehiclePhotoData
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        ChangePasswordCard(
            defaultContact = mobileInput.ifBlank { email },
            email = email,
            isBusy = isBusy,
            hasPasswordProvider = hasPasswordProvider,
            onRequestResetCode = onRequestPasswordResetCode,
            onChangeWithOld = onChangePasswordWithOld,
            onResetWithCode = onResetPasswordWithCode,
            onSendResetEmail = onSendPasswordResetEmail
        )

        AppVersionStatusCard(releaseConfig = releaseConfig)

        EmberOutlinedButton(
            text = if (isAr) "سياسة الخصوصية وأمان البيانات" else "Privacy Policy & Data Safety",
            onClick = { showPrivacyDialog = true },
            accentColor = MaterialTheme.colorScheme.onSurface,
            testTag = "account_privacy_policy_button",
            modifier = Modifier.fillMaxWidth()
        )

        EmberOutlinedButton(
            text = strings.signOut,
            onClick = onSignOut,
            accentColor = SignalRed,
            testTag = "sign_out_button",
            modifier = Modifier.fillMaxWidth()
        )

        TextButton(
            onClick = { showDeleteAccountDialog = true },
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("delete_own_account_button")
        ) {
            Text(
                text = if (isAr) "حذف الحساب نهائياً" else "Delete Account",
                color = SignalRed.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(Modifier.height(12.dp))
    }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            isAr = isAr,
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "حذف الحساب نهائياً؟" else "Delete account permanently?",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isAr) {
                        "سيتم حذف ملفك الشخصي وبيانات تواجدك ومستندات التحقق المحفوظة على الجهاز نهائياً ولا يمكن التراجع عن هذا الإجراء."
                    } else {
                        "Your profile, online driver beacon, and locally saved verification documents will be permanently deleted. This action cannot be undone."
                    },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteOwnAccount()
                    },
                    modifier = Modifier.testTag("confirm_delete_own_account_button")
                ) {
                    Text(
                        text = if (isAr) "نعم، احذف حسابي" else "Delete permanently",
                        color = SignalRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(
                        text = if (isAr) "إلغاء" else "Cancel",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )
    }

    if (editingSavedPlace != null) {
        val isHome = editingSavedPlace == "HOME"
        PlacePickerDialog(
            title = if (isHome) {
                if (isAr) "اختيار مكان البيت" else "Choose Home Place"
            } else {
                if (isAr) "اختيار مكان الشغل" else "Choose Work Place"
            },
            selectedId = if (isHome) homePlace?.id.orEmpty() else workPlace?.id.orEmpty(),
            showUseMyLocation = false,
            searchResults = placeSearchResults,
            isSearching = isSearchingPlaces,
            onSearch = onSearchPlaces,
            onUseMyLocation = {},
            onPickOnMap = {
                editingSavedPlace = null
                onClearPlaceSearch()
            },
            onSelect = { place ->
                if (isHome) onSaveHomePlace(place) else onSaveWorkPlace(place)
                editingSavedPlace = null
                onClearPlaceSearch()
            },
            onDismiss = {
                editingSavedPlace = null
                onClearPlaceSearch()
            }
        )
    }
}

@Composable
private fun ChangePasswordCard(
    defaultContact: String,
    email: String,
    isBusy: Boolean,
    hasPasswordProvider: Boolean,
    onRequestResetCode: (contact: String, onResult: (Result<String>) -> Unit) -> Unit,
    onChangeWithOld: (oldPassword: String, newPassword: String, onResult: (Result<String>) -> Unit) -> Unit,
    onResetWithCode: (code: String, contact: String, newPassword: String, onResult: (Result<String>) -> Unit) -> Unit,
    onSendResetEmail: (onResult: (Result<String>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val isAr = LocalAppLanguage.current.isRtl
    var useAdminCode by remember { mutableStateOf(!hasPasswordProvider) }
    var oldOrCodeInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var contactInput by remember(defaultContact) { mutableStateOf(defaultContact) }
    var showNewPassword by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var requestSent by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = CoalBorder
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, CoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("change_password_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.LockReset,
                        contentDescription = null,
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAr) "تغيير كلمة المرور" else "Change Password",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!hasPasswordProvider) {
                    StatusPill(
                        text = if (isAr) "دخول Google" else "Google Auth",
                        containerColor = EmberOrangeContainer,
                        contentColor = EmberOrangeGlow
                    )
                }
            }

            // Mode Toggle: Old Password vs Admin Reset Code
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    false to (if (isAr) "كلمة المرور القديمة" else "Old Password"),
                    true to (if (isAr) "كود التعيين من الأدمن" else "Admin Reset Code")
                ).forEach { (isCodeMode, label) ->
                    val active = useAdminCode == isCodeMode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) EmberOrangeContainer else CoalVoid,
                        border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                        onClick = {
                            useAdminCode = isCodeMode
                            oldOrCodeInput = ""
                            feedbackMessage = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(if (isCodeMode) "pwd_mode_admin_code" else "pwd_mode_old")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isCodeMode) Icons.Rounded.Key else Icons.Rounded.LockReset,
                                contentDescription = null,
                                tint = if (active) EmberOrangeGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) EmberOrangeGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (useAdminCode) {
                Text(
                    text = if (isAr) {
                        "مش فاكر الباسورد القديم؟ ابعت طلب للأدمن وهيعملك كود تعيين (15 حرف ورقم) تحطه مكان الباسورد القديم وتحط باسورد جديد."
                    } else {
                        "Forgot your old password? Request a 15-character reset code from Admin and enter it in place of your old password."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = contactInput,
                    onValueChange = { contactInput = it.take(100) },
                    label = { Text(if (isAr) "رقم الموبايل أو الإيميل للتأكيد" else "Phone or email for verification") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("pwd_reset_contact_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmberOutlinedButton(
                        text = if (requestSent) {
                            if (isAr) "تم إرسال الطلب ✓" else "Sent ✓"
                        } else {
                            if (isAr) "طلب كود من الأدمن" else "Request Code"
                        },
                        enabled = !isBusy && contactInput.trim().length >= 3,
                        accentColor = EmberOrangeGlow,
                        testTag = "pwd_request_admin_code_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            feedbackMessage = null
                            onRequestResetCode(contactInput.trim()) { res ->
                                res.onSuccess {
                                    requestSent = true
                                    feedbackIsError = false
                                    feedbackMessage = if (isAr) {
                                        "تم إرسال طلبك للأدمن بنجاح ✓ تقدر كمان تتواصل معاه على $ADMIN_SUPPORT_PHONE."
                                    } else {
                                        "Request sent to Admin ✓ You can also contact $ADMIN_SUPPORT_PHONE."
                                    }
                                }.onFailure { err ->
                                    feedbackIsError = true
                                    feedbackMessage = err.localizedMessage
                                }
                            }
                        }
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SignalGreenContainer,
                        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.55f)),
                        onClick = {
                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ADMIN_SUPPORT_PHONE"))
                            runCatching { context.startActivity(dial) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pwd_call_admin_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call Admin", tint = SignalGreen, modifier = Modifier.size(20.dp))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SignalGreenContainer,
                        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.55f)),
                        onClick = {
                            val msg = Uri.encode("السلام عليكم، محتاج كود تعيين كلمة المرور لحسابي في كار جو ($contactInput)")
                            val wa = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/2$ADMIN_SUPPORT_PHONE?text=$msg"))
                            runCatching { context.startActivity(wa) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pwd_whatsapp_admin_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp Admin", tint = SignalGreen, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Old password OR 15-char Admin Reset Code field (same slot as requested!)
            OutlinedTextField(
                value = oldOrCodeInput,
                onValueChange = { raw ->
                    oldOrCodeInput = if (useAdminCode) {
                        raw.uppercase().filter { it.isLetterOrDigit() }.take(15)
                    } else {
                        raw.take(100)
                    }
                },
                label = {
                    Text(
                        if (useAdminCode) {
                            if (isAr) "كود التعيين 15 حرف ورقم (مكان القديم)" else "15-char Admin Reset Code"
                        } else {
                            if (isAr) "كلمة المرور القديمة" else "Old Password"
                        }
                    )
                },
                textStyle = if (useAdminCode) {
                    MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                visualTransformation = if (useAdminCode) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pwd_old_or_code_input")
            )

            OutlinedTextField(
                value = newPasswordInput,
                onValueChange = { newPasswordInput = it.take(100) },
                label = { Text(if (isAr) "كلمة المرور الجديدة (6 أحرف على الأقل)" else "New Password (6+ chars)") },
                visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showNewPassword = !showNewPassword }) {
                        Icon(
                            imageVector = if (showNewPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (isAr) "إظهار/إخفاء كلمة المرور" else "Toggle password visibility",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pwd_new_input")
            )

            if (feedbackMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (feedbackIsError) SignalRedContainer else SignalGreenContainer,
                    border = BorderStroke(1.dp, (if (feedbackIsError) SignalRed else SignalGreen).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (feedbackIsError) SignalRed else SignalGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            EmberPrimaryButton(
                text = if (useAdminCode) {
                    if (isAr) "تحقق من الكود وتحديث كلمة المرور" else "Verify Code & Update Password"
                } else {
                    if (isAr) "تحديث كلمة المرور" else "Update Password"
                },
                loading = isBusy,
                enabled = oldOrCodeInput.isNotBlank() && newPasswordInput.length >= 6,
                testTag = "pwd_submit_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    feedbackMessage = null
                    val callback: (Result<String>) -> Unit = { res ->
                        res.onSuccess { msg ->
                            feedbackIsError = false
                            feedbackMessage = msg
                            oldOrCodeInput = ""
                            newPasswordInput = ""
                        }.onFailure { err ->
                            feedbackIsError = true
                            feedbackMessage = err.localizedMessage
                        }
                    }
                    if (useAdminCode) {
                        onResetWithCode(oldOrCodeInput.trim(), contactInput.trim(), newPasswordInput, callback)
                    } else {
                        onChangeWithOld(oldOrCodeInput, newPasswordInput, callback)
                    }
                }
            )

            if (email.isNotBlank()) {
                EmberOutlinedButton(
                    text = if (isAr) "إرسال رابط تعيين كلمة المرور لإيميلي" else "Send password reset email",
                    enabled = !isBusy,
                    testTag = "pwd_send_email_link_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        feedbackMessage = null
                        onSendResetEmail { res ->
                            res.onSuccess { msg ->
                                feedbackIsError = false
                                feedbackMessage = msg
                            }.onFailure { err ->
                                feedbackIsError = true
                                feedbackMessage = err.localizedMessage
                            }
                        }
                    }
                )
            }
        }
    }
}

