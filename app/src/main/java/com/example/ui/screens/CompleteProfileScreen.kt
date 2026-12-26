package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.ui.components.CaptainDocumentsSection
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.VehiclePhotoThumb
import com.example.ui.i18n.LanguageToggleButton
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.AzureBlueContainer
import com.example.ui.theme.AzureBlueGlow
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.CoalVoid
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Shown immediately after Google Sign-In when required profile fields are missing
 * (mobile number, full name, and for Captains: vehicle details + 5 verification docs).
 */
@Composable
fun CompleteProfileScreen(
    profile: UserProfile,
    email: String,
    docsStore: CaptainDocsStore,
    initialCaptainDocs: CaptainDocsSummary,
    isBusy: Boolean,
    onToggleLanguage: () -> Unit,
    onSubmit: (
        displayName: String,
        mobileNumber: String,
        selectedRole: UserRole,
        vehicleType: VehicleType,
        makeModel: String,
        color: String,
        plate: String,
        walletNumber: String,
        vehiclePhotoData: String,
        docsSummary: CaptainDocsSummary,
        onError: (String) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appLanguage = LocalAppLanguage.current
    val isAr = appLanguage.isRtl
    val strings = LocalAppStrings.current

    var selectedRole by remember(profile.preferredRole) {
        mutableStateOf(if (profile.roleEnum == UserRole.DRIVER || profile.captainAccountEnabled) UserRole.DRIVER else UserRole.RIDER)
    }
    var fullName by remember(profile.displayName) {
        val clean = profile.displayName.trim()
        mutableStateOf(if (clean == "Cargo User" || clean == "Cargo Rider") "" else clean)
    }
    var mobileNumber by remember(profile.mobileNumber) { mutableStateOf(profile.mobileNumber) }
    var vehicleType by remember(profile.vehicleType) { mutableStateOf(profile.vehicleTypeEnum) }
    var vehicleMakeModel by remember(profile.vehicleMakeModel) {
        val raw = profile.vehicleMakeModel.trim()
        mutableStateOf(if (raw == "Toyota Camry" || raw == "Motorcycle" || raw == "City Sedan") "" else raw)
    }
    var vehicleColor by remember(profile.vehicleColor) {
        val raw = profile.vehicleColor.trim()
        mutableStateOf(if (raw == "Black" && !profile.hasCompleteVehicleDetails) "" else raw)
    }
    var vehiclePlate by remember(profile.vehiclePlate) {
        val raw = profile.vehiclePlate.trim().uppercase()
        mutableStateOf(if (raw.startsWith("EMB-") && raw.length <= 7) "" else raw)
    }
    var walletNumber by remember(profile.walletNumber) { mutableStateOf(profile.walletNumber) }
    var vehiclePhotoData by remember(profile.vehiclePhotoData) { mutableStateOf(profile.vehiclePhotoData) }
    var captainDocs by remember(initialCaptainDocs) { mutableStateOf(initialCaptainDocs) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val vehiclePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                docsStore.encodeVehiclePhotoFromUri(context, uri)
                    .onSuccess { encoded ->
                        if (encoded.isNotBlank()) vehiclePhotoData = encoded
                    }
                    .onFailure {
                        errorMessage = if (isAr) "تعذّر قراءة صورة المركبة" else "Could not load vehicle photo."
                    }
            }
        }
    }

    val isCaptain = selectedRole == UserRole.DRIVER

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CoalVoid)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                )
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = LocalAppTheme.current.inAppLogoRes),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isAr) "كمّل بيانات حسابك" else "Complete your profile",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) "خطوة أخيرة قبل بدء استخدام Cargo" else "One quick step before using Cargo",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberOrangeGlow
                        )
                    }
                }
                LanguageToggleButton(
                    currentLanguage = appLanguage,
                    onToggle = onToggleLanguage
                )
            }

            // Linked Google email summary
            if (email.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoalElevated,
                    border = BorderStroke(1.dp, CoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Account Role Choice: Rider vs Captain
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isAr) "هتستخدم التطبيق كـ:" else "How will you use Cargo?",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoleChoiceCard(
                        title = strings.rider,
                        subtitle = if (isAr) "اطلب مشاوير" else "Book rides",
                        icon = Icons.Rounded.Person,
                        selected = !isCaptain,
                        accentColor = EmberOrange,
                        accentBg = EmberOrangeContainer,
                        testTag = "complete_profile_role_rider",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedRole = UserRole.RIDER
                            errorMessage = null
                        }
                    )
                    RoleChoiceCard(
                        title = strings.driver,
                        subtitle = if (isAr) "اقبل مشاوير واكسب" else "Drive & earn",
                        icon = Icons.Rounded.DirectionsCar,
                        selected = isCaptain,
                        accentColor = AzureBlue,
                        accentBg = AzureBlueContainer,
                        testTag = "complete_profile_role_captain",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedRole = UserRole.DRIVER
                            errorMessage = null
                        }
                    )
                }
            }

            // Main Form Card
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
                    ProfileInputField(
                        value = fullName,
                        onValueChange = { fullName = it.take(80) },
                        label = if (isAr) "الاسم بالكامل *" else "Full name *",
                        placeholder = if (isAr) "مثال: أحمد محمد علي" else "e.g. Ahmed Mohamed",
                        leadingIcon = Icons.Rounded.Person,
                        testTag = "complete_profile_name_input"
                    )

                    ProfileInputField(
                        value = mobileNumber,
                        onValueChange = {
                            mobileNumber = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(24)
                        },
                        label = if (isAr) "رقم الموبايل *" else "Mobile number *",
                        placeholder = "010xxxxxxxx",
                        leadingIcon = Icons.Rounded.Phone,
                        keyboardType = KeyboardType.Phone,
                        testTag = "complete_profile_mobile_input"
                    )

                    if (isCaptain) {
                        HorizontalDivider(color = CoalBorder)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = AzureBlueGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isAr) "بيانات المركبة والمستندات المطلوبة للكابتن" else "Required Captain vehicle & documents",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VehicleTypeChip(
                                label = if (isAr) VehicleType.CAR.labelAr else VehicleType.CAR.labelEn,
                                icon = Icons.Rounded.DirectionsCar,
                                selected = vehicleType == VehicleType.CAR,
                                testTag = "complete_profile_vehicle_car",
                                modifier = Modifier.weight(1f),
                                onClick = { vehicleType = VehicleType.CAR }
                            )
                            VehicleTypeChip(
                                label = if (isAr) VehicleType.MOTORCYCLE.labelAr else VehicleType.MOTORCYCLE.labelEn,
                                icon = Icons.Rounded.TwoWheeler,
                                selected = vehicleType == VehicleType.MOTORCYCLE,
                                testTag = "complete_profile_vehicle_moto",
                                modifier = Modifier.weight(1f),
                                onClick = { vehicleType = VehicleType.MOTORCYCLE }
                            )
                        }

                        ProfileInputField(
                            value = vehicleMakeModel,
                            onValueChange = { vehicleMakeModel = it.take(60) },
                            label = if (isAr) "نوع وموديل المركبة *" else "Vehicle make & model *",
                            placeholder = if (vehicleType == VehicleType.MOTORCYCLE) "Bajaj Boxer / Honda" else "Hyundai Elantra 2022",
                            leadingIcon = if (vehicleType == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                            testTag = "complete_profile_make_input"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileInputField(
                                value = vehicleColor,
                                onValueChange = { vehicleColor = it.take(30) },
                                label = if (isAr) "اللون *" else "Color *",
                                placeholder = if (isAr) "أسود" else "Black",
                                testTag = "complete_profile_color_input",
                                modifier = Modifier.weight(1f)
                            )
                            ProfileInputField(
                                value = vehiclePlate,
                                onValueChange = { vehiclePlate = it.uppercase().take(20) },
                                label = if (isAr) "رقم اللوحة *" else "Plate *",
                                placeholder = "ABC 1234",
                                testTag = "complete_profile_plate_input",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        ProfileInputField(
                            value = walletNumber,
                            onValueChange = { walletNumber = it.take(40) },
                            label = if (isAr) "رقم المحفظة / إنستاباي (اختياري)" else "Wallet / InstaPay (optional)",
                            placeholder = "010xxxxxxxx / user@instapay",
                            leadingIcon = Icons.Rounded.AccountBalanceWallet,
                            testTag = "complete_profile_wallet_input"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VehiclePhotoThumb(
                                vehiclePhotoData = vehiclePhotoData,
                                vehicleType = vehicleType,
                                width = 84.dp,
                                height = 56.dp
                            )
                            EmberOutlinedButton(
                                text = if (vehiclePhotoData.isNotBlank()) {
                                    if (isAr) "تغيير صورة المركبة ✓" else "Change vehicle photo ✓"
                                } else {
                                    if (isAr) "صورة المركبة (اختياري)" else "Vehicle photo (optional)"
                                },
                                onClick = {
                                    vehiclePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                testTag = "complete_profile_vehicle_photo_btn",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(color = CoalBorder)

                        CaptainDocumentsSection(
                            docsStore = docsStore,
                            summary = captainDocs,
                            onSummaryChanged = { updated ->
                                captainDocs = updated
                                errorMessage = null
                            }
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SignalRedContainer,
                            border = BorderStroke(1.dp, SignalRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = SignalRed,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    EmberPrimaryButton(
                        text = if (isAr) {
                            if (isCaptain) "حفظ بيانات الكابتن والمتابعة" else "حفظ البيانات والمتابعة"
                        } else {
                            if (isCaptain) "Save Captain Profile & Continue" else "Save Profile & Continue"
                        },
                        enabled = !isBusy,
                        loading = isBusy,
                        testTag = "complete_profile_submit_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        onClick = {
                            val cleanName = fullName.trim()
                            val cleanMobile = mobileNumber.trim()
                            val digits = cleanMobile.count { it.isDigit() }
                            if (cleanName.length < 3) {
                                errorMessage = if (isAr) "من فضلك اكتب اسمك بالكامل (3 أحرف على الأقل)." else "Please enter your full name (at least 3 characters)."
                                return@EmberPrimaryButton
                            }
                            if (digits < 10) {
                                errorMessage = if (isAr) "من فضلك أدخل رقم موبايل صحيح (10 أرقام على الأقل)." else "Please enter a valid mobile number (at least 10 digits)."
                                return@EmberPrimaryButton
                            }
                            if (isCaptain) {
                                if (vehicleMakeModel.trim().length < 3 || vehicleColor.trim().length < 2 || vehiclePlate.trim().length < 3) {
                                    errorMessage = if (isAr) "من فضلك أكمل نوع ولون ورقم لوحة المركبة." else "Please complete vehicle make/model, color, and plate number."
                                    return@EmberPrimaryButton
                                }
                                if (!captainDocs.allUploaded) {
                                    errorMessage = if (isAr) {
                                        "من فضلك ارفع جميع المستندات المطلوبة (${captainDocs.count}/5)."
                                    } else {
                                        "Please upload all 5 required documents (${captainDocs.count}/5)."
                                    }
                                    return@EmberPrimaryButton
                                }
                            }
                            errorMessage = null
                            onSubmit(
                                cleanName,
                                cleanMobile,
                                selectedRole,
                                vehicleType,
                                vehicleMakeModel.trim(),
                                vehicleColor.trim(),
                                vehiclePlate.trim().uppercase(),
                                walletNumber.trim(),
                                vehiclePhotoData,
                                captainDocs
                            ) { msg -> errorMessage = msg }
                        }
                    )
                }
            }

            TextButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("complete_profile_sign_out_button")
            ) {
                Text(
                    text = if (isAr) "تسجيل الخروج واستخدام حساب آخر" else "Sign out and use another account",
                    color = TextSecondary
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RoleChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    accentBg: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentBg else CoalCard,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accentColor else CoalBorder),
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) accentColor else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun VehicleTypeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) AzureBlueContainer else CoalElevated,
        border = BorderStroke(1.dp, if (selected) AzureBlue else CoalBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) AzureBlueGlow else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) AzureBlueGlow else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ProfileInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = TextSecondary.copy(alpha = 0.6f)) },
        leadingIcon = if (leadingIcon != null) {
            { Icon(leadingIcon, contentDescription = null, tint = TextSecondary) }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = CoalBorder,
            focusedContainerColor = CoalElevated,
            unfocusedContainerColor = CoalElevated,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = EmberOrangeGlow,
            unfocusedLabelColor = TextSecondary
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
