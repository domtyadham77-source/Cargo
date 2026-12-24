package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import coil.compose.AsyncImage
import com.example.data.CaptainDocsStore
import com.example.data.PaymentMethod
import com.example.data.UserRole
import com.example.data.VehicleType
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

@Composable
fun EmberPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = EmberOrange,
    contentColor: Color = CoalVoid,
    testTag: String? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = CoalElevated,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmberOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = EmberOrangeGlow,
    testTag: String? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, if (enabled) CoalBorder else CoalCard),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RoleSwitcherPill(
    currentRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = com.example.ui.i18n.LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = CoalCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, CoalBorder),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoleTab(
                label = strings.rider,
                selected = currentRole == UserRole.RIDER,
                isDriver = false,
                onClick = { onSelectRole(UserRole.RIDER) },
                testTag = "role_switch_rider"
            )
            RoleTab(
                label = strings.driver,
                selected = currentRole == UserRole.DRIVER,
                isDriver = true,
                onClick = { onSelectRole(UserRole.DRIVER) },
                testTag = "role_switch_driver"
            )
        }
    }
}

@Composable
private fun RoleTab(
    label: String,
    selected: Boolean,
    isDriver: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg by animateColorAsState(if (selected) EmberOrange else Color.Transparent, label = "roleBg")
    val fg by animateColorAsState(if (selected) CoalVoid else MaterialTheme.colorScheme.onSurfaceVariant, label = "roleFg")

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isDriver) Icons.Rounded.DirectionsCar else Icons.Rounded.Person,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = EmberOrangeContainer,
    contentColor: Color = EmberOrangeGlow,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun AvatarBadge(
    name: String,
    photoUrl: String?,
    size: Dp = 44.dp,
    accentRing: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (accentRing) EmberOrangeContainer else CoalElevated),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        } else {
            val initials = name.trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "E" }
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = if (accentRing) EmberOrangeGlow else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun RatingInline(rating: Double, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = "Rating",
            tint = SignalAmber,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = "%.1f".format(rating),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun RouteSummaryBlock(
    pickupName: String,
    dropoffName: String,
    distanceKm: Double,
    etaMinutes: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = pickupName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Box(
            modifier = Modifier
                .padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
                .width(2.dp)
                .height(14.dp)
                .background(CoalBorder)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(EmberOrange)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = dropoffName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${"%.1f".format(distanceKm)} km · $etaMinutes min",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun VehiclePhotoThumb(
    vehiclePhotoData: String?,
    vehicleType: VehicleType,
    width: Dp = 76.dp,
    height: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(vehiclePhotoData) {
        CaptainDocsStore.decodeDataUriBitmap(vehiclePhotoData)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CoalElevated,
        border = BorderStroke(1.dp, CoalBorder),
        modifier = modifier.size(width = width, height = height)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = if (vehicleType == VehicleType.MOTORCYCLE) "Motorcycle photo" else "Vehicle photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = width, height = height)
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (vehicleType == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                    contentDescription = vehicleType.labelEn,
                    tint = EmberOrangeGlow,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun PaymentMethodBadge(
    paymentMethod: PaymentMethod,
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
    val label = if (isAr) paymentMethod.labelAr else paymentMethod.labelEn
    val (bg, fg) = when (paymentMethod) {
        PaymentMethod.CASH -> SignalGreenContainer to SignalGreen
        PaymentMethod.INSTAPAY -> AzureBlueContainer to AzureBlueGlow
        PaymentMethod.VODAFONE_CASH -> EmberOrangeContainer to EmberOrangeGlow
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (paymentMethod == PaymentMethod.CASH) Icons.Rounded.Payments else Icons.Rounded.AccountBalanceWallet,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CancelReasonDialog(
    defaultAccountName: String,
    isAr: Boolean,
    isBusy: Boolean,
    onConfirm: (accountName: String, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = if (isAr) {
        listOf("الكابتن اتأخر", "غيّرت رأيي", "الراكب لم يرد", "مشكلة في السعر", "طارئ شخصي")
    } else {
        listOf("Captain delayed", "Changed my mind", "No response", "Price mismatch", "Personal emergency")
    }
    var accountName by remember(defaultAccountName) { mutableStateOf(defaultAccountName) }
    var selectedPreset by remember { mutableStateOf("") }
    var customReason by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val finalReason = if (customReason.trim().isNotBlank()) customReason.trim() else selectedPreset

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoalSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SignalRed, modifier = Modifier.size(22.dp))
                Text(
                    text = if (isAr) "إلغاء الرحلة" else "Cancel Ride",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "لإتمام الإلغاء، اكتب اسم حسابك واذكر السبب وهيتم إرساله للإدارة:"
                    else "To cancel, enter your account name and reason. This is sent to Admin:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = accountName,
                    onValueChange = {
                        accountName = it.take(80)
                        validationError = null
                    },
                    label = { Text(if (isAr) "اسم حسابك *" else "Your account name *") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmberOrange,
                        unfocusedBorderColor = CoalBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("cancel_account_name_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val active = selectedPreset == preset && customReason.isBlank()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) SignalRedContainer else CoalCard,
                            border = BorderStroke(1.dp, if (active) SignalRed else CoalBorder),
                            onClick = {
                                selectedPreset = preset
                                customReason = ""
                                validationError = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) SignalRed else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = customReason,
                    onValueChange = {
                        customReason = it.take(240)
                        validationError = null
                    },
                    label = { Text(if (isAr) "سبب الإلغاء *" else "Reason for cancelling *") },
                    placeholder = { Text(if (isAr) "اشرح السبب..." else "Write reason...") },
                    minLines = 2,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalRed,
                        unfocusedBorderColor = CoalBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("cancel_reason_input")
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalRed
                    )
                }
            }
        },
        confirmButton = {
            EmberPrimaryButton(
                text = if (isAr) "تأكيد الإلغاء" else "Confirm Cancel",
                loading = isBusy,
                containerColor = SignalRed,
                contentColor = Color.White,
                testTag = "confirm_cancel_ride_button",
                onClick = {
                    when {
                        accountName.trim().length < 2 ->
                            validationError = if (isAr) "اكتب اسم حسابك الأول." else "Enter your account name."
                        finalReason.length < 3 ->
                            validationError = if (isAr) "اختر أو اكتب سبب الإلغاء." else "Choose or enter a reason."
                        else -> onConfirm(accountName.trim(), finalReason)
                    }
                }
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isAr) "رجوع" else "Back", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    )
}
