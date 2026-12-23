package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.R
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.data.RolePreferences
import com.example.data.UserRole
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.CaptainDocumentsSection
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.i18n.LanguageToggleButton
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
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

private enum class AuthTab { LOGIN, REGISTER }
private enum class LoginMethod { MOBILE, EMAIL }

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onToggleLanguage: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val rolePreferences = remember { RolePreferences(context.applicationContext) }
    val docsStore = remember { CaptainDocsStore(context.applicationContext) }
    val appLanguage = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    var selectedRole by remember { mutableStateOf(UserRole.RIDER) }
    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var loginMethod by remember { mutableStateOf(LoginMethod.MOBILE) }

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

    // Captain-only Vehicle fields & 5 Document Uploads
    var vehicleMakeModel by remember { mutableStateOf("") }
    var vehicleColor by remember { mutableStateOf("") }
    var vehiclePlate by remember { mutableStateOf("") }
    var captainDocs by remember { mutableStateOf(CaptainDocsSummary()) }

    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var providerNotice by remember { mutableStateOf<String?>(null) }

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

    fun persistDraftIfPresent() {
        val fullName = listOf(firstName, middleName, thirdName)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        val mobile = if (activeTab == AuthTab.REGISTER) regMobile.trim() else loginMobile.trim()
        val docsCount = if (selectedRole == UserRole.DRIVER) captainDocs.count else 0
        scope.launch {
            if (fullName.isNotEmpty() || mobile.isNotEmpty() || (selectedRole == UserRole.DRIVER && (vehicleMakeModel.isNotBlank() || docsCount > 0))) {
                rolePreferences.savePendingProfile(
                    fullName = fullName,
                    mobileNumber = mobile,
                    role = selectedRole,
                    vehicleMakeModel = if (selectedRole == UserRole.DRIVER) vehicleMakeModel else "",
                    vehicleColor = if (selectedRole == UserRole.DRIVER) vehicleColor else "",
                    vehiclePlate = if (selectedRole == UserRole.DRIVER) vehiclePlate else "",
                    docsUploadedCount = docsCount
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
                        colors = listOf(Color(0x660B0C0E), Color(0xBB0B0C0E), CoalVoid)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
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
                        painter = painterResource(id = R.drawable.img_embergo_icon),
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
                            color = Color.White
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
                    color = Color.White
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
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = activeTab to selectedRole,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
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
                                testTag = "login_submit_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    errorMessage = null
                                    providerNotice = null
                                    val valid = if (loginMethod == LoginMethod.MOBILE) {
                                        if (loginMobile.filter { it.isDigit() }.length < 8) {
                                            errorMessage = "Enter a valid mobile number (at least 8 digits)."
                                            false
                                        } else true
                                    } else {
                                        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(loginEmail.trim()).matches()) {
                                            errorMessage = "Enter a valid email address."
                                            false
                                        } else true
                                    }
                                    if (!valid) return@EmberPrimaryButton
                                    if (loginPassword.length < 6) {
                                        errorMessage = "Password must be at least 6 characters."
                                        return@EmberPrimaryButton
                                    }
                                    persistDraftIfPresent()
                                    providerNotice = "Enable ${if (loginMethod == LoginMethod.MOBILE) "Phone" else "Email/Password"} sign-in in Firebase Console (gen-lang-client-0890888981 → Authentication → Sign-in method) for password logins. Tap Continue with Google below to enter ${if (captainForm) "Captain" else "Rider"} mode right now."
                                }
                            )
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

                            Text(
                                text = strings.passwordHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )

                            if (captainForm) {
                                HorizontalDivider(color = CoalBorder, modifier = Modifier.padding(vertical = 4.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = strings.vehicleDetails,
                                        tint = EmberOrangeGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.vehicleDetails,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                EmberAuthField(
                                    value = vehicleMakeModel,
                                    onValueChange = { vehicleMakeModel = it.take(60) },
                                    label = strings.carMakeModel,
                                    placeholder = "e.g. Hyundai Elantra 2022",
                                    leadingIcon = Icons.Rounded.DirectionsCar,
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
                                testTag = "register_submit_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    errorMessage = null
                                    providerNotice = null
                                    when {
                                        firstName.trim().length < 2 ->
                                            errorMessage = "Enter your first name."
                                        middleName.trim().length < 2 ->
                                            errorMessage = "Enter your middle (second) name."
                                        thirdName.trim().length < 2 ->
                                            errorMessage = "Enter your third (family) name."
                                        regMobile.filter { it.isDigit() }.length < 8 ->
                                            errorMessage = "Enter a valid mobile number (at least 8 digits)."
                                        !android.util.Patterns.EMAIL_ADDRESS.matcher(regEmail.trim()).matches() ->
                                            errorMessage = "Enter a valid email address."
                                        regPassword.length < 6 ->
                                            errorMessage = "Password must be at least 6 characters."
                                        captainForm && vehicleMakeModel.trim().length < 3 ->
                                            errorMessage = "Enter your car make & model."
                                        captainForm && vehicleColor.trim().length < 2 ->
                                            errorMessage = "Enter your car color."
                                        captainForm && vehiclePlate.trim().length < 3 ->
                                            errorMessage = "Enter your car plate number."
                                        captainForm && !captainDocs.allUploaded ->
                                            errorMessage = "Please upload all 5 Captain photos (Selfie, ID front/back, License front/back) — ${captainDocs.count}/5 uploaded."
                                        else -> {
                                            val fullName = listOf(firstName, middleName, thirdName)
                                                .map { it.trim() }
                                                .filter { it.isNotEmpty() }
                                                .joinToString(" ")
                                            scope.launch {
                                                rolePreferences.savePendingProfile(
                                                    fullName = fullName,
                                                    mobileNumber = regMobile.trim(),
                                                    role = role,
                                                    vehicleMakeModel = if (captainForm) vehicleMakeModel else "",
                                                    vehicleColor = if (captainForm) vehicleColor else "",
                                                    vehiclePlate = if (captainForm) vehiclePlate else "",
                                                    docsUploadedCount = if (captainForm) captainDocs.count else 0
                                                )
                                            }
                                            providerNotice = if (captainForm) {
                                                "Captain application saved for \"$fullName\" (5/5 photos attached on device). Enable Email/Password & Phone Auth in Firebase Console for password logins, or tap Continue with Google below to create your Captain profile in Firestore right now!"
                                            } else {
                                                "Rider profile saved for \"$fullName\" (${regMobile.trim()}). Enable Email/Password & Phone Auth in Firebase Console for password logins, or tap Continue with Google below to enter right now!"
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
                                        color = Color.White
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
                            enabled = !isGoogleLoading,
                            accentColor = Color.White,
                            testTag = "google_sign_in_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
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
        }
    }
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
                color = if (selected) Color.White else TextSecondary,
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
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = CoalBorder,
            focusedContainerColor = CoalCard,
            unfocusedContainerColor = CoalCard,
            focusedLabelColor = EmberOrangeGlow,
            cursorColor = EmberOrange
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
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = CoalBorder,
            focusedContainerColor = CoalCard,
            unfocusedContainerColor = CoalCard,
            focusedLabelColor = EmberOrangeGlow,
            cursorColor = EmberOrange
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
