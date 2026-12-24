package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppReleaseConfig
import com.example.ui.components.EmberOutlinedButton
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.CoalSurface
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
fun AdminReleasesSection(
    config: AppReleaseConfig,
    fcmTokenSynced: Boolean,
    isBusy: Boolean,
    onSaveReleaseConfig: (AppReleaseConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl

    var latestCodeText by remember(config.latestVersionCode) {
        mutableStateOf(config.latestVersionCode.toString())
    }
    var latestNameText by remember(config.latestVersionName) {
        mutableStateOf(config.latestVersionName)
    }
    var minCodeText by remember(config.minSupportedVersionCode) {
        mutableStateOf(config.minSupportedVersionCode.toString())
    }
    var updateUrlText by remember(config.updateUrl) {
        mutableStateOf(config.updateUrl)
    }
    var notesText by remember(config.releaseNotes) {
        mutableStateOf(config.releaseNotes)
    }
    var maintenanceMode by remember(config.maintenanceMode) {
        mutableStateOf(config.maintenanceMode)
    }
    var maintenanceMsg by remember(config.maintenanceMessage) {
        mutableStateOf(config.maintenanceMessage)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = CoalBorder
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Installed Build + Preview vs Production Explanation
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isAr) "إدارة التحديثات (Preview → Production)" else "App Releases & Update Control",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPill(
                        text = "v${BuildConfig.VERSION_NAME} · #${BuildConfig.VERSION_CODE}",
                        containerColor = EmberOrangeContainer,
                        contentColor = EmberOrangeGlow
                    )
                }
                Text(
                    text = if (isAr) {
                        "• تعديلات التصميم أو الكود بتظهر فوراً في نسخة المعاينة (AI Studio / Internal Test) ومش بتوصل للمستخدمين غير لما ترفع APK/AAB جديد برقم Build أكبر.\n• مش لازم تمسح التطبيق لو التحديث بنفس المفتاح — التحديث بينزل فوق القديم وبيحافظ على الحسابات.\n• استخدم الحقول دي عشان تتحكم في رقم النسخة المطلوبة أو تبعت تنبيه تحديث لكل المستخدمين."
                    } else {
                        "• Code/UI edits run in Preview first (AI Studio / Internal Testing) and reach users when you publish a new APK/AAB with a higher Build number.\n• Users don't need to uninstall if signed with the same key.\n• Use these controls to prompt or require updates across all installed apps."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Background & FCM Push Diagnostics Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, if (fcmTokenSynced) SignalGreen.copy(alpha = 0.45f) else CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isAr) "إشعارات الخلفية والـ Push" else "Background & Push Status",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPill(
                        text = if (fcmTokenSynced) (if (isAr) "FCM متصل" else "FCM Synced") else (if (isAr) "WorkManager نشط" else "Sync Active"),
                        containerColor = if (fcmTokenSynced) SignalGreenContainer else SignalAmberContainer,
                        contentColor = if (fcmTokenSynced) SignalGreen else SignalAmber
                    )
                }
                Text(
                    text = if (isAr) {
                        "التطبيق بيسجّل توكن FCM تلقائياً في قاعدة البيانات وبيفحص في الخلفية عبر WorkManager لو التطبيق مقفول. للإشعارات الفورية (<1 ثانية) وقت الغلق الكامل، فعّل Cloud Functions على Firebase Console لإرسال Push على fcmToken."
                    } else {
                        "Each device syncs its FCM token to Firestore and runs WorkManager checks when closed. For instant (<1s) killed-app push delivery, trigger FCM via Firebase Cloud Functions using each user's fcmToken."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Release Config Editor Form
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = latestCodeText,
                        onValueChange = { latestCodeText = it.filter(Char::isDigit).take(6) },
                        label = { Text(if (isAr) "أحدث رقم Build" else "Latest Build #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).testTag("admin_release_latest_code")
                    )
                    OutlinedTextField(
                        value = latestNameText,
                        onValueChange = { latestNameText = it.take(24) },
                        label = { Text(if (isAr) "اسم الإصدار" else "Version Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).testTag("admin_release_latest_name")
                    )
                }

                OutlinedTextField(
                    value = minCodeText,
                    onValueChange = { minCodeText = it.filter(Char::isDigit).take(6) },
                    label = { Text(if (isAr) "أقل Build مسموح (للتحديث الإجباري)" else "Min Required Build (Force Update)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_release_min_code")
                )

                OutlinedTextField(
                    value = updateUrlText,
                    onValueChange = { updateUrlText = it.take(400) },
                    label = { Text(if (isAr) "رابط التحديث (https:// Google Play أو GitHub)" else "Update URL (https:// Play or Release)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_release_url")
                )

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it.take(400) },
                    label = { Text(if (isAr) "ملخص مميزات التحديث" else "What's New / Release Notes") },
                    minLines = 2,
                    maxLines = 4,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_release_notes")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (maintenanceMode) SignalRedContainer else CoalElevated,
                    border = BorderStroke(1.dp, if (maintenanceMode) SignalRed else CoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "وضع الصيانة المؤقت" else "Maintenance Mode",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (maintenanceMode) SignalRed else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isAr) "إيقاف الطلبات مؤقتاً للركاب والكباتن (ماعدا الأدمن)" else "Temporarily pause app access for non-admin users",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = maintenanceMode,
                            onCheckedChange = { maintenanceMode = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SignalRed,
                                checkedTrackColor = SignalRedContainer
                            ),
                            modifier = Modifier.testTag("admin_release_maintenance_switch")
                        )
                    }
                }

                if (maintenanceMode) {
                    OutlinedTextField(
                        value = maintenanceMsg,
                        onValueChange = { maintenanceMsg = it.take(240) },
                        label = { Text(if (isAr) "رسالة الصيانة للمستخدمين" else "Maintenance Message") },
                        minLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_release_maintenance_msg")
                    )
                }

                EmberPrimaryButton(
                    text = if (isAr) "حفظ ونشر إعدادات التحديث" else "Save Release Settings",
                    loading = isBusy,
                    testTag = "admin_save_release_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val latest = latestCodeText.toLongOrNull()?.coerceAtLeast(1L) ?: BuildConfig.VERSION_CODE.toLong()
                        val min = minCodeText.toLongOrNull()?.coerceIn(1L, latest) ?: 1L
                        onSaveReleaseConfig(
                            AppReleaseConfig(
                                latestVersionCode = latest,
                                latestVersionName = latestNameText.ifBlank { BuildConfig.VERSION_NAME },
                                minSupportedVersionCode = min,
                                updateUrl = updateUrlText.trim(),
                                releaseNotes = notesText.trim(),
                                maintenanceMode = maintenanceMode,
                                maintenanceMessage = maintenanceMsg.trim()
                            )
                        )
                    }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun AppVersionStatusCard(
    releaseConfig: AppReleaseConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isAr = LocalAppLanguage.current.isRtl
    val currentCode = BuildConfig.VERSION_CODE.toLong()
    val hasUpdate = currentCode < releaseConfig.latestVersionCode

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, if (hasUpdate) EmberOrange else CoalBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = if (isAr) "إصدار التطبيق" else "App version",
                tint = if (hasUpdate) EmberOrangeGlow else SignalGreen,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAr) {
                        "إصدار التطبيق: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                    } else {
                        "App Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (hasUpdate) {
                        if (isAr) "يتوفر تحديث جديد (${releaseConfig.latestVersionName})"
                        else "Update available: v${releaseConfig.latestVersionName}"
                    } else {
                        if (isAr) "التطبيق على أحدث إصدار ✓" else "Up to date ✓"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasUpdate) EmberOrangeGlow else SignalGreen
                )
            }
            if (hasUpdate) {
                EmberOutlinedButton(
                    text = if (isAr) "تحديث" else "Update",
                    accentColor = EmberOrangeGlow,
                    testTag = "account_update_app_button",
                    onClick = { openAppUpdateUrl(context, releaseConfig.updateUrl) }
                )
            }
        }
    }
}

