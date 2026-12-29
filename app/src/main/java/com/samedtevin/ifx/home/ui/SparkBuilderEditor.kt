package com.samedtevin.ifx.home.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.data.local.RunHistoryEntry
import com.samedtevin.ifx.engine.TimeInText
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class IfxServiceApp(
    val displayName: String,
    val iconKind: SparkIconKind
) {
    NOTIFICATION("Notification", SparkIconKind.BELL_ALERT),
    CALENDAR("Calendar", SparkIconKind.CALENDAR_EVENT),
    NOTEBOOK("Notebook", SparkIconKind.NOTEBOOK_PAGE),
    GMAIL("Gmail", SparkIconKind.MAIL_DEADLINE),
    SCHEDULE("Schedule", SparkIconKind.CLOCK_TRIGGER),
    FOCUS("Focus / DND", SparkIconKind.SILENT_DND),
    GEMINI("Gemini AI", SparkIconKind.GEMINI_AGENT)
}

private data class IfxFlowNode(
    val id: String,
    val label: String,         // "If", "Then do", "And do", "Check"
    val roleTag: String,       // "Trigger", "Action", "Condition", "AI"
    val serviceName: String,   // "Gmail", "Calendar", "Notebook", "Schedule", "Notification", "Gemini AI"
    val title: String,
    val detailHint: String,
    val timingRule: String = "Immediately",
    val onFailureRule: String = "Retry once",
    val iconKind: SparkIconKind,
    val isTrigger: Boolean,
    val summaryValue: String = "",
    val isOfficialCore: Boolean = false,
    val isOriginalNode: Boolean = true
)

private data class IfxFlowEdge(
    val id: String,
    val fromId: String,
    val toId: String
)

private data class ValidationIssue(
    val nodeId: String,
    val nodeLabel: String,
    val message: String
)

