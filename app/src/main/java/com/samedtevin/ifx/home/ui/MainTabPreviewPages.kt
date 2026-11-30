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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.data.local.RunHistoryEntry
import com.samedtevin.ifx.data.local.formatDurationShort
import com.samedtevin.ifx.data.local.formatRelativeTime
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter

/**
 * Visual Builder tab:
 * - When navigated here from Spark Detail, opens [SparkBuilderEditor] in either IFX parameter-only mode
 *   or full-flow user edit mode depending on [SparkRoutineItem.isOfficial].
 * - When opened directly from bottom navigation, lists Sparks so the user can customize/edit or create a new one.
 */
@Composable
fun BuilderTabSection(
    sparks: List<SparkRoutineItem>,
    editingSpark: SparkRoutineItem?,
    onSelectSparkToEdit: (SparkRoutineItem) -> Unit,
    onSaveSpark: (SparkRoutineItem) -> Unit,
    onDeleteSpark: (SparkRoutineItem) -> Unit,
    onBackToDetail: (SparkRoutineItem) -> Unit,
    onOpenBuilderClick: () -> Unit,
    onRecordDryRun: (RunHistoryEntry) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (editingSpark != null) {
        SparkBuilderEditor(
            spark = editingSpark,
            allSparks = sparks,
            onSelectSpark = onSelectSparkToEdit,
            onCreateWithAiClick = onOpenBuilderClick,
            onSaveSpark = onSaveSpark,
            onDeleteSpark = onDeleteSpark,
            onBackToDetail = onBackToDetail,
            onRecordDryRun = onRecordDryRun,
            modifier = modifier
        )
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Visual Builder",
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                letterSpacing = (-0.8).sp,
                color = IfxBlack
            )
            Text(
                text = "Customize IFX Sparks or build and fully edit your own flows.",
                fontFamily = Inter,
                fontSize = 14.sp,
                color = Color(0xFF686D76)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onOpenBuilderClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = IfxLime,
                    contentColor = IfxBlack
                ),
                border = BorderStroke(1.5.dp, IfxBlack),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "+ Create Your Own Spark",
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            sparks.forEach { spark ->
                val modeLabel = if (spark.isOfficial) "BY IFX · CUSTOMIZE INPUTS" else "BY YOU · FULL BUILDER"
                BuilderNodePreviewCard(
                    iconKind = spark.primaryIcon,
                    accent = spark.topic.tileIcon,
                    tag = modeLabel,
                    title = spark.title,
                    isDark = !spark.isOfficial,
                    onClick = { onSelectSparkToEdit(spark) }
                )
            }
        }
    }
}

@Composable
private fun BuilderNodePreviewCard(
    iconKind: SparkIconKind,
    accent: Color,
    tag: String,
    title: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isDark) IfxBlack else Color.White
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, IfxBlack),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SparkGlyphTile(
                iconKind = iconKind,
                size = 38.dp,
                cornerRadius = 11.dp,
                containerColor = if (isDark) Color(0xFF1A1C21) else IfxBlack,
                iconTint = accent,
                borderColor = if (isDark) Color.White.copy(alpha = 0.16f) else IfxBlack,
                borderWidth = 1.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = tag,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = if (isDark) IfxLime else Color(0xFF686D76)
                )
                Text(
                    text = title,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isDark) Color.White else IfxBlack
                )
            }
        }
    }
}

/**
 * Persisted Run History card embedded inside the Profile tab.
 */
@Composable
fun ProfileHistoryRunCard(
    entry: RunHistoryEntry,
    onClick: () -> Unit = {}
) {
    val isFailed = entry.status == RunExecutionStatus.FAILED
    val statusBg = when (entry.status) {
        RunExecutionStatus.PASSED -> IfxLime
        RunExecutionStatus.FAILED -> Color(0xFFFEE2E2)
        RunExecutionStatus.SKIPPED -> Color(0xFFF1F3F5)
    }
    val statusFg = when (entry.status) {
        RunExecutionStatus.PASSED -> IfxBlack
        RunExecutionStatus.FAILED -> Color(0xFFB91C1C)
        RunExecutionStatus.SKIPPED -> Color(0xFF525866)
    }
    val metaText = "${formatRelativeTime(entry.timestampMillis)} · ${formatDurationShort(entry.durationMs)}"

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isFailed) Color(0xFFFECACA) else Color(0xFFE4E7EC)
        ),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                SparkGlyphTile(
                    iconKind = entry.iconKind,
                    size = 38.dp,
                    cornerRadius = 12.dp,
                    containerColor = IfxBlack,
                    iconTint = if (isFailed) Color(0xFFFCA5A5) else IfxLime,
                    borderColor = Color.Transparent,
                    borderWidth = 0.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = entry.sparkTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = IfxBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (entry.mode == RunExecutionMode.DRY_RUN) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF1F3F5))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "DRY-RUN",
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.5.sp,
                                    color = Color(0xFF4B525E)
                                )
                            }
                        }
                    }
                    Text(
                        text = metaText,
                        fontFamily = Inter,
                        fontSize = 12.5.sp,
                        color = Color(0xFF686D76)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(statusBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = entry.status.label,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp,
                    color = statusFg
                )
            }
        }
    }
}
