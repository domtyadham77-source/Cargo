package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PricingConfig
import com.example.data.RecoveryCode
import com.example.data.UserProfile
import com.example.data.VehicleType
import com.example.ui.components.AvatarBadge
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.VehiclePhotoThumb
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
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DirectorySegment {
    CAPTAINS,
    RIDERS
}

private enum class DirectorySubFilter {
    ALL,
    PENDING,
    VERIFIED,
    BANNED
}

@Composable
fun AdminUserManagementSection(
    users: List<UserProfile>,
    recoveryCodes: List<RecoveryCode>,
    pricingConfig: PricingConfig,
    isBusy: Boolean,
    selectedUserId: String?,
    onSelectUser: (String?) -> Unit,
    onUpdateVerification: (userId: String, status: String) -> Unit,
    onBanUser: (userId: String, days: Int, reason: String) -> Unit,
    onDeleteUser: (userId: String) -> Unit,
    onExtendSubscriptionDays: (userId: String, currentUntilMillis: Long, days: Int) -> Unit,
    onReduceSubscriptionDays: (userId: String, currentUntilMillis: Long, days: Int) -> Unit,
    onSetSubscriptionExempt: (userId: String, exempt: Boolean) -> Unit,
    onToggleSubscriptionActive: (userId: String, activate: Boolean, currentUntilMillis: Long) -> Unit,
    onSendNotification: (targetUserId: String, targetName: String, title: String, body: String) -> Unit,
    onGenerateRecoveryCode: (targetContact: String, targetUserId: String, ttlMinutes: Int, fulfillRequestId: String) -> Unit,
    onRevokeRecoveryCode: (code: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedUser = remember(users, selectedUserId) {
        if (selectedUserId.isNullOrBlank()) null
        else users.firstOrNull { (it.userId.ifBlank { it.id }) == selectedUserId }
    }

    if (selectedUser != null) {
        BackHandler { onSelectUser(null) }
        AdminUserProfileScreen(
            user = selectedUser,
            recoveryCodes = recoveryCodes,
            pricingConfig = pricingConfig,
            isBusy = isBusy,
            onBack = { onSelectUser(null) },
            onUpdateVerification = onUpdateVerification,
            onBanUser = onBanUser,
            onDeleteUser = { uid ->
                onDeleteUser(uid)
                onSelectUser(null)
            },
            onExtendSubscriptionDays = onExtendSubscriptionDays,
            onReduceSubscriptionDays = onReduceSubscriptionDays,
            onSetSubscriptionExempt = onSetSubscriptionExempt,
            onToggleSubscriptionActive = onToggleSubscriptionActive,
            onSendNotification = onSendNotification,
            onGenerateRecoveryCode = onGenerateRecoveryCode,
            onRevokeRecoveryCode = onRevokeRecoveryCode,
            modifier = modifier
        )
        return
    }

    val isAr = LocalAppLanguage.current.isRtl
    val strings = LocalAppStrings.current
    var segment by remember { mutableStateOf(DirectorySegment.CAPTAINS) }
    var subFilter by remember { mutableStateOf(DirectorySubFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val captains = remember(users) { users.filter { it.captainAccountEnabled } }
    val riders = remember(users) { users.filter { !it.captainAccountEnabled } }

    val displayedUsers = remember(users, captains, riders, segment, subFilter, searchQuery) {
        val q = searchQuery.trim()
        if (q.isNotEmpty()) {
            val basePool = if (segment == DirectorySegment.CAPTAINS) captains + riders else riders + captains
            basePool.filter { user ->
                val uid = user.userId.ifBlank { user.id }
                user.displayName.contains(q, ignoreCase = true) ||
                    user.mobileNumber.contains(q, ignoreCase = true) ||
                    user.email.contains(q, ignoreCase = true) ||
                    user.walletNumber.contains(q, ignoreCase = true) ||
                    user.vehiclePlate.contains(q, ignoreCase = true) ||
                    user.vehicleMakeModel.contains(q, ignoreCase = true) ||
                    uid.contains(q, ignoreCase = true)
            }
        } else {
            val segmentUsers = if (segment == DirectorySegment.CAPTAINS) captains else riders
            when (subFilter) {
                DirectorySubFilter.ALL -> segmentUsers
                DirectorySubFilter.PENDING -> segmentUsers.filter { it.verificationStatus == "PENDING_REVIEW" }
                DirectorySubFilter.VERIFIED -> segmentUsers.filter { it.verificationStatus == "VERIFIED" }
                DirectorySubFilter.BANNED -> segmentUsers.filter { it.isCurrentlyBanned || it.accountDisabled }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Universal search box: name, mobile, email, wallet, plate, or UID
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it.take(80) },
            placeholder = {
                Text(
                    text = if (isAr) "ابحث بالاسم، رقم الموبايل، الإيميل، اللوحة..." else "Search name, phone, email, plate, UID...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = AzureBlueGlow)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = if (isAr) "مسح البحث" else "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AzureBlueGlow,
                unfocusedBorderColor = CoalBorder,
                focusedContainerColor = CoalCard,
                unfocusedContainerColor = CoalCard
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_user_search_input")
        )

        // Captains vs Riders Segment Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val captainsSelected = segment == DirectorySegment.CAPTAINS
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (captainsSelected) EmberOrangeContainer else CoalCard,
                border = BorderStroke(1.2.dp, if (captainsSelected) EmberOrange else CoalBorder),
                onClick = {
                    segment = DirectorySegment.CAPTAINS
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("admin_segment_captains")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = if (captainsSelected) EmberOrangeGlow else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isAr) "الكباتن (${captains.size})" else "Captains (${captains.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (captainsSelected) EmberOrangeGlow else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            val ridersSelected = segment == DirectorySegment.RIDERS
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (ridersSelected) AzureBlueContainer else CoalCard,
                border = BorderStroke(1.2.dp, if (ridersSelected) AzureBlue else CoalBorder),
                onClick = {
                    segment = DirectorySegment.RIDERS
                    if (subFilter == DirectorySubFilter.PENDING || subFilter == DirectorySubFilter.VERIFIED) {
                        subFilter = DirectorySubFilter.ALL
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("admin_segment_riders")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (ridersSelected) AzureBlueGlow else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isAr) "الركاب (${riders.size})" else "Riders (${riders.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (ridersSelected) AzureBlueGlow else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Sub-filter chips (when not actively typing a global search)
        if (searchQuery.isBlank()) {
            val chips = if (segment == DirectorySegment.CAPTAINS) {
                listOf(
                    DirectorySubFilter.ALL,
                    DirectorySubFilter.PENDING,
                    DirectorySubFilter.VERIFIED,
                    DirectorySubFilter.BANNED
                )
            } else {
                listOf(
                    DirectorySubFilter.ALL,
                    DirectorySubFilter.BANNED
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                chips.forEach { chip ->
                    val active = subFilter == chip
                    val label = when (chip) {
                        DirectorySubFilter.ALL -> if (isAr) "الكل" else "All"
                        DirectorySubFilter.PENDING -> if (isAr) "انتظار" else "Pending"
                        DirectorySubFilter.VERIFIED -> if (isAr) "موثّق" else "Verified"
                        DirectorySubFilter.BANNED -> if (isAr) "محظور" else "Banned"
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) EmberOrangeContainer else CoalCard,
                        border = BorderStroke(1.dp, if (active) EmberOrange else CoalBorder),
                        onClick = { subFilter = chip },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_subfilter_${chip.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) EmberOrangeGlow else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = if (isAr) "نتائج البحث الشامل (${displayedUsers.size})" else "Global search results (${displayedUsers.size})",
                style = MaterialTheme.typography.labelMedium,
                color = AzureBlueGlow,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (displayedUsers.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) (if (isAr) "مفيش حساب مطابق لبحثك" else "No matching account found") else strings.emptyFilter,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                    val targetId = user.userId.ifBlank { user.id }
                    AdminUserDirectoryCard(
                        user = user,
                        isAr = isAr,
                        onClick = { onSelectUser(targetId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminUserDirectoryCard(
    user: UserProfile,
    isAr: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val targetId = user.userId.ifBlank { user.id }
    val statusMeta = when {
        user.isCurrentlyBanned || user.accountDisabled -> Triple(if (isAr) "محظور" else "Banned", SignalRedContainer, SignalRed)
        user.verificationStatus == "VERIFIED" -> Triple(strings.statusVerified, SignalGreenContainer, SignalGreen)
        user.verificationStatus == "PENDING_REVIEW" -> Triple(strings.statusPending, SignalAmberContainer, SignalAmber)
        user.verificationStatus == "REJECTED" -> Triple(strings.statusRejected, SignalRedContainer, SignalRed)
        else -> Triple(if (isAr) "راكب" else "Rider", AzureBlueContainer, AzureBlueGlow)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                user.isCurrentlyBanned || user.accountDisabled -> SignalRed.copy(alpha = 0.6f)
                user.verificationStatus == "PENDING_REVIEW" -> SignalAmber.copy(alpha = 0.55f)
                else -> CoalBorder
            }
        ),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .testTag("admin_user_card_$targetId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarBadge(
                name = user.displayName,
                photoUrl = user.photoUrl,
                size = 50.dp,
                accentRing = user.captainAccountEnabled
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (user.captainAccountEnabled) {
                        StatusPill(
                            text = if (isAr) "كابتن" else "Captain",
                            containerColor = EmberOrangeContainer,
                            contentColor = EmberOrangeGlow
                        )
                    }
                }
                val contactLine = listOf(user.mobileNumber, user.email)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { targetId.take(16) }
                Text(
                    text = contactLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "★ ${"%.1f".format(user.ratingAvg)} · ${user.totalTrips} ${if (isAr) "رحلة" else "trips"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (user.captainAccountEnabled) {
                        val subText = when {
                            user.subscriptionExempt -> if (isAr) "معفى" else "Exempt"
                            user.hasActiveSubscription -> if (isAr) "اشتراك ${user.subscriptionDaysLeft}ي" else "Sub ${user.subscriptionDaysLeft}d"
                            else -> if (isAr) "بدون اشتراك" else "No sub"
                        }
                        Text(
                            text = "• $subText",
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                user.subscriptionExempt -> AzureBlueGlow
                                user.hasActiveSubscription -> SignalGreen
                                else -> SignalAmber
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(statusMeta.first, statusMeta.second, statusMeta.third)
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = if (isAr) "فتح الملف" else "Open profile",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUserProfileScreen(
    user: UserProfile,
    recoveryCodes: List<RecoveryCode>,
    pricingConfig: PricingConfig,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUpdateVerification: (userId: String, status: String) -> Unit,
    onBanUser: (userId: String, days: Int, reason: String) -> Unit,
    onDeleteUser: (userId: String) -> Unit,
    onExtendSubscriptionDays: (userId: String, currentUntilMillis: Long, days: Int) -> Unit,
    onReduceSubscriptionDays: (userId: String, currentUntilMillis: Long, days: Int) -> Unit,
    onSetSubscriptionExempt: (userId: String, exempt: Boolean) -> Unit,
    onToggleSubscriptionActive: (userId: String, activate: Boolean, currentUntilMillis: Long) -> Unit,
    onSendNotification: (targetUserId: String, targetName: String, title: String, body: String) -> Unit,
    onGenerateRecoveryCode: (targetContact: String, targetUserId: String, ttlMinutes: Int, fulfillRequestId: String) -> Unit,
    onRevokeRecoveryCode: (code: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val targetId = user.userId.ifBlank { user.id }

    var showBanDialog by remember { mutableStateOf(false) }
    var showRenewDialog by remember { mutableStateOf(false) }
    var showReduceDialog by remember { mutableStateOf(false) }
    var showNotifyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var recoveryTtlMinutes by remember { mutableIntStateOf(30) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()) }

    val userRecoveryCodes = remember(recoveryCodes, targetId, user.mobileNumber, user.email) {
        recoveryCodes.filter { rc ->
            rc.targetUserId == targetId ||
                (user.mobileNumber.isNotBlank() && rc.targetContact == user.mobileNumber) ||
                (user.email.isNotBlank() && rc.targetContact.equals(user.email, ignoreCase = true))
        }
    }

    val roleLabel = when {
        user.captainAccountEnabled && user.riderAccountEnabled -> if (isAr) "كابتن + راكب" else "Captain & Rider"
        user.captainAccountEnabled -> if (isAr) "حساب كابتن" else "Captain Account"
        else -> if (isAr) "حساب راكب" else "Rider Account"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Top Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_profile_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isAr) "رجوع للقائمة" else "Back to directory",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (isAr) "ملف المستخدم" else "User Profile",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            StatusPill(
                text = roleLabel,
                containerColor = if (user.captainAccountEnabled) EmberOrangeContainer else AzureBlueContainer,
                contentColor = if (user.captainAccountEnabled) EmberOrangeGlow else AzureBlueGlow
            )
        }

        // 1. TOP HERO: Centered Photo + Name + Status Pills + Rating/Trips/Cancels
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CoalCard,
            border = BorderStroke(
                width = 1.2.dp,
                color = if (user.isCurrentlyBanned || user.accountDisabled) SignalRed.copy(alpha = 0.65f) else CoalBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarBadge(
                    name = user.displayName,
                    photoUrl = user.photoUrl,
                    size = 92.dp,
                    accentRing = true
                )

                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (user.email.isNotBlank() || user.mobileNumber.isNotBlank()) {
                    Text(
                        text = listOf(user.mobileNumber, user.email).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (user.isCurrentlyBanned || user.accountDisabled) {
                        val banDate = if (user.bannedUntilMillis > 0L) dateFormatter.format(Date(user.bannedUntilMillis)) else ""
                        StatusPill(
                            text = if (isAr) "محظور${if (banDate.isNotBlank()) " حتى $banDate" else ""}" else "Banned",
                            containerColor = SignalRedContainer,
                            contentColor = SignalRed
                        )
                    }
                    if (user.captainAccountEnabled) {
                        val verifMeta = when (user.verificationStatus) {
                            "VERIFIED" -> Triple(strings.statusVerified, SignalGreenContainer, SignalGreen)
                            "PENDING_REVIEW" -> Triple(strings.statusPending, SignalAmberContainer, SignalAmber)
                            "REJECTED" -> Triple(strings.statusRejected, SignalRedContainer, SignalRed)
                            else -> Triple(if (isAr) "غير موثّق" else "Unverified", CoalElevated, TextSecondary)
                        }
                        StatusPill(verifMeta.first, verifMeta.second, verifMeta.third)
                        if (user.subscriptionExempt) {
                            StatusPill(
                                text = if (isAr) "معفى من الاشتراك" else "Sub Exempt",
                                containerColor = AzureBlueContainer,
                                contentColor = AzureBlueGlow
                            )
                        } else if (user.hasActiveSubscription) {
                            StatusPill(
                                text = if (isAr) "اشتراك نشط · ${user.subscriptionDaysLeft} يوم" else "Sub active · ${user.subscriptionDaysLeft}d",
                                containerColor = SignalGreenContainer,
                                contentColor = SignalGreen
                            )
                        } else {
                            StatusPill(
                                text = if (isAr) "الاشتراك منتهي" else "Sub expired",
                                containerColor = SignalAmberContainer,
                                contentColor = SignalAmber
                            )
                        }
                    }
                }

                HorizontalDivider(color = CoalBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileStatBox(
                        value = "★ ${"%.1f".format(user.ratingAvg)}",
                        label = if (isAr) "${user.ratingCount} تقييم" else "${user.ratingCount} ratings",
                        accent = SignalAmber,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatBox(
                        value = "${user.totalTrips}",
                        label = if (isAr) "رحلة" else "Trips",
                        accent = AzureBlueGlow,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatBox(
                        value = "${user.cancellationCount}",
                        label = if (isAr) "إلغاء" else "Cancels",
                        accent = if (user.cancellationCount > 0L) SignalRed else TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. THREE PRIMARY MODERATION & SUBSCRIPTION ACTION BUTTONS (Ban Duration | Renew + | Reduce -)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "إجراءات الحساب والاشتراك" else "Account & Subscription Actions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Button 1: Ban Account / Unban
                    ProfileActionSquareButton(
                        icon = Icons.Rounded.Block,
                        label = if (user.isCurrentlyBanned) (if (isAr) "فك الحظر" else "Unban") else (if (isAr) "حظر الحساب" else "Ban"),
                        accentColor = if (user.isCurrentlyBanned) SignalGreen else SignalRed,
                        containerColor = if (user.isCurrentlyBanned) SignalGreenContainer else SignalRedContainer,
                        enabled = !isBusy,
                        testTag = "admin_profile_ban_button",
                        onClick = {
                            if (user.isCurrentlyBanned) {
                                onBanUser(targetId, 0, "")
                            } else {
                                showBanDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Button 2: Renew / Add Subscription (+)
                    ProfileActionSquareButton(
                        icon = Icons.Rounded.AddCircleOutline,
                        label = if (isAr) "تجديد الاشتراك" else "Renew Sub +",
                        accentColor = SignalGreen,
                        containerColor = SignalGreenContainer,
                        enabled = !isBusy,
                        testTag = "admin_profile_renew_sub_button",
                        onClick = { showRenewDialog = true },
                        modifier = Modifier.weight(1f)
                    )

                    // Button 3: Reduce Subscription (-)
                    ProfileActionSquareButton(
                        icon = Icons.Rounded.RemoveCircleOutline,
                        label = if (isAr) "إنقاص الاشتراك" else "Reduce Sub -",
                        accentColor = SignalAmber,
                        containerColor = SignalAmberContainer,
                        enabled = !isBusy && user.hasActiveSubscription,
                        testTag = "admin_profile_reduce_sub_button",
                        onClick = { showReduceDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Per-Captain Subscription Toggles (shown for Captains or users with subscription)
                if (user.captainAccountEnabled || user.hasActiveSubscription) {
                    HorizontalDivider(color = CoalBorder)

                    // Toggle 1: Activate / Deactivate current subscription on this Captain
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = if (isAr) "تفعيل الاشتراك عند الكابتن ده" else "Activate Captain Subscription",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (user.hasActiveSubscription) {
                                    val exp = dateFormatter.format(Date(user.subscriptionActiveUntilMillis))
                                    if (isAr) "مفعل حالياً (${user.subscriptionDaysLeft} يوم · ينتهي $exp)" else "Active (${user.subscriptionDaysLeft}d · ends $exp)"
                                } else {
                                    if (isAr) "متوقف — شغّله لتفعيل 30 يوم فوراً" else "Inactive — toggle on to activate 30 days"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (user.hasActiveSubscription) SignalGreen else TextSecondary
                            )
                        }
                        Switch(
                            checked = user.hasActiveSubscription,
                            enabled = !isBusy,
                            onCheckedChange = { checked ->
                                onToggleSubscriptionActive(targetId, checked, user.subscriptionActiveUntilMillis)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CoalVoid,
                                checkedTrackColor = SignalGreen,
                                uncheckedTrackColor = CoalElevated
                            ),
                            modifier = Modifier.testTag("admin_profile_sub_active_switch")
                        )
                    }

                    // Toggle 2: Require vs Exempt this specific Captain from Subscription Gate
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = if (isAr) "إلزام الكابتن بشرط الاشتراك" else "Enforce Subscription for Captain",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (!user.subscriptionExempt) {
                                    if (isAr) "مفعل: لازم يكون عنده اشتراك عشان يشتغل" else "Enforced: must hold active subscription to work"
                                } else {
                                    if (isAr) "مُعفى: يقدر يشتغل بدون اشتراك شهري" else "Exempt: can work online without subscription"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (user.subscriptionExempt) AzureBlueGlow else TextSecondary
                            )
                        }
                        Switch(
                            checked = !user.subscriptionExempt,
                            enabled = !isBusy,
                            onCheckedChange = { enforceForThisCaptain ->
                                onSetSubscriptionExempt(targetId, !enforceForThisCaptain)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CoalVoid,
                                checkedTrackColor = EmberOrange,
                                uncheckedTrackColor = AzureBlueContainer
                            ),
                            modifier = Modifier.testTag("admin_profile_sub_enforce_switch")
                        )
                    }
                }
            }
        }

        // 3. ORGANIZED ACCOUNT DETAILS CARD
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
                Text(
                    text = if (isAr) "البيانات الشخصية والتواصل" else "Account & Contact Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                ProfileDetailRow(
                    icon = Icons.Rounded.Phone,
                    label = if (isAr) "رقم الموبايل" else "Phone",
                    value = user.mobileNumber.ifBlank { if (isAr) "غير مسجل" else "Not set" },
                    canCopy = user.mobileNumber.isNotBlank(),
                    copied = copiedLabel == "phone",
                    onCopy = {
                        clipboard.setText(AnnotatedString(user.mobileNumber))
                        copiedLabel = "phone"
                    }
                )
                ProfileDetailRow(
                    icon = Icons.Rounded.Email,
                    label = if (isAr) "البريد الإلكتروني" else "Email",
                    value = user.email.ifBlank { if (isAr) "غير مسجل" else "Not set" },
                    canCopy = user.email.isNotBlank(),
                    copied = copiedLabel == "email",
                    onCopy = {
                        clipboard.setText(AnnotatedString(user.email))
                        copiedLabel = "email"
                    }
                )
                if (user.walletNumber.isNotBlank()) {
                    ProfileDetailRow(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        label = if (isAr) "محفظة / إنستاباي" else "Wallet / InstaPay",
                        value = user.walletNumber,
                        canCopy = true,
                        copied = copiedLabel == "wallet",
                        onCopy = {
                            clipboard.setText(AnnotatedString(user.walletNumber))
                            copiedLabel = "wallet"
                        }
                    )
                }
                ProfileDetailRow(
                    icon = Icons.Rounded.Badge,
                    label = if (isAr) "معرف الحساب (UID)" else "Account UID",
                    value = targetId,
                    canCopy = true,
                    copied = copiedLabel == "uid",
                    onCopy = {
                        clipboard.setText(AnnotatedString(targetId))
                        copiedLabel = "uid"
                    }
                )
                if (user.isCurrentlyBanned && user.banReason.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SignalRedContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isAr) "سبب الحظر: ${user.banReason}" else "Ban reason: ${user.banReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SignalRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // 4. CAPTAIN VEHICLE & VERIFICATION SECTION (Shown if Captain)
        if (user.captainAccountEnabled) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (user.vehicleTypeEnum == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = EmberOrangeGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isAr) "بيانات المركبة والتوثيق" else "Vehicle & Verification",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${user.docsUploadedCount}/5 ${if (isAr) "مستندات" else "docs"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AzureBlueGlow,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (user.vehiclePhotoData.isNotBlank()) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            VehiclePhotoThumb(
                                vehiclePhotoData = user.vehiclePhotoData,
                                vehicleType = user.vehicleTypeEnum,
                                width = 280.dp,
                                height = 160.dp
                            )
                        }
                    }

                    ProfileDetailRow(
                        icon = if (user.vehicleTypeEnum == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                        label = if (isAr) "المركبة" else "Vehicle",
                        value = "${if (isAr) user.vehicleTypeEnum.labelAr else user.vehicleTypeEnum.labelEn} · ${user.vehicleSummary}",
                        canCopy = false,
                        copied = false,
                        onCopy = {}
                    )
                    ProfileDetailRow(
                        icon = Icons.Rounded.Badge,
                        label = if (isAr) "رقم اللوحة" else "Plate Number",
                        value = user.vehiclePlate.ifBlank { "—" },
                        canCopy = user.vehiclePlate.isNotBlank(),
                        copied = copiedLabel == "plate",
                        onCopy = {
                            clipboard.setText(AnnotatedString(user.vehiclePlate))
                            copiedLabel = "plate"
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EmberPrimaryButton(
                            text = strings.approve,
                            enabled = !isBusy && user.verificationStatus != "VERIFIED",
                            containerColor = SignalGreen,
                            contentColor = Color(0xFF062511),
                            testTag = "admin_profile_approve_btn",
                            modifier = Modifier.weight(1f),
                            onClick = { onUpdateVerification(targetId, "VERIFIED") }
                        )
                        EmberOutlinedButton(
                            text = strings.reject,
                            enabled = !isBusy && user.verificationStatus != "REJECTED",
                            accentColor = SignalRed,
                            testTag = "admin_profile_reject_btn",
                            modifier = Modifier.weight(1f),
                            onClick = { onUpdateVerification(targetId, "REJECTED") }
                        )
                    }
                    if (user.verificationStatus != "PENDING_REVIEW") {
                        EmberOutlinedButton(
                            text = if (isAr) "إعادة لحالة المراجعة" else "Move to Pending Review",
                            enabled = !isBusy,
                            accentColor = SignalAmber,
                            testTag = "admin_profile_pending_btn",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onUpdateVerification(targetId, "PENDING_REVIEW") }
                        )
                    }
                }
            }
        }

        // 5. ADMIN DIRECT TOOLS: Password Recovery Code + Direct Notification + Delete Account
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
                Text(
                    text = if (isAr) "صلاحيات الأدمن المباشرة" else "Direct Admin Controls",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )

                // Direct Notification Button
                EmberPrimaryButton(
                    text = if (isAr) "إرسال رسالة / إشعار للمستخدم" else "Send Notification to User",
                    enabled = !isBusy,
                    containerColor = AzureBlue,
                    contentColor = Color.White,
                    testTag = "admin_profile_notify_btn",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showNotifyDialog = true }
                )

                HorizontalDivider(color = CoalBorder)

                // Password Recovery Code Generation for this user
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isAr) "كود تعيين الباسورد (15 حرف)" else "Password Reset Code (15-Char)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 30, 60).forEach { mins ->
                        val active = recoveryTtlMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) SignalGreenContainer else CoalElevated,
                            border = BorderStroke(1.dp, if (active) SignalGreen else CoalBorder),
                            onClick = { recoveryTtlMinutes = mins },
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
                val contactForRecovery = user.mobileNumber
                    .ifBlank { user.email }
                    .ifBlank { user.displayName }
                    .ifBlank { targetId }
                EmberOutlinedButton(
                    text = if (isAr) "إنشاء كود تعيين باسورد الآن" else "Generate Recovery Code Now",
                    enabled = !isBusy,
                    accentColor = EmberOrangeGlow,
                    testTag = "admin_profile_recovery_btn",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onGenerateRecoveryCode(contactForRecovery, targetId, recoveryTtlMinutes, "")
                    }
                )

                // Active or recent recovery codes for this user
                userRecoveryCodes.take(3).forEach { rc ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoalElevated,
                        border = BorderStroke(1.dp, if (rc.isActive) SignalGreen.copy(alpha = 0.5f) else CoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rc.code,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                    color = EmberOrangeGlow,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        rc.used -> if (isAr) "مستخدم" else "Used"
                                        rc.isExpired -> if (isAr) "منتهي" else "Expired"
                                        else -> {
                                            val leftMin = ((rc.expiresAtMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
                                            if (isAr) "نشط · متبقي $leftMin دقيقة" else "Active · ${leftMin}m left"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rc.isActive) SignalGreen else TextSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(rc.code))
                                    copiedLabel = rc.code
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (copiedLabel == rc.code) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                    contentDescription = if (isAr) "نسخ الكود" else "Copy code",
                                    tint = SignalGreen
                                )
                            }
                            IconButton(
                                onClick = { onRevokeRecoveryCode(rc.code) },
                                enabled = !isBusy,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = if (isAr) "حذف الكود" else "Revoke code",
                                    tint = SignalRed
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = CoalBorder)

                EmberOutlinedButton(
                    text = if (isAr) "حذف الحساب نهائياً" else "Delete Account",
                    enabled = !isBusy,
                    accentColor = SignalRed,
                    testTag = "admin_profile_delete_btn",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showDeleteConfirm = true }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    // --- Dialog 1: Ban Duration Picker ---
    if (showBanDialog) {
        var selectedDays by remember { mutableIntStateOf(7) }
        var customDaysText by remember { mutableStateOf("") }
        var banReason by remember { mutableStateOf("") }
        val effectiveDays = customDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: selectedDays

        AlertDialog(
            onDismissRequest = { showBanDialog = false },
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "تحديد مدة الحظر — ${user.displayName}" else "Select Ban Duration — ${user.displayName}",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val presets = listOf(
                        1 to (if (isAr) "يوم واحد" else "1 day"),
                        3 to (if (isAr) "3 أيام" else "3 days"),
                        7 to (if (isAr) "أسبوع (7 أيام)" else "1 week"),
                        30 to (if (isAr) "شهر (30 يوم)" else "1 month"),
                        3650 to (if (isAr) "حظر دائم" else "Permanent")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (days, label) ->
                            val active = customDaysText.isBlank() && selectedDays == days
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) SignalRedContainer else CoalElevated,
                                border = BorderStroke(1.dp, if (active) SignalRed else CoalBorder),
                                onClick = {
                                    selectedDays = days
                                    customDaysText = ""
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) SignalRed else TextSecondary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) customDaysText = it },
                        label = { Text(if (isAr) "أو اكتب عدد الأيام" else "Or custom days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_ban_custom_days")
                    )
                    OutlinedTextField(
                        value = banReason,
                        onValueChange = { banReason = it.take(180) },
                        label = { Text(if (isAr) "سبب الحظر (اختياري)" else "Ban reason (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_ban_reason_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val reasonFinal = banReason.trim().ifBlank {
                            if (effectiveDays >= 3650) "Permanent Admin ban" else "Admin $effectiveDays-day suspension"
                        }
                        onBanUser(targetId, effectiveDays, reasonFinal)
                        showBanDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ban_confirm_btn")
                ) {
                    Text(
                        text = if (isAr) "حظر ($effectiveDays يوم)" else "Ban (${effectiveDays}d)",
                        color = SignalRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBanDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // --- Dialog 2: Renew / Extend Subscription Duration Picker (+) ---
    if (showRenewDialog) {
        var selectedDays by remember { mutableIntStateOf(30) }
        var customDaysText by remember { mutableStateOf("") }
        val effectiveDays = customDaysText.toIntOrNull()?.coerceIn(1, 365) ?: selectedDays

        AlertDialog(
            onDismissRequest = { showRenewDialog = false },
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "تجديد / زيادة الاشتراك — ${user.displayName}" else "Renew / Add Subscription",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAr) "اختر المدة اللي هتتضاف لاشتراك الكابتن:" else "Choose duration to add:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    val presets = listOf(
                        1 to (if (isAr) "+ يوم واحد" else "+1 day"),
                        7 to (if (isAr) "+ أسبوع (7 أيام)" else "+7 days"),
                        30 to (if (isAr) "+ شهر (30 يوم)" else "+30 days"),
                        90 to (if (isAr) "+ 3 شهور (90 يوم)" else "+90 days")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (days, label) ->
                            val active = customDaysText.isBlank() && selectedDays == days
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) SignalGreenContainer else CoalElevated,
                                border = BorderStroke(1.dp, if (active) SignalGreen else CoalBorder),
                                onClick = {
                                    selectedDays = days
                                    customDaysText = ""
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) SignalGreen else TextSecondary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) customDaysText = it },
                        label = { Text(if (isAr) "أو عدد أيام مخصص (1 - 365)" else "Or custom days (1-365)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_renew_custom_days")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onExtendSubscriptionDays(targetId, user.subscriptionActiveUntilMillis, effectiveDays)
                        showRenewDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_renew_confirm_btn")
                ) {
                    Text(
                        text = if (isAr) "إضافة +$effectiveDays يوم" else "Add +${effectiveDays}d",
                        color = SignalGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenewDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // --- Dialog 3: Reduce Subscription Duration Picker (-) ---
    if (showReduceDialog) {
        var selectedDays by remember { mutableIntStateOf(7) }
        var customDaysText by remember { mutableStateOf("") }
        val effectiveDays = customDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: selectedDays
        val remainingAfter = (user.subscriptionDaysLeft - effectiveDays).coerceAtLeast(0L)

        AlertDialog(
            onDismissRequest = { showReduceDialog = false },
            containerColor = CoalSurface,
            title = {
                Text(
                    text = if (isAr) "إنقاص مدة الاشتراك — ${user.displayName}" else "Reduce Subscription",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAr) "المتبقي حالياً: ${user.subscriptionDaysLeft} يوم" else "Current remaining: ${user.subscriptionDaysLeft} days",
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalAmber
                    )
                    val presets = listOf(
                        1 to (if (isAr) "- يوم واحد" else "-1 day"),
                        7 to (if (isAr) "- أسبوع (7 أيام)" else "-7 days"),
                        30 to (if (isAr) "- شهر (30 يوم)" else "-30 days")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (days, label) ->
                            val active = customDaysText.isBlank() && selectedDays == days
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) SignalAmberContainer else CoalElevated,
                                border = BorderStroke(1.dp, if (active) SignalAmber else CoalBorder),
                                onClick = {
                                    selectedDays = days
                                    customDaysText = ""
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) SignalAmber else TextSecondary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) customDaysText = it },
                        label = { Text(if (isAr) "أو عدد أيام للخصم" else "Or custom days to deduct") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_reduce_custom_days")
                    )
                    Text(
                        text = if (remainingAfter <= 0L) {
                            if (isAr) "بعد الخصم: هينتهي الاشتراك تماماً" else "After deduction: subscription ends"
                        } else {
                            if (isAr) "المتبقي بعد الخصم: ~$remainingAfter يوم" else "After deduction: ~${remainingAfter}d left"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onReduceSubscriptionDays(targetId, user.subscriptionActiveUntilMillis, effectiveDays)
                        showReduceDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_reduce_confirm_btn")
                ) {
                    Text(
                        text = if (isAr) "خصم -$effectiveDays يوم" else "Deduct -${effectiveDays}d",
                        color = SignalAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showReduceDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // --- Dialog 4: Direct Notification to User ---
    if (showNotifyDialog) {
        var msgTitle by remember { mutableStateOf(if (isAr) "تنبيه من إدارة كار جو" else "Notice from Cargo Admin") }
        var msgBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNotifyDialog = false },
            containerColor = CoalSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AzureBlueGlow)
                    Text(
                        text = if (isAr) "إرسال رسالة لـ ${user.displayName}" else "Message ${user.displayName}",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = msgTitle,
                        onValueChange = { msgTitle = it.take(80) },
                        label = { Text(if (isAr) "عنوان الإشعار" else "Notification title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_direct_notif_title")
                    )
                    OutlinedTextField(
                        value = msgBody,
                        onValueChange = { msgBody = it.take(300) },
                        label = { Text(if (isAr) "نص الرسالة" else "Message body") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("admin_direct_notif_body")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = msgTitle.isNotBlank() && msgBody.isNotBlank(),
                    onClick = {
                        onSendNotification(targetId, user.displayName, msgTitle.trim(), msgBody.trim())
                        showNotifyDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_direct_notif_send_btn")
                ) {
                    Text(if (isAr) "إرسال الإشعار" else "Send Push", color = AzureBlueGlow, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifyDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // --- Dialog 5: Delete Account Confirmation ---
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CoalSurface,
            title = {
                Text(if (isAr) "حذف الحساب؟" else "Delete account?", color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Text(
                    if (isAr) "هيتم حذف بيانات حساب (${user.displayName}) وتعطيله داخل التطبيق. متأكد؟"
                    else "This disables and removes (${user.displayName})'s profile from Cargo. Continue?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteUser(targetId)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isAr) "تأكيد الحذف" else "Delete", color = SignalRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

@Composable
private fun ProfileStatBox(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CoalElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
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
private fun ProfileActionSquareButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    containerColor: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) containerColor else CoalElevated,
        border = BorderStroke(1.dp, if (enabled) accentColor.copy(alpha = 0.7f) else CoalBorder),
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .heightIn(min = 66.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accentColor else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) accentColor else TextSecondary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    canCopy: Boolean,
    copied: Boolean,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EmberOrangeGlow,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (canCopy) {
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = if (copied) SignalGreen else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
