package com.example

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CaptainDocsStore
import com.example.data.EmberRepository
import com.example.data.LocationTracker
import com.example.data.NetworkMonitor
import com.example.data.RolePreferences
import com.example.geo.ServiceArea
import com.example.ui.EmberAppShell
import com.example.ui.EmberViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.strings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CargoSplashOverlay
import com.example.ui.theme.EmberGoTheme
import com.example.ui.theme.AppIconSwitcher
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.LocalMotionConfig
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.ThemeCache
import com.example.ui.theme.rememberMotionConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var themeCache: ThemeCache

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        themeCache = ThemeCache(applicationContext)
        val launchTheme = themeCache.readCachedTheme()
        window.setBackgroundDrawable(ColorDrawable(launchTheme.splashBgColorLong.toInt()))
        super.onCreate(savedInstanceState)
        setContent {
            EmberGoTheme {
                EmberRootContent(
                    themeCache = themeCache,
                    launchTheme = launchTheme
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (::themeCache.isInitialized) {
            AppIconSwitcher.applyThemeIcon(applicationContext, themeCache.readCachedTheme())
        }
    }
}

@Composable
private fun EmberRootContent(
    themeCache: ThemeCache,
    launchTheme: com.example.ui.theme.AppThemeId
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val rolePreferences = remember { RolePreferences(context) }

    var appLanguage by remember { mutableStateOf(AppLanguage.EN) }
    var prefsReady by remember { mutableStateOf(false) }
    var buildingsReady by remember { mutableStateOf(false) }
    var settledProfileUid by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(rolePreferences) {
        rolePreferences.languageFlow.collect { lang ->
            appLanguage = lang
            prefsReady = true
        }
    }

    LaunchedEffect(context) {
        withContext(Dispatchers.IO) {
            ServiceArea.loadBuildings(context)
        }
        buildingsReady = true
    }

    val onToggleLanguage: () -> Unit = {
        scope.launch { rolePreferences.saveLanguage(appLanguage.toggled) }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val networkMonitor = remember(context) { NetworkMonitor(context) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }
    val isOnline by networkMonitor.isOnlineFlow.collectAsState()

    var splashAnimationDone by remember { mutableStateOf(false) }
    var splashDismissed by remember { mutableStateOf(false) }

    val user = currentUser
    val appReady = buildingsReady && prefsReady && (
        user == null || settledProfileUid == user.uid || !isOnline
        )

    LaunchedEffect(splashAnimationDone, appReady) {
        if (splashAnimationDone && appReady) {
            splashDismissed = true
        }
    }

    val motionConfig = rememberMotionConfig()

    CompositionLocalProvider(
        LocalLayoutDirection provides if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides appLanguage.strings(),
        LocalAppTheme provides launchTheme,
        LocalMotionConfig provides motionConfig
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(launchTheme.splashBgColor)
        ) {
            if (user == null) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onToggleLanguage = onToggleLanguage,
                    isOnline = isOnline
                )
            } else {
                val uid = user.uid
                key(uid) {
                    val vm: EmberViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                EmberViewModel(
                                    currentUserId = uid,
                                    userEmail = user.email.orEmpty(),
                                    initialDisplayName = user.displayName.orEmpty(),
                                    initialPhotoUrl = user.photoUrl?.toString().orEmpty(),
                                    repository = EmberRepository(context),
                                    locationTracker = LocationTracker(context),
                                    rolePreferences = rolePreferences,
                                    captainDocsStore = CaptainDocsStore(context),
                                    networkMonitor = networkMonitor,
                                    themeCache = themeCache
                                )
                            }
                        }
                    )
                    EmberAppShell(
                        viewModel = vm,
                        userEmail = user.email.orEmpty(),
                        splashDismissed = splashDismissed,
                        onToggleLanguage = onToggleLanguage,
                        onInitialProfileSettled = { settledProfileUid = uid }
                    )
                }
            }

            AnimatedVisibility(
                visible = !isOnline && splashDismissed,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SignalRedContainer,
                    border = BorderStroke(1.5.dp, SignalRed),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .testTag("offline_network_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = if (appLanguage.isRtl) "لا يوجد اتصال بالإنترنت" else "No internet connection",
                            tint = SignalRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (appLanguage.isRtl) {
                                "النت مقطوع أو فيه مشكلة في الشبكة — تأكد من الاتصال"
                            } else {
                                "Internet disconnected — check your connection"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SignalRed,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !splashDismissed,
                exit = fadeOut(animationSpec = tween(durationMillis = 400))
            ) {
                CargoSplashOverlay(
                    theme = launchTheme,
                    onAnimationComplete = { splashAnimationDone = true }
                )
            }
        }
    }
}