/**
 * Clean, Professional IFX Workflow Builder:
 * - Official IFX Sparks (`spark.isOfficial == true`): locked flowchart structure — user can drag/arrange,
 *   dry-run, reset, and tap any node to edit its strictly typed inputs (no adding/deleting steps or edges).
 * - User / AI Sparks (`spark.isOfficial == false`): full builder — click any node OR edge to select it,
 *   then press keyboard Backspace/Delete or tap the on-screen `⌫` delete button to remove it;
 *   tap `+ Step` for the detailed IFX step composer; tap `Edit` (or tap a selected node) for the detailed Node Editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SparkBuilderEditor(
    spark: SparkRoutineItem,
    allSparks: List<SparkRoutineItem>,
    onSelectSpark: (SparkRoutineItem) -> Unit,
    onCreateWithAiClick: () -> Unit,
    onSaveSpark: (SparkRoutineItem) -> Unit,
    onDeleteSpark: (SparkRoutineItem) -> Unit,
    onBackClick: () -> Unit,
    onRecordDryRun: (RunHistoryEntry) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val appLanguage = LocalIfxLanguage.current
    val isDark = LocalIfxIsDark.current
    val bStrings = remember(appLanguage) { builderStringsForLanguage(appLanguage) }
    val sparkColors = remember(spark.topic, spark.customColorHex) { spark.colors }
    val canvasFocusRequester = remember { FocusRequester() }

    var draftParams by remember(spark.id) { mutableStateOf(spark.params) }
    var hasUnsavedChanges by remember(spark.id) { mutableStateOf(false) }

    fun serviceForIcon(icon: SparkIconKind): String = when (icon) {
        SparkIconKind.MAIL_DEADLINE, SparkIconKind.RECEIPT_DOC -> "Gmail"
        SparkIconKind.CALENDAR_EVENT, SparkIconKind.VIDEO_MEET -> "Calendar"
        SparkIconKind.NOTEBOOK_PAGE, SparkIconKind.WALLET_VAULT, SparkIconKind.WEEKLY_CHART, SparkIconKind.TROPHY_STAR -> "Notebook"
        SparkIconKind.CLOCK_TRIGGER, SparkIconKind.SUN_BRIEFING, SparkIconKind.MOON_SLEEP, SparkIconKind.HABIT_ROUTINE -> "Schedule"
        SparkIconKind.FOCUS_TIMER, SparkIconKind.SILENT_DND -> "Focus / DND"
        SparkIconKind.GEMINI_AGENT -> "Gemini AI"
        else -> "Notification"
    }

    fun buildOriginalNodes(source: SparkRoutineItem, params: List<SparkEditableParam>): List<IfxFlowNode> {
        val current = source.copy(params = params)
        val triggerSummary = params.filter { it.appliesToTrigger }.joinToString(" · ") { it.value }
        val actionSummary = params.filter { !it.appliesToTrigger }.joinToString(" · ") { it.value }

        val result = mutableListOf(
            IfxFlowNode(
                id = "if_trigger",
                label = "If",
                roleTag = "Trigger",
                serviceName = serviceForIcon(current.primaryIcon),
                title = current.resolvedTriggerText(),
                detailHint = "Watches automatically and starts the flow when matched.",
                timingRule = "Real-time",
                onFailureRule = "Log & retry",
                iconKind = current.primaryIcon,
                isTrigger = true,
                summaryValue = triggerSummary,
                isOfficialCore = current.isOfficial,
                isOriginalNode = true
            )
        )
        current.resolvedActions().forEachIndexed { idx, actionText ->
            val cleanPrefix = when {
                actionText.startsWith("[Calendar] ", ignoreCase = true) -> "Calendar" to actionText.substringAfter("] ").trim()
                actionText.startsWith("[Notebook] ", ignoreCase = true) -> "Notebook" to actionText.substringAfter("] ").trim()
                actionText.startsWith("[Notification] ", ignoreCase = true) -> "Notification" to actionText.substringAfter("] ").trim()
                else -> null
            }
            val icon = when (cleanPrefix?.first) {
                "Calendar" -> SparkIconKind.CALENDAR_EVENT
                "Notebook" -> SparkIconKind.NOTEBOOK_PAGE
                "Notification" -> SparkIconKind.BELL_ALERT
                else -> if (idx == 0) current.actionIcon else SparkIconKind.NOTEBOOK_PAGE
            }
            val resolvedService = cleanPrefix?.first ?: serviceForIcon(icon)
            val displayTitle = cleanPrefix?.second ?: actionText
            result.add(
                IfxFlowNode(
                    id = "do_action_$idx",
                    label = if (idx == 0) "Then do" else "And do",
                    roleTag = "Action",
                    serviceName = resolvedService,
                    title = displayTitle,
                    detailHint = "Runs right after the previous step.",
                    timingRule = "Immediately",
                    onFailureRule = "Retry once",
                    iconKind = icon,
                    isTrigger = false,
                    summaryValue = if (idx == 0) actionSummary else "",
                    isOfficialCore = current.isOfficial,
                    isOriginalNode = true
                )
            )
        }
        return result
    }

    fun buildSequentialEdges(list: List<IfxFlowNode>): List<IfxFlowEdge> {
        return (0 until list.lastIndex).map { i ->
            IfxFlowEdge(
                id = "edge_${list[i].id}_${list[i + 1].id}",
                fromId = list[i].id,
                toId = list[i + 1].id
            )
        }
    }

    var nodes by remember(spark.id) { mutableStateOf(buildOriginalNodes(spark, spark.params)) }
    var edges by remember(spark.id) { mutableStateOf(buildSequentialEdges(nodes)) }
    var draftTitle by remember(spark.id, spark.title) { mutableStateOf(spark.title) }
    var showRenameTitleDialog by remember(spark.id) { mutableStateOf(false) }
    var renameInput by remember(spark.id) { mutableStateOf(spark.title) }

    fun commitNodes(next: List<IfxFlowNode>) {
        nodes = next
        hasUnsavedChanges = true
    }

    fun syncParamsIntoNodes(updatedParams: List<SparkEditableParam>) {
        val synced = spark.copy(params = updatedParams)
        val triggerText = synced.resolvedTriggerText()
        val actionTexts = synced.resolvedActions()
        val triggerSummary = updatedParams.filter { it.appliesToTrigger }.joinToString(" · ") { it.value }
        val actionSummary = updatedParams.filter { !it.appliesToTrigger }.joinToString(" · ") { it.value }

        nodes = nodes.map { node ->
            when {
                node.isTrigger && node.isOfficialCore -> node.copy(title = triggerText, summaryValue = triggerSummary)
                node.isTrigger -> node.copy(
                    title = updatedParams.firstOrNull { it.type == SparkParamType.TIME }?.let { TimeInText.withTime(node.title, it.value) } ?: node.title,
                    summaryValue = triggerSummary
                )
                node.id == "do_action_0" && node.isOfficialCore && actionTexts.isNotEmpty() ->
                    node.copy(title = actionTexts.first(), summaryValue = actionSummary)
                else -> node
            }
        }
        hasUnsavedChanges = true
    }

    // Performance-critical layout/transform state (read inside offset{}, graphicsLayer{}, Canvas{} -> 0 drag recompositions!)
    val nodeOffsets = remember(spark.id) { mutableStateMapOf<String, Offset>() }
    val nodeSizes = remember(spark.id) { mutableStateMapOf<String, IntSize>() }
    var canvasPan by remember(spark.id) { mutableStateOf(Offset.Zero) }
    var canvasZoom by remember(spark.id) { mutableFloatStateOf(1f) }

    // Selection state (for Backspace deletion & editing)
    var focusedNodeId by remember(spark.id) { mutableStateOf<String?>(null) }
    var focusedEdgeId by remember(spark.id) { mutableStateOf<String?>(null) }
    var editingNodeId by remember(spark.id) { mutableStateOf<String?>(null) }
    var showSparkSwitcher by remember(spark.id) { mutableStateOf(false) }
    var showAddStepSheet by remember(spark.id) { mutableStateOf(false) }

    // Dry-run & validation state
    var isTestingFlow by remember(spark.id) { mutableStateOf(false) }
    var testedCount by remember(spark.id) { mutableIntStateOf(0) }
    var validationIssues by remember(spark.id) { mutableStateOf<List<ValidationIssue>>(emptyList()) }
    var showValidationDialog by remember(spark.id) { mutableStateOf(false) }
    var showDryRunSuccessDialog by remember(spark.id) { mutableStateOf(false) }

    // ifx AI can change the Spark while it is open here. What the user has added and not saved yet stays.
    var knownSpark by remember(spark.id) { mutableStateOf(spark) }
    LaunchedEffect(spark) {
        val before = knownSpark
        knownSpark = spark
        val isChanged = spark.actions != before.actions || spark.actionTemplates != before.actionTemplates || spark.params != before.params ||
            spark.triggerTitle != before.triggerTitle || spark.primaryIcon != before.primaryIcon || spark.actionIcon != before.actionIcon
        if (isChanged) {
            val unsaved = nodes.filterNot { it.isOriginalNode }
            val rebuilt = buildOriginalNodes(spark, spark.params)
            // They move down for the new ones
            if (rebuilt.any { it.id !in nodeOffsets }) unsaved.forEach { nodeOffsets.remove(it.id) }
            draftParams = spark.params
            nodes = rebuilt + unsaved
            edges = buildSequentialEdges(nodes)
            validationIssues = emptyList()
            focusedNodeId = null
            focusedEdgeId = null
            hasUnsavedChanges = unsaved.isNotEmpty()
        }
    }

    val errorNodeIds = remember(validationIssues) { validationIssues.map { it.nodeId }.toSet() }

    fun deleteFocusedSelection() {
        if (spark.isOfficial) {
            Toast.makeText(context, IfxText.ONLY_INPUTS_EDITABLE.of(appLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        val edgeId = focusedEdgeId
        if (edgeId != null) {
            edges = edges.filterNot { it.id == edgeId }
            focusedEdgeId = null
            hasUnsavedChanges = true
            Toast.makeText(context, IfxText.EDGE_REMOVED.of(appLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        val nodeId = focusedNodeId
        if (nodeId != null) {
            if (nodes.size <= 1) {
                Toast.makeText(context, IfxText.KEEP_ONE_STEP.of(appLanguage), Toast.LENGTH_SHORT).show()
                return
            }
            edges = edges.filterNot { it.fromId == nodeId || it.toId == nodeId }
            commitNodes(nodes.filterNot { it.id == nodeId })
            focusedNodeId = null
            if (editingNodeId == nodeId) editingNodeId = null
            Toast.makeText(context, IfxText.NODE_REMOVED.of(appLanguage), Toast.LENGTH_SHORT).show()
        }
    }

    fun validateWorkflow(): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        val inspectorText = builderInspectorStringsFor(appLanguage)
        nodes.forEach { node ->
            val cleanTitle = node.title.trim()
            if (cleanTitle.length < 3) {
                issues.add(ValidationIssue(node.id, node.label, inspectorText.stepTooShort))
            } else if (looksLikeGibberish(cleanTitle)) {
                issues.add(ValidationIssue(node.id, node.label, inspectorText.invalidStepWord(cleanTitle)))
            }
        }
        draftParams.forEach { param ->
            val targetNodeId = if (param.appliesToTrigger) "if_trigger" else "do_action_0"
            val err = validateParamValue(param, appLanguage)
            if (err != null) {
                issues.add(ValidationIssue(targetNodeId, param.localizedLabel(appLanguage), err))
            }
        }
        return issues
    }

    LaunchedEffect(isTestingFlow) {
        if (isTestingFlow) {
            val startedAt = System.currentTimeMillis()
            testedCount = 0
            for (i in 1..nodes.size) {
                delay(360)
                testedCount = i
            }
            delay(300)
            isTestingFlow = false
            showDryRunSuccessDialog = true
            val elapsedMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(25L)
            onRecordDryRun(
                RunHistoryEntry(
                    id = "run_dry_${System.currentTimeMillis()}",
                    sparkId = spark.id,
                    sparkTitle = spark.title,
                    iconKind = spark.primaryIcon,
                    mode = RunExecutionMode.DRY_RUN,
                    status = RunExecutionStatus.PASSED,
                    durationMs = elapsedMs,
                    summary = "Dry-run validated ${nodes.size} step${if (nodes.size == 1) "" else "s"} with zero errors.",
                    stepTrace = nodes.mapIndexed { idx, node ->
                        "${idx + 1}. [${node.roleTag}] ${node.title} — validated OK"
                    },
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    // Request keyboard focus on canvas whenever a node or edge is selected (so Backspace works immediately!)
    LaunchedEffect(focusedNodeId, focusedEdgeId) {
        if (focusedNodeId != null || focusedEdgeId != null) {
            try {
                canvasFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val nodeWidthDp = 264.dp
    val nodeWidthPx = with(density) { nodeWidthDp.toPx() }
    val fallbackHeightPx = with(density) { 120.dp.toPx() }
    val gapYPx = with(density) { 174.dp.toPx() }
    // The first card carries the "Start" label on top and so is that much taller
    val startBadgePx = with(density) { 34.dp.toPx() }
    val maxEdgeDistPx = with(density) { 236.dp.toPx() }

    fun triggerDryRun() {
        val startedAt = System.currentTimeMillis()
        val issues = validateWorkflow()
        validationIssues = issues
        if (issues.isNotEmpty()) {
            showValidationDialog = true
            onRecordDryRun(
                RunHistoryEntry(
                    id = "run_dry_err_${System.currentTimeMillis()}",
                    sparkId = spark.id,
                    sparkTitle = spark.title,
                    iconKind = spark.primaryIcon,
                    mode = RunExecutionMode.DRY_RUN,
                    status = RunExecutionStatus.FAILED,
                    durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(12L),
                    summary = "Blocked by ${issues.size} validation issue${if (issues.size == 1) "" else "s"}: ${issues.first().message}",
                    stepTrace = issues.mapIndexed { idx, issue ->
                        "${idx + 1}. [${issue.nodeLabel}] ${issue.message}"
                    },
                    timestampMillis = System.currentTimeMillis()
                )
            )
        } else {
            isTestingFlow = true
        }
    }

    fun saveWorkflow() {
        val issues = validateWorkflow()
        validationIssues = issues
        if (issues.isNotEmpty()) {
            showValidationDialog = true
            return
        }
        val triggerNode = nodes.firstOrNull { it.isTrigger }
        val actionNodes = nodes.filter { !it.isTrigger }
        val serializedActions = if (spark.isOfficial) {
            actionNodes.map { it.title }.ifEmpty { spark.actions }
        } else {
            actionNodes.map { node ->
                val clean = node.title.trim()
                when {
                    node.serviceName.equals("Calendar", ignoreCase = true) &&
                        !clean.contains("calendar", ignoreCase = true) -> "[Calendar] $clean"
                    node.serviceName.equals("Notebook", ignoreCase = true) &&
                        !clean.contains("notebook", ignoreCase = true) -> "[Notebook] $clean"
                    node.serviceName.equals("Notification", ignoreCase = true) -> "[Notification] $clean"
                    else -> clean
                }
            }.ifEmpty { spark.actions }
        }
        val cleanSparkTitle = draftTitle.trim().ifBlank { spark.title }
        // The description on the card may name the time, too.
        val oldTime = spark.params.firstOrNull { it.type == SparkParamType.TIME }?.value
        val newTime = draftParams.firstOrNull { it.type == SparkParamType.TIME }?.value
        fun withNewTime(text: String) = if (oldTime != null && newTime != null) TimeInText.moved(text, oldTime, newTime) else text
        val updated = spark.copy(
            title = cleanSparkTitle,
            subtitle = withNewTime(spark.subtitle),
            about = withNewTime(spark.about),
            primaryIcon = triggerNode?.iconKind ?: spark.primaryIcon,
            actionIcon = actionNodes.firstOrNull()?.iconKind ?: spark.actionIcon,
            triggerTitle = triggerNode?.title ?: spark.triggerTitle,
            actions = serializedActions,
            params = draftParams
        ).withSyncedSubtitle()
        hasUnsavedChanges = false
        nodes = nodes.map { it.copy(isOriginalNode = true) }
        knownSpark = updated
        onSaveSpark(updated)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .focusRequester(canvasFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown &&
                    (keyEvent.key == Key.Backspace || keyEvent.key == Key.Delete) &&
                    editingNodeId == null &&
                    !showAddStepSheet &&
                    (focusedNodeId != null || focusedEdgeId != null)
                ) {
                    deleteFocusedSelection()
                    true
                } else {
                    false
                }
            }
    ) {
        // 1. Clean Minimal Top Header (Back · Spark Switcher · Save)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    onClick = onBackClick,
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF161A18) else Color.White,
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF2C332E) else Color(0xFFE2E6EC)),
                    shadowElevation = if (isDark) 0.dp else 1.dp,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val arrowTint = if (isDark) Color.White else IfxBlack
                        Canvas(modifier = Modifier.size(17.dp)) {
                            val sw = 2.2.dp.toPx()
                            val cy = size.height * 0.50f
                            drawLine(
                                color = arrowTint,
                                start = Offset(size.width * 0.84f, cy),
                                end = Offset(size.width * 0.16f, cy),
                                strokeWidth = sw,
                                cap = StrokeCap.Round
                            )
                            val head = Path().apply {
                                moveTo(size.width * 0.46f, size.height * 0.20f)
                                lineTo(size.width * 0.16f, cy)
                                lineTo(size.width * 0.46f, size.height * 0.80f)
                            }
                            drawPath(
                                path = head,
                                color = arrowTint,
                                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showSparkSwitcher = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (draftTitle != spark.title) draftTitle else spark.localizedTitle(appLanguage),
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.5.sp,
                            letterSpacing = (-0.4).sp,
                            color = if (isDark) Color.White else IfxBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "▾",
                            fontSize = 14.sp,
                            color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
                        )
                    }

                    DropdownMenu(
                        expanded = showSparkSwitcher,
                        onDismissRequest = { showSparkSwitcher = false },
                        containerColor = if (isDark) Color(0xFF161A18) else Color.White,
                        border = BorderStroke(1.2.dp, if (isDark) Color(0xFF2E3631) else IfxBlack),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "✎  ${IfxText.RENAME_SPARK.of(appLanguage)}",
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isDark) IfxLime else IfxBlack
                                )
                            },
                            onClick = {
                                showSparkSwitcher = false
                                renameInput = draftTitle
                                showRenameTitleDialog = true
                            }
                        )
                        HorizontalDivider(color = if (isDark) Color(0xFF262D28) else Color(0xFFEAECEF))
                        allSparks.forEach { candidate ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SparkGlyphTile(
                                            iconKind = candidate.primaryIcon,
                                            size = 26.dp,
                                            cornerRadius = 7.dp,
                                            containerColor = candidate.colors.tileBg,
                                            iconTint = candidate.colors.tileIcon,
                                            borderWidth = 0.dp
                                        )
                                        Text(
                                            text = candidate.localizedTitle(appLanguage),
                                            fontFamily = Inter,
                                            fontWeight = if (candidate.id == spark.id) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = if (isDark) Color.White else IfxBlack
                                        )
                                    }
                                },
                                onClick = {
                                    showSparkSwitcher = false
                                    onSelectSpark(candidate)
                                }
                            )
                        }
                        HorizontalDivider(color = if (isDark) Color(0xFF262D29) else Color(0xFFE5E7EB))
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_gemini_color),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = bStrings.createWithAi,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = if (isDark) IfxLime else IfxBlack
                                    )
                                }
                            },
                            onClick = {
                                showSparkSwitcher = false
                                onCreateWithAiClick()
                            }
                        )
                        if (!spark.isOfficial) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = bStrings.deleteSpark,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                                    )
                                },
                                onClick = {
                                    showSparkSwitcher = false
                                    onDeleteSpark(spark)
                                }
                            )
                        }
                    }
                }
            }

            if (hasUnsavedChanges) {
                Surface(
                    onClick = { saveWorkflow() },
                    shape = CircleShape,
                    color = if (isDark) IfxLime else IfxBlack
                ) {
                    Text(
                        text = bStrings.save,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isDark) IfxBlack else IfxLime,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                    )
                }
            } else {
                Text(
                    text = bStrings.saved,
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF8C929D),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // 2. Interactive Workflow Area (Rigid background pan + Bounded node drag + Select/Backspace delete)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(spark.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        var dragged = false
                        var accum = Offset.Zero
                        val slop = viewConfiguration.touchSlop
                        drag(down.id) { change ->
                            val delta = change.positionChange()
                            accum += delta
                            if (!dragged && accum.getDistance() > slop) dragged = true
                            if (dragged) {
                                change.consume()
                                canvasPan = Offset(
                                    x = (canvasPan.x + delta.x).coerceIn(-480f, 480f),
                                    // Far enough to see the last step
                                    y = (canvasPan.y + delta.y).coerceIn(-maxOf(680f, (nodeOffsets.values.maxOfOrNull { it.y } ?: 0f) * canvasZoom), 480f)
                                )
                            }
                        }
                        if (!dragged) {
                            focusedNodeId = null
                            focusedEdgeId = null
                        }
                    }
                }
        ) {
            val canvasWidthPx = constraints.maxWidth.toFloat()
            val canvasHeightPx = constraints.maxHeight.toFloat()
            val topStartYPx = with(density) { 64.dp.toPx() }
            fun startYPx(idx: Int): Float = topStartYPx + idx * gapYPx + if (idx > 0) startBadgePx else 0f

            fun resetToBeginning() {
                val hadAddedNodes = nodes.any { !it.isOriginalNode }
                draftParams = spark.params
                val restored = buildOriginalNodes(spark, spark.params)
                nodes = restored
                edges = buildSequentialEdges(restored)
                focusedNodeId = null
                focusedEdgeId = null
                validationIssues = emptyList()
                canvasPan = Offset.Zero
                canvasZoom = 1f
                hasUnsavedChanges = false
                val centerX = ((canvasWidthPx - nodeWidthPx) / 2f).coerceAtLeast(16f)
                nodeOffsets.clear()
                restored.forEachIndexed { idx, node ->
                    nodeOffsets[node.id] = Offset(centerX, startYPx(idx))
                }
                Toast.makeText(context, IfxText.FLOW_RESET.of(appLanguage), Toast.LENGTH_SHORT).show()
            }

            val nodeIds = nodes.map { it.id }
            var shownNodeIds by remember(spark.id) { mutableStateOf(nodeIds) }
            LaunchedEffect(spark.id, nodeIds, canvasWidthPx, canvasHeightPx) {
                val centerX = ((canvasWidthPx - nodeWidthPx) / 2f).coerceAtLeast(16f)
                nodes.forEachIndexed { idx, node ->
                    if (!nodeOffsets.containsKey(node.id)) {
                        nodeOffsets[node.id] = Offset(centerX, startYPx(idx))
                    }
                }
                // A new step may be below what is visible: move there, so that it is seen at once
                val added = (nodeIds - shownNodeIds.toSet()).lastOrNull()
                shownNodeIds = nodeIds
                nodeOffsets[added]?.let { place ->
                    val room = canvasHeightPx - with(density) { 84.dp.toPx() }
                    val bottom = (place.y + fallbackHeightPx) * canvasZoom + canvasPan.y
                    if (bottom > room) canvasPan = canvasPan.copy(y = canvasPan.y - (bottom - room))
                }
            }

            // World Container with top-left TransformOrigin (zero scroll/zoom distortion!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = canvasPan.x
                        translationY = canvasPan.y
                        scaleX = canvasZoom
                        scaleY = canvasZoom
                    }
            ) {
                // Edge-to-Edge Connector Canvas
                val edgePath = remember { Path() }
                val arrowPath = remember { Path() }
                val normalStroke = remember(density) {
                    Stroke(width = with(density) { 2.dp.toPx() }, cap = StrokeCap.Round, join = StrokeJoin.Round)
                }
                val selectedStroke = remember(density) {
                    Stroke(width = with(density) { 3.dp.toPx() }, cap = StrokeCap.Round, join = StrokeJoin.Round)
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val arrowLen = 8.dp.toPx()
                    val arrowSpread = 0.50f

                    edges.forEachIndexed { edgeIndex, edge ->
                        val srcPos = nodeOffsets[edge.fromId] ?: return@forEachIndexed
                        val dstPos = nodeOffsets[edge.toId] ?: return@forEachIndexed
                        val srcSize = nodeSizes[edge.fromId] ?: IntSize(nodeWidthPx.roundToInt(), fallbackHeightPx.roundToInt())
                        val dstSize = nodeSizes[edge.toId] ?: IntSize(nodeWidthPx.roundToInt(), fallbackHeightPx.roundToInt())

                        val srcCx = srcPos.x + srcSize.width * 0.5f
                        val srcCy = srcPos.y + srcSize.height * 0.5f
                        val dstCx = dstPos.x + dstSize.width * 0.5f
                        val dstCy = dstPos.y + dstSize.height * 0.5f
                        val dx = dstCx - srcCx
                        val dy = dstCy - srcCy

                        val isHoriz = abs(dx) > abs(dy) * 1.15f
                        val start: Offset
                        val end: Offset
                        val c1: Offset
                        val c2: Offset

                        if (isHoriz) {
                            val dir = if (dx >= 0f) 1f else -1f
                            start = Offset(if (dx >= 0f) srcPos.x + srcSize.width else srcPos.x, srcCy)
                            end = Offset(if (dx >= 0f) dstPos.x else dstPos.x + dstSize.width, dstCy)
                            val bend = (abs(end.x - start.x) * 0.42f).coerceIn(24f, 64f)
                            c1 = Offset(start.x + bend * dir, start.y)
                            c2 = Offset(end.x - bend * dir, end.y)
                        } else {
                            val dir = if (dy >= 0f) 1f else -1f
                            start = Offset(srcCx, if (dy >= 0f) srcPos.y + srcSize.height else srcPos.y)
                            end = Offset(dstCx, if (dy >= 0f) dstPos.y else dstPos.y + dstSize.height)
                            val bend = (abs(end.y - start.y) * 0.42f).coerceIn(20f, 56f)
                            c1 = Offset(start.x, start.y + bend * dir)
                            c2 = Offset(end.x, end.y - bend * dir)
                        }

                        val isEdgeSelected = edge.id == focusedEdgeId
                        val hasErr = edge.fromId in errorNodeIds || edge.toId in errorNodeIds
                        val edgeColor = when {
                            hasErr -> Color(0xFFDC2626)
                            isEdgeSelected -> if (isDark) IfxLime else IfxBlack
                            isTestingFlow && testedCount > edgeIndex -> if (isDark) IfxLime else IfxBlack
                            isDark -> Color(0xFF6B766E)
                            else -> Color(0xFF98A2B3)
                        }
                        val stroke = if (isEdgeSelected) selectedStroke else normalStroke

                        edgePath.reset()
                        edgePath.moveTo(start.x, start.y)
                        edgePath.cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
                        drawPath(path = edgePath, color = edgeColor, style = stroke)

                        drawCircle(color = if (isDark) Color(0xFF161A18) else Color.White, radius = 4.dp.toPx(), center = start)
                        drawCircle(color = edgeColor, radius = 4.dp.toPx(), center = start, style = Stroke(1.6.dp.toPx()))

                        val angle = atan2((end.y - c2.y).toDouble(), (end.x - c2.x).toDouble()).toFloat()
                        arrowPath.reset()
                        arrowPath.moveTo(end.x - arrowLen * cos(angle - arrowSpread), end.y - arrowLen * sin(angle - arrowSpread))
                        arrowPath.lineTo(end.x, end.y)
                        arrowPath.lineTo(end.x - arrowLen * cos(angle + arrowSpread), end.y - arrowLen * sin(angle + arrowSpread))
                        drawPath(path = arrowPath, color = edgeColor, style = stroke)
                    }
                }

                // Selectable Edge Midpoint Handle (User Sparks only: click edge to select -> press Backspace or `⌫`!)
                if (!spark.isOfficial) {
                    edges.forEach { edge ->
                        key(edge.id) {
                            val isEdgeSelected = edge.id == focusedEdgeId
                            val hitHalfPx = with(density) { 14.dp.toPx() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .offset {
                                        val srcPos = nodeOffsets[edge.fromId] ?: Offset.Zero
                                        val dstPos = nodeOffsets[edge.toId] ?: Offset.Zero
                                        val srcSize = nodeSizes[edge.fromId] ?: IntSize(nodeWidthPx.roundToInt(), fallbackHeightPx.roundToInt())
                                        val dstSize = nodeSizes[edge.toId] ?: IntSize(nodeWidthPx.roundToInt(), fallbackHeightPx.roundToInt())
                                        val srcCx = srcPos.x + srcSize.width * 0.5f
                                        val srcCy = srcPos.y + srcSize.height * 0.5f
                                        val dstCx = dstPos.x + dstSize.width * 0.5f
                                        val dstCy = dstPos.y + dstSize.height * 0.5f
                                        val dx = dstCx - srcCx
                                        val dy = dstCy - srcCy
                                        val isHoriz = abs(dx) > abs(dy) * 1.15f
                                        val start = if (isHoriz) {
                                            Offset(if (dx >= 0f) srcPos.x + srcSize.width else srcPos.x, srcCy)
                                        } else {
                                            Offset(srcCx, if (dy >= 0f) srcPos.y + srcSize.height else srcPos.y)
                                        }
                                        val end = if (isHoriz) {
                                            Offset(if (dx >= 0f) dstPos.x else dstPos.x + dstSize.width, dstCy)
                                        } else {
                                            Offset(dstCx, if (dy >= 0f) dstPos.y else dstPos.y + dstSize.height)
                                        }
                                        IntOffset(((start.x + end.x) * 0.5f - hitHalfPx).roundToInt(), ((start.y + end.y) * 0.5f - hitHalfPx).roundToInt())
                                    }
                                    .clip(CircleShape)
                                    .clickable {
                                        focusedNodeId = null
                                        focusedEdgeId = if (isEdgeSelected) null else edge.id
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isEdgeSelected) 16.dp else 10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isEdgeSelected -> IfxBlack
                                                isDark -> Color(0xFF161A18)
                                                else -> Color.White
                                            }
                                        )
                                        .border(
                                            width = if (isEdgeSelected) 2.dp else 1.4.dp,
                                            color = if (isEdgeSelected) IfxLime else if (isDark) Color(0xFF6B766E) else Color(0xFF98A2B3),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                }

                // Draggable & Selectable Node Cards (NO "Tap to edit" clutter!)
                val liveOfficialSpark = remember(spark, draftParams) { spark.copy(params = draftParams) }
                val localizedOfficialTrigger = remember(liveOfficialSpark, appLanguage) {
                    liveOfficialSpark.localizedTriggerText(appLanguage)
                }
                val localizedOfficialActions = remember(liveOfficialSpark, appLanguage) {
                    liveOfficialSpark.localizedActions(appLanguage)
                }
                val localizedTriggerSummary = remember(draftParams, appLanguage) {
                    draftParams.filter { it.appliesToTrigger }.joinToString(" · ") { localizePresetParamValue(it.value, appLanguage) }
                }
                val localizedActionSummary = remember(draftParams, appLanguage) {
                    draftParams.filter { !it.appliesToTrigger }.joinToString(" · ") { localizePresetParamValue(it.value, appLanguage) }
                }

                nodes.forEachIndexed { idx, node ->
                    key(node.id) {
                        val isSelected = focusedNodeId == node.id || editingNodeId == node.id
                        val isPassed = isTestingFlow && testedCount > idx
                        val hasError = node.id in errorNodeIds
                        val actionIdx = node.id.removePrefix("do_action_").toIntOrNull()
                        val displayTitle = when {
                            spark.isOfficial && node.id == "if_trigger" -> localizedOfficialTrigger
                            spark.isOfficial && actionIdx != null && actionIdx in localizedOfficialActions.indices ->
                                localizedOfficialActions[actionIdx]
                            else -> node.title
                        }
                        val displaySummary = when {
                            spark.isOfficial && node.id == "if_trigger" -> localizedTriggerSummary
                            spark.isOfficial && node.id == "do_action_0" -> localizedActionSummary
                            else -> localizeStepHint(node.summaryValue, appLanguage)
                        }

                        IfxPhoto2StyleNodeCard(
                            node = node,
                            displayTitle = displayTitle,
                            displaySummary = displaySummary,
                            bStrings = bStrings,
                            colors = sparkColors,
                            isFirstStartNode = idx == 0,
                            isSelected = isSelected,
                            isPassed = isPassed,
                            hasError = hasError,
                            modifier = Modifier
                                .width(nodeWidthDp)
                                .offset {
                                    val p = nodeOffsets[node.id] ?: Offset(24f, startYPx(idx))
                                    IntOffset(p.x.roundToInt(), p.y.roundToInt())
                                }
                                .onSizeChanged { size ->
                                    if (nodeSizes[node.id] != size) {
                                        nodeSizes[node.id] = size
                                    }
                                }
                                .pointerInput(node.id, canvasZoom, edges, spark.isOfficial) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        var totalDrag = Offset.Zero
                                        var isDragging = false
                                        val slop = viewConfiguration.touchSlop

                                        drag(down.id) { change ->
                                            val delta = change.positionChange()
                                            totalDrag += delta
                                            if (!isDragging && totalDrag.getDistance() > slop) {
                                                isDragging = true
                                            }
                                            if (isDragging) {
                                                change.consume()
                                                val cur = nodeOffsets[node.id] ?: Offset(24f, startYPx(idx))
                                                var nextX = cur.x + delta.x / canvasZoom
                                                var nextY = cur.y + delta.y / canvasZoom

                                                val neighborIds = edges.mapNotNull { e ->
                                                    when {
                                                        e.fromId == node.id -> e.toId
                                                        e.toId == node.id -> e.fromId
                                                        else -> null
                                                    }
                                                }
                                                val mySize = nodeSizes[node.id] ?: IntSize(nodeWidthPx.roundToInt(), fallbackHeightPx.roundToInt())
                                                neighborIds.forEach { neighborId ->
                                                    val nPos = nodeOffsets[neighborId] ?: return@forEach
                                                    val nSize = nodeSizes[neighborId] ?: IntSize(nodeWidthPx.roundToInt(), fallbackHeightPx.roundToInt())
                                                    val nCx = nPos.x + nSize.width * 0.5f
                                                    val nCy = nPos.y + nSize.height * 0.5f
                                                    val myCx = nextX + mySize.width * 0.5f
                                                    val myCy = nextY + mySize.height * 0.5f
                                                    val dist = hypot((myCx - nCx).toDouble(), (myCy - nCy).toDouble()).toFloat()
                                                    if (dist > maxEdgeDistPx && dist > 0.001f) {
                                                        val ratio = maxEdgeDistPx / dist
                                                        nextX = nCx + (myCx - nCx) * ratio - mySize.width * 0.5f
                                                        nextY = nCy + (myCy - nCy) * ratio - mySize.height * 0.5f
                                                    }
                                                }

                                                nodeOffsets[node.id] = Offset(nextX, nextY)
                                            }
                                        }

                                        if (!isDragging) {
                                            focusedEdgeId = null
                                            if (spark.isOfficial) {
                                                // Official IFX Sparks: tap opens input editor directly
                                                focusedNodeId = node.id
                                                editingNodeId = node.id
                                            } else {
                                                // User Sparks: 1st tap selects (ready for Backspace or `⌫` / `Edit`); 2nd tap opens detailed editor!
                                                if (focusedNodeId == node.id) {
                                                    editingNodeId = node.id
                                                } else {
                                                    focusedNodeId = node.id
                                                }
                                            }
                                        }
                                    }
                                }
                        )
                    }
                }
            }

            // 3. Clean Top-Left Reset Pill
            Surface(
                onClick = { resetToBeginning() },
                shape = CircleShape,
                color = if (isDark) Color(0xFF161A18) else Color.White,
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2C332E) else Color(0xFFE2E6EC)),
                shadowElevation = if (isDark) 0.dp else 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 4.dp)
            ) {
                Text(
                    text = bStrings.reset,
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = if (isDark) Color.White else IfxBlack,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // 4. Clean Top-Right Zoom Pill
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF161A18) else Color.White,
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2C332E) else Color(0xFFE2E6EC)),
                shadowElevation = if (isDark) 0.dp else 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp, top = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "−",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (isDark) Color.White else IfxBlack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { canvasZoom = (canvasZoom - 0.12f).coerceAtLeast(0.60f) }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "${(canvasZoom * 100).roundToInt()}%",
                        fontFamily = Inter,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (isDark) Color(0xFFD1D5DB) else Color(0xFF525866),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Text(
                        text = "+",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (isDark) Color.White else IfxBlack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { canvasZoom = (canvasZoom + 0.12f).coerceAtMost(1.24f) }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // 5. Context-Aware Minimal Bottom Dock:
            //    - When a node or edge is selected (User Spark): shows `Edit` (for node) + `⌫ Delete` (matches keyboard Backspace!)
            //    - Otherwise: `AI Create` · (`+ Step` ONLY for User Sparks, hidden for Official IFX Sparks!) · `Dry-run`
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF161A18) else Color.White,
                shadowElevation = if (isDark) 8.dp else 6.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2E3631) else Color(0xFFE2E6EC)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    val hasCustomSelection = !spark.isOfficial && (focusedNodeId != null || focusedEdgeId != null)

                    if (hasCustomSelection) {
                        if (focusedNodeId != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isDark) IfxLime else IfxBlack)
                                    .clickable { editingNodeId = focusedNodeId }
                                    .padding(horizontal = 15.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = bStrings.editNode,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = if (isDark) IfxBlack else IfxLime
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF3A1A1D) else Color(0xFFFEE2E2))
                                .clickable { deleteFocusedSelection() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (focusedEdgeId != null) bStrings.deleteEdge else bStrings.deleteNode,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    focusedNodeId = null
                                    focusedEdgeId = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = bStrings.done,
                                fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF525866)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(IfxBlack)
                                .border(
                                    width = if (isDark) 1.dp else 0.dp,
                                    color = if (isDark) Color(0xFF2E3631) else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable(onClick = onCreateWithAiClick)
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_gemini_color),
                                contentDescription = "AI",
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = bStrings.aiCreate,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Official IFX Sparks cannot add new steps — only User Sparks show `+ Step`
                        if (!spark.isOfficial) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showAddStepSheet = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = bStrings.addStep,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = if (isDark) Color.White else IfxBlack,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isTestingFlow -> IfxLime
                                        isDark -> Color(0xFF252C28)
                                        else -> Color(0xFFF2F4F7)
                                    }
                                )
                                .clickable(enabled = !isTestingFlow) { triggerDryRun() }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isTestingFlow) bStrings.testing else bStrings.dryRun,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (isTestingFlow) IfxBlack else if (isDark) Color.White else IfxBlack,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // 6. Detailed, Professional Node Editor Sheet
    val activeNode = editingNodeId?.let { id -> nodes.firstOrNull { it.id == id } }
    if (activeNode != null) {
        val outgoingEdge = edges.firstOrNull { it.fromId == activeNode.id }
        val connectedNextNode = outgoingEdge?.let { e -> nodes.firstOrNull { it.id == e.toId } }
        val connectableTargets = nodes.filter { it.id != activeNode.id }

        // The time that the text of the step names. Only when the user changes it there, it changes when the Spark runs.
        var writtenTime by remember(activeNode.id) { mutableStateOf(TimeInText.written(activeNode.title)) }

        IfxDetailedNodeSheet(
            node = activeNode,
            colors = sparkColors,
            isOfficialSpark = spark.isOfficial,
            allParams = draftParams,
            connectedNextNode = connectedNextNode,
            connectableTargets = connectableTargets,
            canDelete = !spark.isOfficial && nodes.size > 1,
            onDismiss = { editingNodeId = null },
            onUpdateNode = { updatedNode ->
                var changedNode = updatedNode
                val newTime = TimeInText.written(updatedNode.title)
                if (updatedNode.isTrigger && !spark.isOfficial && newTime != null && newTime != writtenTime) {
                    writtenTime = newTime
                    draftParams = draftParams.map { param ->
                        if (param.type == SparkParamType.TIME) param.copy(value = TimeInText.clockTime(newTime, param.value) ?: param.value) else param
                    }
                    changedNode = updatedNode.copy(
                        summaryValue = draftParams.filter { it.appliesToTrigger }.joinToString(" · ") { it.value }
                    )
                }
                commitNodes(nodes.map { if (it.id == changedNode.id) changedNode else it })
                validationIssues = validationIssues.filterNot { it.nodeId == updatedNode.id }
            },
            onUpdateParam = { key, newValue ->
                val updated = draftParams.map { if (it.key == key) it.copy(value = newValue) else it }
                draftParams = updated
                syncParamsIntoNodes(updated)
                writtenTime = nodes.firstOrNull { it.id == activeNode.id }?.let { TimeInText.written(it.title) }
                validationIssues = validationIssues.filterNot { it.nodeId == activeNode.id }
            },
            onSetNextNode = { targetId ->
                val cleaned = edges.filterNot { it.fromId == activeNode.id }
                edges = if (targetId != null) {
                    cleaned + IfxFlowEdge("edge_${activeNode.id}_$targetId", activeNode.id, targetId)
                } else {
                    cleaned
                }
                hasUnsavedChanges = true
            },
            onDeleteNode = {
                if (!spark.isOfficial && nodes.size > 1) {
                    val targetId = activeNode.id
                    editingNodeId = null
                    focusedNodeId = null
                    edges = edges.filterNot { it.fromId == targetId || it.toId == targetId }
                    commitNodes(nodes.filterNot { it.id == targetId })
                }
            }
        )
    }

    // 7. Detailed IFX "+ Step" Composer Sheet (User Sparks only!)
    if (showAddStepSheet && !spark.isOfficial) {
        IfxDetailedAddStepSheet(
            existingNodes = nodes,
            onDismiss = { showAddStepSheet = false },
            onAddStep = { roleLabel, roleTag, service, stepTitle, timing, onFailure, connectFromId ->
                val newId = "added_${System.currentTimeMillis()}"
                val newNode = IfxFlowNode(
                    id = newId,
                    label = roleLabel,
                    roleTag = roleTag,
                    serviceName = service.displayName,
                    title = stepTitle,
                    detailHint = "${service.displayName} · $timing",
                    timingRule = timing,
                    onFailureRule = onFailure,
                    iconKind = service.iconKind,
                    isTrigger = false,
                    summaryValue = "${service.displayName} · $timing",
                    isOfficialCore = false,
                    isOriginalNode = false
                )
                val anchorNode = nodes.firstOrNull { it.id == connectFromId } ?: nodes.lastOrNull()
                val anchorPos = anchorNode?.let { nodeOffsets[it.id] } ?: Offset(48f, 220f)
                // Below its step, or below all others if there is one already
                val below = anchorPos.y + gapYPx + if (anchorNode?.isTrigger == true) startBadgePx else 0f
                val isTaken = nodeOffsets.values.any { abs(it.x - anchorPos.x) < nodeWidthPx && abs(it.y - below) < gapYPx * 0.7f }
                nodeOffsets[newId] = Offset(anchorPos.x, if (isTaken) nodeOffsets.values.maxOf { it.y } + gapYPx else below)
                if (anchorNode != null) {
                    edges = edges + IfxFlowEdge(
                        id = "edge_${anchorNode.id}_$newId",
                        fromId = anchorNode.id,
                        toId = newId
                    )
                }
                commitNodes(nodes + newNode)
                focusedNodeId = newId
                showAddStepSheet = false
            }
        )
    }

    // 8. Dry-Run Validation Error Alert Dialog
    if (showRenameTitleDialog) {
        AlertDialog(
            onDismissRequest = { showRenameTitleDialog = false },
            containerColor = if (isDark) Color(0xFF151917) else Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = IfxText.RENAME_SPARK.of(appLanguage),
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = if (isDark) Color.White else IfxBlack
                )
            },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { if (it.length <= 42) renameInput = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDark) IfxLime else IfxBlack,
                        unfocusedBorderColor = if (isDark) Color(0xFF2F3632) else Color(0xFFD0D5DD),
                        focusedTextColor = if (isDark) Color.White else IfxBlack,
                        unfocusedTextColor = if (isDark) Color.White else IfxBlack,
                        cursorColor = if (isDark) IfxLime else IfxBlack
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { showRenameTitleDialog = false }) {
                    Text(
                        text = bStrings.dismiss,
                        fontFamily = Inter,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = renameInput.trim().length >= 2,
                    onClick = {
                        draftTitle = renameInput.trim()
                        hasUnsavedChanges = true
                        showRenameTitleDialog = false
                    }
                ) {
                    Text(
                        text = bStrings.save,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) IfxLime else IfxBlack
                    )
                }
            }
        )
    }

    if (showValidationDialog && validationIssues.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showValidationDialog = false },
            containerColor = if (isDark) Color(0xFF151917) else Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = bStrings.dryRunIssuesTitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = if (isDark) Color.White else IfxBlack
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bStrings.dryRunIssuesBody,
                        fontFamily = Inter,
                        fontSize = 13.5.sp,
                        color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF525866)
                    )
                    validationIssues.forEach { issue ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("•", color = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                            Text(
                                text = "${localizeBuilderNodeLabel(issue.nodeLabel, bStrings, appLanguage)}: ${issue.message}",
                                fontFamily = Inter,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (isDark) Color.White else IfxBlack
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showValidationDialog = false
                        editingNodeId = validationIssues.first().nodeId
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) IfxLime else IfxBlack,
                        contentColor = if (isDark) IfxBlack else IfxLime
                    )
                ) {
                    Text(bStrings.fixNode, fontFamily = Inter, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showValidationDialog = false }) {
                    Text(bStrings.dismiss, fontFamily = Inter, color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF525866))
                }
            }
        )
    }

    // 9. Dry-Run Success Dialog
    if (showDryRunSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showDryRunSuccessDialog = false },
            containerColor = if (isDark) Color(0xFF151917) else Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = bStrings.dryRunPassedTitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = if (isDark) Color.White else IfxBlack
                )
            },
            text = {
                Text(
                    text = bStrings.dryRunPassedBody,
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    color = if (isDark) Color(0xFFB4BBC5) else Color(0xFF525866)
                )
            },
            confirmButton = {
                Button(
                    onClick = { showDryRunSuccessDialog = false },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) IfxLime else IfxBlack,
                        contentColor = if (isDark) IfxBlack else IfxLime
                    )
                ) {
                    Text(bStrings.gotIt, fontFamily = Inter, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

/**
 * Clean Workflow Node Card (ZERO "Tap to edit" clutter):
 * - Floating `● Start` pill above the first node.
 * - Top row: Unique vector icon + label + crisp role/status tag.
 * - Middle: Soft Parameter/Step inset box.
 * - Bottom: Clean service badge + value pill.
 */
