package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ADMIN_SUPPORT_PHONE
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalSurface
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.TextSecondary

@Composable
fun PrivacyPolicyDialog(
    isAr: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoalSurface,
        title = {
            Text(
                text = if (isAr) "سياسة الخصوصية وأمان البيانات" else "Privacy Policy & Data Safety",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PolicySection(
                    title = if (isAr) "البيانات التي يجمعها التطبيق" else "Data We Collect",
                    body = if (isAr) {
                        "• بيانات حساب Google (الاسم والبريد الإلكتروني والصورة).\n" +
                            "• رقم الهاتف ورقم المحفظة الاختياري للتواصل أثناء الرحلة.\n" +
                            "• الموقع الجغرافي (أثناء استخدام التطبيق أو تشغيل وضع الكابتن/الرحلة النشطة فقط — لا نجمع الموقع في الخلفية بدون رحلة أو اتصال).\n" +
                            "• بيانات المركبة ومستندات التحقق للكباتن (تُحفظ محلياً ومستثناة من النسخ السحابي التلقائي).\n" +
                            "• سجل الرحلات ورسائل المحادثة داخل الرحلة."
                    } else {
                        "• Google account details (name, email, and profile photo).\n" +
                            "• Optional phone number and wallet number used for trip coordination.\n" +
                            "• Foreground location only while using the app or during an active trip/online captain session (never tracked silently in the background).\n" +
                            "• Vehicle info and captain verification documents (stored privately and excluded from automatic cloud backups).\n" +
                            "• Ride history and in-app trip chat messages."
                    }
                )
                HorizontalDivider(color = CoalBorder)
                PolicySection(
                    title = if (isAr) "كيف نستخدم البيانات ونحميها" else "How We Use & Protect Data",
                    body = if (isAr) {
                        "نستخدم بياناتك لتوصيل الركاب بالكباتن، حساب المسار والأجرة، إرسال إشعارات الرحلات، وتأمين الحساب. جميع الاتصالات مشفّرة عبر HTTPS ومحمية بقواعد أمان Firebase Firestore. لا نبيع بياناتك لأي طرف ثالث."
                    } else {
                        "Your data is used to match riders and captains, calculate routes and fares, deliver ride alerts, and protect accounts. All traffic uses HTTPS and is enforced by Firebase Firestore security rules. We never sell your personal data."
                    }
                )
                HorizontalDivider(color = CoalBorder)
                PolicySection(
                    title = if (isAr) "حذف الحساب والبيانات" else "Account & Data Deletion",
                    body = if (isAr) {
                        "يمكنك حذف حسابك وبياناتك الشخصية نهائياً في أي وقت من داخل التطبيق: الحساب ← حذف الحساب نهائياً. كما يمكنك التواصل مع الدعم على $ADMIN_SUPPORT_PHONE."
                    } else {
                        "You can permanently delete your account and personal profile data at any time in-app from Account → Delete Account, or by contacting support at $ADMIN_SUPPORT_PHONE."
                    }
                )
                HorizontalDivider(color = CoalBorder)
                PolicySection(
                    title = if (isAr) "شروط الاستخدام" else "Terms of Use",
                    body = if (isAr) {
                        "يلتزم جميع المستخدمين بالتعامل المحترم في المحادثات، وتقديم معلومات صحيحة للرحلات والمركبات، والالتزام بالأسعار المتفق عليها داخل التطبيق."
                    } else {
                        "All users agree to respectful conduct in trip chat, accurate ride and vehicle details, and honoring fares agreed within the app."
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_policy_close_button")
            ) {
                Text(
                    text = if (isAr) "إغلاق" else "Close",
                    color = EmberOrangeGlow,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun PolicySection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = EmberOrangeGlow,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
