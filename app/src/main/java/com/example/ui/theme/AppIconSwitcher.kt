package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Safely switches the Android home-screen launcher icon to match the active seasonal theme
 * using manifest `<activity-alias>` entries.
 *
 * Always call when the app is moving to the background (e.g. `MainActivity.onStop()`) so OEM
 * launchers never close or flash the foreground session mid-interaction.
 */
object AppIconSwitcher {
    private val aliasByTheme: Map<AppThemeId, String> = mapOf(
        AppThemeId.STANDARD to "com.example.MainActivityStandard",
        AppThemeId.RAMADAN to "com.example.MainActivityRamadan",
        AppThemeId.EID_FITR to "com.example.MainActivityEidFitr",
        AppThemeId.EID_ADHA to "com.example.MainActivityEidAdha"
    )

    fun applyThemeIcon(context: Context, theme: AppThemeId) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val targetAlias = aliasByTheme[theme] ?: aliasByTheme.getValue(AppThemeId.STANDARD)
        val targetComponent = ComponentName(appContext, targetAlias)

        runCatching {
            val targetEnabled = isAliasEffectivelyEnabled(pm, targetComponent, theme == AppThemeId.STANDARD)
            val othersAllDisabled = aliasByTheme.entries
                .filter { it.key != theme }
                .all { (otherTheme, className) ->
                    !isAliasEffectivelyEnabled(
                        pm,
                        ComponentName(appContext, className),
                        otherTheme == AppThemeId.STANDARD
                    )
                }

            if (targetEnabled && othersAllDisabled) return@runCatching

            // Enable the target alias FIRST so there is never a moment with zero launcher icons.
            if (!targetEnabled) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            aliasByTheme.entries
                .filter { it.key != theme }
                .forEach { (otherTheme, className) ->
                    val component = ComponentName(appContext, className)
                    if (isAliasEffectivelyEnabled(pm, component, otherTheme == AppThemeId.STANDARD)) {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
        }
    }

    private fun isAliasEffectivelyEnabled(
        pm: PackageManager,
        component: ComponentName,
        defaultEnabled: Boolean
    ): Boolean = when (pm.getComponentEnabledSetting(component)) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> defaultEnabled
        else -> defaultEnabled
    }
}