@Composable
private fun IfxPhoto2StyleNodeCard(
    node: IfxFlowNode,
    displayTitle: String,
    displaySummary: String,
    bStrings: IfxBuilderAndDetailStrings,
    colors: SparkColors,
    isFirstStartNode: Boolean,
    isSelected: Boolean,
    isPassed: Boolean,
    hasError: Boolean,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalIfxLanguage.current
    val isDark = LocalIfxIsDark.current
    val borderColor = when {
        hasError -> Color(0xFFDC2626)
        isPassed -> if (isDark) IfxLime else Color(0xFF16A34A)
        isSelected -> if (isDark) IfxLime else IfxBlack
        isDark -> Color(0xFF2D3530)
        else -> Color(0xFFE2E6EC)
    }

    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier
    ) {
        if (isFirstStartNode) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .padding(start = 6.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDark) IfxLime else Color(0xFFF1FCCF))
                    .border(1.dp, IfxBlack.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(IfxBlack)
                )
                Text(
                    text = bStrings.startBadge,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = IfxBlack
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xFF151917) else Color.White,
            shadowElevation = if (isDark) 0.dp else if (isSelected) 7.dp else 3.dp,
            border = BorderStroke(if (isSelected || isPassed || hasError) 2.dp else 1.2.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        SparkGlyphTile(
                            iconKind = node.iconKind,
                            size = 30.dp,
                            cornerRadius = 9.dp,
                            containerColor = if (node.isTrigger) IfxBlack else colors.heroBg,
                            iconTint = if (node.isTrigger) IfxLime else colors.heroContent,
                            borderColor = if (isDark && node.isTrigger) Color(0xFF2E3631) else IfxBlack.copy(alpha = 0.10f),
                            borderWidth = 1.dp
                        )
                        Text(
                            text = localizeBuilderNodeLabel(node.label, bStrings, appLanguage),
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            color = if (isDark) Color.White else IfxBlack
                        )
                    }

                    val tagText = when {
                        hasError -> bStrings.fixInputTag
                        isPassed -> bStrings.passedTag
                        else -> localizeBuilderRoleTag(node.roleTag, bStrings)
                    }
                    val tagBg = when {
                        hasError -> if (isDark) Color(0xFF3A1A1D) else Color(0xFFFEE2E2)
                        isPassed -> if (isDark) IfxLime else Color(0xFFDCFCE7)
                        !node.isOriginalNode && !isDark -> Color(0xFFF2FCD8)
                        isDark -> Color(0xFF232925)
                        else -> Color(0xFFF3F4F6)
                    }
                    val tagFg = when {
                        hasError -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                        isPassed -> if (isDark) IfxBlack else Color(0xFF15803D)
                        isDark -> Color(0xFFD1D5DB)
                        else -> Color(0xFF474D57)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(tagBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = tagText,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = tagFg
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isDark) Color(0xFF0E110F) else Color(0xFFF5F6F8))
                        .border(
                            width = if (isDark) 1.dp else 0.dp,
                            color = if (isDark) Color(0xFF232A26) else Color.Transparent,
                            shape = RoundedCornerShape(11.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = displayTitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        color = if (isDark) Color.White else IfxBlack,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clean footer metadata row: Service chip + live value (NO "Tap to edit")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isDark) Color(0xFF1E2420) else Color.Transparent)
                            .border(1.dp, if (isDark) Color(0xFF303833) else Color(0xFFE2E6EC), RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = localizeServiceName(node.serviceName, bStrings),
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = if (isDark) Color(0xFFE5E7EB) else IfxBlack
                        )
                    }

                    if (displaySummary.isNotBlank()) {
                        Text(
                            text = displaySummary,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF525866),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Detailed, Structured IFX "+ Step" Composer Sheet (User Sparks only):
 * Lets user choose Step Type (Action / Condition / AI), Service Integration (auto-sets icon),
 * Action description, Timing rule, On-Failure behavior, and which existing node it connects from.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IfxDetailedAddStepSheet(
    existingNodes: List<IfxFlowNode>,
    onDismiss: () -> Unit,
    onAddStep: (
        roleLabel: String,
        roleTag: String,
        service: IfxServiceApp,
        stepTitle: String,
        timing: String,
        onFailure: String,
        connectFromId: String
    ) -> Unit
) {
    val appLanguage = LocalIfxLanguage.current
    val bStrings = remember(appLanguage) { builderStringsForLanguage(appLanguage) }
    val inspectorText = remember(appLanguage) { builderInspectorStringsFor(appLanguage) }
    var selectedTypeIndex by remember { mutableIntStateOf(0) }
    var selectedService by remember { mutableStateOf(IfxServiceApp.NOTIFICATION) }
    var stepTitle by remember { mutableStateOf("") }
    var selectedTiming by remember { mutableStateOf("Immediately") }
    var selectedFailure by remember { mutableStateOf("Retry once") }
    var connectFromId by remember(existingNodes) { mutableStateOf(existingNodes.lastOrNull()?.id ?: "") }
    var stepError by remember { mutableStateOf<String?>(null) }

    var serviceMenuOpen by remember { mutableStateOf(false) }
    var timingMenuOpen by remember { mutableStateOf(false) }
    var failureMenuOpen by remember { mutableStateOf(false) }
    var connectMenuOpen by remember { mutableStateOf(false) }

    val stepTypes = listOf(
        Triple("And do", "Action", IfxText.RUN_APP_ACTION.of(appLanguage)),
        Triple("Check", "Condition", IfxText.FILTER_BEFORE_NEXT.of(appLanguage)),
        Triple("AI Step", "AI", IfxText.SUMMARIZE_WITH_GEMINI.of(appLanguage))
    )
    val timingOptions = listOf("Immediately", "Wait 5 min", "Wait 15 min", "Weekdays only", "Ask confirmation")
    val failureOptions = listOf("Retry once", "Skip & continue", "Notify me")

    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val menuBg = if (isDark) Color(0xFF181D1A) else Color.White
    val menuBorder = if (isDark) Color(0xFF2E3631) else IfxBlack
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = IfxText.NEW_STEP.of(appLanguage),
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = fg
                    )
                    Text(
                        text = stepTypes[selectedTypeIndex].third,
                        fontFamily = Inter,
                        fontSize = 12.5.sp,
                        color = subFg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF222824) else Color(0xFFF3F4F6))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = fg)
                }
            }

            // 1. Step Type Segmented Control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (isDark) Color(0xFF1E2420) else Color(0xFFF3F4F6))
                    .padding(3.dp)
            ) {
                stepTypes.forEachIndexed { idx, (_, tag, _) ->
                    val active = selectedTypeIndex == idx
                    Surface(
                        onClick = {
                            selectedTypeIndex = idx
                            if (idx == 2) selectedService = IfxServiceApp.GEMINI
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            active && isDark -> IfxLime
                            active -> Color.White
                            else -> Color.Transparent
                        },
                        shadowElevation = if (active && !isDark) 1.dp else 0.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = localizeBuilderRoleTag(tag, bStrings),
                                fontFamily = Inter,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (active) IfxBlack else subFg
                            )
                        }
                    }
                }
            }

            // 2. Service Integration Dropdown
            Box(modifier = Modifier.fillMaxWidth()) {
                SelectorInputRow(
                    label = inspectorText.appServiceLabel,
                    value = localizeServiceName(selectedService.displayName, bStrings),
                    iconKind = selectedService.iconKind,
                    actionHint = IfxText.SELECT.of(appLanguage),
                    onClick = { serviceMenuOpen = true }
                )
                DropdownMenu(
                    expanded = serviceMenuOpen,
                    onDismissRequest = { serviceMenuOpen = false },
                    containerColor = menuBg,
                    border = BorderStroke(1.2.dp, menuBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    IfxServiceApp.entries.forEach { app ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SparkGlyphVector(app.iconKind, fg, Modifier.size(16.dp))
                                    Text(localizeServiceName(app.displayName, bStrings), fontFamily = Inter, fontWeight = FontWeight.Medium, color = fg)
                                }
                            },
                            onClick = {
                                serviceMenuOpen = false
                                selectedService = app
                            }
                        )
                    }
                }
            }

            // 3. Step Action Description
            OutlinedTextField(
                value = stepTitle,
                onValueChange = {
                    stepTitle = it
                    stepError = null
                },
                label = { Text(IfxText.WHAT_SHOULD_STEP_DO.of(appLanguage), fontFamily = Inter) },
                placeholder = { Text(IfxText.STEP_EXAMPLE.of(appLanguage), fontFamily = Inter, color = Color(0xFF98A2B3)) },
                isError = stepError != null,
                supportingText = stepError?.let { msg -> { Text(msg, fontFamily = Inter) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isDark) IfxLime else IfxBlack,
                    unfocusedBorderColor = if (isDark) Color(0xFF2F3632) else Color(0xFFD0D5DD),
                    focusedLabelColor = if (isDark) IfxLime else IfxBlack,
                    unfocusedLabelColor = subFg,
                    focusedTextColor = fg,
                    unfocusedTextColor = fg,
                    cursorColor = if (isDark) IfxLime else IfxBlack,
                    focusedContainerColor = menuBg,
                    unfocusedContainerColor = menuBg
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Timing & On-Failure 2-Column Dropdowns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CompactDropdownSelector(
                        label = inspectorText.timingLabel,
                        value = localizeBuilderOption(selectedTiming, appLanguage),
                        onClick = { timingMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = timingMenuOpen,
                        onDismissRequest = { timingMenuOpen = false },
                        containerColor = menuBg,
                        border = BorderStroke(1.2.dp, menuBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        timingOptions.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(localizeBuilderOption(opt, appLanguage), fontFamily = Inter, color = fg) },
                                onClick = {
                                    timingMenuOpen = false
                                    selectedTiming = opt
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    CompactDropdownSelector(
                        label = inspectorText.onFailureLabel,
                        value = localizeBuilderOption(selectedFailure, appLanguage),
                        onClick = { failureMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = failureMenuOpen,
                        onDismissRequest = { failureMenuOpen = false },
                        containerColor = menuBg,
                        border = BorderStroke(1.2.dp, menuBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        failureOptions.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(localizeBuilderOption(opt, appLanguage), fontFamily = Inter, color = fg) },
                                onClick = {
                                    failureMenuOpen = false
                                    selectedFailure = opt
                                }
                            )
                        }
                    }
                }
            }

            // 5. Connect After Dropdown
            if (existingNodes.isNotEmpty()) {
                val anchorNode = existingNodes.firstOrNull { it.id == connectFromId } ?: existingNodes.last()
                Box(modifier = Modifier.fillMaxWidth()) {
                    CompactDropdownSelector(
                        label = IfxText.CONNECT_AFTER.of(appLanguage),
                        value = "${localizeBuilderNodeLabel(anchorNode.label, bStrings, appLanguage)}: ${anchorNode.title}",
                        onClick = { connectMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = connectMenuOpen,
                        onDismissRequest = { connectMenuOpen = false },
                        containerColor = menuBg,
                        border = BorderStroke(1.2.dp, menuBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        existingNodes.forEach { candidate ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${localizeBuilderNodeLabel(candidate.label, bStrings, appLanguage)}: ${candidate.title}",
                                        fontFamily = Inter,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    connectMenuOpen = false
                                    connectFromId = candidate.id
                                }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val clean = stepTitle.trim()
                    if (clean.length < 3 || looksLikeGibberish(clean)) {
                        stepError = IfxText.ENTER_CLEAR_STEP.of(appLanguage)
                        return@Button
                    }
                    val (roleLabel, roleTag, _) = stepTypes[selectedTypeIndex]
                    onAddStep(roleLabel, roleTag, selectedService, clean, selectedTiming, selectedFailure, connectFromId)
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDark) IfxLime else IfxBlack,
                    contentColor = if (isDark) IfxBlack else IfxLime
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(IfxText.ADD_STEP.of(appLanguage), fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

/**
 * Detailed, Structured Node Inspector Sheet:
 * - Overview strip (Service · Timing · Failure policy)
 * - Editable step statement (or locked official preview)
 * - Strictly typed parameters (`TimePickerDialog`, `DatePickerDialog`, numeric-only `Duration` + Unit dropdown,
 *   black-bordered `Destination` / `Day` dropdowns, validated text)
 * - For User Sparks: Service switcher, Timing & On-Failure rules, Next-step connection selector, and Remove button!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IfxDetailedNodeSheet(
    node: IfxFlowNode,
    colors: SparkColors,
    isOfficialSpark: Boolean,
    allParams: List<SparkEditableParam>,
    connectedNextNode: IfxFlowNode?,
    connectableTargets: List<IfxFlowNode>,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onUpdateNode: (IfxFlowNode) -> Unit,
    onUpdateParam: (key: String, value: String) -> Unit,
    onSetNextNode: (String?) -> Unit,
    onDeleteNode: () -> Unit
) {
    val context = LocalContext.current
    val appLanguage = LocalIfxLanguage.current
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val menuBg = if (isDark) Color(0xFF181D1A) else Color.White
    val menuBorder = if (isDark) Color(0xFF2E3631) else IfxBlack
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
    val bStrings = remember(appLanguage) { builderStringsForLanguage(appLanguage) }
    var titleDraft by remember(node.id, node.title) { mutableStateOf(node.title) }
    var serviceMenuOpen by remember(node.id) { mutableStateOf(false) }
    var timingMenuOpen by remember(node.id) { mutableStateOf(false) }
    var failureMenuOpen by remember(node.id) { mutableStateOf(false) }
    var nextStepMenuOpen by remember(node.id) { mutableStateOf(false) }

    val nodeParams = remember(allParams, node.isTrigger, node.isOfficialCore) {
        val matching = allParams.filter { it.appliesToTrigger == node.isTrigger }
        when {
            // In a Spark of the user the text can be edited. The time also gets its own field, so it is clear when the Spark runs.
            !node.isOfficialCore -> matching.filter { node.isTrigger && it.type == SparkParamType.TIME }
            matching.isNotEmpty() -> matching
            else -> allParams
        }
    }
    val timingOptions = listOf("Real-time", "Immediately", "Wait 5 min", "Wait 15 min", "Weekdays only")
    val failureOptions = listOf("Retry once", "Skip & continue", "Notify me", "Log & retry")

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = if (isDark) IfxLime else IfxBlack,
        unfocusedBorderColor = if (isDark) Color(0xFF2F3632) else Color(0xFFD0D5DD),
        focusedLabelColor = if (isDark) IfxLime else IfxBlack,
        unfocusedLabelColor = subFg,
        focusedTextColor = fg,
        unfocusedTextColor = fg,
        cursorColor = if (isDark) IfxLime else IfxBlack,
        focusedContainerColor = menuBg,
        unfocusedContainerColor = menuBg
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Detailed Header (weight(1f) keeps right-side ✕ button cleanly inside screen bounds!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SparkGlyphTile(
                        iconKind = node.iconKind,
                        size = 44.dp,
                        cornerRadius = 13.dp,
                        containerColor = IfxBlack,
                        iconTint = colors.tileIcon,
                        borderColor = if (isDark) Color(0xFF2E3631) else Color.Transparent,
                        borderWidth = if (isDark) 1.dp else 0.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = localizeBuilderNodeLabel(node.label, bStrings, appLanguage),
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isDark) Color(0xFF232925) else Color(0xFFF3F4F6))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = localizeBuilderRoleTag(node.roleTag, bStrings),
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isDark) Color(0xFFD1D5DB) else Color(0xFF474D57)
                                )
                            }
                        }
                        Text(
                            text = localizeStepHint(node.detailHint, appLanguage),
                            fontFamily = Inter,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = subFg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF222824) else Color(0xFFF3F4F6))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = fg)
                }
            }

            // 2. Scannable Node Metadata Strip (Service · Timing · Failure policy)
            val inspectorStrings = remember(appLanguage) { builderInspectorStringsFor(appLanguage) }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) Color(0xFF1A201D) else Color(0xFFF7F8FA),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF2B312D) else Color(0xFFEAECF0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NodeMetaColumn(label = inspectorStrings.serviceLabel, value = localizeServiceName(node.serviceName, bStrings), modifier = Modifier.weight(1f))
                    NodeMetaColumn(label = inspectorStrings.timingLabel, value = localizeBuilderOption(node.timingRule, appLanguage), modifier = Modifier.weight(1f))
                    NodeMetaColumn(label = inspectorStrings.onFailureLabel, value = localizeBuilderOption(node.onFailureRule, appLanguage), modifier = Modifier.weight(1f))
                }
            }

            // 3. Execution Statement
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = inspectorStrings.executionHeading,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = subFg
                )
                if (isOfficialSpark && node.isOfficialCore) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) Color(0xFF1A201D) else Color(0xFFF6F7F9),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF2B312D) else Color(0xFFE5E7EB)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = node.title,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    val titleErr = if (titleDraft.trim().length < 3 || looksLikeGibberish(titleDraft)) {
                        inspectorStrings.clearStepDescPrompt
                    } else null
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = {
                            titleDraft = it
                            onUpdateNode(node.copy(title = it))
                        },
                        isError = titleErr != null,
                        supportingText = titleErr?.let { msg -> { Text(msg, fontFamily = Inter) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 4. Typed Inputs
            if (nodeParams.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = inspectorStrings.configurationHeading,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = subFg
                    )

                    nodeParams.forEach { param ->
                        when (param.type) {
                            SparkParamType.TIME -> {
                                SelectorInputRow(
                                    label = param.localizedLabel(appLanguage),
                                    value = param.value,
                                    iconKind = SparkIconKind.CLOCK_TRIGGER,
                                    actionHint = "▾",
                                    onClick = {
                                        val (h, m) = parseHourMinute(param.value)
                                        TimePickerDialog(
                                            context,
                                            { _, hour, min ->
                                                onUpdateParam(param.key, format12HourTime(hour, min))
                                            },
                                            h,
                                            m,
                                            false
                                        ).show()
                                    }
                                )
                            }

                            SparkParamType.DAY -> {
                                var expanded by remember(param.key) { mutableStateOf(false) }
                                val dayOptions = listOf(
                                    "Daily", "Weekdays", "Weekends",
                                    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
                                )
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    SelectorInputRow(
                                        label = param.localizedLabel(appLanguage),
                                        value = localizeBuilderOption(param.value, appLanguage),
                                        iconKind = SparkIconKind.CALENDAR_EVENT,
                                        actionHint = "▾",
                                        onClick = { expanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false },
                                        containerColor = menuBg,
                                        border = BorderStroke(1.2.dp, menuBorder),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        dayOptions.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(localizeBuilderOption(option, appLanguage), fontFamily = Inter, fontWeight = FontWeight.Medium, color = fg) },
                                                onClick = {
                                                    expanded = false
                                                    onUpdateParam(param.key, option)
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = if (isDark) Color(0xFF282E2A) else Color(0xFFE5E7EB))
                                        DropdownMenuItem(
                                            text = { Text(IfxText.PICK_DATE.of(appLanguage), fontFamily = Inter, fontWeight = FontWeight.Bold, color = if (isDark) IfxLime else IfxBlack) },
                                            onClick = {
                                                expanded = false
                                                val cal = Calendar.getInstance()
                                                DatePickerDialog(
                                                    context,
                                                    { _, y, m, d ->
                                                        val picked = Calendar.getInstance().apply { set(y, m, d) }
                                                        val formatted = SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).format(picked.time)
                                                        onUpdateParam(param.key, formatted)
                                                    },
                                                    cal.get(Calendar.YEAR),
                                                    cal.get(Calendar.MONTH),
                                                    cal.get(Calendar.DAY_OF_MONTH)
                                                ).show()
                                            }
                                        )
                                    }
                                }
                            }

                            SparkParamType.DURATION -> {
                                val (initialNum, initialUnit) = remember(node.id, param.key) {
                                    splitDuration(param.value)
                                }
                                var numText by remember(node.id, param.key) { mutableStateOf(initialNum) }
                                var unitText by remember(node.id, param.key) { mutableStateOf(initialUnit) }
                                var unitMenuOpen by remember(node.id, param.key) { mutableStateOf(false) }
                                val unitOptions = listOf("min", "min before", "hours before", "days before")
                                val numInt = numText.toIntOrNull() ?: 0
                                val isNumInvalid = numInt <= 0

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = param.localizedLabel(appLanguage),
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = fg
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        OutlinedTextField(
                                            value = numText,
                                            onValueChange = { raw ->
                                                val digitsOnly = raw.filter { it.isDigit() }.take(3)
                                                numText = digitsOnly
                                                val formatted = if (digitsOnly.isBlank()) "" else "$digitsOnly $unitText"
                                                onUpdateParam(param.key, formatted)
                                            },
                                            isError = isNumInvalid,
                                            supportingText = if (isNumInvalid) {
                                                { Text(IfxText.NUMBERS_ONLY.of(appLanguage), fontFamily = Inter) }
                                            } else null,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = fieldColors,
                                            modifier = Modifier.weight(0.42f)
                                        )

                                        Box(modifier = Modifier.weight(0.58f)) {
                                            Surface(
                                                onClick = { unitMenuOpen = true },
                                                shape = RoundedCornerShape(14.dp),
                                                color = menuBg,
                                                border = BorderStroke(1.2.dp, menuBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(56.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = localizeBuilderOption(unitText, appLanguage),
                                                        fontFamily = Inter,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp,
                                                        color = fg
                                                    )
                                                    Text("▾", fontSize = 14.sp, color = subFg)
                                                }
                                            }

                                            DropdownMenu(
                                                expanded = unitMenuOpen,
                                                onDismissRequest = { unitMenuOpen = false },
                                                containerColor = menuBg,
                                                border = BorderStroke(1.2.dp, menuBorder),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                unitOptions.forEach { u ->
                                                    DropdownMenuItem(
                                                        text = { Text(localizeBuilderOption(u, appLanguage), fontFamily = Inter, fontWeight = FontWeight.Medium, color = fg) },
                                                        onClick = {
                                                            unitMenuOpen = false
                                                            unitText = u
                                                            val formatted = if (numText.isBlank()) "" else "$numText $u"
                                                            onUpdateParam(param.key, formatted)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            SparkParamType.DESTINATION -> {
                                var expanded by remember(param.key) { mutableStateOf(false) }
                                val options = if (param.presets.isNotEmpty()) {
                                    param.presets
                                } else {
                                    listOf("Primary", "Work", "Personal", "Expenses", "Archive")
                                }
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    SelectorInputRow(
                                        label = param.localizedLabel(appLanguage),
                                        value = localizeBuilderOption(param.value, appLanguage),
                                        iconKind = SparkIconKind.NOTEBOOK_PAGE,
                                        actionHint = "▾",
                                        onClick = { expanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false },
                                        containerColor = menuBg,
                                        border = BorderStroke(1.2.dp, menuBorder),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        options.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(localizeBuilderOption(option, appLanguage), fontFamily = Inter, fontWeight = FontWeight.Medium, color = fg) },
                                                onClick = {
                                                    expanded = false
                                                    onUpdateParam(param.key, option)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            SparkParamType.KEYWORD, SparkParamType.ACTIVITY -> {
                                val err = validateParamValue(param, appLanguage)
                                OutlinedTextField(
                                    value = param.value,
                                    onValueChange = { onUpdateParam(param.key, it) },
                                    label = { Text(param.localizedLabel(appLanguage), fontFamily = Inter) },
                                    isError = err != null,
                                    supportingText = err?.let { msg -> { Text(msg, fontFamily = Inter) } },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // 5. Full Behavior & Routing Controls (User Sparks only!)
            if (!isOfficialSpark) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = inspectorStrings.stepSettingsHeading,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = subFg
                    )

                    // Service Switcher
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SelectorInputRow(
                            label = inspectorStrings.appServiceLabel,
                            value = localizeServiceName(node.serviceName, bStrings),
                            iconKind = node.iconKind,
                            actionHint = "${inspectorStrings.changeAction} ▾",
                            onClick = { serviceMenuOpen = true }
                        )
                        DropdownMenu(
                            expanded = serviceMenuOpen,
                            onDismissRequest = { serviceMenuOpen = false },
                            containerColor = menuBg,
                            border = BorderStroke(1.2.dp, menuBorder),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            IfxServiceApp.entries.forEach { app ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            SparkGlyphVector(app.iconKind, fg, Modifier.size(16.dp))
                                            Text(localizeServiceName(app.displayName, bStrings), fontFamily = Inter, color = fg)
                                        }
                                    },
                                    onClick = {
                                        serviceMenuOpen = false
                                        onUpdateNode(node.copy(serviceName = app.displayName, iconKind = app.iconKind))
                                    }
                                )
                            }
                        }
                    }

                    // Timing & On-Failure Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            CompactDropdownSelector(
                                label = inspectorStrings.timingLabel,
                                value = localizeBuilderOption(node.timingRule, appLanguage),
                                onClick = { timingMenuOpen = true }
                            )
                            DropdownMenu(
                                expanded = timingMenuOpen,
                                onDismissRequest = { timingMenuOpen = false },
                                containerColor = menuBg,
                                border = BorderStroke(1.2.dp, menuBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                timingOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(localizeBuilderOption(opt, appLanguage), fontFamily = Inter, color = fg) },
                                        onClick = {
                                            timingMenuOpen = false
                                            onUpdateNode(node.copy(timingRule = opt))
                                        }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            CompactDropdownSelector(
                                label = inspectorStrings.onFailureLabel,
                                value = localizeBuilderOption(node.onFailureRule, appLanguage),
                                onClick = { failureMenuOpen = true }
                            )
                            DropdownMenu(
                                expanded = failureMenuOpen,
                                onDismissRequest = { failureMenuOpen = false },
                                containerColor = menuBg,
                                border = BorderStroke(1.2.dp, menuBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                failureOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(localizeBuilderOption(opt, appLanguage), fontFamily = Inter, color = fg) },
                                        onClick = {
                                            failureMenuOpen = false
                                            onUpdateNode(node.copy(onFailureRule = opt))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Outgoing Edge Connection Selector (lets user reconnect after deleting an edge!)
                    if (connectableTargets.isNotEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            CompactDropdownSelector(
                                label = inspectorStrings.nextConnectedStepLabel,
                                value = connectedNextNode?.let { "${localizeBuilderNodeLabel(it.label, bStrings, appLanguage)}: ${it.title}" } ?: inspectorStrings.notConnectedLabel,
                                onClick = { nextStepMenuOpen = true }
                            )
                            DropdownMenu(
                                expanded = nextStepMenuOpen,
                                onDismissRequest = { nextStepMenuOpen = false },
                                containerColor = menuBg,
                                border = BorderStroke(1.2.dp, menuBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text(IfxText.NONE_DISCONNECT.of(appLanguage), fontFamily = Inter, color = subFg) },
                                    onClick = {
                                        nextStepMenuOpen = false
                                        onSetNextNode(null)
                                    }
                                )
                                connectableTargets.forEach { target ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${target.label}: ${target.title}",
                                                fontFamily = Inter,
                                                color = fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = {
                                            nextStepMenuOpen = false
                                            onSetNextNode(target.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canDelete) {
                    OutlinedButton(
                        onClick = onDeleteNode,
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, if (isDark) Color(0xFF4A2528) else Color(0xFFF3D1D1)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(0.42f)
                    ) {
                        Text(bStrings.deleteNode, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) IfxLime else IfxBlack,
                        contentColor = if (isDark) IfxBlack else IfxLime
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier.weight(if (canDelete) 0.58f else 1f)
                ) {
                    Text(
                        text = bStrings.done,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun NodeMetaColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF8C929D)
        )
        Text(
            text = value,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (isDark) Color.White else IfxBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactDropdownSelector(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = fg
        )
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(13.dp),
            color = if (isDark) Color(0xFF181D1A) else Color.White,
            border = BorderStroke(1.2.dp, if (isDark) Color(0xFF2E3631) else IfxBlack),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("▾", fontSize = 13.sp, color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76))
            }
        }
    }
}

@Composable
private fun SelectorInputRow(
    label: String,
    value: String,
    iconKind: SparkIconKind,
    actionHint: String,
    onClick: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = fg
        )
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) Color(0xFF181D1A) else Color.White,
            border = BorderStroke(1.2.dp, if (isDark) Color(0xFF2E3631) else IfxBlack),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SparkGlyphVector(iconKind = iconKind, tint = if (isDark) IfxLime else IfxBlack, modifier = Modifier.size(18.dp))
                    Text(
                        text = value,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = fg
                    )
                }
                Text(
                    text = actionHint,
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
                )
            }
        }
    }
}

// --- Strict Validation & Formatting Helpers (Pre-compiled Regexes for zero per-keystroke allocation) ---

private val timeParamRegex = Regex("""^\d{1,2}:\d{2}\s?(AM|PM)$""", RegexOption.IGNORE_CASE)
private val durationParamRegex = Regex(
    """^(\d{1,3})\s+(min|min before|hour before|hours before|day before|days before)$""",
    RegexOption.IGNORE_CASE
)
private val repeatedCharRegex = Regex("""(.)\1{3,}""")
private val whitespaceSplitRegex = Regex("""\s+""")
private val splitDurationRegex = Regex("""^(\d{0,3})\s*(.*)$""")
private val parseHourMinuteRegex = Regex("""(\d{1,2}):(\d{2})\s*(AM|PM)?""", RegexOption.IGNORE_CASE)
private val gibberishMashPatterns = listOf("asdf", "qwer", "zxcv", "aada", "dsad", "fghj", "hjkl", "jkl")

private data class BuilderInspectorStrings(
    val serviceLabel: String,
    val timingLabel: String,
    val onFailureLabel: String,
    val executionHeading: String,
    val configurationHeading: String,
    val stepSettingsHeading: String,
    val appServiceLabel: String,
    val changeAction: String,
    val nextConnectedStepLabel: String,
    val notConnectedLabel: String,
    val clearStepDescPrompt: String,
    val stepTooShort: String,
    val invalidStepWord: (String) -> String,
    val cannotBeEmpty: (String) -> String,
    val invalidTimeMsg: String,
    val invalidDurationMsg: String,
    val selectValidOptionMsg: String,
    val minCharsMsg: String,
    val enterWordsNotNumbersMsg: String,
    val invalidWordMsg: (String) -> String
)

private fun builderInspectorStringsFor(language: AppLanguage): BuilderInspectorStrings = when (language) {
    AppLanguage.TURKISH -> BuilderInspectorStrings(
        serviceLabel = "Servis",
        timingLabel = "Zamanlama",
        onFailureLabel = "Hata durumunda",
        executionHeading = "Çalıştırma",
        configurationHeading = "Ayarlar",
        stepSettingsHeading = "Adım Ayarları",
        appServiceLabel = "Uygulama / Servis",
        changeAction = "Değiştir",
        nextConnectedStepLabel = "Sonraki bağlı adım",
        notConnectedLabel = "Bağlı değil",
        clearStepDescPrompt = "Açık bir adım açıklaması gir",
        stepTooShort = "Adım açıklaması çok kısa.",
        invalidStepWord = { "\"$it\" geçerli bir adım gibi görünmüyor." },
        cannotBeEmpty = { "$it boş bırakılamaz." },
        invalidTimeMsg = "Saat seçiciden geçerli bir saat seç.",
        invalidDurationMsg = "0'dan büyük geçerli bir sayı ve birim gir.",
        selectValidOptionMsg = "Geçerli bir seçenek belirle.",
        minCharsMsg = "En az 2 karakter olmalıdır.",
        enterWordsNotNumbersMsg = "Sadece rakam değil, kelime gir.",
        invalidWordMsg = { "\"$it\" geçerli bir kelime gibi görünmüyor." }
    )
    AppLanguage.GERMAN -> BuilderInspectorStrings(
        serviceLabel = "Dienst",
        timingLabel = "Zeitplan",
        onFailureLabel = "Bei Fehler",
        executionHeading = "Ausführung",
        configurationHeading = "Konfiguration",
        stepSettingsHeading = "Schritt-Einstellungen",
        appServiceLabel = "App / Dienst",
        changeAction = "Ändern",
        nextConnectedStepLabel = "Nächster Schritt",
        notConnectedLabel = "Nicht verbunden",
        clearStepDescPrompt = "Klare Schrittbeschreibung eingeben",
        stepTooShort = "Schrittbeschreibung ist zu kurz.",
        invalidStepWord = { "\"$it\" sieht nicht nach einem gültigen Schritt aus." },
        cannotBeEmpty = { "$it darf nicht leer sein." },
        invalidTimeMsg = "Wähle eine gültige Uhrzeit aus.",
        invalidDurationMsg = "Gib eine gültige Zahl größer als 0 mit Einheit ein.",
        selectValidOptionMsg = "Wähle eine gültige Option.",
        minCharsMsg = "Mindestens 2 Zeichen erforderlich.",
        enterWordsNotNumbersMsg = "Gib Wörter ein, nicht nur Zahlen.",
        invalidWordMsg = { "\"$it\" sieht nicht nach einem gültigen Wort aus." }
    )
    AppLanguage.SPANISH -> BuilderInspectorStrings(
        serviceLabel = "Servicio",
        timingLabel = "Horario",
        onFailureLabel = "Si falla",
        executionHeading = "Ejecución",
        configurationHeading = "Configuración",
        stepSettingsHeading = "Ajustes del paso",
        appServiceLabel = "App / Servicio",
        changeAction = "Cambiar",
        nextConnectedStepLabel = "Siguiente paso conectado",
        notConnectedLabel = "No conectado",
        clearStepDescPrompt = "Escribe una descripción clara",
        stepTooShort = "La descripción del paso es demasiado corta.",
        invalidStepWord = { "\"$it\" no parece un paso válido." },
        cannotBeEmpty = { "$it no puede estar vacío." },
        invalidTimeMsg = "Elige una hora válida en el reloj.",
        invalidDurationMsg = "Introduce un número mayor que 0 con una unidad.",
        selectValidOptionMsg = "Selecciona una opción válida.",
        minCharsMsg = "Debe tener al menos 2 caracteres.",
        enterWordsNotNumbersMsg = "Escribe palabras, no solo números.",
        invalidWordMsg = { "\"$it\" no parece una palabra válida." }
    )
    AppLanguage.FRENCH -> BuilderInspectorStrings(
        serviceLabel = "Service",
        timingLabel = "Horaire",
        onFailureLabel = "En cas d'erreur",
        executionHeading = "Exécution",
        configurationHeading = "Configuration",
        stepSettingsHeading = "Paramètres de l'étape",
        appServiceLabel = "App / Service",
        changeAction = "Changer",
        nextConnectedStepLabel = "Étape suivante connectée",
        notConnectedLabel = "Non connecté",
        clearStepDescPrompt = "Saisissez une description claire",
        stepTooShort = "La description de l'étape est trop courte.",
        invalidStepWord = { "« $it » ne ressemble pas à une étape valide." },
        cannotBeEmpty = { "$it ne peut pas être vide." },
        invalidTimeMsg = "Choisissez une heure valide.",
        invalidDurationMsg = "Entrez un nombre supérieur à 0 avec une unité.",
        selectValidOptionMsg = "Sélectionnez une option valide.",
        minCharsMsg = "Doit contenir au moins 2 caractères.",
        enterWordsNotNumbersMsg = "Saisissez des mots, pas seulement des chiffres.",
        invalidWordMsg = { "« $it » ne ressemble pas à un mot valide." }
    )
    AppLanguage.ITALIAN -> BuilderInspectorStrings(
        serviceLabel = "Servizio",
        timingLabel = "Orario",
        onFailureLabel = "In caso di errore",
        executionHeading = "Esecuzione",
        configurationHeading = "Configurazione",
        stepSettingsHeading = "Impostazioni passaggio",
        appServiceLabel = "App / Servizio",
        changeAction = "Cambia",
        nextConnectedStepLabel = "Passaggio successivo",
        notConnectedLabel = "Non collegato",
        clearStepDescPrompt = "Inserisci una descrizione chiara",
        stepTooShort = "La descrizione del passaggio è troppo corta.",
        invalidStepWord = { "\"$it\" non sembra un passaggio valido." },
        cannotBeEmpty = { "$it non può essere vuoto." },
        invalidTimeMsg = "Seleziona un orario valido.",
        invalidDurationMsg = "Inserisci un numero maggiore di 0 con un'unità.",
        selectValidOptionMsg = "Seleziona un'opzione valida.",
        minCharsMsg = "Deve contenere almeno 2 caratteri.",
        enterWordsNotNumbersMsg = "Inserisci parole, non solo numeri.",
        invalidWordMsg = { "\"$it\" non sembra una parola valida." }
    )
    AppLanguage.PORTUGUESE -> BuilderInspectorStrings(
        serviceLabel = "Serviço",
        timingLabel = "Horário",
        onFailureLabel = "Se falhar",
        executionHeading = "Execução",
        configurationHeading = "Configuração",
        stepSettingsHeading = "Ajustes da etapa",
        appServiceLabel = "App / Serviço",
        changeAction = "Alterar",
        nextConnectedStepLabel = "Próxima etapa conectada",
        notConnectedLabel = "Não conectado",
        clearStepDescPrompt = "Digite uma descrição clara",
        stepTooShort = "A descrição da etapa é muito curta.",
        invalidStepWord = { "\"$it\" não parece uma etapa válida." },
        cannotBeEmpty = { "$it não pode ficar vazio." },
        invalidTimeMsg = "Escolha um horário válido no relógio.",
        invalidDurationMsg = "Digite um número maior que 0 com unidade.",
        selectValidOptionMsg = "Selecione uma opção válida.",
        minCharsMsg = "Deve ter pelo menos 2 caracteres.",
        enterWordsNotNumbersMsg = "Digite palavras, não apenas números.",
        invalidWordMsg = { "\"$it\" não parece uma palavra válida." }
    )
    AppLanguage.ARABIC -> BuilderInspectorStrings(
        serviceLabel = "الخدمة",
        timingLabel = "التوقيت",
        onFailureLabel = "عند الفشل",
        executionHeading = "التنفيذ",
        configurationHeading = "الإعدادات",
        stepSettingsHeading = "إعدادات الخطوة",
        appServiceLabel = "التطبيق / الخدمة",
        changeAction = "تغيير",
        nextConnectedStepLabel = "الخطوة التالية المتصلة",
        notConnectedLabel = "غير متصل",
        clearStepDescPrompt = "أدخل وصفاً واضحاً للخطوة",
        stepTooShort = "وصف الخطوة قصير جداً.",
        invalidStepWord = { "\"$it\" لا يبدو خطوة صالحة." },
        cannotBeEmpty = { "لا يمكن ترك $it فارغاً." },
        invalidTimeMsg = "اختر وقتاً صالحاً من منتقي الساعة.",
        invalidDurationMsg = "أدخل رقماً أكبر من 0 مع وحدة زمنية.",
        selectValidOptionMsg = "اختر خياراً صالحاً.",
        minCharsMsg = "يجب أن يكون حرفين على الأقل.",
        enterWordsNotNumbersMsg = "أدخل كلمات وليس أرقاماً فقط.",
        invalidWordMsg = { "\"$it\" لا تبدو كلمة صالحة." }
    )
    AppLanguage.JAPANESE -> BuilderInspectorStrings(
        serviceLabel = "サービス",
        timingLabel = "タイミング",
        onFailureLabel = "エラー時",
        executionHeading = "実行内容",
        configurationHeading = "設定",
        stepSettingsHeading = "ステップ設定",
        appServiceLabel = "アプリ / サービス",
        changeAction = "変更",
        nextConnectedStepLabel = "次の接続ステップ",
        notConnectedLabel = "未接続",
        clearStepDescPrompt = "わかりやすいステップ説明を入力",
        stepTooShort = "ステップの説明が短すぎます。",
        invalidStepWord = { "「$it」は有効なステップではありません。" },
        cannotBeEmpty = { "${it}は空にできません。" },
        invalidTimeMsg = "時計ピッカーから有効な時刻を選んでください。",
        invalidDurationMsg = "0より大きい数値と単位を入力してください。",
        selectValidOptionMsg = "有効な選択肢を選んでください。",
        minCharsMsg = "2文字以上で入力してください。",
        enterWordsNotNumbersMsg = "数字だけでなく単語を入力してください。",
        invalidWordMsg = { "「$it」は有効な単語ではありません。" }
    )
    AppLanguage.RUSSIAN -> BuilderInspectorStrings(
        serviceLabel = "Сервис",
        timingLabel = "Время",
        onFailureLabel = "При ошибке",
        executionHeading = "Выполнение",
        configurationHeading = "Настройка",
        stepSettingsHeading = "Параметры шага",
        appServiceLabel = "Приложение / Сервис",
        changeAction = "Изменить",
        nextConnectedStepLabel = "Следующий шаг",
        notConnectedLabel = "Не подключено",
        clearStepDescPrompt = "Введите понятное описание шага",
        stepTooShort = "Описание шага слишком короткое.",
        invalidStepWord = { "«$it» не похоже на корректный шаг." },
        cannotBeEmpty = { "Поле «$it» не может быть пустым." },
        invalidTimeMsg = "Выберите корректное время.",
        invalidDurationMsg = "Введите число больше 0 и единицу измерения.",
        selectValidOptionMsg = "Выберите корректный вариант.",
        minCharsMsg = "Минимум 2 символа.",
        enterWordsNotNumbersMsg = "Введите слова, а не только цифры.",
        invalidWordMsg = { "«$it» не похоже на корректное слово." }
    )
    AppLanguage.ENGLISH -> BuilderInspectorStrings(
        serviceLabel = "Service",
        timingLabel = "Timing",
        onFailureLabel = "On failure",
        executionHeading = "Execution",
        configurationHeading = "Configuration",
        stepSettingsHeading = "Step Settings",
        appServiceLabel = "App / Service",
        changeAction = "Change",
        nextConnectedStepLabel = "Next connected step",
        notConnectedLabel = "Not connected",
        clearStepDescPrompt = "Enter a clear step description",
        stepTooShort = "Step description is too short.",
        invalidStepWord = { "\"$it\" does not look like a valid step." },
        cannotBeEmpty = { "$it cannot be empty." },
        invalidTimeMsg = "Pick a valid time using the clock picker.",
        invalidDurationMsg = "Enter a valid number greater than 0 with a unit.",
        selectValidOptionMsg = "Select a valid option.",
        minCharsMsg = "Must be at least 2 characters.",
        enterWordsNotNumbersMsg = "Enter words, not just numbers.",
        invalidWordMsg = { "\"$it\" doesn't look like a valid word." }
    )
}

internal fun validateParamValue(
    param: SparkEditableParam,
    language: AppLanguage = AppLanguage.ENGLISH
): String? {
    val s = builderInspectorStringsFor(language)
    val v = param.value.trim()
    if (v.isEmpty()) return s.cannotBeEmpty(param.localizedLabel(language))
    return when (param.type) {
        SparkParamType.TIME -> {
            val ok = timeParamRegex.matches(v)
            if (!ok) s.invalidTimeMsg else null
        }
        SparkParamType.DURATION -> {
            val match = durationParamRegex.find(v)
            val num = match?.groupValues?.get(1)?.toIntOrNull() ?: 0
            if (match == null || num <= 0) s.invalidDurationMsg else null
        }
        SparkParamType.DAY, SparkParamType.DESTINATION -> {
            if (v.length < 2) s.selectValidOptionMsg else null
        }
        // An email can contain anything, also "KVKK" or "2026".
        SparkParamType.KEYWORD -> if (v.length < 2) s.minCharsMsg else null
        SparkParamType.ACTIVITY -> {
            when {
                v.length < 2 -> s.minCharsMsg
                v.all { it.isDigit() } -> s.enterWordsNotNumbersMsg
                looksLikeGibberish(v) -> s.invalidWordMsg(v)
                else -> null
            }
        }
    }
}

internal fun looksLikeGibberish(text: String): Boolean {
    val clean = text.trim().lowercase(Locale.ENGLISH)
    val letters = clean.filter { it.isLetter() }
    if (letters.length < 2) return true
    if (repeatedCharRegex.containsMatchIn(letters)) return true
    val words = clean.split(whitespaceSplitRegex).filter { it.isNotBlank() }
    if (words.any { word -> gibberishMashPatterns.any { word.contains(it) } }) return true
    // Only English letters tell: "ödül", "срок" and "締め切り" have other vowels, or none that are written.
    if (words.size == 1 && letters.length >= 4 && letters.all { it in 'a'..'z' } && letters.none { it in "aeiouy" }) return true
    return false
}

private fun splitDuration(value: String): Pair<String, String> {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return "" to "min before"
    val match = splitDurationRegex.find(trimmed) ?: return "" to "min before"
    val num = match.groupValues[1]
    val rawUnit = match.groupValues[2].trim().lowercase(Locale.ENGLISH)
    val unit = when {
        rawUnit.startsWith("day") -> "days before"
        rawUnit.startsWith("hour") -> "hours before"
        rawUnit.contains("before") -> "min before"
        rawUnit == "min" -> "min"
        else -> "min before"
    }
    return num to unit
}

private fun parseHourMinute(value: String): Pair<Int, Int> {
    val match = parseHourMinuteRegex.find(value) ?: return 9 to 0
    var hour = match.groupValues[1].toIntOrNull() ?: 9
    val minute = match.groupValues[2].toIntOrNull() ?: 0
    val period = match.groupValues[3].uppercase(Locale.ENGLISH)
    if (period == "PM" && hour < 12) hour += 12
    if (period == "AM" && hour == 12) hour = 0
    return hour.coerceIn(0, 23) to minute.coerceIn(0, 59)
}

private fun format12HourTime(hourOfDay: Int, minute: Int): String {
    val period = if (hourOfDay >= 12) "PM" else "AM"
    val displayHour = when {
        hourOfDay == 0 -> 12
        hourOfDay > 12 -> hourOfDay - 12
        else -> hourOfDay
    }
    return String.format(Locale.ENGLISH, "%02d:%02d %s", displayHour, minute, period)
}
