package com.samedtevin.ifx.home.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.NotebookEntry
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class IfxSwipeGlyph {
    STAR,
    STAR_FILLED,
    TRASH,
    PIN,
    BUILDER,
    DUPLICATE,
    PAUSE,
    PLAY,
    EDIT,
    SHARE
}

/**
 * Crisp 2–2.5px rounded-cap line glyphs used across IFX swipe layers, badges, and long-press sheets.
 */
@Composable
fun IfxSwipeGlyphIcon(
    glyph: IfxSwipeGlyph,
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = (w * 0.11f).coerceIn(1.8.dp.toPx(), 2.6.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (glyph) {
            IfxSwipeGlyph.STAR, IfxSwipeGlyph.STAR_FILLED -> {
                val path = Path()
                val cx = w / 2f
                val cy = h / 2f
                val outerR = w * 0.43f
                val innerR = w * 0.20f
                for (i in 0 until 10) {
                    val angle = (-90.0 + i * 36.0) * PI / 180.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                if (glyph == IfxSwipeGlyph.STAR_FILLED) {
                    drawPath(path = path, color = tint, style = Fill)
                    drawPath(path = path, color = tint, style = stroke)
                } else {
                    drawPath(path = path, color = tint, style = stroke)
                }
            }

            IfxSwipeGlyph.TRASH -> {
                // Lid
                drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.35f, h * 0.26f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.62f, h * 0.16f), Offset(w * 0.65f, h * 0.26f), stroke.width, StrokeCap.Round)
                // Bin body
                val body = Path().apply {
                    moveTo(w * 0.25f, h * 0.26f)
                    lineTo(w * 0.30f, h * 0.82f)
                    lineTo(w * 0.70f, h * 0.82f)
                    lineTo(w * 0.75f, h * 0.26f)
                }
                drawPath(body, tint, style = stroke)
                // Inner ribs
                drawLine(tint, Offset(w * 0.43f, h * 0.42f), Offset(w * 0.44f, h * 0.68f), stroke.width * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.57f, h * 0.42f), Offset(w * 0.56f, h * 0.68f), stroke.width * 0.85f, StrokeCap.Round)
            }

            IfxSwipeGlyph.PIN -> {
                // Vertical thumbtack
                drawLine(tint, Offset(w * 0.30f, h * 0.18f), Offset(w * 0.70f, h * 0.18f), stroke.width, StrokeCap.Round)
                val body = Path().apply {
                    moveTo(w * 0.36f, h * 0.18f)
                    lineTo(w * 0.36f, h * 0.44f)
                    lineTo(w * 0.24f, h * 0.60f)
                    lineTo(w * 0.76f, h * 0.60f)
                    lineTo(w * 0.64f, h * 0.44f)
                    lineTo(w * 0.64f, h * 0.18f)
                }
                drawPath(body, tint, style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.60f), Offset(w * 0.50f, h * 0.88f), stroke.width, StrokeCap.Round)
            }

            IfxSwipeGlyph.BUILDER -> {
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.28f, h * 0.26f), style = stroke)
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.72f, h * 0.74f), style = stroke)
                val wire = Path().apply {
                    moveTo(w * 0.40f, h * 0.26f)
                    cubicTo(w * 0.64f, h * 0.26f, w * 0.36f, h * 0.74f, w * 0.60f, h * 0.74f)
                }
                drawPath(wire, tint, style = stroke)
            }

            IfxSwipeGlyph.DUPLICATE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.34f, h * 0.34f),
                    size = Size(w * 0.48f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.10f),
                    style = stroke
                )
                val back = Path().apply {
                    moveTo(w * 0.64f, h * 0.34f)
                    lineTo(w * 0.64f, h * 0.22f)
                    lineTo(w * 0.22f, h * 0.22f)
                    lineTo(w * 0.22f, h * 0.64f)
                    lineTo(w * 0.34f, h * 0.64f)
                }
                drawPath(back, tint, style = stroke)
            }

            IfxSwipeGlyph.PAUSE -> {
                drawLine(tint, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.36f, h * 0.76f), stroke.width * 1.1f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.64f, h * 0.24f), Offset(w * 0.64f, h * 0.76f), stroke.width * 1.1f, StrokeCap.Round)
            }

            IfxSwipeGlyph.PLAY -> {
                val tri = Path().apply {
                    moveTo(w * 0.32f, h * 0.22f)
                    lineTo(w * 0.76f, h * 0.50f)
                    lineTo(w * 0.32f, h * 0.78f)
                    close()
                }
                drawPath(tri, tint, style = stroke)
            }

            IfxSwipeGlyph.EDIT -> {
                val pencil = Path().apply {
                    moveTo(w * 0.22f, h * 0.78f)
                    lineTo(w * 0.28f, h * 0.56f)
                    lineTo(w * 0.68f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.32f)
                    lineTo(w * 0.42f, h * 0.72f)
                    close()
                }
                drawPath(pencil, tint, style = stroke)
            }

            IfxSwipeGlyph.SHARE -> {
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.72f, h * 0.24f), style = stroke)
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.26f, h * 0.50f), style = stroke)
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.72f, h * 0.76f), style = stroke)
                drawLine(tint, Offset(w * 0.35f, h * 0.45f), Offset(w * 0.63f, h * 0.29f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.35f, h * 0.55f), Offset(w * 0.63f, h * 0.71f), stroke.width, StrokeCap.Round)
            }
        }
    }
}

