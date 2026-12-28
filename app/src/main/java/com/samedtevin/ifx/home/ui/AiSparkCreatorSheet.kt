package com.samedtevin.ifx.home.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.ai.BuilderAiOutcome
import com.samedtevin.ifx.ai.GeminiSparkGenerator
import com.samedtevin.ifx.ai.SparkTiming
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Conversational AI Builder Sheet:
 * Understands creating new Sparks, editing/updating the currently open Spark, deleting it,
 * and strictly rejecting off-topic or unsupported requests with clear feedback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSparkCreatorSheet(
    currentSpark: SparkRoutineItem? = null,
    onDismiss: () -> Unit,
    onSparkGenerated: (SparkRoutineItem, String) -> Unit,
    onSparkUpdated: (SparkRoutineItem, String) -> Unit = { spark, msg -> onSparkGenerated(spark, msg) },
    onSparkDeleted: (String, String, String) -> Unit = { _, _, _ -> }
) {
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val aiStrings = remember(appLanguage) { aiCreatorStringsFor(appLanguage) }
    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
    val borderCol = if (isDark) Color(0xFF2B312D) else Color(0xFFE5E7EB)
    val coroutineScope = rememberCoroutineScope()
    var dictated by rememberSaveable(
        stateSaver = listSaver(
            save = { listOf(it.before, it.spoken, it.startOver) },
            restore = { DictatedPrompt(it[0] as String, it[1] as String, it[2] as Boolean) }
        )
    ) { mutableStateOf(DictatedPrompt()) }
    val prompt = dictated.text
    var isGenerating by rememberSaveable { mutableStateOf(false) }
    var buildStep by remember { mutableIntStateOf(1) }
    var rejectionDialogMessage by remember(currentSpark?.id) {
        mutableStateOf<String?>(null)
    }
    var selectedColorHex by rememberSaveable(currentSpark?.id) {
        mutableStateOf(currentSpark?.customColorHex ?: SPARK_CARD_COLOR_PRESETS.first().hex)
    }
    val voiceInput = rememberIfxLivePromptDictation(
        appLanguage = appLanguage,
        onStarted = { dictated = dictated.onMicrophone() },
        onWords = { words, isLate -> dictated = dictated.onWords(words, isLate) }
    )
    val isVoiceActive = voiceInput.isListening || voiceInput.isConnecting

    ModalBottomSheet(
        onDismissRequest = {
            if (!isGenerating) {
                voiceInput.stopLiveVoice()
                onDismiss()
            }
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Brand ifx AI header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IfxAiLogoBadge(
                        size = 34.dp,
                        state = if (isGenerating || isVoiceActive) IfxAiLogoState.THINKING else IfxAiLogoState.IDLE,
                        compactBadge = true,
                        isDark = isDark,
                        cutoutColor = sheetBg
                    )
                    Column {
                        Text(
                            text = aiStrings.title,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            letterSpacing = (-0.4).sp,
                            color = fg
                        )
                        if (currentSpark != null) {
                            Text(
                                text = "${IfxText.EDITING.of(appLanguage)}: ${currentSpark.localizedTitle(appLanguage)}",
                                fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (isDark) IfxLime else Color(0xFF4B5543)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF222824) else Color(0xFFF3F4F6))
                        .clickable(enabled = !isGenerating, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = fg)
                }
            }

            if (isGenerating) {
                // Live multi-step workflow building animation (wireframe If -> Then do nodes lighting up)
                AiWorkflowBuildingCard(
                    step = buildStep,
                    isDark = isDark,
                    fg = fg,
                    subFg = subFg,
                    borderCol = borderCol,
                    stepLabels = listOf(
                        IfxText.BUILD_STEP_1.of(appLanguage),
                        IfxText.BUILD_STEP_2.of(appLanguage),
                        IfxText.BUILD_STEP_3.of(appLanguage)
                    )
                )
            } else {
                IfxVoiceStatusStrip(
                    isListening = isVoiceActive,
                    statusHint = voiceInput.statusHint,
                    isDark = isDark,
                    micLevel = voiceInput.micLevel,
                    onStop = { voiceInput.stopLiveVoice() }
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { dictated = dictated.onTyped(it) },
                        placeholder = {
                            Text(
                                text = if (currentSpark != null) IfxText.EDITING_PLACEHOLDER.of(appLanguage) else aiStrings.placeholder,
                                fontFamily = Inter,
                                fontSize = 14.sp,
                                color = Color(0xFF98A2B3),
                                modifier = Modifier.padding(end = 48.dp)
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isVoiceActive) IfxLime else if (isDark) IfxLime else IfxBlack,
                            unfocusedBorderColor = if (isVoiceActive) IfxLime else if (isDark) Color(0xFF2F3632) else Color(0xFFD0D5DD),
                            focusedTextColor = fg,
                            unfocusedTextColor = fg,
                            cursorColor = if (isDark) IfxLime else IfxBlack,
                            focusedContainerColor = if (isDark) Color(0xFF181D1A) else Color.White,
                            unfocusedContainerColor = if (isDark) Color(0xFF181D1A) else Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    IfxVoiceMicButton(
                        isListening = isVoiceActive,
                        isDark = isDark,
                        size = 44.dp,
                        onClick = { voiceInput.toggleLiveVoice() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp)
                    )
                }

                if (dictated.hasChoice && (isVoiceActive || dictated.spoken.isNotEmpty() || dictated.startOver)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((label, startOver) in listOf(IfxText.ADD_TO_IT to false, IfxText.START_OVER to true)) {
                            IfxChoiceChip(label.of(appLanguage), isSelected = dictated.startOver == startOver, isDark = isDark) {
                                dictated = dictated.copy(startOver = startOver)
                            }
                        }
                    }
                }

                // Card Color Picker for the Spark
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = aiStrings.cardColorLabel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = fg
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SPARK_CARD_COLOR_PRESETS.forEach { preset ->
                            val isSelected = selectedColorHex.equals(preset.hex, ignoreCase = true)
                            val swatchColor = preset.color
                            val checkColor = if (preset.isDark) IfxLime else IfxBlack
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.2.dp,
                                        color = if (isSelected) {
                                            if (isDark) IfxLime else IfxBlack
                                        } else {
                                            if (isDark) Color(0xFF343B36) else Color(0xFFD0D5DD)
                                        },
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .clickable { selectedColorHex = preset.hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Text(
                                        text = "✓",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = checkColor
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        voiceInput.stopLiveVoice()
                        val clean = prompt.trim()
                        if (clean.isBlank()) return@Button
                        isGenerating = true
                        buildStep = 1
                        rejectionDialogMessage = null
                        coroutineScope.launch {
                            val started = System.currentTimeMillis()
                            val stepAnim = launch {
                                delay(420L)
                                buildStep = 2
                                delay(460L)
                                buildStep = 3
                            }
                            val outcome = GeminiSparkGenerator.processBuilderPrompt(
                                userPrompt = clean,
                                currentSpark = currentSpark,
                                appLanguage = appLanguage
                            )
                            val elapsed = System.currentTimeMillis() - started
                            if (elapsed < 1050L && outcome !is BuilderAiOutcome.Rejected) {
                                delay(1050L - elapsed)
                            }
                            stepAnim.cancel()
                            isGenerating = false
                            when (outcome) {
                                is BuilderAiOutcome.Created -> {
                                    onSparkGenerated(
                                        outcome.spark.copy(customColorHex = selectedColorHex),
                                        outcome.reply
                                    )
                                }
                                is BuilderAiOutcome.Updated -> {
                                    onSparkUpdated(
                                        outcome.spark.copy(customColorHex = selectedColorHex),
                                        outcome.reply
                                    )
                                }
                                is BuilderAiOutcome.Deleted -> {
                                    onSparkDeleted(outcome.sparkId, outcome.sparkTitle, outcome.reply)
                                }
                                is BuilderAiOutcome.Rejected -> {
                                    rejectionDialogMessage = outcome.reply
                                }
                            }
                        }
                    },
                    enabled = prompt.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) IfxLime else IfxBlack,
                        contentColor = if (isDark) IfxBlack else IfxLime,
                        disabledContainerColor = if (isDark) Color(0xFF222824) else Color(0xFFE5E7EB),
                        disabledContentColor = Color(0xFF98A2B3)
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (currentSpark != null) IfxText.APPLY_WITH_AI.of(appLanguage) else aiStrings.generateButton,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
        }
    }

    rejectionDialogMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { rejectionDialogMessage = null },
            containerColor = sheetBg,
            shape = RoundedCornerShape(26.dp),
            icon = {
                IfxAiLogoBadge(
                    size = 42.dp,
                    state = IfxAiLogoState.IDLE,
                    compactBadge = true,
                    isDark = isDark,
                    cutoutColor = sheetBg
                )
            },
            title = {
                Text(
                    text = IfxText.CANNOT_BUILD_SPARK.of(appLanguage),
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = fg
                )
            },
            text = {
                Text(
                    text = message,
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = subFg
                )
            },
            confirmButton = {
                TextButton(onClick = { rejectionDialogMessage = null }) {
                    Text(
                        text = IfxText.GOT_IT.of(appLanguage),
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) IfxLime else IfxBlack
                    )
                }
            }
        )
    }
}

