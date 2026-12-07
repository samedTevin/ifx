package com.samedtevin.ifx.home.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.ui.theme.Inter

enum class ComingSoonIntegration(
    val displayName: String,
    val subtitleEn: String,
    val subtitleTr: String,
    val sheetBodyEn: String,
    val sheetBodyTr: String
) {
    WHATSAPP(
        displayName = "WhatsApp",
        subtitleEn = "Start Sparks from notifications",
        subtitleTr = "Bildirimlerden Spark başlat",
        sheetBodyEn = "Sparks will be able to start from WhatsApp notifications. It is planned for a later release and is not part of this version.",
        sheetBodyTr = "Spark'lar WhatsApp bildirimleriyle başlayabilecek. Sonraki sürümler için planlandı ve bu sürümde yer almıyor."
    ),
    TELEGRAM(
        displayName = "Telegram",
        subtitleEn = "Start Sparks from notifications",
        subtitleTr = "Bildirimlerden Spark başlat",
        sheetBodyEn = "Sparks will be able to start from Telegram notifications. It is planned for a later release and is not part of this version.",
        sheetBodyTr = "Spark'lar Telegram bildirimleriyle başlayabilecek. Sonraki sürümler için planlandı ve bu sürümde yer almıyor."
    ),
    INSTAGRAM(
        displayName = "Instagram",
        subtitleEn = "Start Sparks from notifications",
        subtitleTr = "Bildirimlerden Spark başlat",
        sheetBodyEn = "Sparks will be able to start from Instagram notifications. It is planned for a later release and is not part of this version.",
        sheetBodyTr = "Spark'lar Instagram bildirimleriyle başlayabilecek. Sonraki sürümler için planlandı ve bu sürümde yer almıyor."
    ),
    HEALTH_CONNECT(
        displayName = "Health Connect",
        subtitleEn = "Heart rate and other sensor triggers",
        subtitleTr = "Nabız ve diğer sensör tetikleyicileri",
        sheetBodyEn = "Sparks will be able to start from Health Connect heart rate and sensor triggers. It is planned for a later release and is not part of this version.",
        sheetBodyTr = "Spark'lar Health Connect nabız ve sensör verileriyle başlayabilecek. Sonraki sürümler için planlandı ve bu sürümde yer almıyor."
    )
}

private val CaInk = Color(0xFF0B0B0C)
private val CaLime = Color(0xFFC6FF3D)
private val CaMuted = Color(0xFF4B5543)
private val CaBorder = Color(0xFFD5DBC8)
private val CaSoftFill = Color(0xFFEEF1E8)

