package com.example.ui.theme

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.R

enum class AppThemeId(
    val wireId: String,
    @DrawableRes val inAppLogoRes: Int,
    val splashDurationSeconds: Float,
    val splashBgColorLong: Long,
    val labelEn: String,
    val labelAr: String,
    val descriptionEn: String,
    val descriptionAr: String
) {
    STANDARD(
        wireId = "standard",
        inAppLogoRes = R.drawable.ic_cargo_icon_art_1797992455647,
        splashDurationSeconds = 4.5f,
        splashBgColorLong = 0xFF050608L,
        labelEn = "Standard",
        labelAr = "الافتراضي",
        descriptionEn = "Classic engine-start splash and default Cargo logo.",
        descriptionAr = "شاشة تشغيل المحرك والشعار الافتراضي لـ Cargo."
    ),
    RAMADAN(
        wireId = "ramadan",
        inAppLogoRes = R.drawable.logo_theme_ramadan,
        splashDurationSeconds = 5.0f,
        splashBgColorLong = 0xFF070B1AL,
        labelEn = "Ramadan",
        labelAr = "رمضان",
        descriptionEn = "Golden crescent, swinging lanterns, and Ramadan logo frame.",
        descriptionAr = "هلال ذهبي وفوانيس وإطار شعار رمضان."
    ),
    EID_FITR(
        wireId = "eid_fitr",
        inAppLogoRes = R.drawable.logo_theme_eid_fitr,
        splashDurationSeconds = 4.5f,
        splashBgColorLong = 0xFF160B33L,
        labelEn = "Eid al-Fitr",
        labelAr = "عيد الفطر",
        descriptionEn = "Festive fireworks, confetti, and Eid al-Fitr icon.",
        descriptionAr = "ألعاب نارية وزينة وأيقونة عيد الفطر."
    ),
    EID_ADHA(
        wireId = "eid_adha",
        inAppLogoRes = R.drawable.logo_theme_eid_adha,
        splashDurationSeconds = 4.5f,
        splashBgColorLong = 0xFF03201BL,
        labelEn = "Eid al-Adha",
        labelAr = "عيد الأضحى",
        descriptionEn = "Emerald night sky, joyful lamb, and Eid al-Adha icon.",
        descriptionAr = "سماء زمردية وخروف العيد وأيقونة عيد الأضحى."
    );

    val splashBgColor: Color get() = Color(splashBgColorLong)

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
    fun description(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionEn

    companion object {
        fun fromWire(raw: String?): AppThemeId {
            val normalized = raw?.trim()?.lowercase() ?: return STANDARD
            return entries.firstOrNull { it.wireId == normalized } ?: STANDARD
        }
    }
}

val LocalAppTheme = staticCompositionLocalOf { AppThemeId.STANDARD }

/**
 * Lightweight synchronous cache so MainActivity can render the last known theme
 * on the very first frame (window background + splash screen) without waiting for Firestore.
 * A remote theme update is saved here and takes effect on the next app launch.
 */
class ThemeCache(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readCachedTheme(): AppThemeId = runCatching {
        AppThemeId.fromWire(prefs.getString(KEY_ACTIVE_THEME, AppThemeId.STANDARD.wireId))
    }.getOrDefault(AppThemeId.STANDARD)

    fun saveCachedTheme(theme: AppThemeId) {
        runCatching {
            prefs.edit().putString(KEY_ACTIVE_THEME, theme.wireId).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "cargo_seasonal_theme"
        private const val KEY_ACTIVE_THEME = "active_theme"
    }
}
