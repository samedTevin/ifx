package com.samedtevin.ifx.home.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class IfxAiLogoState {
    IDLE,
    THINKING,
    DONE,
    OFFLINE
}

enum class AiDockSide {
    NONE,
    LEFT,
    RIGHT
}

/**
 * Brand-authentic `ifx AI` squircle mark with Idle / Thinking / Done state badge.
 * Used at 60dp for the floating launcher, 40dp in the Spark Assistant header,
 * and 34dp inside the edge-docked tab.
 */
@Composable
fun IfxAiLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    state: IfxAiLogoState = IfxAiLogoState.IDLE,
    compactBadge: Boolean = size < 48.dp,
    showLimeOutline: Boolean = false,
    isDark: Boolean = false,
    cutoutColor: Color = if (isDark) Color(0xFF0C0E0D) else Color.White
) {
    val cornerRadius = size * 0.28f
    val fontSize = (size.value * 0.34f).sp
    val badgeHeight = if (compactBadge) size * 0.38f else size * 0.36f
    val badgeMinWidth = if (compactBadge) badgeHeight else size * 0.50f
    val outlineColor = when {
        showLimeOutline -> IfxLime
        isDark -> Color(0xFF2B322C)
        else -> Color.Transparent
    }
    val outlineWidth = if (showLimeOutline) 2.dp else if (isDark) 1.dp else 0.dp

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Black squircle with bold "if" (white) + "x" (lime)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(IfxBlack)
                .then(
                    if (outlineWidth > 0.dp) {
                        Modifier.border(outlineWidth, outlineColor, RoundedCornerShape(cornerRadius))
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Black)) {
                        append("if")
                    }
                    withStyle(SpanStyle(color = IfxLime, fontWeight = FontWeight.Black)) {
                        append("x")
                    }
                },
                fontFamily = Inter,
                fontSize = fontSize,
                letterSpacing = (-0.8).sp
            )
        }

        // Bottom-right overlapping state pill/badge
        val badgeOffset = if (compactBadge) 3.dp else 4.dp
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = badgeOffset, y = badgeOffset)
                .height(badgeHeight)
                .clip(CircleShape)
                .background(cutoutColor)
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (state == IfxAiLogoState.OFFLINE) Color(0xFFDDE2DB) else IfxLime)
                    .padding(horizontal = if (compactBadge) 4.dp else 6.dp),
                contentAlignment = Alignment.Center
            ) {
                when (state) {
                    IfxAiLogoState.IDLE -> {
                        if (compactBadge) {
                            FourPointSparkleGlyph(
                                tint = IfxBlack,
                                modifier = Modifier.size((badgeHeight.value * 0.56f).dp)
                            )
                        } else {
                            Text(
                                text = "AI",
                                fontFamily = Inter,
                                fontWeight = FontWeight.Black,
                                fontSize = (size.value * 0.20f).sp,
                                lineHeight = (size.value * 0.20f).sp,
                                color = IfxBlack
                            )
                        }
                    }

                    IfxAiLogoState.THINKING -> {
                        MiniThinkingDots(
                            dotSize = if (compactBadge) 2.6.dp else 3.4.dp,
                            tint = IfxBlack
                        )
                    }

                    IfxAiLogoState.DONE -> {
                        MiniCheckGlyph(
                            tint = IfxBlack,
                            modifier = Modifier.size((badgeHeight.value * 0.56f).dp)
                        )
                    }

                    IfxAiLogoState.OFFLINE -> {
                        Canvas(modifier = Modifier.size((badgeHeight.value * 0.52f).dp)) {
                            drawLine(
                                color = Color(0xFF525866),
                                start = Offset(this.size.width * 0.20f, this.size.height * 0.20f),
                                end = Offset(this.size.width * 0.80f, this.size.height * 0.80f),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniThinkingDots(dotSize: Dp, tint: Color) {
    val transition = rememberInfiniteTransition(label = "miniAiDots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "miniAiDotsPhase"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            val wave = sin(phase - idx * 0.9f)
            val alpha = (0.45f + 0.55f * ((wave + 1f) / 2f)).coerceIn(0.35f, 1f)
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
    }
}

@Composable
private fun MiniCheckGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.9.dp.toPx()
        val p = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.54f)
            lineTo(size.width * 0.42f, size.height * 0.78f)
            lineTo(size.width * 0.84f, size.height * 0.24f)
        }
        drawPath(
            path = p,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun DragEdgeArrowsGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.8.dp.toPx()
        val cy = size.height / 2f
        val cx = size.width / 2f
        // Center vertical bar
        drawLine(tint, Offset(cx, size.height * 0.16f), Offset(cx, size.height * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
        // Left arrow
        drawLine(tint, Offset(size.width * 0.12f, cy), Offset(cx - 2.dp.toPx(), cy), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.12f, cy), Offset(size.width * 0.28f, size.height * 0.30f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.12f, cy), Offset(size.width * 0.28f, size.height * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
        // Right arrow
        drawLine(tint, Offset(cx + 2.dp.toPx(), cy), Offset(size.width * 0.88f, cy), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.88f, cy), Offset(size.width * 0.72f, size.height * 0.30f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.88f, cy), Offset(size.width * 0.72f, size.height * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/**
 * Floating draggable `ifx AI` assistant launcher with:
 *  - Dismissible "Need a hand? Ask ifx AI." tooltip pill
 *  - Drag-to-edge docking into a sleek lime side tab (Left or Right)
 *  - Drag-to-bottom "HIDE FOR NOW" circular dismiss target
 */
@Composable
fun IfxFloatingAiOverlay(
    isDark: Boolean,
    appLanguage: AppLanguage,
    onOpenAssistant: () -> Unit,
    onHideForNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val buttonSizeDp = 60.dp
    val buttonSizePx = with(density) { buttonSizeDp.toPx() }
    val sideMarginPx = with(density) { 20.dp.toPx() }
    val topSafePx = with(density) { 78.dp.toPx() }
    val bottomSafePx = with(density) { 104.dp.toPx() }

    var dockSide by rememberSaveable { mutableStateOf(AiDockSide.NONE) }
    var isDragging by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }
    var posX by remember { mutableFloatStateOf(0f) }
    var posY by remember { mutableFloatStateOf(0f) }
    val tooltipVariants = remember(appLanguage) {
        when (appLanguage) {
            AppLanguage.TURKISH -> listOf(
                "Yardım mı lazım? " to "ifx AI'a sor.",
                "Rutin mi kuracaksın? " to "Spark oluştur.",
                "Karanlık mod mu? " to "Söyle yeter.",
                "Son çalışmalara bak? " to "ifx AI'a sor.",
                "Dil mi değiştireceksin? " to "Hemen yapayım."
            )
            AppLanguage.ARABIC -> listOf(
                "تحتاج مساعدة؟ " to "اسأل ifx AI.",
                "تريد أتمتة روتين؟ " to "أنشئ Spark.",
                "تبديل الوضع الداكن؟ " to "اطلب فقط.",
                "مراجعة آخر التشغيلات؟ " to "اسأل ifx AI.",
                "تغيير اللغة؟ " to "أخبرني فقط."
            )
            else -> listOf(
                "Need a hand? " to "Ask ifx AI.",
                "Automate a routine? " to "Draft a Spark.",
                "Want Dark Mode? " to "Just ask.",
                "Check recent runs? " to "Ask ifx AI.",
                "Switch language? " to "Say the word."
            )
        }
    }
    var tooltipIndex by remember { mutableIntStateOf((tooltipVariants.indices).random()) }
    var showTooltip by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(showTooltip, tooltipVariants) {
        if (showTooltip) {
            delay(3600L)
            tooltipIndex = (tooltipIndex + 1) % tooltipVariants.size
            delay(3600L)
            showTooltip = false
        }
    }

    val (tooltipPrefix, tooltipAccent) = tooltipVariants[tooltipIndex % tooltipVariants.size]
    val dragHint = when (appLanguage) {
        AppLanguage.TURKISH -> "Sabitlemek için kenara sürükle"
        AppLanguage.ARABIC -> "اسحب إلى الحافة للتثبيت"
        else -> "Drag to an edge to dock"
    }
    val hideLabel = when (appLanguage) {
        AppLanguage.TURKISH -> "ŞİMDİLİK GİZLE"
        AppLanguage.ARABIC -> "إخفاء الآن"
        else -> "HIDE FOR NOW"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(buttonSizePx)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(buttonSizePx)

        if (!initialized && maxW > buttonSizePx && maxH > buttonSizePx) {
            posX = (maxW - buttonSizePx - sideMarginPx).coerceAtLeast(sideMarginPx)
            posY = (maxH - buttonSizePx - bottomSafePx).coerceAtLeast(topSafePx)
            initialized = true
        }

        val centerX = posX + buttonSizePx / 2f
        val centerY = posY + buttonSizePx / 2f
        val edgeZoneWidthPx = with(density) { 58.dp.toPx() }
        val hideCenterX = maxW / 2f
        val hideCenterY = maxH - with(density) { 86.dp.toPx() }
        val hideRadiusPx = with(density) { 54.dp.toPx() }

        val hoveringLeftDock = isDragging && centerX <= edgeZoneWidthPx + buttonSizePx * 0.25f
        val hoveringRightDock = isDragging && centerX >= maxW - edgeZoneWidthPx - buttonSizePx * 0.25f
        val hoveringHide = isDragging && hypot(centerX - hideCenterX, centerY - hideCenterY) <= hideRadiusPx + buttonSizePx * 0.35f

        // 1. Dragging Scrim + Left/Right Dock Zones + Top Hint + Bottom Hide Target
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDark) Color(0xFF0A0C0B).copy(alpha = 0.62f)
                        else Color.White.copy(alpha = 0.58f)
                    )
            ) {
                // Top black banner: "Drag to an edge to dock"
                Surface(
                    shape = CircleShape,
                    color = IfxBlack,
                    border = if (isDark) BorderStroke(1.dp, Color(0xFF2E3631)) else null,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        DragEdgeArrowsGlyph(tint = IfxLime, modifier = Modifier.size(16.dp))
                        Text(
                            text = dragHint,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color.White
                        )
                    }
                }

                // Left dashed lime dock zone
                EdgeDockZone(
                    isLeft = true,
                    isHighlighted = hoveringLeftDock,
                    isDark = isDark,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(50.dp)
                        .height(190.dp)
                )

                // Right dashed lime dock zone
                EdgeDockZone(
                    isLeft = false,
                    isHighlighted = hoveringRightDock,
                    isDark = isDark,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(50.dp)
                        .height(190.dp)
                )

                // Bottom-center circular dashed "X / HIDE FOR NOW" target
                val hideScale by animateFloatAsState(
                    targetValue = if (hoveringHide) 1.15f else 1f,
                    animationSpec = spring(stiffness = 400f),
                    label = "hideTargetScale"
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .scale(hideScale),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = if (hoveringHide) Color(0xFFFEE2E2) else if (isDark) Color(0xFF1A1F1C) else Color.White
                            )
                            drawCircle(
                                color = if (hoveringHide) Color(0xFFDC2626) else if (isDark) IfxLime else IfxBlack,
                                style = Stroke(
                                    width = 1.8.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                )
                            )
                        }
                        Text(
                            text = "✕",
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = if (hoveringHide) Color(0xFFDC2626) else if (isDark) Color.White else IfxBlack
                        )
                    }
                    Text(
                        text = hideLabel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp,
                        color = if (hoveringHide) Color(0xFFDC2626) else if (isDark) Color.White else IfxBlack
                    )
                }
            }
        }

        // 2. Tooltip pill above the floating button ("Need a hand? Ask ifx AI.")
        if (!isDragging && dockSide == AiDockSide.NONE && showTooltip && initialized) {
            val tooltipY = (posY - with(density) { 46.dp.toPx() }).coerceAtLeast(topSafePx)
            Surface(
                onClick = {
                    showTooltip = false
                    onOpenAssistant()
                },
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 4.dp
                ),
                color = IfxBlack,
                border = if (isDark) BorderStroke(1.dp, Color(0xFF2E3631)) else null,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 20.dp)
                    .offset { IntOffset(0, tooltipY.roundToInt()) }
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) {
                            append(tooltipPrefix)
                        }
                        withStyle(SpanStyle(color = IfxLime, fontWeight = FontWeight.ExtraBold)) {
                            append(tooltipAccent)
                        }
                    },
                    fontFamily = Inter,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // 3. Either the Docked Edge Tab OR the Floating 60dp `ifx AI` Button
        if (dockSide != AiDockSide.NONE && !isDragging) {
            val isLeft = dockSide == AiDockSide.LEFT
            val clampedY = posY.coerceIn(topSafePx, (maxH - with(density) { 74.dp.toPx() }).coerceAtLeast(topSafePx))
            val tabShape = if (isLeft) {
                RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
            }
            Box(
                modifier = Modifier
                    .align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                    .offset { IntOffset(0, clampedY.roundToInt()) }
                    .pointerInput(maxW, maxH, dockSide) {
                        detectDragGestures(
                            onDragStart = {
                                showTooltip = false
                                isDragging = true
                                posX = if (isLeft) 8f else (maxW - buttonSizePx - 8f)
                                posY = clampedY
                                dockSide = AiDockSide.NONE
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                posX = (posX + dragAmount.x).coerceIn(0f, (maxW - buttonSizePx).coerceAtLeast(0f))
                                posY = (posY + dragAmount.y).coerceIn(topSafePx, (maxH - buttonSizePx - 16f).coerceAtLeast(topSafePx))
                            },
                            onDragEnd = {
                                isDragging = false
                                val cx = posX + buttonSizePx / 2f
                                val cy = posY + buttonSizePx / 2f
                                when {
                                    hypot(cx - hideCenterX, cy - hideCenterY) <= hideRadiusPx + buttonSizePx * 0.35f -> onHideForNow()
                                    cx <= edgeZoneWidthPx + buttonSizePx * 0.25f -> dockSide = AiDockSide.LEFT
                                    cx >= maxW - edgeZoneWidthPx - buttonSizePx * 0.25f -> dockSide = AiDockSide.RIGHT
                                    else -> {
                                        dockSide = AiDockSide.NONE
                                        posX = posX.coerceIn(sideMarginPx, (maxW - buttonSizePx - sideMarginPx).coerceAtLeast(sideMarginPx))
                                    }
                                }
                            },
                            onDragCancel = { isDragging = false }
                        )
                    }
                    .shadow(6.dp, tabShape)
                    .clip(tabShape)
                    .background(IfxLime)
                    .border(1.5.dp, IfxBlack, tabShape)
                    .clickable {
                        showTooltip = false
                        onOpenAssistant()
                    }
                    .padding(
                        start = if (isLeft) 8.dp else 10.dp,
                        end = if (isLeft) 10.dp else 8.dp,
                        top = 7.dp,
                        bottom = 7.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                IfxAiLogoBadge(
                    size = 36.dp,
                    state = IfxAiLogoState.IDLE,
                    compactBadge = true,
                    cutoutColor = IfxLime
                )
            }
        } else if (initialized) {
            val bubbleScale by animateFloatAsState(
                targetValue = if (isDragging) 1.08f else 1f,
                animationSpec = spring(stiffness = 420f),
                label = "floatingAiScale"
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                    .scale(bubbleScale)
                    .pointerInput(maxW, maxH) {
                        detectDragGestures(
                            onDragStart = {
                                showTooltip = false
                                isDragging = true
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                posX = (posX + dragAmount.x).coerceIn(0f, (maxW - buttonSizePx).coerceAtLeast(0f))
                                posY = (posY + dragAmount.y).coerceIn(topSafePx, (maxH - buttonSizePx - 16f).coerceAtLeast(topSafePx))
                            },
                            onDragEnd = {
                                isDragging = false
                                val cx = posX + buttonSizePx / 2f
                                val cy = posY + buttonSizePx / 2f
                                when {
                                    hypot(cx - hideCenterX, cy - hideCenterY) <= hideRadiusPx + buttonSizePx * 0.35f -> {
                                        onHideForNow()
                                    }
                                    cx <= edgeZoneWidthPx + buttonSizePx * 0.25f -> {
                                        dockSide = AiDockSide.LEFT
                                    }
                                    cx >= maxW - edgeZoneWidthPx - buttonSizePx * 0.25f -> {
                                        dockSide = AiDockSide.RIGHT
                                    }
                                    else -> {
                                        dockSide = AiDockSide.NONE
                                        posX = posX.coerceIn(sideMarginPx, (maxW - buttonSizePx - sideMarginPx).coerceAtLeast(sideMarginPx))
                                        posY = posY.coerceIn(topSafePx, (maxH - buttonSizePx - bottomSafePx).coerceAtLeast(topSafePx))
                                    }
                                }
                            },
                            onDragCancel = { isDragging = false }
                        )
                    }
                    .clickable {
                        showTooltip = false
                        onOpenAssistant()
                    }
            ) {
                IfxAiLogoBadge(
                    size = buttonSizeDp,
                    state = IfxAiLogoState.IDLE,
                    compactBadge = false,
                    showLimeOutline = true,
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun EdgeDockZone(
    isLeft: Boolean,
    isHighlighted: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = 24.dp.toPx()
        val rect = Rect(0f, 0f, size.width, size.height)
        val roundRect = if (isLeft) {
            RoundRect(
                rect = rect,
                topLeft = CornerRadius.Zero,
                bottomLeft = CornerRadius.Zero,
                topRight = CornerRadius(r, r),
                bottomRight = CornerRadius(r, r)
            )
        } else {
            RoundRect(
                rect = rect,
                topLeft = CornerRadius(r, r),
                bottomLeft = CornerRadius(r, r),
                topRight = CornerRadius.Zero,
                bottomRight = CornerRadius.Zero
            )
        }
        val path = Path().apply { addRoundRect(roundRect) }
        drawPath(
            path = path,
            color = IfxLime.copy(alpha = if (isHighlighted) 0.72f else 0.42f)
        )
        drawPath(
            path = path,
            color = if (isDark) IfxLime else IfxBlack,
            style = Stroke(
                width = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        )
    }
}
