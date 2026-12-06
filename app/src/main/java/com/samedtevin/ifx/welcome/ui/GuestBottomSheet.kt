package com.samedtevin.ifx.welcome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.home.ui.LocalIfxIsDark
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter

/**
 * Guest Bottom Sheet matching Image 2:
 * - Anonymous pill tag in IfxLime
 * - "Continue as guest" title & "No account needed." subtitle
 * - 3 checklist rows with circular lime checkmark badges
 * - Disclaimer card: "Clearing app data or uninstalling erases guest data."
 * - Two rounded buttons: "Continue as guest" (lime) and "Sign in instead" (outlined white)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestBottomSheet(
    onDismissRequest: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onSignInInstead: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val handleCol = if (isDark) Color(0xFF343B36) else Color(0xFFE5E7EB)
    val titleCol = if (isDark) Color.White else IfxBlack
    val subCol = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    val boxBg = if (isDark) Color(0xFF1A1F1C) else Color(0xFFF9FAFB)
    val boxBorder = if (isDark) Color(0xFF2B322E) else Color(0xFFE5E7EB)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(handleCol)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Anonymous Tag Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(IfxLime)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Anonymous",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = IfxBlack
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title
            Text(
                text = "Continue as guest",
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                letterSpacing = (-0.5).sp,
                color = titleCol
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Subtitle
            Text(
                text = "No account needed.",
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                color = subCol
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 3 Feature Checklist Items
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GuestFeatureRow(text = "Works fully offline", textColor = titleCol)
                GuestFeatureRow(text = "Sparks and notes stay on this device", textColor = titleCol)
                GuestFeatureRow(text = "Sign in later to back up and sync", textColor = titleCol)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Disclaimer Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(boxBg)
                    .border(1.dp, boxBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Clearing app data or uninstalling erases guest data.",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = subCol
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Primary Button: Continue as guest
            Button(
                onClick = onContinueAsGuest,
                colors = ButtonDefaults.buttonColors(
                    containerColor = IfxLime,
                    contentColor = IfxBlack
                ),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = "Continue as guest",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = IfxBlack
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary Button: Sign in instead
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (isDark) Color(0xFF1C211E) else Color.White)
                    .border(1.5.dp, if (isDark) Color(0xFF37403B) else IfxBlack, RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSignInInstead
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sign in instead",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = titleCol
                )
            }
        }
    }
}

@Composable
private fun GuestFeatureRow(text: String, textColor: Color = IfxBlack) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(IfxLime),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_check),
                contentDescription = null,
                tint = IfxBlack,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = text,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = textColor
        )
    }
}
