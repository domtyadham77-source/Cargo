package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.R
import com.example.data.ADMIN_SUPPORT_PHONE
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.EmberRepository
import com.example.data.RolePreferences
import com.example.data.UserRole
import com.example.data.VehicleType
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.PhotoCamera
import com.example.ui.components.CaptainDocumentsSection
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.VehiclePhotoThumb
import com.example.ui.i18n.LanguageToggleButton
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.LocalMotionConfig
import com.example.ui.theme.pressBounce
import com.example.ui.theme.AzureBlue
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
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

private enum class AuthTab { LOGIN, REGISTER }
private enum class LoginMethod { MOBILE, EMAIL }

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    isOnline: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val rolePreferences = remember { RolePreferences(context.applicationContext) }
    val docsStore = remember { CaptainDocsStore(context.applicationContext) }
    val appLanguage = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val motionConfig = LocalMotionConfig.current

    var selectedRole by remember { mutableStateOf(UserRole.RIDER) }
    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var loginMethod by remember { mutableStateOf(LoginMethod.EMAIL) }

    // Login fields
    var loginMobile by remember { mutableStateOf("") }
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Shared Create Account fields — 3-part name, mobile, email, password
    var firstName by remember { mutableStateOf("") }
    var middleName by remember { mutableStateOf("") }
    var thirdName by remember { mutableStateOf("") }
    var regMobile by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regConfirmPasswordVisible by remember { mutableStateOf(false) }

    // Captain-only Vehicle fields & 5 Document Uploads
    var vehicleType by remember { mutableStateOf(VehicleType.CAR) }
    var vehicleMakeModel by remember { mutableStateOf("") }
    var vehicleColor by remember { mutableStateOf("") }
    var vehiclePlate by remember { mutableStateOf("") }
    var walletNumber by remember { mutableStateOf("") }
    var vehiclePhotoData by remember { mutableStateOf("") }
    var captainDocs by remember { mutableStateOf(CaptainDocsSummary()) }

    var isGoogleLoading by remember { mutableStateOf(false) }
    var isEmailAuthLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var providerNotice by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val vehiclePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                docsStore.encodeVehiclePhotoFromUri(context, uri)
                    .onSuccess { encoded ->
                        if (encoded.isNotBlank()) {
                            vehiclePhotoData = encoded
                            errorMessage = null
                        }
                    }
                    .onFailure {
                        errorMessage = if (appLanguage.isRtl) "تعذر قراءة صورة المركبة" else "Could not load vehicle photo."
                    }
            }
        }
    }

    LaunchedEffect(Unit) {
        val lastRole = rolePreferences.roleFlow.firstOrNull()
        if (lastRole != null) selectedRole = lastRole
        captainDocs = docsStore.loadSummary()
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(isOnline) {
        if (!isOnline && (isGoogleLoading || isEmailAuthLoading)) {
            isGoogleLoading = false
            isEmailAuthLoading = false
            errorMessage = if (appLanguage.isRtl) {
                "النت قطع! تم إيقاف التسجيل عشان ما يحصلش تحميل."
            } else {
                "Connection lost — sign-in stopped."
            }
        }
    }

    fun persistDraftIfPresent() {
        val fullName = listOf(firstName, middleName, thirdName)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        val mobile = if (activeTab == AuthTab.REGISTER) regMobile.trim() else loginMobile.trim()
        val docsCount = if (selectedRole == UserRole.DRIVER) captainDocs.count else 0
        scope.launch {
            if (fullName.isNotEmpty() || mobile.isNotEmpty() || (selectedRole == UserRole.DRIVER && (vehicleMakeModel.isNotBlank() || walletNumber.isNotBlank() || vehiclePhotoData.isNotBlank() || docsCount > 0))) {
                rolePreferences.savePendingProfile(
                    fullName = fullName,
                    mobileNumber = mobile,
                    role = selectedRole,
                    vehicleMakeModel = if (selectedRole == UserRole.DRIVER) vehicleMakeModel else "",
                    vehicleColor = if (selectedRole == UserRole.DRIVER) vehicleColor else "",
                    vehiclePlate = if (selectedRole == UserRole.DRIVER) vehiclePlate else "",
                    docsUploadedCount = docsCount,
                    vehicleType = if (selectedRole == UserRole.DRIVER) vehicleType else VehicleType.CAR,
                    walletNumber = if (selectedRole == UserRole.DRIVER) walletNumber.trim() else "",
                    vehiclePhotoData = if (selectedRole == UserRole.DRIVER) vehiclePhotoData else ""
                )
            } else {
                rolePreferences.saveRole(selectedRole)
            }
        }
    }

    val isCaptain = selectedRole == UserRole.DRIVER

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CoalVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_hero),
            contentDescription = strings.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x66121214), Color(0xCC121214), CoalVoid)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand Header + Arabic/English RTL Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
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
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.brandTagline,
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

            // OUTSIDE Role Selection: Rider (راكب) vs Captain (كابتن)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.chooseAccountType,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutsideRoleCard(
                        title = strings.rider,
                        subtitle = strings.riderSubtitle,
                        icon = Icons.Rounded.Person,
                        selected = !isCaptain,
                        testTag = "outside_role_rider",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedRole = UserRole.RIDER
                            errorMessage = null
                            providerNotice = null
                            scope.launch { rolePreferences.saveRole(UserRole.RIDER) }
                        }
                    )
                    OutsideRoleCard(
                        title = strings.captain,
                        subtitle = strings.captainSubtitle,
                        icon = Icons.Rounded.DirectionsCar,
                        selected = isCaptain,
                        testTag = "outside_role_captain",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedRole = UserRole.DRIVER
                            errorMessage = null
                            providerNotice = null
                            scope.launch { rolePreferences.saveRole(UserRole.DRIVER) }
                        }
                    )
                }
            }

            // Adapted Headline
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = when {
                        activeTab == AuthTab.LOGIN && isCaptain -> strings.captainSignInTitle
                        activeTab == AuthTab.LOGIN -> strings.riderSignInTitle
                        isCaptain -> strings.joinCaptainTitle
                        else -> strings.createRiderTitle
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        activeTab == AuthTab.LOGIN && isCaptain -> strings.captainSignInSub
                        activeTab == AuthTab.LOGIN -> strings.riderSignInSub
                        isCaptain -> strings.captainRegisterSub
                        else -> strings.riderRegisterSub
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Segmented Auth Tabs (Sign In / New Account)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CoalCard,
                border = BorderStroke(1.dp, CoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    AuthSegmentButton(
                        label = strings.signIn,
                        selected = activeTab == AuthTab.LOGIN,
                        testTag = "auth_tab_login",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            activeTab = AuthTab.LOGIN
                            errorMessage = null
                            providerNotice = null
                        }
                    )
                    AuthSegmentButton(
                        label = strings.newAccount,
                        selected = activeTab == AuthTab.REGISTER,
                        testTag = "auth_tab_register",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            activeTab = AuthTab.REGISTER
                            errorMessage = null
                            providerNotice = null
                        }
                    )
                }
            }

            // Main Form Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CoalSurface,
                border = BorderStroke(1.dp, if (isCaptain) EmberOrange.copy(alpha = 0.4f) else CoalBorder),
                shadowElevation = motionConfig.elevation(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = activeTab to selectedRole,
                    transitionSpec = { motionConfig.tabTransform() },
                    label = "authFormSwitch"
                ) { (tab, role) ->
                    val captainForm = role == UserRole.DRIVER
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (tab == AuthTab.LOGIN) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MethodToggleChip(
                                    label = strings.mobile,
                                    icon = Icons.Rounded.Phone,
                                    selected = loginMethod == LoginMethod.MOBILE,
                                    testTag = "login_method_mobile",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        loginMethod = LoginMethod.MOBILE
                                        errorMessage = null
                                    }
                                )
                                MethodToggleChip(
                                    label = strings.email,
                                    icon = Icons.Rounded.Email,
                                    selected = loginMethod == LoginMethod.EMAIL,
                                    testTag = "login_method_email",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        loginMethod = LoginMethod.EMAIL
                                        errorMessage = null
                                    }
                                )
                            }

                            if (loginMethod == LoginMethod.MOBILE) {
                                EmberAuthField(
                                    value = loginMobile,
                                    onValueChange = {
                                        loginMobile = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(24)
                                    },
                                    label = strings.mobileNumber,
                                    placeholder = "+20 100 000 0000",
                                    leadingIcon = Icons.Rounded.Phone,
                                    keyboardType = KeyboardType.Phone,
                                    testTag = "login_mobile_input"
                                )
                            } else {
                                EmberAuthField(
                                    value = loginEmail,
                                    onValueChange = { loginEmail = it.take(100) },
                                    label = strings.emailAddress,
                                    placeholder = "you@example.com",
                                    leadingIcon = Icons.Rounded.Email,
                                    keyboardType = KeyboardType.Email,
                                    testTag = "login_email_input"
                                )
                            }

                            EmberPasswordField(
                                value = loginPassword,
                                onValueChange = { loginPassword = it.take(64) },
                                label = strings.password,
                                visible = loginPasswordVisible,
                                onToggleVisible = { loginPasswordVisible = !loginPasswordVisible },
                                testTag = "login_password_input"
                            )

                            EmberPrimaryButton(
                                text = if (captainForm) strings.signInAsCaptain else strings.signInAsRider,
                                enabled = !isEmailAuthLoading && !isGoogleLoading,
                                loading = isEmailAuthLoading,
                                testTag = "login_submit_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    errorMessage = null
                                    providerNotice = null
                                    if (!isOnline) {
                                        errorMessage = if (appLanguage.isRtl) {
                                            "النت مقطوع — اتأكد من الاتصال قبل تسجيل الدخول."
                                        } else {
                                            "Internet disconnected — reconnect before signing in."
                                        }
                                        return@EmberPrimaryButton
                                    }
                                    if (loginMethod == LoginMethod.MOBILE) {
                                        if (loginMobile.filter { it.isDigit() }.length < 10) {
                                            errorMessage = if (appLanguage.isRtl) {
                                                "من فضلك أدخل رقم موبايل صحيح (10 أرقام على الأقل)."
                                            } else {
                                                "Enter a valid mobile number (at least 10 digits)."
                                            }
                                            return@EmberPrimaryButton
                                        }
                                        providerNotice = if (appLanguage.isRtl) {
                                            "تسجيل الدخول بكلمة المرور متاح عن طريق «البريد الإلكتروني». اختر البريد الإلكتروني بالأعلى أو اضغط المتابعة بجوجل بالأسفل."
                                        } else {
                                            "Password login works with Email. Switch to the Email tab above or tap Continue with Google below."
                                        }
                                        return@EmberPrimaryButton
                                    }
                                    val cleanEmail = loginEmail.trim()
                                    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                        errorMessage = if (appLanguage.isRtl) {
                                            "من فضلك أدخل بريد إلكتروني صحيح."
                                        } else {
                                            "Enter a valid email address."
                                        }
                                        return@EmberPrimaryButton
                                    }
                                    if (loginPassword.length < 6) {
                                        errorMessage = if (appLanguage.isRtl) {
                                            "كلمة المرور لازم تكون 6 أحرف على الأقل."
                                        } else {
                                            "Password must be at least 6 characters."
                                        }
                                        return@EmberPrimaryButton
                                    }
                                    isEmailAuthLoading = true
                                    scope.launch {
                                        try {
                                            rolePreferences.clearPendingProfile()
                                            rolePreferences.saveRole(role)
                                            Firebase.auth.signInWithEmailAndPassword(cleanEmail, loginPassword).await()
                                            isEmailAuthLoading = false
                                            onAuthSuccess()
                                        } catch (e: CancellationException) {
                                            isEmailAuthLoading = false
                                            throw e
                                        } catch (e: Exception) {
                                            isEmailAuthLoading = false
                                            errorMessage = friendlyFirebaseAuthError(e, appLanguage.isRtl)
                                        }
                                    }
                                }
                            )

                            TextButton(
                                onClick = { showRecoveryDialog = true },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .heightIn(min = 48.dp)
                                    .testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = if (appLanguage.isRtl) "نسيت كلمة المرور؟" else "Forgot Password?",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AzureBlueGlow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            // --- NEW ACCOUNT (RIDER OR CAPTAIN) ---
                            Text(
                                text = strings.fullNameHeader,
                                style = MaterialTheme.typography.labelMedium,
                                color = EmberOrangeGlow
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EmberAuthField(
                                    value = firstName,
                                    onValueChange = { firstName = it.take(26) },
                                    label = strings.firstName,
                                    placeholder = strings.firstName,
                                    leadingIcon = Icons.Rounded.Person,
                                    testTag = "reg_first_name_input",
                                    modifier = Modifier.weight(1f)
                                )
                                EmberAuthField(
                                    value = middleName,
                                    onValueChange = { middleName = it.take(26) },
                                    label = strings.middleName,
                                    placeholder = strings.middleName,
                                    testTag = "reg_middle_name_input",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            EmberAuthField(
                                value = thirdName,
                                onValueChange = { thirdName = it.take(26) },
                                label = strings.thirdName,
                                placeholder = strings.thirdName,
                                leadingIcon = Icons.Rounded.Person,
                                testTag = "reg_third_name_input"
                            )

                            EmberAuthField(
                                value = regMobile,
                                onValueChange = {
                                    regMobile = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(24)
                                },
                                label = strings.mobileNumber,
                                placeholder = "+20 100 000 0000",
                                leadingIcon = Icons.Rounded.Phone,
                                keyboardType = KeyboardType.Phone,
                                testTag = "reg_mobile_input"
                            )

                            EmberAuthField(
                                value = regEmail,
                                onValueChange = { regEmail = it.take(100) },
                                label = strings.emailAddress,
                                placeholder = "you@example.com",
                                leadingIcon = Icons.Rounded.Email,
                                keyboardType = KeyboardType.Email,
                                testTag = "reg_email_input"
                            )

                            EmberPasswordField(
                                value = regPassword,
                                onValueChange = { regPassword = it.take(64) },
                                label = strings.createPassword,
                                visible = regPasswordVisible,
                                onToggleVisible = { regPasswordVisible = !regPasswordVisible },
                                testTag = "reg_password_input"
                            )

                            EmberPasswordField(
                                value = regConfirmPassword,
                                onValueChange = { regConfirmPassword = it.take(64) },
                                label = if (appLanguage.isRtl) "تأكيد كلمة المرور" else "Confirm Password",
                                visible = regConfirmPasswordVisible,
                                onToggleVisible = { regConfirmPasswordVisible = !regConfirmPasswordVisible },
                                testTag = "reg_confirm_password_input"
                            )

                            Text(
                                text = strings.passwordHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )

                            if (captainForm) {
                                HorizontalDivider(color = CoalBorder, modifier = Modifier.padding(vertical = 4.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (vehicleType == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                        contentDescription = strings.vehicleDetails,
                                        tint = EmberOrangeGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.vehicleDetails,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Vehicle Type Selector: Car vs Motorcycle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MethodToggleChip(
                                        label = if (appLanguage.isRtl) VehicleType.CAR.labelAr else VehicleType.CAR.labelEn,
                                        icon = Icons.Rounded.DirectionsCar,
                                        selected = vehicleType == VehicleType.CAR,
                                        testTag = "captain_vehicle_type_car",
                                        modifier = Modifier.weight(1f),
                                        onClick = { vehicleType = VehicleType.CAR }
                                    )
                                    MethodToggleChip(
                                        label = if (appLanguage.isRtl) VehicleType.MOTORCYCLE.labelAr else VehicleType.MOTORCYCLE.labelEn,
                                        icon = Icons.Rounded.TwoWheeler,
                                        selected = vehicleType == VehicleType.MOTORCYCLE,
                                        testTag = "captain_vehicle_type_motorcycle",
                                        modifier = Modifier.weight(1f),
                                        onClick = { vehicleType = VehicleType.MOTORCYCLE }
                                    )
                                }

                                EmberAuthField(
                                    value = vehicleMakeModel,
                                    onValueChange = { vehicleMakeModel = it.take(60) },
                                    label = strings.carMakeModel,
                                    placeholder = if (vehicleType == VehicleType.MOTORCYCLE) "e.g. Bajaj Boxer / Honda" else "e.g. Hyundai Elantra 2022",
                                    leadingIcon = if (vehicleType == VehicleType.MOTORCYCLE) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                                    testTag = "captain_vehicle_model_input"
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EmberAuthField(
                                        value = vehicleColor,
                                        onValueChange = { vehicleColor = it.take(30) },
                                        label = strings.carColor,
                                        placeholder = "Black",
                                        testTag = "captain_vehicle_color_input",
                                        modifier = Modifier.weight(1f)
                                    )
                                    EmberAuthField(
                                        value = vehiclePlate,
                                        onValueChange = { vehiclePlate = it.uppercase().take(20) },
                                        label = strings.carPlate,
                                        placeholder = "ABC 1234",
                                        testTag = "captain_vehicle_plate_input",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                EmberAuthField(
                                    value = walletNumber,
                                    onValueChange = { walletNumber = it.take(40) },
                                    label = if (appLanguage.isRtl) "رقم المحفظة / إنستاباي" else "Wallet / InstaPay number",
                                    placeholder = "010xxxxxxxx / user@instapay",
                                    leadingIcon = Icons.Rounded.AccountBalanceWallet,
                                    testTag = "captain_wallet_input"
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VehiclePhotoThumb(
                                        vehiclePhotoData = vehiclePhotoData,
                                        vehicleType = vehicleType,
                                        width = 86.dp,
                                        height = 56.dp
                                    )
                                    EmberOutlinedButton(
                                        text = if (vehiclePhotoData.isNotBlank()) {
                                            if (appLanguage.isRtl) "تغيير صورة المركبة ✓" else "Change vehicle photo ✓"
                                        } else {
                                            if (appLanguage.isRtl) "صورة المركبة (تظهر للراكب)" else "Vehicle photo (optional)"
                                        },
                                        onClick = {
                                            vehiclePhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        testTag = "captain_vehicle_photo_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(color = CoalBorder, modifier = Modifier.padding(vertical = 4.dp))

                                CaptainDocumentsSection(
                                    docsStore = docsStore,
                                    summary = captainDocs,
                                    onSummaryChanged = { updated ->
                                        captainDocs = updated
                                        errorMessage = null
                                    }
                                )
                            }

                            EmberPrimaryButton(
                                text = if (captainForm) strings.submitCaptainBtn else strings.createRiderBtn,
                                enabled = !isEmailAuthLoading && !isGoogleLoading,
                                loading = isEmailAuthLoading,
                                testTag = "register_submit_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    errorMessage = null
                                    providerNotice = null
                                    val isRtl = appLanguage.isRtl
                                    if (!isOnline) {
                                        errorMessage = if (isRtl) {
                                            "النت مقطوع — اتأكد من الاتصال قبل إنشاء الحساب."
                                        } else {
                                            "Internet disconnected — reconnect before creating an account."
                                        }
                                        return@EmberPrimaryButton
                                    }
                                    when {
                                        firstName.trim().length < 2 ->
                                            errorMessage = if (isRtl) "من فضلك اكتب الاسم الأول." else "Enter your first name."
                                        middleName.trim().length < 2 ->
                                            errorMessage = if (isRtl) "من فضلك اكتب الاسم الأوسط." else "Enter your middle (second) name."
                                        thirdName.trim().length < 2 ->
                                            errorMessage = if (isRtl) "من فضلك اكتب الاسم الثالث / العائلة." else "Enter your third (family) name."
                                        regMobile.count { it.isDigit() } < 10 ->
                                            errorMessage = if (isRtl) "من فضلك أدخل رقم موبايل صحيح (10 أرقام على الأقل)." else "Enter a valid mobile number (at least 10 digits)."
                                        !android.util.Patterns.EMAIL_ADDRESS.matcher(regEmail.trim()).matches() ->
                                            errorMessage = if (isRtl) "من فضلك أدخل بريد إلكتروني صحيح." else "Enter a valid email address."
                                        regPassword.length < 6 ->
                                            errorMessage = if (isRtl) {
                                                "كلمة المرور لازم تكون 6 أحرف على الأقل."
                                            } else {
                                                "Password must be at least 6 characters."
                                            }
                                        regConfirmPassword != regPassword ->
                                            errorMessage = if (isRtl) {
                                                "كلمتا المرور غير متطابقتين."
                                            } else {
                                                "Passwords do not match."
                                            }
                                        captainForm && vehicleMakeModel.trim().length < 3 ->
                                            errorMessage = if (isRtl) "من فضلك اكتب نوع وموديل المركبة." else "Enter your car make & model."
                                        captainForm && vehicleColor.trim().length < 2 ->
                                            errorMessage = if (isRtl) "من فضلك اكتب لون المركبة." else "Enter your car color."
                                        captainForm && vehiclePlate.trim().length < 3 ->
                                            errorMessage = if (isRtl) "من فضلك اكتب رقم لوحة المركبة." else "Enter your car plate number."
                                        captainForm && !captainDocs.allUploaded ->
                                            errorMessage = if (isRtl) {
                                                "من فضلك ارفع جميع صور مستندات الكابتن (${captainDocs.count}/5)."
                                            } else {
                                                "Please upload all 5 Captain photos (Selfie, ID front/back, License front/back) — ${captainDocs.count}/5 uploaded."
                                            }
                                        else -> {
                                            val fullName = listOf(firstName, middleName, thirdName)
                                                .map { it.trim() }
                                                .filter { it.isNotEmpty() }
                                                .joinToString(" ")
                                            val cleanEmail = regEmail.trim()
                                            isEmailAuthLoading = true
                                            scope.launch {
                                                try {
                                                    // Persist profile draft BEFORE creating auth account so EmberViewModel.init always reads complete fields.
                                                    rolePreferences.savePendingProfile(
                                                        fullName = fullName,
                                                        mobileNumber = regMobile.trim(),
                                                        role = role,
                                                        vehicleMakeModel = if (captainForm) vehicleMakeModel.trim() else "",
                                                        vehicleColor = if (captainForm) vehicleColor.trim() else "",
                                                        vehiclePlate = if (captainForm) vehiclePlate.trim().uppercase() else "",
                                                        docsUploadedCount = if (captainForm) captainDocs.count else 0,
                                                        vehicleType = if (captainForm) vehicleType else VehicleType.CAR,
                                                        walletNumber = if (captainForm) walletNumber.trim() else "",
                                                        vehiclePhotoData = if (captainForm) vehiclePhotoData else ""
                                                    )
                                                    val authResult = Firebase.auth
                                                        .createUserWithEmailAndPassword(cleanEmail, regPassword)
                                                        .await()
                                                    runCatching {
                                                        authResult.user?.updateProfile(
                                                            userProfileChangeRequest { displayName = fullName }
                                                        )?.await()
                                                    }
                                                    isEmailAuthLoading = false
                                                    onAuthSuccess()
                                                } catch (e: CancellationException) {
                                                    isEmailAuthLoading = false
                                                    throw e
                                                } catch (e: Exception) {
                                                    isEmailAuthLoading = false
                                                    errorMessage = friendlyFirebaseAuthError(e, isRtl)
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        // Validation Error Banner
                        AnimatedVisibility(visible = errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SignalRedContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Honest Firebase Provider Notice
                        AnimatedVisibility(visible = providerNotice != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SignalAmberContainer,
                                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = "Setup info",
                                        tint = SignalAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = providerNotice.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Divider
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = CoalBorder)
                            Text(
                                text = strings.orDivider,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = CoalBorder)
                        }

                        // Working Google Sign-In CTA
                        EmberOutlinedButton(
                            text = if (isGoogleLoading) strings.connectingGoogle
                            else if (captainForm) strings.continueGoogleCaptain else strings.continueGoogleRider,
                            enabled = !isGoogleLoading && !isEmailAuthLoading,
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            testTag = "google_sign_in_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (!isOnline) {
                                    errorMessage = if (appLanguage.isRtl) {
                                        "النت مقطوع — اتأكد من الاتصال قبل تسجيل الدخول."
                                    } else {
                                        "Internet disconnected — reconnect before signing in."
                                    }
                                    return@EmberOutlinedButton
                                }
                                errorMessage = null
                                persistDraftIfPresent()
                                isGoogleLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isGoogleLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isGoogleLoading = false
                                        errorMessage = msg
                                    },
                                    onAuthCancelled = {
                                        isGoogleLoading = false
                                    },
                                    scope = scope
                                )
                            }
                        )
                    }
                }
            }

            // Bottom helper toggle link
            Text(
                text = if (activeTab == AuthTab.LOGIN) strings.switchToRegisterHint else strings.switchToLoginHint,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        activeTab = if (activeTab == AuthTab.LOGIN) AuthTab.REGISTER else AuthTab.LOGIN
                        errorMessage = null
                        providerNotice = null
                    }
                    .padding(vertical = 8.dp)
            )

            Text(
                text = if (appLanguage.isRtl) "سياسة الخصوصية وأمان البيانات والشروط" else "Privacy Policy, Data Safety & Terms",
                style = MaterialTheme.typography.labelMedium,
                color = EmberOrangeGlow,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { showPrivacyDialog = true }
                    .padding(vertical = 12.dp)
                    .testTag("auth_privacy_policy_button")
            )
        }
    }

    if (showRecoveryDialog) {
        PasswordRecoveryDialog(
            isRtl = appLanguage.isRtl,
            initialContact = if (loginMethod == LoginMethod.EMAIL) loginEmail else loginMobile,
            onDismiss = { showRecoveryDialog = false }
        )
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            isAr = appLanguage.isRtl,
            onDismiss = { showPrivacyDialog = false }
        )
    }
}

private fun friendlyFirebaseAuthError(error: Exception, isRtl: Boolean): String = when (error) {
    is FirebaseAuthUserCollisionException -> if (isRtl) {
        "البريد الإلكتروني ده مسجل بالفعل (ممكن يكون عن طريق جوجل). جرّب «تسجيل الدخول» أو «المتابعة بجوجل»."
    } else {
        "This email is already registered (possibly with Google). Try Sign In or Continue with Google."
    }
    is FirebaseAuthWeakPasswordException -> if (isRtl) {
        "كلمة المرور ضعيفة، استخدم 6 أحرف أو أرقام على الأقل."
    } else {
        "Password is too weak. Use at least 6 characters."
    }
    is FirebaseAuthInvalidUserException -> if (isRtl) {
        "مفيش حساب مسجل بالبريد الإلكتروني ده."
    } else {
        "No account found with this email address."
    }
    is FirebaseAuthInvalidCredentialsException -> if (isRtl) {
        "البريد الإلكتروني أو كلمة المرور غير صحيحة."
    } else {
        "Invalid email address or password."
    }
    is FirebaseNetworkException -> if (isRtl) {
        "مشكلة في الاتصال بالإنترنت، حاول مرة أخرى."
    } else {
        "Network error. Check your internet connection and try again."
    }
    is FirebaseAuthException -> when (error.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" -> if (isRtl) {
            "تسجيل الدخول بالبريد الإلكتروني وكلمة المرور غير مفعّل في Firebase Console."
        } else {
            "Email/Password sign-in is disabled in Firebase Console."
        }
        "ERROR_USER_DISABLED" -> if (isRtl) {
            "الحساب ده موقوف حالياً. تواصل مع الدعم."
        } else {
            "This account has been disabled. Contact support."
        }
        "ERROR_TOO_MANY_REQUESTS" -> if (isRtl) {
            "محاولات كتير، استنى شوية وجرب تاني."
        } else {
            "Too many attempts. Please wait a moment and try again."
        }
        else -> error.localizedMessage ?: if (isRtl) "تعذّر إتمام العملية، حاول مرة أخرى." else "Authentication failed. Please try again."
    }
    else -> error.localizedMessage ?: if (isRtl) "تعذّر إتمام العملية، حاول مرة أخرى." else "Authentication failed. Please try again."
}

@Composable
private fun PasswordRecoveryDialog(
    isRtl: Boolean,
    initialContact: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val repository = remember { EmberRepository(context.applicationContext) }

    var contact by remember { mutableStateOf(initialContact) }
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var isWorking by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoalSurface,
        title = {
            Text(
                text = if (isRtl) "استعادة كلمة المرور" else "Password Recovery",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CoalCard,
                    border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isRtl) "تواصل مع الأدمن على الرقم ده لتأكيد هويتك واستلام كود مؤقت (15 حرف ورقم):"
                            else "Contact Admin to verify your identity and receive a 15-character temporary code:",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = ADMIN_SUPPORT_PHONE,
                            style = MaterialTheme.typography.titleLarge,
                            color = EmberOrangeGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EmberOutlinedButton(
                                text = if (isRtl) "اتصال" else "Call",
                                accentColor = SignalGreen,
                                testTag = "recovery_call_admin_button",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ADMIN_SUPPORT_PHONE"))
                                    runCatching { context.startActivity(dial) }
                                }
                            )
                            EmberOutlinedButton(
                                text = if (isRtl) "نسخ الرقم" else "Copy",
                                accentColor = MaterialTheme.colorScheme.onSurface,
                                testTag = "recovery_copy_admin_button",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    clipboard.setText(AnnotatedString(ADMIN_SUPPORT_PHONE))
                                    statusMsg = if (isRtl) "تم نسخ الرقم $ADMIN_SUPPORT_PHONE" else "Copied $ADMIN_SUPPORT_PHONE"
                                    isSuccess = true
                                }
                            )
                        }
                    }
                }

                EmberAuthField(
                    value = contact,
                    onValueChange = { contact = it.take(100) },
                    label = if (isRtl) "رقم الموبايل أو الإيميل" else "Phone or Email",
                    placeholder = "010... / you@example.com",
                    leadingIcon = Icons.Rounded.Phone,
                    testTag = "recovery_contact_input"
                )
                EmberAuthField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(15) },
                    label = if (isRtl) "كود الاستعادة (15 حرف ورقم)" else "15-Char Recovery Code",
                    placeholder = "XXXXXXXXXXXXXXX",
                    leadingIcon = Icons.Rounded.Lock,
                    testTag = "recovery_code_input"
                )
                EmberAuthField(
                    value = newPassword,
                    onValueChange = { newPassword = it.take(64) },
                    label = if (isRtl) "كلمة المرور الجديدة" else "New Password",
                    placeholder = "••••••",
                    leadingIcon = Icons.Rounded.Lock,
                    testTag = "recovery_new_password_input"
                )

                Text(
                    text = if (isRtl) {
                        "ملاحظة أمان: الكود بيتحقق من هويتك ويُسجّل مرة واحدة فقط. لتحديث كلمة مرور Firebase Auth فعلياً يلزم رابط الإيميل الرسمي بالأسفل أو Google Sign-In."
                    } else {
                        "Security note: Your code verifies identity and burns once in Cargo. To update an actual Firebase Auth password, use the email reset link below or Google Sign-In."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                if (statusMsg != null) {
                    Text(
                        text = statusMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSuccess) SignalGreen else MaterialTheme.colorScheme.error
                    )
                }

                if (android.util.Patterns.EMAIL_ADDRESS.matcher(contact.trim()).matches()) {
                    EmberOutlinedButton(
                        text = if (isRtl) "إرسال رابط إعادة تعيين عبر الإيميل" else "Send Firebase Reset Email",
                        enabled = !isWorking,
                        accentColor = SignalGreen,
                        testTag = "recovery_send_reset_email_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                isWorking = true
                                runCatching {
                                    Firebase.auth.sendPasswordResetEmail(contact.trim()).await()
                                }.onSuccess {
                                    isSuccess = true
                                    statusMsg = if (isRtl) "تم إرسال رابط تغيير كلمة المرور على إيميلك." else "Reset email sent."
                                }.onFailure { err ->
                                    isSuccess = false
                                    statusMsg = err.localizedMessage ?: "Failed to send reset email."
                                }
                                isWorking = false
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            EmberPrimaryButton(
                text = if (isRtl) "تفعيل الكود" else "Verify Code",
                loading = isWorking,
                testTag = "recovery_verify_code_button",
                onClick = {
                    val cleanCode = code.trim().uppercase()
                    when {
                        contact.trim().length < 3 -> {
                            isSuccess = false
                            statusMsg = if (isRtl) "أدخل رقم الموبايل أو الإيميل." else "Enter phone or email."
                        }
                        cleanCode.length != 15 -> {
                            isSuccess = false
                            statusMsg = if (isRtl) "الكود لازم يكون 15 حرف ورقم بالضبط." else "Code must be 15 characters."
                        }
                        newPassword.length < 6 -> {
                            isSuccess = false
                            statusMsg = if (isRtl) "كلمة المرور الجديدة لازم 6 أحرف على الأقل." else "New password must be 6+ chars."
                        }
                        else -> scope.launch {
                            isWorking = true
                            val res = repository.redeemRecoveryCode(cleanCode, contact.trim())
                            isWorking = false
                            res.onSuccess {
                                isSuccess = true
                                statusMsg = if (isRtl) {
                                    "تم التحقق من الكود واستخدامه بنجاح! يمكنك الآن إرسال رابط التغيير للإيميل أو تسجيل الدخول بـ Google."
                                } else {
                                    "Code verified and redeemed! Use the email reset link or sign in with Google."
                                }
                            }.onFailure { err ->
                                isSuccess = false
                                statusMsg = err.localizedMessage ?: "Invalid or expired code."
                            }
                        }
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (isRtl) "إغلاق" else "Close", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    )
}

@Composable
private fun OutsideRoleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        if (selected) EmberOrangeContainer else CoalCard,
        label = "roleCardBg"
    )
    val border by animateColorAsState(
        if (selected) EmberOrange else CoalBorder,
        label = "roleCardBorder"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, border),
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 78.dp)
            .pressBounce(pressedScale = 0.96f)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) EmberOrangeGlow else TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = SignalGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else TextSecondary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) EmberOrangeGlow else TextSecondary
            )
        }
    }
}