@Composable
private fun AiWorkflowBuildingCard(
    step: Int,
    isDark: Boolean,
    fg: Color,
    subFg: Color,
    borderCol: Color,
    stepLabels: List<String>
) {
    val pulse = rememberInfiniteTransition(label = "buildPulse")
    val shimmerAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
        label = "buildAlpha"
    )
    val cardBg = if (isDark) Color(0xFF1A201D) else Color(0xFFF6F8F3)
    val nodeBg = if (isDark) Color(0xFF121614) else Color.White

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3-segment progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(3) { idx ->
                    val active = idx < step
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) (if (isDark) IfxLime else IfxBlack)
                                else (if (isDark) Color(0xFF2B312D) else Color(0xFFD5DBC8))
                            )
                    )
                }
            }

            // Live wireframe Trigger node -> Action node preview lighting up step-by-step
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = nodeBg,
                border = BorderStroke(1.2.dp, if (step >= 1) (if (isDark) IfxLime else IfxBlack) else borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (step == 1) shimmerAlpha else 1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(IfxBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("If", fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = 11.sp, color = IfxLime)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(if (step >= 2) fg.copy(alpha = 0.85f) else borderCol)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(borderCol)
                        )
                    }
                    Text(
                        text = if (step >= 2) "✓" else "•••",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = if (step >= 2) (if (isDark) IfxLime else IfxBlack) else subFg
                    )
                }
            }

            // Connector dot line
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(2.dp)
                    .height(10.dp)
                    .background(if (step >= 2) (if (isDark) IfxLime else IfxBlack) else borderCol)
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = nodeBg,
                border = BorderStroke(1.2.dp, if (step >= 2) (if (isDark) IfxLime else IfxBlack) else borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (step == 2) shimmerAlpha else if (step >= 3) 1f else 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(IfxLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Do", fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = 10.sp, color = IfxBlack)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(if (step >= 3) fg.copy(alpha = 0.85f) else borderCol)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(borderCol)
                        )
                    }
                    Text(
                        text = if (step >= 3) "✓" else "•••",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = if (step >= 3) (if (isDark) IfxLime else IfxBlack) else subFg
                    )
                }
            }

            // Active step caption
            Text(
                text = stepLabels.getOrElse((step - 1).coerceIn(0, 2)) { stepLabels.first() },
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = fg,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

private data class SparkCardColorPreset(
    val hex: String,
    val color: Color,
    val isDark: Boolean = false
)

private val SPARK_CARD_COLOR_PRESETS = listOf(
    SparkCardColorPreset("#C8FF2E", Color(0xFFC8FF2E), isDark = false),
    SparkCardColorPreset("#111412", Color(0xFF111412), isDark = true),
    SparkCardColorPreset("#38BDF8", Color(0xFF38BDF8), isDark = false),
    SparkCardColorPreset("#FF6B4A", Color(0xFFFF6B4A), isDark = false),
    SparkCardColorPreset("#A78BFA", Color(0xFFA78BFA), isDark = false),
    SparkCardColorPreset("#FACC15", Color(0xFFFACC15), isDark = false)
)

private data class AiCreatorStrings(
    val title: String,
    val description: String,
    val placeholder: String,
    val cardColorLabel: String,
    val generateButton: String,
    val draftingTitle: String,
    val draftingSubtitle: String
)

private fun aiCreatorStringsFor(language: AppLanguage): AiCreatorStrings = when (language) {
    AppLanguage.ENGLISH -> AiCreatorStrings(
        title = "Create with AI",
        description = "Describe what you want in plain words. AI will build the workflow nodes for you.",
        placeholder = "e.g. Every weekday at 7:30 AM remind me to stretch and save a daily note",
        cardColorLabel = "Card Color",
        generateButton = "Generate Spark  →",
        draftingTitle = "Drafting your Spark...",
        draftingSubtitle = "Building trigger and actions from your description."
    )
    AppLanguage.TURKISH -> AiCreatorStrings(
        title = "Yapay Zeka ile Oluştur",
        description = "İstediğini günlük dille yaz. Yapay zeka akış adımlarını senin için kursun.",
        placeholder = "örn. Hafta içi her gün 07:30'da esnemeyi hatırlat ve günlük not kaydet",
        cardColorLabel = "Kart Rengi",
        generateButton = "Spark Oluştur  →",
        draftingTitle = "Spark hazırlanıyor...",
        draftingSubtitle = "Açıklamandan tetikleyici ve eylemler oluşturuluyor."
    )
    AppLanguage.ARABIC -> AiCreatorStrings(
        title = "إنشاء بالذكاء الاصطناعي",
        description = "صف ما تريده بكلمات بسيطة. سيبني الذكاء الاصطناعي خطوات المسار لك.",
        placeholder = "مثال: كل يوم عمل الساعة 7:30 صباحاً ذكّرني بالتمدد واحفظ ملاحظة يومية",
        cardColorLabel = "لون البطاقة",
        generateButton = "إنشاء Spark  ←",
        draftingTitle = "جاري تجهيز Spark...",
        draftingSubtitle = "جاري بناء المُشغّل والإجراءات من وصفك."
    )
    AppLanguage.GERMAN -> AiCreatorStrings(
        title = "Mit KI erstellen",
        description = "Beschreibe einfach, was du möchtest. Die KI baut die Workflow-Knoten für dich.",
        placeholder = "z. B. Werktags um 7:30 Uhr ans Dehnen erinnern und eine Tagesnotiz speichern",
        cardColorLabel = "Kartenfarbe",
        generateButton = "Spark erstellen  →",
        draftingTitle = "Spark wird erstellt...",
        draftingSubtitle = "Auslöser und Aktionen werden aus deiner Beschreibung erstellt."
    )
    AppLanguage.SPANISH -> AiCreatorStrings(
        title = "Crear con IA",
        description = "Describe lo que quieres con palabras simples. La IA creará los nodos por ti.",
        placeholder = "ej. De lunes a viernes a las 7:30 recuérdame estirar y guarda una nota diaria",
        cardColorLabel = "Color de tarjeta",
        generateButton = "Generar Spark  →",
        draftingTitle = "Creando tu Spark...",
        draftingSubtitle = "Construyendo disparador y acciones desde tu descripción."
    )
    AppLanguage.FRENCH -> AiCreatorStrings(
        title = "Créer avec l'IA",
        description = "Décrivez ce que vous voulez simplement. L'IA crée les étapes du flux pour vous.",
        placeholder = "ex. En semaine à 7h30, rappelle-moi de m'étirer et enregistre une note",
        cardColorLabel = "Couleur de carte",
        generateButton = "Générer le Spark  →",
        draftingTitle = "Création de votre Spark...",
        draftingSubtitle = "Construction du déclencheur et des actions depuis votre texte."
    )
    AppLanguage.ITALIAN -> AiCreatorStrings(
        title = "Crea con l'IA",
        description = "Descrivi cosa vuoi con parole semplici. L'IA costruirà i nodi del flusso per te.",
        placeholder = "es. Nei giorni feriali alle 7:30 ricordami di fare stretching e salva una nota",
        cardColorLabel = "Colore scheda",
        generateButton = "Genera Spark  →",
        draftingTitle = "Creazione dello Spark...",
        draftingSubtitle = "Costruzione di trigger e azioni dalla tua descrizione."
    )
    AppLanguage.PORTUGUESE -> AiCreatorStrings(
        title = "Criar com IA",
        description = "Descreva o que você quer em palavras simples. A IA montará os nós do fluxo.",
        placeholder = "ex. Dias úteis às 7:30 lembre-me de alongar e salve uma nota diária",
        cardColorLabel = "Cor do cartão",
        generateButton = "Gerar Spark  →",
        draftingTitle = "Montando seu Spark...",
        draftingSubtitle = "Criando gatilho e ações a partir da sua descrição."
    )
    AppLanguage.RUSSIAN -> AiCreatorStrings(
        title = "Создать с ИИ",
        description = "Опишите задачу простыми словами. ИИ соберёт узлы автоматизации за вас.",
        placeholder = "напр. По будням в 7:30 напоминай о разминке и сохраняй заметку",
        cardColorLabel = "Цвет карточки",
        generateButton = "Создать Spark  →",
        draftingTitle = "Создаём Spark...",
        draftingSubtitle = "Собираем триггер и действия по вашему описанию."
    )
    AppLanguage.JAPANESE -> AiCreatorStrings(
        title = "AIで作成",
        description = "やりたいことを自然な言葉で入力してください。AIがワークフローを組み立てます。",
        placeholder = "例：平日の朝7:30にストレッチを通知して、ノートに記録する",
        cardColorLabel = "カードカラー",
        generateButton = "Sparkを生成  →",
        draftingTitle = "Sparkを作成中...",
        draftingSubtitle = "説明からトリガーとアクションを構築しています。"
    )
}

/**
 * Parses a natural-language user prompt into a structured, editable [SparkRoutineItem]
 * with matching topic palette, distinct icons, trigger, and action steps.
 */
internal fun draftSparkFromPrompt(rawPrompt: String, language: AppLanguage = AppLanguage.ENGLISH): SparkRoutineItem {
    val clean = rawPrompt.trim()
    val timing = SparkTiming.fromWords(clean, System.currentTimeMillis())
    val lower = clean.lowercase()

    // Extract time expression if present (e.g., "7:30 AM", "2pm", "21:00")
    val timeRegex = Regex("""\b(\d{1,2}(?::\d{2})?\s?(?:am|pm)|\d{1,2}:\d{2})\b""", RegexOption.IGNORE_CASE)
    val matchedTime = timing?.time ?: timeRegex.find(clean)?.value?.uppercase()

    // Pick cohesive IFX topic & distinct icons from user intent
    val topic = when {
        lower.contains("email") || lower.contains("mail") || lower.contains("inbox") -> SparkTopic.EMAIL
        lower.contains("sleep") || lower.contains("bed") || lower.contains("night") -> SparkTopic.NIGHT
        lower.contains("gym") || lower.contains("water") || lower.contains("stretch") || lower.contains("walk") || lower.contains("habit") -> SparkTopic.ROUTINE
        lower.contains("focus") || lower.contains("study") || lower.contains("silent") || lower.contains("work") -> SparkTopic.FOCUS
        lower.contains("bill") || lower.contains("receipt") || lower.contains("pay") || lower.contains("expense") -> SparkTopic.FINANCE
        lower.contains("meet") || lower.contains("calendar") || lower.contains("morning") -> SparkTopic.SCHEDULE
        else -> SparkTopic.CUSTOM
    }

    val primaryIcon = when {
        matchedTime != null -> SparkIconKind.CLOCK_TRIGGER
        lower.contains("email") || lower.contains("mail") -> SparkIconKind.MAIL_DEADLINE
        lower.contains("calendar") || lower.contains("meet") -> SparkIconKind.CALENDAR_EVENT
        lower.contains("sleep") || lower.contains("night") -> SparkIconKind.MOON_SLEEP
        lower.contains("receipt") || lower.contains("bill") -> SparkIconKind.RECEIPT_DOC
        lower.contains("focus") || lower.contains("study") -> SparkIconKind.FOCUS_TIMER
        else -> SparkIconKind.GEMINI_AGENT
    }

    val actionIcon = when {
        lower.contains("note") || lower.contains("journal") -> SparkIconKind.NOTEBOOK_PAGE
        lower.contains("calendar") || lower.contains("event") -> SparkIconKind.CALENDAR_EVENT
        lower.contains("gym") || lower.contains("stretch") || lower.contains("walk") -> SparkIconKind.HABIT_ROUTINE
        lower.contains("silent") || lower.contains("mute") -> SparkIconKind.SILENT_DND
        lower.contains("bill") || lower.contains("expense") -> SparkIconKind.WALLET_VAULT
        else -> SparkIconKind.BELL_ALERT
    }

    // Build clean Trigger & Actions
    val triggerText = when {
        timing != null -> timing.triggerTitle(clean, language)
        matchedTime != null && lower.contains("weekday") -> "Every weekday at $matchedTime"
        matchedTime != null && lower.contains("sunday") -> "Every Sunday at $matchedTime"
        matchedTime != null -> "Clock hits $matchedTime"
        lower.contains("email") || lower.contains("mail") -> "Matching email arrives in inbox"
        lower.contains("meeting") || lower.contains("calendar") -> "Upcoming Calendar event starts soon"
        else -> clean.replaceFirstChar { it.uppercase() }
    }

    // Split multiple actions if user wrote "and" / "then"
    val strippedForActions = clean
        .replace(Regex("""^(every\s+\w+\s+at\s+\S+|when\s+[^,]+,|if\s+[^,]+,|at\s+\S+)\s*""", RegexOption.IGNORE_CASE), "")
        .trim()
        .ifBlank { clean }

    val parsedActions = strippedForActions
        .split(Regex("""\s+(?:and then|and|then)\s+""", RegexOption.IGNORE_CASE))
        .map { it.trim().trimEnd('.', ',').replaceFirstChar { c -> c.uppercase() } }
        .filter { it.length >= 3 }
        .take(3)
        .ifEmpty { listOf("Send smart notification") }

    // Generate concise human title (max ~4 words)
    val shortTitle = when {
        lower.contains("gym") -> "Gym Routine"
        lower.contains("water") -> "Hydration Reminder"
        lower.contains("stretch") -> "Daily Stretch"
        lower.contains("vitamin") || lower.contains("medicine") -> "Daily Vitamins"
        lower.contains("bill") -> "Bill Reminder"
        lower.contains("study") -> "Study Block"
        else -> strippedForActions
            .split(" ")
            .filter { it.isNotBlank() }
            .take(3)
            .joinToString(" ")
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Custom Spark" }
    }

    val params = timing?.params ?: buildList {
        if (matchedTime != null) {
            add(
                SparkEditableParam(
                    key = "time",
                    label = "Time",
                    value = matchedTime,
                    type = SparkParamType.TIME,
                    appliesToTrigger = true
                )
            )
        }
        // when an email says "hi"
        val quoted = Regex("[\"“”„«»]([^\"“”„«»]{1,40})[\"“”„«»]").find(clean)?.groupValues?.get(1)?.trim()
        if (primaryIcon == SparkIconKind.MAIL_DEADLINE && !quoted.isNullOrBlank()) {
            add(
                SparkEditableParam(
                    key = "keyword",
                    label = "Keyword",
                    value = quoted,
                    type = SparkParamType.KEYWORD,
                    appliesToTrigger = true
                )
            )
        }
    }

    return SparkRoutineItem(
        id = "ai_${System.currentTimeMillis()}",
        title = shortTitle,
        subtitle = parsedActions.first(),
        enabled = true,
        runsToday = 0,
        iconRes = R.drawable.ic_tile_bell,
        secondaryIconRes = R.drawable.ic_tile_notebook,
        topic = topic,
        primaryIcon = primaryIcon,
        actionIcon = actionIcon,
        isOfficial = false,
        totalRunsCount = 0,
        about = clean.replaceFirstChar { it.uppercase() },
        triggerTitle = triggerText,
        actions = parsedActions,
        sparkCode = "AI-${(1000..9999).random()}",
        params = params
    )
}