@Composable
fun ReleaseUpdateAndMaintenanceGate(
    releaseConfig: AppReleaseConfig,
    isAdmin: Boolean
) {
    if (isAdmin) return
    val context = LocalContext.current
    val isAr = LocalAppLanguage.current.isRtl
    val currentCode = BuildConfig.VERSION_CODE.toLong()
    val forceUpdate = currentCode < releaseConfig.minSupportedVersionCode
    val optionalUpdate = !forceUpdate && currentCode < releaseConfig.latestVersionCode
    var dismissedVersionCode by remember { mutableStateOf(0L) }

    if (releaseConfig.maintenanceMode) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = CoalSurface,
            icon = {
                Icon(Icons.Rounded.Build, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(32.dp))
            },
            title = {
                Text(
                    text = if (isAr) "التطبيق في صيانة مؤقتة" else "Scheduled Maintenance",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = releaseConfig.maintenanceMessage.ifBlank {
                        if (isAr) "بنجهز تحديث جديد لتحسين الخدمة. جرب تفتح التطبيق بعد دقائق."
                        else "We are rolling out an improvement update. Please check back in a few minutes."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                if (releaseConfig.updateUrl.isNotBlank()) {
                    EmberPrimaryButton(
                        text = if (isAr) "متابعة التحديث" else "Check Update",
                        onClick = { openAppUpdateUrl(context, releaseConfig.updateUrl) }
                    )
                }
            }
        )
    } else if (forceUpdate || (optionalUpdate && dismissedVersionCode != releaseConfig.latestVersionCode)) {
        AlertDialog(
            onDismissRequest = {
                if (!forceUpdate) dismissedVersionCode = releaseConfig.latestVersionCode
            },
            containerColor = CoalSurface,
            icon = {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = EmberOrangeGlow, modifier = Modifier.size(32.dp))
            },
            title = {
                Text(
                    text = if (forceUpdate) {
                        if (isAr) "مطلوب تحديث التطبيق" else "Update Required"
                    } else {
                        if (isAr) "يتوفر تحديث جديد (${releaseConfig.latestVersionName})"
                        else "New Update Available (v${releaseConfig.latestVersionName})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = releaseConfig.releaseNotes.ifBlank {
                            if (isAr) "إصدار أحدث من كار جو متاح الآن لتحسين السرعة والإشعارات."
                            else "A newer version of Cargo is ready with improved notifications and performance."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                EmberPrimaryButton(
                    text = if (isAr) "تحديث الآن" else "Update Now",
                    testTag = "app_update_now_button",
                    onClick = { openAppUpdateUrl(context, releaseConfig.updateUrl) }
                )
            },
            dismissButton = if (!forceUpdate) {
                {
                    TextButton(
                        onClick = { dismissedVersionCode = releaseConfig.latestVersionCode },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (isAr) "لاحقاً" else "Later", color = TextSecondary)
                    }
                }
            } else null
        )
    }
}

private fun openAppUpdateUrl(context: Context, customUrl: String) {
    val clean = customUrl.trim()
    if (clean.startsWith("https://")) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
            return
        }
    }
    val pkg = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
    runCatching { context.startActivity(marketIntent) }
        .onFailure { runCatching { context.startActivity(webIntent) } }
}
