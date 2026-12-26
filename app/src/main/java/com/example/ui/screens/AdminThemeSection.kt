package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmberPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.TextSecondary

@Composable
internal fun AdminThemeSection(
    activeTheme: AppThemeId,
    isBusy: Boolean,
    onSaveTheme: (AppThemeId) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current.isRtl
    var selectedTheme by remember { mutableStateOf(activeTheme) }

    LaunchedEffect(activeTheme) {
        selectedTheme = activeTheme
    }

    val hasChanges = selectedTheme != activeTheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview / Behavior Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CoalCard,
            border = BorderStroke(1.dp, CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmberOrangeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isAr) "ثيم التطبيق الموسمي" else "App Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAr) {
                            "اختر ثيم واحد فقط ليُفعّل لجميع المستخدمين على كل الأجهزة من التشغيل القادم. اختيار \"الافتراضي\" يوقف جميع الثيمات الموسمية."
                        } else {
                            "Only one theme is active at a time and applies to all users on all devices from the next launch. Choosing \"Standard\" turns all seasonal themes off."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 4 Theme Option Cards with Visual Previews
        AppThemeId.entries.forEach { theme ->
            val isSelected = selectedTheme == theme
            val isSavedActive = activeTheme == theme
            ThemeOptionCard(
                theme = theme,
                isAr = isAr,
                isSelected = isSelected,
                isSavedActive = isSavedActive,
                onClick = { selectedTheme = theme }
            )
        }

        // Save Action Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CoalElevated,
            border = BorderStroke(1.dp, if (hasChanges) EmberOrange.copy(alpha = 0.65f) else CoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hasChanges) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (hasChanges) EmberOrangeGlow else SignalGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (hasChanges) {
                            if (isAr) "سيتم تطبيق \"${selectedTheme.labelAr}\" لجميع المستخدمين عند التشغيل القادم."
                            else "\"${selectedTheme.labelEn}\" will apply to all users on their next launch."
                        } else {
                            if (isAr) "الثيم المفعّل حالياً: ${activeTheme.labelAr}"
                            else "Currently active for all users: ${activeTheme.labelEn}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasChanges) MaterialTheme.colorScheme.onSurface else TextSecondary
                    )
                }

                EmberPrimaryButton(
                    text = if (isAr) {
                        if (hasChanges) "حفظ الثيم" else "محفوظ ومُفعّل"
                    } else {
                        if (hasChanges) "Save Theme" else "Saved"
                    },
                    onClick = { onSaveTheme(selectedTheme) },
                    enabled = !isBusy && hasChanges,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_save_theme_button")
                )

                Text(
                    text = if (isAr) {
                        "لا تتغير الثيمات تلقائياً بالتاريخ — فقط عند الحفظ من لوحة الأدمن."
                    } else {
                        "Themes never switch automatically by date — only when an admin saves a change here."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    theme: AppThemeId,
    isAr: Boolean,
    isSelected: Boolean,
    isSavedActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) EmberOrangeContainer.copy(alpha = 0.28f) else CoalCard,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) EmberOrange else CoalBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .testTag("admin_theme_option_${theme.wireId}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeMiniPreview(
                theme = theme,
                modifier = Modifier.size(width = 76.dp, height = 96.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = theme.label(isAr),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (isSavedActive) {
                        StatusPill(
                            text = if (isAr) "مُفعّل" else "Active",
                            containerColor = SignalGreenContainer,
                            contentColor = SignalGreen
                        )
                    }
                }
                Text(
                    text = theme.description(isAr),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = theme.inAppLogoRes),
                        contentDescription = theme.label(isAr),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = if (isAr) "شعار داخل التطبيق" else "In-app logo preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) EmberOrangeGlow else TextSecondary
                    )
                }
            }

            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = EmberOrangeGlow,
                    unselectedColor = TextSecondary
                ),
                modifier = Modifier.testTag("admin_theme_radio_${theme.wireId}")
            )
        }
    }
}

/**
 * Compact static splash-screen mood preview showing each theme's exact dark gradient,
 * signature motif (engine ring, golden crescent, fireworks, emerald hill), and themed logo.
 */
@Composable
private fun ThemeMiniPreview(
    theme: AppThemeId,
    modifier: Modifier = Modifier
) {
    val (topColor, bottomColor, accentColor) = when (theme) {
        AppThemeId.STANDARD -> Triple(Color(0xFF050608), Color(0xFF10131A), Color(0xFFFF6428))
        AppThemeId.RAMADAN -> Triple(Color(0xFF070B1A), Color(0xFF141A38), Color(0xFFF6D57E))
        AppThemeId.EID_FITR -> Triple(Color(0xFF160B33), Color(0xFF3D1D68), Color(0xFFFF6FAE))
        AppThemeId.EID_ADHA -> Triple(Color(0xFF03201B), Color(0xFF0F5A45), Color(0xFFFFD36B))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            when (theme) {
                AppThemeId.STANDARD -> {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.25f),
                        radius = size.minDimension * 0.42f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = size.minDimension * 0.34f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5f)
                    )
                }
                AppThemeId.RAMADAN -> {
                    drawCircle(
                        color = Color(0xFFFFF0C8).copy(alpha = 0.7f),
                        radius = 1.6f,
                        center = Offset(size.width * 0.2f, size.height * 0.16f)
                    )
                    drawCircle(
                        color = Color(0xFFFFF0C8).copy(alpha = 0.5f),
                        radius = 1.4f,
                        center = Offset(size.width * 0.8f, size.height * 0.22f)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = size.minDimension * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2f)
                    )
                    drawCircle(
                        color = Color(0xFFFFA03C).copy(alpha = 0.2f),
                        radius = size.minDimension * 0.46f,
                        center = Offset(cx, cy)
                    )
                }
                AppThemeId.EID_FITR -> {
                    listOf(
                        Offset(size.width * 0.22f, size.height * 0.20f) to Color(0xFFFFD36B),
                        Offset(size.width * 0.80f, size.height * 0.24f) to Color(0xFFFF6FAE),
                        Offset(size.width * 0.20f, size.height * 0.78f) to Color(0xFF5FE0D0),
                        Offset(size.width * 0.80f, size.height * 0.76f) to Color(0xFFFF8A4C)
                    ).forEach { (pt, c) ->
                        drawCircle(color = c.copy(alpha = 0.85f), radius = 3.2f, center = pt)
                    }
                    drawCircle(
                        color = Color(0xFFFFD36B).copy(alpha = 0.18f),
                        radius = size.minDimension * 0.42f,
                        center = Offset(cx, cy)
                    )
                }
                AppThemeId.EID_ADHA -> {
                    val hill = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, size.height * 0.76f)
                        quadraticTo(cx, size.height * 0.64f, size.width, size.height * 0.76f)
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(hill, color = Color(0xFF08372B))
                    val cPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        val r = 6.dp.toPx()
                        val mx = size.width * 0.76f
                        val my = size.height * 0.18f
                        addOval(androidx.compose.ui.geometry.Rect(mx - r, my - r, mx + r, my + r))
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                mx - r * 0.48f,
                                my - r * 1.05f,
                                mx + r * 1.15f,
                                my + r * 0.60f
                            )
                        )
                    }
                    drawPath(cPath, color = accentColor)
                }
            }
        }
        Image(
            painter = painterResource(id = theme.inAppLogoRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
        )
    }
}