/**
 * IFX Branded Horizontal Swipe Wrapper:
 * - Both swipe reveal layers are Ink Black (`#0B0B0C`). Icon + uppercase label differentiate actions.
 * - Optional Tinder-style rotation (`enableTilt = true`) + top-edge floating stamp pill (`showTopStamp = true`).
 * - Crossing the 40% threshold fills the icon circle Electric Lime (`#C6FF3D`) and fires a short haptic tick.
 * - Uses `detectHorizontalDragGestures` so vertical scrolling stays completely smooth.
 */
@Composable
fun IfxSwipeActionCard(
    cornerRadius: Dp = 28.dp,
    swipeRightLabel: String? = null,
    swipeRightGlyph: IfxSwipeGlyph = IfxSwipeGlyph.STAR_FILLED,
    onSwipeRight: (() -> Unit)? = null,
    swipeLeftLabel: String? = null,
    swipeLeftGlyph: IfxSwipeGlyph = IfxSwipeGlyph.TRASH,
    onSwipeLeft: (() -> Unit)? = null,
    enableTilt: Boolean = true,
    showTopStamp: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(with(density) { 320.dp.toPx() }) }
    var tickedThreshold by remember { mutableStateOf(false) }

    val currentOnSwipeRight by rememberUpdatedState(onSwipeRight)
    val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)

    val triggerThresholdPx = (cardWidthPx * 0.36f).coerceIn(
        with(density) { 84.dp.toPx() },
        with(density) { 140.dp.toPx() }
    )
    val maxDragPx = (cardWidthPx * 0.46f).coerceAtLeast(triggerThresholdPx + with(density) { 24.dp.toPx() })
    val shape = RoundedCornerShape(cornerRadius)

    val currentOffset = offsetX.value
    val isSwipingRight = currentOffset > 4f && onSwipeRight != null
    val isSwipingLeft = currentOffset < -4f && onSwipeLeft != null
    val dragProgress = (abs(currentOffset) / triggerThresholdPx).coerceIn(0f, 1.25f)
    val pastThreshold = abs(currentOffset) >= triggerThresholdPx
    val tiltDegrees = if (enableTilt) {
        ((currentOffset / triggerThresholdPx).coerceIn(-1.2f, 1.2f)) * 4.5f
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                if (size.width > 0) cardWidthPx = size.width.toFloat()
            }
    ) {
        // Ink Black reveal layer behind the card
        if (isSwipingRight || isSwipingLeft) {
            val glyph = if (isSwipingRight) swipeRightGlyph else swipeLeftGlyph
            val label = (if (isSwipingRight) swipeRightLabel else swipeLeftLabel).orEmpty().uppercase()

            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(IfxBlack)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isSwipingRight) Arrangement.Start else Arrangement.End
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (pastThreshold) IfxLime else Color(0xFF1A1E1B))
                            .border(
                                width = if (pastThreshold) 0.dp else 1.8.dp,
                                color = if (pastThreshold) Color.Transparent else IfxLime,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        IfxSwipeGlyphIcon(
                            glyph = glyph,
                            tint = if (pastThreshold) IfxBlack else IfxLime,
                            size = 22.dp
                        )
                    }

                    Text(
                        text = label,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Foreground draggable + tilting card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer {
                    rotationZ = tiltDegrees
                }
                .pointerInput(onSwipeRight != null, onSwipeLeft != null) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            tickedThreshold = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            val next = offsetX.value + dragAmount
                            val minAllowed = if (currentOnSwipeLeft != null) -maxDragPx else 0f
                            val maxAllowed = if (currentOnSwipeRight != null) maxDragPx else 0f
                            val clamped = next.coerceIn(minAllowed, maxAllowed)
                            if (clamped != offsetX.value) {
                                change.consume()
                                val nowPast = abs(clamped) >= triggerThresholdPx
                                if (nowPast && !tickedThreshold) {
                                    tickedThreshold = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (!nowPast && tickedThreshold) {
                                    tickedThreshold = false
                                }
                                scope.launch { offsetX.snapTo(clamped) }
                            }
                        },
                        onDragEnd = {
                            val finalOffset = offsetX.value
                            tickedThreshold = false
                            scope.launch {
                                when {
                                    finalOffset >= triggerThresholdPx && currentOnSwipeRight != null -> {
                                        currentOnSwipeRight?.invoke()
                                    }
                                    finalOffset <= -triggerThresholdPx && currentOnSwipeLeft != null -> {
                                        currentOnSwipeLeft?.invoke()
                                    }
                                }
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            tickedThreshold = false
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                )
                            }
                        }
                    )
                }
        ) {
            content()

            // Top-edge Tinder-style stamp pill while dragging (Spark cards)
            if (showTopStamp && (isSwipingRight || isSwipingLeft) && dragProgress >= 0.20f) {
                val stampLabel = (if (isSwipingRight) swipeRightLabel else swipeLeftLabel).orEmpty().uppercase()
                val stampGlyph = if (isSwipingRight) swipeRightGlyph else swipeLeftGlyph
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSwipingRight) IfxBlack else Color.White,
                    border = if (isSwipingRight) null else BorderStroke(2.dp, IfxBlack),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(if (isSwipingRight) Alignment.TopStart else Alignment.TopEnd)
                        .offset(
                            x = if (isSwipingRight) 18.dp else (-18).dp,
                            y = (-14).dp
                        )
                        .graphicsLayer {
                            rotationZ = if (isSwipingRight) -4f else 4f
                        }
                        .zIndex(4f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IfxSwipeGlyphIcon(
                            glyph = stampGlyph,
                            tint = if (isSwipingRight) IfxLime else IfxBlack,
                            size = 14.dp
                        )
                        Text(
                            text = stampLabel,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            letterSpacing = 0.8.sp,
                            color = if (isSwipingRight) IfxLime else IfxBlack,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Data holder for the 5-second IFX bottom Undo Bar.
 */
data class IfxUndoBannerState(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val onUndo: () -> Unit
)

/**
 * Sleek Ink Black 5-second Undo Bar with an animated Electric Lime countdown ring and lime Undo pill.
 */
data class IfxSwipeStrings(
    val favoriteStamp: String,
    val unfavoriteStamp: String,
    val pinStamp: String,
    val unpinStamp: String,
    val deleteStamp: String,
    val undoButton: String,
    val addedToFavorites: String,
    val removedFromFavorites: String,
    val pinnedToTopToast: String,
    val unpinnedToast: String,
    val itemDeleted: (String) -> String,
    val activeBadge: String,
    val pausedBadge: String,
    val stepsAndRuns: (Int, Int) -> String,
    val addToFavorites: String,
    val removeFromFavorites: String,
    val swipeRightHint: String,
    val openInBuilder: String,
    val duplicate: String,
    val pause: String,
    val activate: String,
    val delete: String,
    val swipeLeftUndoHint: String,
    val autoSavedNote: String,
    val manualNote: String,
    val pinnedBadge: String,
    val pinToTop: String,
    val unpinNote: String,
    val editNote: String,
    val share: String
)

fun swipeStringsFor(language: AppLanguage): IfxSwipeStrings = when (language) {
    AppLanguage.ENGLISH -> IfxSwipeStrings(
        favoriteStamp = "FAVORITE",
        unfavoriteStamp = "UNFAVORITE",
        pinStamp = "PIN",
        unpinStamp = "UNPIN",
        deleteStamp = "DELETE",
        undoButton = "Undo",
        addedToFavorites = "Added to Favorites",
        removedFromFavorites = "Removed from Favorites",
        pinnedToTopToast = "Pinned to top",
        unpinnedToast = "Unpinned",
        itemDeleted = { "$it deleted" },
        activeBadge = "ACTIVE",
        pausedBadge = "PAUSED",
        stepsAndRuns = { s, r -> "$s steps · $r runs" },
        addToFavorites = "Add to Favorites",
        removeFromFavorites = "Remove from Favorites",
        swipeRightHint = "Swipe right",
        openInBuilder = "Open in Builder",
        duplicate = "Duplicate",
        pause = "Pause",
        activate = "Activate",
        delete = "Delete",
        swipeLeftUndoHint = "Swipe left. You can undo for 5 seconds.",
        autoSavedNote = "Auto-saved note",
        manualNote = "Manual note",
        pinnedBadge = "PINNED",
        pinToTop = "Pin to top",
        unpinNote = "Unpin note",
        editNote = "Edit note",
        share = "Share"
    )
    AppLanguage.TURKISH -> IfxSwipeStrings(
        favoriteStamp = "FAVORİ",
        unfavoriteStamp = "ÇIKAR",
        pinStamp = "SABİTLE",
        unpinStamp = "KALDIR",
        deleteStamp = "SİL",
        undoButton = "Geri al",
        addedToFavorites = "Favorilere eklendi",
        removedFromFavorites = "Favorilerden çıkarıldı",
        pinnedToTopToast = "En üste sabitlendi",
        unpinnedToast = "Sabitleme kaldırıldı",
        itemDeleted = { "$it silindi" },
        activeBadge = "AKTİF",
        pausedBadge = "DURAKLATILDI",
        stepsAndRuns = { s, r -> "$s adım · $r çalışma" },
        addToFavorites = "Favorilere ekle",
        removeFromFavorites = "Favorilerden çıkar",
        swipeRightHint = "Sağa kaydır",
        openInBuilder = "Oluşturucuda aç",
        duplicate = "Çoğalt",
        pause = "Duraklat",
        activate = "Etkinleştir",
        delete = "Sil",
        swipeLeftUndoHint = "Sola kaydır. 5 saniye içinde geri alabilirsin.",
        autoSavedNote = "Otomatik not",
        manualNote = "Manuel not",
        pinnedBadge = "SABİTLENDİ",
        pinToTop = "En üste sabitle",
        unpinNote = "Sabitlemeyi kaldır",
        editNote = "Notu düzenle",
        share = "Paylaş"
    )
    AppLanguage.GERMAN -> IfxSwipeStrings(
        favoriteStamp = "FAVORIT",
        unfavoriteStamp = "ENTFERNEN",
        pinStamp = "ANHEFTEN",
        unpinStamp = "LÖSEN",
        deleteStamp = "LÖSCHEN",
        undoButton = "Rückgängig",
        addedToFavorites = "Zu Favoriten hinzugefügt",
        removedFromFavorites = "Aus Favoriten entfernt",
        pinnedToTopToast = "Oben angeheftet",
        unpinnedToast = "Losgelöst",
        itemDeleted = { "$it gelöscht" },
        activeBadge = "AKTIV",
        pausedBadge = "PAUSIERT",
        stepsAndRuns = { s, r -> "$s Schritte · $r Läufe" },
        addToFavorites = "Zu Favoriten hinzufügen",
        removeFromFavorites = "Aus Favoriten entfernen",
        swipeRightHint = "Nach rechts wischen",
        openInBuilder = "Im Builder öffnen",
        duplicate = "Duplizieren",
        pause = "Pausieren",
        activate = "Aktivieren",
        delete = "Löschen",
        swipeLeftUndoHint = "Nach links wischen. 5 Sekunden lang rückgängig.",
        autoSavedNote = "Automatisch gespeichert",
        manualNote = "Manuelle Notiz",
        pinnedBadge = "ANGEHEFTET",
        pinToTop = "Oben anheften",
        unpinNote = "Lösen",
        editNote = "Notiz bearbeiten",
        share = "Teilen"
    )
    AppLanguage.SPANISH -> IfxSwipeStrings(
        favoriteStamp = "FAVORITO",
        unfavoriteStamp = "QUITAR",
        pinStamp = "FIJAR",
        unpinStamp = "DESFIJAR",
        deleteStamp = "ELIMINAR",
        undoButton = "Deshacer",
        addedToFavorites = "Añadido a Favoritos",
        removedFromFavorites = "Quitado de Favoritos",
        pinnedToTopToast = "Fijado arriba",
        unpinnedToast = "Desfijado",
        itemDeleted = { "$it eliminado" },
        activeBadge = "ACTIVO",
        pausedBadge = "PAUSADO",
        stepsAndRuns = { s, r -> "$s pasos · $r ejecuciones" },
        addToFavorites = "Añadir a Favoritos",
        removeFromFavorites = "Quitar de Favoritos",
        swipeRightHint = "Desliza a la derecha",
        openInBuilder = "Abrir en Constructor",
        duplicate = "Duplicar",
        pause = "Pausar",
        activate = "Activar",
        delete = "Eliminar",
        swipeLeftUndoHint = "Desliza a la izquierda. Puedes deshacer 5 s.",
        autoSavedNote = "Nota automática",
        manualNote = "Nota manual",
        pinnedBadge = "FIJADA",
        pinToTop = "Fijar arriba",
        unpinNote = "Desfijar nota",
        editNote = "Editar nota",
        share = "Compartir"
    )
    AppLanguage.FRENCH -> IfxSwipeStrings(
        favoriteStamp = "FAVORI",
        unfavoriteStamp = "RETIRER",
        pinStamp = "ÉPINGLER",
        unpinStamp = "DÉTACH.",
        deleteStamp = "SUPPR.",
        undoButton = "Annuler",
        addedToFavorites = "Ajouté aux Favoris",
        removedFromFavorites = "Retiré des Favoris",
        pinnedToTopToast = "Épinglée en haut",
        unpinnedToast = "Détachée",
        itemDeleted = { "$it supprimé" },
        activeBadge = "ACTIF",
        pausedBadge = "EN PAUSE",
        stepsAndRuns = { s, r -> "$s étapes · $r exécutions" },
        addToFavorites = "Ajouter aux Favoris",
        removeFromFavorites = "Retirer des Favoris",
        swipeRightHint = "Glisser à droite",
        openInBuilder = "Ouvrir dans l'Éditeur",
        duplicate = "Dupliquer",
        pause = "Mettre en pause",
        activate = "Activer",
        delete = "Supprimer",
        swipeLeftUndoHint = "Glisser à gauche. Annulable pendant 5 s.",
        autoSavedNote = "Note automatique",
        manualNote = "Note manuelle",
        pinnedBadge = "ÉPINGLÉE",
        pinToTop = "Épingler en haut",
        unpinNote = "Détacher la note",
        editNote = "Modifier la note",
        share = "Partager"
    )
    AppLanguage.ITALIAN -> IfxSwipeStrings(
        favoriteStamp = "PREFERITO",
        unfavoriteStamp = "RIMUOVI",
        pinStamp = "FISSA",
        unpinStamp = "SBLOCCA",
        deleteStamp = "ELIMINA",
        undoButton = "Annulla",
        addedToFavorites = "Aggiunto ai Preferiti",
        removedFromFavorites = "Rimosso dai Preferiti",
        pinnedToTopToast = "Fissata in cima",
        unpinnedToast = "Rimossa dalla cima",
        itemDeleted = { "$it eliminato" },
        activeBadge = "ATTIVO",
        pausedBadge = "IN PAUSA",
        stepsAndRuns = { s, r -> "$s passaggi · $r esecuzioni" },
        addToFavorites = "Aggiungi ai Preferiti",
        removeFromFavorites = "Rimuovi dai Preferiti",
        swipeRightHint = "Scorri a destra",
        openInBuilder = "Apri nel Builder",
        duplicate = "Duplica",
        pause = "Metti in pausa",
        activate = "Attiva",
        delete = "Elimina",
        swipeLeftUndoHint = "Scorri a sinistra. Annullabile per 5 s.",
        autoSavedNote = "Nota automatica",
        manualNote = "Nota manuale",
        pinnedBadge = "FISSATA",
        pinToTop = "Fissa in cima",
        unpinNote = "Rimuovi fissaggio",
        editNote = "Modifica nota",
        share = "Condividi"
    )
    AppLanguage.PORTUGUESE -> IfxSwipeStrings(
        favoriteStamp = "FAVORITO",
        unfavoriteStamp = "REMOVER",
        pinStamp = "FIXAR",
        unpinStamp = "DESFIXAR",
        deleteStamp = "EXCLUIR",
        undoButton = "Desfazer",
        addedToFavorites = "Adicionado aos Favoritos",
        removedFromFavorites = "Removido dos Favoritos",
        pinnedToTopToast = "Fixada no topo",
        unpinnedToast = "Desfixada",
        itemDeleted = { "$it excluído" },
        activeBadge = "ATIVO",
        pausedBadge = "PAUSADO",
        stepsAndRuns = { s, r -> "$s passos · $r execuções" },
        addToFavorites = "Adicionar aos Favoritos",
        removeFromFavorites = "Remover dos Favoritos",
        swipeRightHint = "Deslize para a direita",
        openInBuilder = "Abrir no Construtor",
        duplicate = "Duplicar",
        pause = "Pausar",
        activate = "Ativar",
        delete = "Excluir",
        swipeLeftUndoHint = "Deslize para a esquerda. Desfaça em 5 s.",
        autoSavedNote = "Nota automática",
        manualNote = "Nota manual",
        pinnedBadge = "FIXADA",
        pinToTop = "Fixar no topo",
        unpinNote = "Desfixar nota",
        editNote = "Editar nota",
        share = "Compartilhar"
    )
    AppLanguage.ARABIC -> IfxSwipeStrings(
        favoriteStamp = "مفضل",
        unfavoriteStamp = "إزالة",
        pinStamp = "تثبيت",
        unpinStamp = "إلغاء",
        deleteStamp = "حذف",
        undoButton = "تراجع",
        addedToFavorites = "أضيف إلى المفضلة",
        removedFromFavorites = "أزيل من المفضلة",
        pinnedToTopToast = "تم التثبيت في الأعلى",
        unpinnedToast = "تم إلغاء التثبيت",
        itemDeleted = { "تم حذف $it" },
        activeBadge = "نشط",
        pausedBadge = "متوقف",
        stepsAndRuns = { s, r -> "$s خطوات · $r تشغيلات" },
        addToFavorites = "إضافة للمفضلة",
        removeFromFavorites = "إزالة من المفضلة",
        swipeRightHint = "اسحب يميناً",
        openInBuilder = "فتح في المنشئ",
        duplicate = "تكرار",
        pause = "إيقاف مؤقت",
        activate = "تفعيل",
        delete = "حذف",
        swipeLeftUndoHint = "اسحب يساراً. يمكنك التراجع خلال 5 ثوانٍ.",
        autoSavedNote = "ملاحظة تلقائية",
        manualNote = "ملاحظة يدوية",
        pinnedBadge = "مثبتة",
        pinToTop = "تثبيت في الأعلى",
        unpinNote = "إلغاء التثبيت",
        editNote = "تعديل الملاحظة",
        share = "مشاركة"
    )
    AppLanguage.JAPANESE -> IfxSwipeStrings(
        favoriteStamp = "お気に入り",
        unfavoriteStamp = "解除",
        pinStamp = "固定",
        unpinStamp = "解除",
        deleteStamp = "削除",
        undoButton = "元に戻す",
        addedToFavorites = "お気に入りに追加しました",
        removedFromFavorites = "お気に入りから削除しました",
        pinnedToTopToast = "先頭に固定しました",
        unpinnedToast = "固定を解除しました",
        itemDeleted = { "${it}を削除しました" },
        activeBadge = "有効",
        pausedBadge = "一時停止",
        stepsAndRuns = { s, r -> "${s}ステップ · ${r}回実行" },
        addToFavorites = "お気に入りに追加",
        removeFromFavorites = "お気に入りから削除",
        swipeRightHint = "右へスワイプ",
        openInBuilder = "ビルダーで開く",
        duplicate = "複製",
        pause = "一時停止",
        activate = "有効化",
        delete = "削除",
        swipeLeftUndoHint = "左へスワイプ。5秒間元に戻せます。",
        autoSavedNote = "自動保存メモ",
        manualNote = "手動メモ",
        pinnedBadge = "固定済み",
        pinToTop = "先頭に固定",
        unpinNote = "固定を解除",
        editNote = "メモを編集",
        share = "共有"
    )
    AppLanguage.RUSSIAN -> IfxSwipeStrings(
        favoriteStamp = "ИЗБРАННОЕ",
        unfavoriteStamp = "УБРАТЬ",
        pinStamp = "ЗАКРЕПИТЬ",
        unpinStamp = "ОТКРЕПИТЬ",
        deleteStamp = "УДАЛИТЬ",
        undoButton = "Отменить",
        addedToFavorites = "Добавлено в Избранное",
        removedFromFavorites = "Удалено из Избранного",
        pinnedToTopToast = "Закреплено наверху",
        unpinnedToast = "Откреплено",
        itemDeleted = { "$it удалено" },
        activeBadge = "АКТИВЕН",
        pausedBadge = "ПАУЗА",
        stepsAndRuns = { s, r -> "$s шагов · $r запусков" },
        addToFavorites = "Добавить в Избранное",
        removeFromFavorites = "Убрать из Избранного",
        swipeRightHint = "Свайп вправо",
        openInBuilder = "Открыть в Конструкторе",
        duplicate = "Дублировать",
        pause = "Пауза",
        activate = "Активировать",
        delete = "Удалить",
        swipeLeftUndoHint = "Свайп влево. Можно отменить в течение 5 с.",
        autoSavedNote = "Автозаметка",
        manualNote = "Обычная заметка",
        pinnedBadge = "ЗАКРЕПЛЕНО",
        pinToTop = "Закрепить наверху",
        unpinNote = "Открепить заметку",
        editNote = "Редактировать заметку",
        share = "Поделиться"
    )
}

@Composable
fun IfxUndoBar(
    state: IfxUndoBannerState?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swipeStrings = swipeStringsFor(LocalIfxLanguage.current)
    AnimatedVisibility(
        visible = state != null,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(160)),
        modifier = modifier
    ) {
        val current = state ?: return@AnimatedVisibility
        val progress = remember(current.id) { Animatable(1f) }
        val latestDismiss by rememberUpdatedState(onDismiss)

        LaunchedEffect(current.id) {
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 5000, easing = LinearEasing)
            )
            latestDismiss()
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = IfxBlack,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Animated 5-second Electric Lime countdown ring
                Canvas(modifier = Modifier.size(22.dp)) {
                    val strokeW = 2.6.dp.toPx()
                    drawArc(
                        color = Color(0xFF2D332E),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = IfxLime,
                        startAngle = -90f,
                        sweepAngle = 360f * progress.value,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                Text(
                    text = current.message,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    onClick = {
                        current.onUndo()
                        latestDismiss()
                    },
                    shape = CircleShape,
                    color = IfxLime,
                    modifier = Modifier.height(44.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = swipeStrings.undoButton,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = IfxBlack
                        )
                    }
                }
            }
        }
    }
}

