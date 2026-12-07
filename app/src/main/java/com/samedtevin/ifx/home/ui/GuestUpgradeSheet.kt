package com.samedtevin.ifx.home.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter

enum class GuestLockedFeature {
    CREATE_AI_SPARK,
    AI_ASSISTANT_LIMIT,
    EMAIL_SPARK,
    ACTIVE_SPARK_LIMIT,
    BUILDER_SAVE,
    PROFILE_CUSTOMIZE
}

/**
 * Brand-consistent Guest Upgrade Bottom Sheet.
 * Shown whenever a Guest attempts to use a signed-in feature, offering 1-tap Google upgrade
 * (seamlessly linking their Anonymous Firebase UID) or Email sign-in / registration.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestUpgradeSheet(
    feature: GuestLockedFeature,
    onDismiss: () -> Unit,
    onContinueWithGoogle: () -> Unit,
    onSignInWithEmail: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF525866)
    val borderCol = if (isDark) Color(0xFF2B312D) else Color(0xFFDDE2E8)

    val copy = remember(feature, appLanguage) { guestUpgradeCopyFor(feature, appLanguage) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Brand squircle lock badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(IfxBlack),
                    contentAlignment = Alignment.Center
                ) {
                    FourPointSparkleGlyph(tint = IfxLime, modifier = Modifier.size(26.dp))
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = CircleShape,
                    color = IfxLime.copy(alpha = if (isDark) 0.18f else 0.45f)
                ) {
                    Text(
                        text = copy.badge,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = if (isDark) IfxLime else IfxBlack,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = copy.title,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    color = fg,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = copy.message,
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = subFg,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Primary CTA: Continue with Google (1-tap upgrades Anonymous Firebase UID)
                Button(
                    onClick = {
                        onDismiss()
                        onContinueWithGoogle()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IfxLime,
                        contentColor = IfxBlack
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_auth_google),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = copy.googleCta,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = IfxBlack
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Secondary CTA: Sign in / Create account with Email
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignInWithEmail()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, if (isDark) borderCol else IfxBlack),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = copy.emailCta,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = fg
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = copy.trustNote,
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    color = subFg,
                    textAlign = TextAlign.Center
                )

                TextButton(onClick = onDismiss) {
                    Text(
                        text = copy.laterCta,
                        fontFamily = Inter,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = subFg
                    )
                }
            }
        }
    }
}

private data class GuestUpgradeCopy(
    val badge: String,
    val title: String,
    val message: String,
    val googleCta: String,
    val emailCta: String,
    val trustNote: String,
    val laterCta: String
)

private fun guestUpgradeCopyFor(
    feature: GuestLockedFeature,
    language: AppLanguage
): GuestUpgradeCopy = when (language) {
    AppLanguage.TURKISH -> {
        val (title, msg) = when (feature) {
            GuestLockedFeature.CREATE_AI_SPARK ->
                "Özel AI Spark Oluştur" to "Yapay zeka ile kendi Spark'larını üretmek ve kaydetmek için ücretsiz bir hesap oluştur."
            GuestLockedFeature.AI_ASSISTANT_LIMIT ->
                "ifx AI Deneme Limitine Ulaştın" to "Misafir olarak 2 ücretsiz mesaj hakkını kullandın. Sınırsız sohbet ve sohbet geçmişi için giriş yap."
            GuestLockedFeature.EMAIL_SPARK ->
                "E-posta Spark'ları Hesap Gerektirir" to "Son Tarih E-postası, Fiş Takibi ve Fatura Uyarısı gibi e-posta otomasyonları için hesabını bağla."
            GuestLockedFeature.ACTIVE_SPARK_LIMIT ->
                "Misafir Limiti: En Fazla 2 Aktif Spark" to "Aynı anda sınırsız Spark çalıştırmak için ücretsiz bir hesapla devam et."
            GuestLockedFeature.BUILDER_SAVE ->
                "Görsel Oluşturucu Değişikliklerini Kaydet" to "Misafir modunda akışları inceleyebilir ve Dry-Run ile test edebilirsin. Değişiklikleri kaydetmek için giriş yap."
            GuestLockedFeature.PROFILE_CUSTOMIZE ->
                "Profilini Özelleştir" to "Profil fotoğrafı, isim güncelleme ve bulut yedekleme için ücretsiz bir hesap oluştur."
        }
        GuestUpgradeCopy(
            badge = "ÜCRETSİZ HESAP",
            title = title,
            message = msg,
            googleCta = "Google ile Devam Et",
            emailCta = "E-posta ile Giriş Yap / Kayıt Ol",
            trustNote = "Mevcut Spark'ların ve notların hesabına aktarılır.",
            laterCta = "Belki sonra"
        )
    }
    AppLanguage.ARABIC -> {
        val (title, msg) = when (feature) {
            GuestLockedFeature.CREATE_AI_SPARK ->
                "أنشئ Spark مخصصاً بالذكاء الاصطناعي" to "أنشئ حساباً مجانياً لتوليد وحفظ أتمتة Spark الخاصة بك."
            GuestLockedFeature.AI_ASSISTANT_LIMIT ->
                "وصلت إلى حد تجربة ifx AI" to "لقد استخدمت رسالتين مجانيتين كضيف. سجّل الدخول لمحادثات غير محدودة وحفظ السجل."
            GuestLockedFeature.EMAIL_SPARK ->
                "أتمتة البريد تتطلب حساباً" to "اربط حسابك لتفعيل أتمتة البريد مثل المواعيد النهائية والإيصالات والفواتير."
            GuestLockedFeature.ACTIVE_SPARK_LIMIT ->
                "حد الضيف: Spark نشطان فقط" to "سجّل الدخول مجاناً لتشغيل عدد غير محدود من Sparks في نفس الوقت."
            GuestLockedFeature.BUILDER_SAVE ->
                "احفظ تعديلات المنشئ المرئي" to "يمكنك المعاينة والتجربة الآمنة كضيف. سجّل الدخول لحفظ تعديلاتك."
            GuestLockedFeature.PROFILE_CUSTOMIZE ->
                "خصّص ملفك الشخصي" to "أنشئ حساباً مجانياً لتخصيص صورتك واسمك والنسخ الاحتياطي."
        }
        GuestUpgradeCopy(
            badge = "حساب مجاني",
            title = title,
            message = msg,
            googleCta = "المتابعة باستخدام Google",
            emailCta = "تسجيل الدخول بالبريد الإلكتروني",
            trustNote = "تبقى ملاحظاتك وإعداداتك المحلية محفوظة عند الترقية.",
            laterCta = "ربما لاحقاً"
        )
    }
    else -> {
        val (title, msg) = when (feature) {
            GuestLockedFeature.CREATE_AI_SPARK ->
                "Create Custom AI Sparks" to "Create a free account to generate, color-customize, and save your own AI Sparks."
            GuestLockedFeature.AI_ASSISTANT_LIMIT ->
                "You've Used Your 2 Free AI Messages" to "Sign in to unlock unlimited ifx AI chats and save all your conversations."
            GuestLockedFeature.EMAIL_SPARK ->
                "Email Sparks Require an Account" to "Connect a Google or Email account to activate inbox Sparks like Deadline Email, Receipt Tracker, and Bill Due Alert."
            GuestLockedFeature.ACTIVE_SPARK_LIMIT ->
                "Guest Limit: Up to 2 Active Sparks" to "Create a free account to run unlimited Sparks at the same time."
            GuestLockedFeature.BUILDER_SAVE ->
                "Save Visual Builder Changes" to "Guests can preview flows and test with Dry-Run. Sign in to save your custom edits."
            GuestLockedFeature.PROFILE_CUSTOMIZE ->
                "Customize Your Profile" to "Create a free account to set a custom photo, display name, and cloud backup."
        }
        GuestUpgradeCopy(
            badge = "FREE ACCOUNT",
            title = title,
            message = msg,
            googleCta = "Continue with Google",
            emailCta = "Sign in / Create account with Email",
            trustNote = "Your local Sparks & notes stay intact when you upgrade.",
            laterCta = "Maybe later"
        )
    }
}