/**
 * Full-screen Connected Apps page matching the IFX brand spec:
 *  - AVAILABLE NOW: Electric Lime Gmail Inbox card with Read-only & User-controlled checks + Manage/Disconnect
 *  - COMING SOON: Greyscale WhatsApp, Telegram, Instagram, Health Connect rows + dashed "And more" tile
 *  - Tapping any Coming Soon app opens the dimmed Coming Soon bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedAppsScreen(
    isGmailConnected: Boolean,
    connectedEmail: String? = null,
    onBack: () -> Unit,
    onConnectOrManageGmail: () -> Unit,
    onDisconnectGmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val isTr = appLanguage == AppLanguage.TURKISH

    val pageBg = if (isDark) Color(0xFF0C0E0D) else Color(0xFFFCFDF9)
    val cardBg = if (isDark) Color(0xFF151917) else Color.White
    val fg = if (isDark) Color.White else CaInk
    val subFg = if (isDark) Color(0xFFA0A89E) else CaMuted
    val cardBorder = if (isDark) Color(0xFF2B312D) else CaBorder
    val softChipBg = if (isDark) Color(0xFF202622) else CaSoftFill
    val greyIconTint = if (isDark) Color(0xFFA8B0A6) else CaMuted

    var selectedComingSoon by remember { mutableStateOf<ComingSoonIntegration?>(null) }
    var showManageGmailSheet by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(pageBg)
                .ifxSquareGridBackground(isDark = isDark)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Back button (44dp circle, 2dp outline)
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = cardBg,
                border = BorderStroke(2.dp, if (isDark) cardBorder else CaInk),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val s = 2.4.dp.toPx()
                        val cy = size.height / 2f
                        drawLine(fg, Offset(size.width * 0.84f, cy), Offset(size.width * 0.18f, cy), strokeWidth = s, cap = StrokeCap.Round)
                        drawLine(fg, Offset(size.width * 0.44f, size.height * 0.22f), Offset(size.width * 0.16f, cy), strokeWidth = s, cap = StrokeCap.Round)
                        drawLine(fg, Offset(size.width * 0.44f, size.height * 0.78f), Offset(size.width * 0.16f, cy), strokeWidth = s, cap = StrokeCap.Round)
                    }
                }
            }

            // Editorial Title: "Connected [apps]" + subtitle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isTr) "Bağlı" else "Connected",
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-1.1).sp,
                        color = fg,
                        maxLines = 1,
                        softWrap = false
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(CaLime)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isTr) "uygulamalar" else "apps",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTr) 28.sp else 34.sp,
                            lineHeight = 38.sp,
                            letterSpacing = (-1.0).sp,
                            color = CaInk,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Text(
                    text = if (isTr) {
                        "Spark'ların kullandığın uygulamalardan başlamasını sağla. Her bağlantının kontrolü sende."
                    } else {
                        "Let Sparks start from the apps you use. You stay in control of every connection."
                    },
                    fontFamily = Inter,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = subFg
                )
            }

            // SECTION 1: AVAILABLE NOW
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isTr) "ŞİMDİ KULLANILABİLİR" else "AVAILABLE NOW",
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.1.sp,
                    color = subFg
                )

                // Lime Gmail Inbox Hero Card with 2dp Black Outline
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = CaLime,
                    border = BorderStroke(2.dp, CaInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(CaInk),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GmailMGlyph(tint = CaLime, modifier = Modifier.size(22.dp))
                                }
                                Column {
                                    Text(
                                        text = "Gmail Inbox",
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp,
                                        letterSpacing = (-0.4).sp,
                                        color = CaInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isTr) "E-posta Spark'ları kullanır" else "Used by Email Sparks",
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = CaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CaInk)
                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isGmailConnected) {
                                        if (isTr) "Açık ✓" else "On ✓"
                                    } else {
                                        if (isTr) "Kapalı" else "Off"
                                    },
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = CaLime,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Two check items
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GmailCheckBullet(
                                text = if (isTr) "Salt okunur erişim." else "Read-only access."
                            )
                            GmailCheckBullet(
                                text = if (isTr) "Yalnızca açtığın Spark'lar kullanır." else "Only used by Sparks you turn on."
                            )
                        }

                        // Action buttons (44dp+ height)
                        if (isGmailConnected) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = { showManageGmailSheet = true },
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = BorderStroke(2.dp, CaInk),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (isTr) "Erişimi yönet" else "Manage access",
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = CaInk,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onDisconnectGmail,
                                    shape = CircleShape,
                                    color = CaInk,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (isTr) "Bağlantıyı kes" else "Disconnect",
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = onConnectOrManageGmail,
                                shape = CircleShape,
                                color = CaInk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isTr) "Gmail'i Bağla" else "Connect Gmail",
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        color = CaLime,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: COMING SOON
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isTr) "YAKINDA" else "COMING SOON",
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.1.sp,
                    color = subFg
                )

                // Messaging Card (WhatsApp, Telegram, Instagram)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardBg,
                    border = BorderStroke(1.5.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val messagingApps = listOf(
                        ComingSoonIntegration.WHATSAPP,
                        ComingSoonIntegration.TELEGRAM,
                        ComingSoonIntegration.INSTAGRAM
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        messagingApps.forEachIndexed { idx, app ->
                            ComingSoonAppRow(
                                app = app,
                                isTr = isTr,
                                fg = fg,
                                subFg = subFg,
                                softChipBg = softChipBg,
                                iconTint = greyIconTint,
                                onClick = { selectedComingSoon = app }
                            )
                            if (idx < messagingApps.lastIndex) {
                                HorizontalDivider(color = cardBorder.copy(alpha = 0.7f))
                            }
                        }
                    }
                }

                // Separate Health Connect Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardBg,
                    border = BorderStroke(1.5.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ComingSoonAppRow(
                        app = ComingSoonIntegration.HEALTH_CONNECT,
                        isTr = isTr,
                        fg = fg,
                        subFg = subFg,
                        softChipBg = softChipBg,
                        iconTint = greyIconTint,
                        onClick = { selectedComingSoon = ComingSoonIntegration.HEALTH_CONNECT }
                    )
                }

                // Dashed "And more" Tile
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            color = if (isDark) Color(0xFF343B36) else CaMuted,
                            cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = if (isDark) Color(0xFF4B5543) else CaMuted,
                                    style = Stroke(
                                        width = 1.4.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)
                                    )
                                )
                            }
                            Text("+", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = subFg)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTr) "Ve daha fazlası" else "And more",
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = fg
                            )
                            Text(
                                text = if (isTr) {
                                    "Zamanla yeni uygulamalar ve tetikleyiciler eklenecek."
                                } else {
                                    "New apps and triggers can be added over time."
                                },
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = subFg
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // MANAGE GMAIL ACCESS BOTTOM SHEET
        if (showManageGmailSheet) {
            ModalBottomSheet(
                onDismissRequest = { showManageGmailSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = cardBg,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CaInk),
                            contentAlignment = Alignment.Center
                        ) {
                            GmailMGlyph(tint = CaLime, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTr) "Gmail Erişimini Yönet" else "Manage Gmail access",
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = fg
                            )
                            Text(
                                text = connectedEmail?.ifBlank { null }
                                    ?: if (isTr) "Bağlı Google hesabı" else "Connected Google account",
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                color = subFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = softChipBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isTr) "Salt okunur erişim" else "Read-only access",
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = fg
                            )
                            Text(
                                text = if (isTr) {
                                    "IFX yalnızca açtığın E-posta Spark'ları için gelen kutusunu okur. Hiçbir zaman e-posta göndermez veya silmez."
                                } else {
                                    "IFX only reads your inbox for Email Sparks you turn on. It never sends or deletes emails."
                                },
                                fontFamily = Inter,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = subFg
                            )
                        }
                    }

                    // Open Google Account third-party permissions page
                    Surface(
                        onClick = {
                            showManageGmailSheet = false
                            runCatching {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://myaccount.google.com/permissions")
                                )
                                context.startActivity(intent)
                            }
                        },
                        shape = CircleShape,
                        color = cardBg,
                        border = BorderStroke(2.dp, if (isDark) cardBorder else CaInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isTr) "Google Hesap İzinlerini Aç ↗" else "Google Account Permissions ↗",
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = fg
                            )
                        }
                    }

                    // Refresh / Re-verify connection
                    Button(
                        onClick = {
                            showManageGmailSheet = false
                            onConnectOrManageGmail()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaInk,
                            contentColor = CaLime
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (isTr) "Bağlantıyı Yenile" else "Refresh connection",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            color = CaLime
                        )
                    }
                }
            }
        }

        // SCREEN 3: COMING SOON BOTTOM SHEET
        selectedComingSoon?.let { targetApp ->
            ModalBottomSheet(
                onDismissRequest = { selectedComingSoon = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = cardBg,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(softChipBg),
                            contentAlignment = Alignment.Center
                        ) {
                            ComingSoonBrandGlyph(
                                app = targetApp,
                                tint = greyIconTint,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        SoonLockPill(
                            label = if (isTr) "Yakında" else "Soon",
                            bg = softChipBg,
                            fg = subFg
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isTr) "${targetApp.displayName} yakında" else "${targetApp.displayName} is coming",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            letterSpacing = (-0.8).sp,
                            color = fg
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CaLime)
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isTr) "geliyor" else "soon",
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                lineHeight = 28.sp,
                                letterSpacing = (-0.6).sp,
                                color = CaInk
                            )
                        }
                    }

                    Text(
                        text = if (isTr) targetApp.sheetBodyTr else targetApp.sheetBodyEn,
                        fontFamily = Inter,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = subFg
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { selectedComingSoon = null },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaInk,
                            contentColor = CaLime
                        ),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = if (isTr) "Anladım" else "Got it",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = CaLime
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GmailCheckBullet(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(CaInk),
            contentAlignment = Alignment.Center
        ) {
            Text("✓", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = CaLime)
        }
        Text(
            text = text,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = CaInk
        )
    }
}

@Composable
private fun ComingSoonAppRow(
    app: ComingSoonIntegration,
    isTr: Boolean,
    fg: Color,
    subFg: Color,
    softChipBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(softChipBg),
            contentAlignment = Alignment.Center
        ) {
            ComingSoonBrandGlyph(
                app = app,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.displayName,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isTr) app.subtitleTr else app.subtitleEn,
                fontFamily = Inter,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = subFg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        SoonLockPill(
            label = if (isTr) "Yakında" else "Soon",
            bg = softChipBg,
            fg = subFg
        )
    }
}

@Composable
fun SoonLockPill(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        SmallLockGlyph(tint = fg, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ComingSoonBrandGlyph(
    app: ComingSoonIntegration,
    tint: Color,
    modifier: Modifier = Modifier
) {
    when (app) {
        ComingSoonIntegration.WHATSAPP -> WhatsAppGlyph(tint, modifier)
        ComingSoonIntegration.TELEGRAM -> TelegramGlyph(tint, modifier)
        ComingSoonIntegration.INSTAGRAM -> InstagramGlyph(tint, modifier)
        ComingSoonIntegration.HEALTH_CONNECT -> HealthConnectGlyph(tint, modifier)
    }
}

@Composable
fun GmailMGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = (size.minDimension * 0.14f).coerceAtLeast(2.dp.toPx())
        val p = Path().apply {
            moveTo(size.width * 0.14f, size.height * 0.78f)
            lineTo(size.width * 0.14f, size.height * 0.24f)
            lineTo(size.width * 0.50f, size.height * 0.56f)
            lineTo(size.width * 0.86f, size.height * 0.24f)
            lineTo(size.width * 0.86f, size.height * 0.78f)
        }
        drawPath(p, color = tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun WhatsAppGlyph(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_whatsapp),
        contentDescription = "WhatsApp",
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun TelegramGlyph(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_telegram),
        contentDescription = "Telegram",
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun InstagramGlyph(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_instagram),
        contentDescription = "Instagram",
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HealthConnectGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 2.dp.toPx()
        val cy = size.height * 0.54f
        val pulse = Path().apply {
            moveTo(size.width * 0.10f, cy)
            lineTo(size.width * 0.30f, cy)
            lineTo(size.width * 0.42f, size.height * 0.24f)
            lineTo(size.width * 0.56f, size.height * 0.80f)
            lineTo(size.width * 0.68f, cy)
            lineTo(size.width * 0.90f, cy)
        }
        drawPath(pulse, color = tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SmallLockGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 1.5.dp.toPx()
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.28f, size.height * 0.12f),
            size = Size(size.width * 0.44f, size.height * 0.44f),
            style = Stroke(width = s, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.18f, size.height * 0.44f),
            size = Size(size.width * 0.64f, size.height * 0.46f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = s)
        )
    }
}
