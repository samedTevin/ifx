package com.samedtevin.ifx.onboarding.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.home.ui.LocalIfxIsDark
import com.samedtevin.ifx.home.ui.LocalIfxLanguage
import com.samedtevin.ifx.ui.theme.IFXTheme
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.IfxMuted
import com.samedtevin.ifx.ui.theme.Inter

/**
 * Second Onboarding Page: "Create your flow, [visually]"
 * Keeps the existing full-bleed light grid background (`ic_bg_grid_light`)
 * and demonstrates the visual node builder with Trigger, Condition, branched Actions, and + Add step.
 */
@Composable
fun OnboardingSecondPageContent(
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val oStrings = androidx.compose.runtime.remember(appLanguage) { onboardingStringsFor(appLanguage) }
    val headCol = if (isDark) Color.White else IfxBlack
    val wireColor = if (isDark) Color(0xFF6B766E) else IfxBlack
    val darkCardBg = if (isDark) Color(0xFF141816) else IfxBlack
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0C0E0D) else Color.White)
    ) {
        Image(
            painter = painterResource(id = if (isDark) R.drawable.ic_bg_grid_dark else R.drawable.ic_bg_grid_light),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 62.dp, bottom = 114.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Top
        ) {
            // 2. Display Headline: "Create your / flow, [visually]" + Subtitle
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = oStrings.p2HeadTop,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Black,
                    fontSize = 37.sp,
                    lineHeight = 41.sp,
                    letterSpacing = (-1.2).sp,
                    color = headCol
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (oStrings.p2HeadPrefix.isNotEmpty()) {
                        Text(
                            text = oStrings.p2HeadPrefix,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Black,
                            fontSize = 37.sp,
                            lineHeight = 41.sp,
                            letterSpacing = (-1.2).sp,
                            color = headCol
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(IfxLime)
                            .padding(horizontal = 10.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = oStrings.p2HeadHighlight,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Black,
                            fontSize = 36.sp,
                            lineHeight = 40.sp,
                            letterSpacing = (-1.2).sp,
                            color = IfxBlack
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = oStrings.p2Subtitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B5563)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. Visual Flow Builder Diagram
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Trigger Node (Black with Lime Mail Circle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .align(Alignment.Start)
                        .shadow(if (isDark) 0.dp else 8.dp, RoundedCornerShape(24.dp), spotColor = Color(0x33000000))
                        .background(darkCardBg, RoundedCornerShape(24.dp))
                        .then(
                            if (isDark) Modifier.border(1.dp, Color(0xFF2B312D), RoundedCornerShape(24.dp))
                            else Modifier
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(IfxLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_auth_mail),
                            contentDescription = "Trigger mail",
                            tint = IfxBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = oStrings.p2TriggerTag,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.sp,
                            color = IfxLime
                        )
                        Text(
                            text = oStrings.p2TriggerText,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = Color.White
                        )
                    }
                }

                // Plus Connector between Trigger and Condition
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .width(40.dp)
                        .align(Alignment.Start)
                        .padding(start = 52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = wireColor,
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(IfxBlack)
                            .border(2.dp, IfxLime, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            color = IfxLime,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Condition Node (Electric Lime with Black Diamond Circle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .align(Alignment.Start)
                        .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = Color(0x28C6FF3F))
                        .background(IfxLime, RoundedCornerShape(24.dp))
                        .border(1.5.dp, IfxBlack, RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(IfxBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            val halfW = size.width / 2f
                            val halfH = size.height / 2f
                            val diamond = Path().apply {
                                moveTo(halfW, 0f)
                                lineTo(size.width, halfH)
                                lineTo(halfW, size.height)
                                lineTo(0f, halfH)
                                close()
                            }
                            drawPath(
                                path = diamond,
                                color = IfxLime,
                                style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = oStrings.p2ConditionTag,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.sp,
                            color = IfxBlack
                        )
                        Text(
                            text = oStrings.p2ConditionText,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = IfxBlack
                        )
                    }
                }

                // Two Downward Branching Arrows
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    repeat(2) { idx ->
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            val centerX = size.width * if (idx == 0) 0.50f else 0.50f
                            val bottomY = size.height - 3.dp.toPx()

                            drawLine(
                                color = wireColor,
                                start = Offset(centerX, 0f),
                                end = Offset(centerX, bottomY),
                                strokeWidth = 2.dp.toPx()
                            )

                            val arrowPath = Path().apply {
                                moveTo(centerX, bottomY + 3.dp.toPx())
                                lineTo(centerX - 6.dp.toPx(), bottomY - 8.dp.toPx())
                                lineTo(centerX + 6.dp.toPx(), bottomY - 8.dp.toPx())
                                close()
                            }
                            drawPath(arrowPath, color = IfxLime)
                            drawPath(arrowPath, color = wireColor, style = Stroke(1.5.dp.toPx()))
                        }
                    }
                }

                // Side-by-Side Action Cards (Black with top-left Lime icon circle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ActionFlowCard(
                        iconRes = R.drawable.ic_calendar_outline,
                        actionTag = oStrings.p2ActionTag,
                        title = oStrings.p2ActionCalendar,
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                    ActionFlowCard(
                        iconRes = R.drawable.ic_tile_notebook,
                        actionTag = oStrings.p2ActionTag,
                        title = oStrings.p2ActionNotebook,
                        isDark = isDark,
                        useTileImage = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Dashed "+ Add step" Placeholder
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            if (isDark) Color(0xFF141816).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.85f),
                            RoundedCornerShape(24.dp)
                        )
                        .dashedBorder(
                            color = if (isDark) Color(0xFF3A423D) else Color(0xFFB0B5BC),
                            strokeWidth = 1.5.dp,
                            dashLength = 7.dp,
                            gapLength = 5.dp,
                            cornerRadius = 24.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "+",
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = if (isDark) Color(0xFF9CA3AF) else IfxMuted
                        )
                        Text(
                            text = oStrings.p2AddStep,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = if (isDark) Color(0xFF9CA3AF) else IfxMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionFlowCard(
    iconRes: Int,
    actionTag: String,
    title: String,
    isDark: Boolean = false,
    modifier: Modifier = Modifier,
    useTileImage: Boolean = false
) {
    Column(
        modifier = modifier
            .shadow(if (isDark) 0.dp else 8.dp, RoundedCornerShape(22.dp), spotColor = Color(0x33000000))
            .background(if (isDark) Color(0xFF141816) else IfxBlack, RoundedCornerShape(22.dp))
            .then(
                if (isDark) Modifier.border(1.dp, Color(0xFF2B312D), RoundedCornerShape(22.dp))
                else Modifier
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(IfxLime),
            contentAlignment = Alignment.Center
        ) {
            if (useTileImage) {
                Canvas(modifier = Modifier.size(15.dp)) {
                    val stroke = 1.6.dp.toPx()
                    val w = size.width
                    val h = size.height
                    drawRoundRect(
                        color = IfxBlack,
                        topLeft = Offset(w * 0.14f, h * 0.08f),
                        size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.84f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                        style = Stroke(width = stroke)
                    )
                    drawLine(
                        color = IfxBlack,
                        start = Offset(w * 0.30f, h * 0.36f),
                        end = Offset(w * 0.70f, h * 0.36f),
                        strokeWidth = stroke
                    )
                    drawLine(
                        color = IfxBlack,
                        start = Offset(w * 0.30f, h * 0.60f),
                        end = Offset(w * 0.60f, h * 0.60f),
                        strokeWidth = stroke
                    )
                }
            } else {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = title,
                    tint = IfxBlack,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = actionTag,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = IfxLime
            )
            Text(
                text = title,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                color = Color.White
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingSecondPagePreview() {
    IFXTheme {
        OnboardingSecondPageContent()
    }
}