@Composable
private fun AuthSegmentButton(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(if (selected) EmberOrange else Color.Transparent, label = "authTabBg")
    val fg by animateColorAsState(if (selected) Color.White else TextSecondary, label = "authTabFg")
    Box(
        modifier = modifier
            .pressBounce(pressedScale = 0.95f)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MethodToggleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) EmberOrangeContainer else CoalElevated,
        border = BorderStroke(1.dp, if (selected) EmberOrange else CoalBorder),
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressBounce(pressedScale = 0.95f)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) EmberOrangeGlow else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) EmberOrangeGlow else TextSecondary
            )
        }
    }
}

@Composable
private fun EmberAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = TextSecondary.copy(alpha = 0.6f)) },
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = EmberOrangeGlow,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AzureBlue,
            unfocusedBorderColor = CoalBorder,
            focusedContainerColor = CoalCard,
            unfocusedContainerColor = CoalCard,
            focusedLabelColor = AzureBlueGlow,
            cursorColor = AzureBlue
        ),
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
    )
}

@Composable
private fun EmberPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("••••••", color = TextSecondary.copy(alpha = 0.6f)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = label,
                tint = EmberOrangeGlow,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                    tint = TextSecondary
                )
            }
        },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AzureBlue,
            unfocusedBorderColor = CoalBorder,
            focusedContainerColor = CoalCard,
            unfocusedContainerColor = CoalCard,
            focusedLabelColor = AzureBlueGlow,
            cursorColor = AzureBlue
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
