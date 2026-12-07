package com.samedtevin.ifx.home.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.ai.GeminiSparkGenerator
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.ui.components.IfxNodeFlowLoader
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Clean AI Spark Creator Sheet:
 * User describes what they want in plain words, Gemini drafts the full `If` -> `Then do` workflow
 * in ~1 second, and opens it directly in the interactive drag-and-drop Builder.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSparkCreatorSheet(
    onDismiss: () -> Unit,
    onSparkGenerated: (SparkRoutineItem) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val aiStrings = remember(appLanguage) { aiCreatorStringsFor(appLanguage) }
    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val sheetBg = if (isDark) Color(0xFF141816) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76)
    val coroutineScope = rememberCoroutineScope()
    var prompt by rememberSaveable { mutableStateOf("") }
    var isGenerating by rememberSaveable { mutableStateOf(false) }
    var selectedColorHex by rememberSaveable { mutableStateOf(SPARK_CARD_COLOR_PRESETS.first().hex) }

    ModalBottomSheet(
        onDismissRequest = { if (!isGenerating) onDismiss() },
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
            // Minimal header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_gemini_color),
                        contentDescription = "Gemini AI",
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = aiStrings.title,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.4).sp,
                        color = fg
                    )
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
                // Clean IFX generation state
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isDark) Color(0xFF1A201D) else Color(0xFFF8F9FA),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF2B312D) else Color(0xFFE5E7EB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        IfxNodeFlowLoader()
                        Text(
                            text = aiStrings.draftingTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = fg
                        )
                        Text(
                            text = aiStrings.draftingSubtitle,
                            fontFamily = Inter,
                            fontSize = 13.sp,
                            color = subFg
                        )
                    }
                }
            } else {
                Text(
                    text = aiStrings.description,
                    fontFamily = Inter,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = subFg
                )

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = {
                        Text(
                            text = aiStrings.placeholder,
                            fontFamily = Inter,
                            fontSize = 14.sp,
                            color = Color(0xFF98A2B3)
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDark) IfxLime else IfxBlack,
                        unfocusedBorderColor = if (isDark) Color(0xFF2F3632) else Color(0xFFD0D5DD),
                        focusedTextColor = fg,
                        unfocusedTextColor = fg,
                        cursorColor = if (isDark) IfxLime else IfxBlack,
                        focusedContainerColor = if (isDark) Color(0xFF181D1A) else Color.White,
                        unfocusedContainerColor = if (isDark) Color(0xFF181D1A) else Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Card Color Picker for the new custom Spark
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
                        val clean = prompt.trim()
                        if (clean.isBlank()) return@Button
                        isGenerating = true
                        coroutineScope.launch {
                            val result = GeminiSparkGenerator.generateSpark(clean, appLanguage)
                            isGenerating = false
                            val statusMsg = if (result.generatedByGemini) {
                                "Generated with Gemini ✨"
                            } else {
                                "Generated offline (fallback)"
                            }
                            Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                            onSparkGenerated(result.spark.copy(customColorHex = selectedColorHex))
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
                        text = aiStrings.generateButton,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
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
internal fun draftSparkFromPrompt(rawPrompt: String): SparkRoutineItem {
    val clean = rawPrompt.trim()
    val lower = clean.lowercase()

    // Extract time expression if present (e.g., "7:30 AM", "2pm", "21:00")
    val timeRegex = Regex("""\b(\d{1,2}(?::\d{2})?\s?(?:am|pm)|\d{1,2}:\d{2})\b""", RegexOption.IGNORE_CASE)
    val matchedTime = timeRegex.find(clean)?.value?.uppercase()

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

    val params = buildList {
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