/**
 * Long-press action sheet for Spark cards — every swipe action also exists here as a button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SparkLongPressSheet(
    spark: SparkRoutineItem,
    displayTitle: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenInBuilder: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit
) {
    val swipeStrings = swipeStringsFor(LocalIfxLanguage.current)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkTheme) Color(0xFF151917) else Color.White
    val primaryText = if (isDarkTheme) Color.White else IfxBlack
    val mutedText = if (isDarkTheme) Color(0xFFB5BEB8) else Color(0xFF4B5543)
    val dividerColor = if (isDarkTheme) Color(0xFF262D28) else Color(0xFFE7ECE0)
    val iconCircleBg = if (isDarkTheme) Color(0xFF222824) else Color(0xFFEEF1E8)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            // Header: Trigger icon + title + steps/runs + ACTIVE pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, if (isDarkTheme) Color(0xFF39423C) else IfxBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    SparkGlyphVector(
                        iconKind = spark.primaryIcon,
                        tint = primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.4).sp,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val stepCount = (1 + spark.resolvedActions().size).coerceAtLeast(2)
                    Text(
                        text = swipeStrings.stepsAndRuns(stepCount, spark.totalRunsCount),
                        fontFamily = Inter,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = mutedText
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (spark.enabled) IfxLime else iconCircleBg
                ) {
                    Text(
                        text = if (spark.enabled) swipeStrings.activeBadge else swipeStrings.pausedBadge,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.6.sp,
                        color = if (spark.enabled) IfxBlack else mutedText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            LongPressActionRow(
                glyph = if (spark.isFavorite) IfxSwipeGlyph.STAR_FILLED else IfxSwipeGlyph.STAR,
                title = if (spark.isFavorite) swipeStrings.removeFromFavorites else swipeStrings.addToFavorites,
                subtitle = swipeStrings.swipeRightHint,
                circleBg = iconCircleBg,
                iconTint = primaryText,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onToggleFavorite()
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LongPressActionRow(
                glyph = IfxSwipeGlyph.BUILDER,
                title = swipeStrings.openInBuilder,
                subtitle = null,
                circleBg = iconCircleBg,
                iconTint = primaryText,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onOpenInBuilder()
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LongPressActionRow(
                glyph = IfxSwipeGlyph.DUPLICATE,
                title = swipeStrings.duplicate,
                subtitle = null,
                circleBg = iconCircleBg,
                iconTint = primaryText,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onDuplicate()
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LongPressActionRow(
                glyph = if (spark.enabled) IfxSwipeGlyph.PAUSE else IfxSwipeGlyph.PLAY,
                title = if (spark.enabled) swipeStrings.pause else swipeStrings.activate,
                subtitle = null,
                circleBg = iconCircleBg,
                iconTint = primaryText,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onToggleEnabled()
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LongPressActionRow(
                glyph = IfxSwipeGlyph.TRASH,
                title = swipeStrings.delete,
                subtitle = swipeStrings.swipeLeftUndoHint,
                circleBg = IfxBlack,
                iconTint = Color.White,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

/**
 * Long-press action sheet for Notebook cards — mirrors swipe actions (Pin, Delete) + Edit & Share.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookLongPressSheet(
    note: NotebookEntry,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val swipeStrings = swipeStringsFor(LocalIfxLanguage.current)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkTheme) Color(0xFF151917) else Color.White
    val primaryText = if (isDarkTheme) Color.White else IfxBlack
    val mutedText = if (isDarkTheme) Color(0xFFB5BEB8) else Color(0xFF4B5543)
    val dividerColor = if (isDarkTheme) Color(0xFF262D28) else Color(0xFFE7ECE0)
    val iconCircleBg = if (isDarkTheme) Color(0xFF222824) else Color(0xFFEEF1E8)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.4).sp,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (note.isAutoGenerated) swipeStrings.autoSavedNote else swipeStrings.manualNote,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = mutedText
                    )
                }

                if (note.isPinned) {
                    Surface(
                        shape = CircleShape,
                        color = IfxBlack
                    ) {
                        Text(
                            text = swipeStrings.pinnedBadge,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = IfxLime,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            LongPressActionRow(
                glyph = IfxSwipeGlyph.PIN,
                title = if (note.isPinned) swipeStrings.unpinNote else swipeStrings.pinToTop,
                subtitle = swipeStrings.swipeRightHint,
                circleBg = iconCircleBg,
                iconTint = primaryText,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LongPressActionRow(
                glyph = IfxSwipeGlyph.EDIT,
                title = swipeStrings.editNote,
                subtitle = null,
                circleBg = iconCircleBg,
                iconTint = primaryText,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onEdit()
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LongPressActionRow(
                glyph = IfxSwipeGlyph.SHARE,
                title = swipeStrings.share,
                subtitle = null,
                circleBg = iconCircleBg,
                iconTint = primaryText,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onShare()
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            LongPressActionRow(
                glyph = IfxSwipeGlyph.TRASH,
                title = swipeStrings.delete,
                subtitle = swipeStrings.swipeLeftUndoHint,
                circleBg = IfxBlack,
                iconTint = Color.White,
                titleColor = primaryText,
                subtitleColor = mutedText,
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun LongPressActionRow(
    glyph: IfxSwipeGlyph,
    title: String,
    subtitle: String?,
    circleBg: Color,
    iconTint: Color,
    titleColor: Color,
    subtitleColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(circleBg),
            contentAlignment = Alignment.Center
        ) {
            IfxSwipeGlyphIcon(
                glyph = glyph,
                tint = iconTint,
                size = 20.dp
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = titleColor
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    color = subtitleColor
                )
            }
        }
    }
}
