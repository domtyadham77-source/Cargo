package com.example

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        ServiceArea.loadBuildings(this)
        setContent {
            EmberGoTheme {
                EmberRootContent()
            }
        }
    }
}

@Composable
private fun EmberRootContent() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val rolePreferences = remember { RolePreferences(context) }
    val appLanguage by rolePreferences.languageFlow.collectAsState(initial = AppLanguage.EN)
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

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(2500L)
        showSplash = false
    }

    val networkMonitor = remember(context) { NetworkMonitor(context) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }
    val isOnline by networkMonitor.isOnlineFlow.collectAsState()

    CompositionLocalProvider(
        LocalLayoutDirection provides if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides appLanguage.strings()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val user = currentUser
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
                                    networkMonitor = networkMonitor
                                )
                            }
                        }
                    )
                    EmberAppShell(
                        viewModel = vm,
                        userEmail = user.email.orEmpty(),
                        onToggleLanguage = onToggleLanguage
                    )
                }
            }

            AnimatedVisibility(
                visible = !isOnline && !showSplash,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SignalRedContainer,
                    border = BorderStroke(1.5.dp, SignalRed),
                    shadowElevation = 10.dp,
                    modifier = Modifier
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
                visible = showSplash,
                exit = fadeOut(animationSpec = tween(durationMillis = 300))
            ) {
                CargoSplashOverlay()
            }
        }
    }
}
