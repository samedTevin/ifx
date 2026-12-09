package com.samedtevin.ifx.home.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.ai.IfxAssistantAction
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.IfxAiMode
import com.samedtevin.ifx.data.IfxAiVoicePreset
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter

data class IfxAiPickerStrings(
    val autoTitle: String,
    val autoSubtitle: String,
    val quickTitle: String,
    val deepTitle: String,
    val proTitle: String,
    val soonBadge: String,
    val proLockedNotice: String,
    val voiceRowTitle: String,
    val voicePickerTitle: String,
    val femaleLabel: String,
    val maleLabel: String,
    val aoedeDesc: String,
    val koreDesc: String,
    val puckDesc: String,
    val charonDesc: String,
    val fenrirDesc: String
)

fun aiPickerStringsFor(language: AppLanguage): IfxAiPickerStrings = when (language) {
    AppLanguage.ENGLISH -> IfxAiPickerStrings(
        autoTitle = "Auto",
        autoSubtitle = "Adapts to your Spark needs",
        quickTitle = "Everyday Spark help",
        deepTitle = "Detailed workflow analysis",
        proTitle = "Multi-app & sensor logic",
        soonBadge = "Soon",
        proLockedNotice = "ifx Core is planned for a future release.",
        voiceRowTitle = "Assistant voice",
        voicePickerTitle = "Choose voice",
        femaleLabel = "Female",
        maleLabel = "Male",
        aoedeDesc = "Warm & natural",
        koreDesc = "Bright & crisp",
        puckDesc = "Friendly & upbeat",
        charonDesc = "Calm & deep",
        fenrirDesc = "Confident & bold"
    )
    AppLanguage.TURKISH -> IfxAiPickerStrings(
        autoTitle = "Otomatik",
        autoSubtitle = "İhtiyaçlarınıza uyum sağlar",
        quickTitle = "Günlük Spark yardımı",
        deepTitle = "Daha ayrıntılı analiz",
        proTitle = "Çoklu uygulama ve sensör akışları",
        soonBadge = "Yakında",
        proLockedNotice = "ifx Core gelecek bir sürümde eklenecek.",
        voiceRowTitle = "Asistan sesi",
        voicePickerTitle = "Ses seçin",
        femaleLabel = "Kadın",
        maleLabel = "Erkek",
        aoedeDesc = "Sıcak ve doğal",
        koreDesc = "Canlı ve net",
        puckDesc = "Samimi ve enerjik",
        charonDesc = "Sakin ve tok",
        fenrirDesc = "Güçlü ve kararlı"
    )
    AppLanguage.GERMAN -> IfxAiPickerStrings(
        autoTitle = "Automatisch",
        autoSubtitle = "Passt sich deinen Sparks an",
        quickTitle = "Alltagshilfe für Sparks",
        deepTitle = "Detaillierte Workflow-Analyse",
        proTitle = "Multi-App- & Sensor-Logik",
        soonBadge = "Bald",
        proLockedNotice = "ifx Core ist für ein späteres Update geplant.",
        voiceRowTitle = "Assistentenstimme",
        voicePickerTitle = "Stimme wählen",
        femaleLabel = "Weiblich",
        maleLabel = "Männlich",
        aoedeDesc = "Warm & natürlich",
        koreDesc = "Klar & lebendig",
        puckDesc = "Freundlich & aktiv",
        charonDesc = "Ruhig & tief",
        fenrirDesc = "Kraftvoll & direkt"
    )
    AppLanguage.SPANISH -> IfxAiPickerStrings(
        autoTitle = "Automático",
        autoSubtitle = "Se adapta a tus Sparks",
        quickTitle = "Ayuda diaria con Sparks",
        deepTitle = "Análisis detallado de flujos",
        proTitle = "Lógica multi-app y sensores",
        soonBadge = "Pronto",
        proLockedNotice = "ifx Core llegará en una futura versión.",
        voiceRowTitle = "Voz del asistente",
        voicePickerTitle = "Elegir voz",
        femaleLabel = "Femenina",
        maleLabel = "Masculina",
        aoedeDesc = "Cálida y natural",
        koreDesc = "Clara y expresiva",
        puckDesc = "Cercana y ágil",
        charonDesc = "Serena y grave",
        fenrirDesc = "Firme y directa"
    )
    AppLanguage.FRENCH -> IfxAiPickerStrings(
        autoTitle = "Automatique",
        autoSubtitle = "S'adapte à vos besoins Spark",
        quickTitle = "Aide Spark au quotidien",
        deepTitle = "Analyse détaillée des flux",
        proTitle = "Logique multi-app et capteurs",
        soonBadge = "Bientôt",
        proLockedNotice = "ifx Core est prévu pour une prochaine version.",
        voiceRowTitle = "Voix de l'assistant",
        voicePickerTitle = "Choisir une voix",
        femaleLabel = "Féminine",
        maleLabel = "Masculine",
        aoedeDesc = "Chaleureuse et naturelle",
        koreDesc = "Claire et vive",
        puckDesc = "Amicale et dynamique",
        charonDesc = "Calme et posée",
        fenrirDesc = "Assurée et expressive"
    )
    AppLanguage.ITALIAN -> IfxAiPickerStrings(
        autoTitle = "Automatico",
        autoSubtitle = "Si adatta ai tuoi Spark",
        quickTitle = "Aiuto Spark quotidiano",
        deepTitle = "Analisi dettagliata dei flussi",
        proTitle = "Logica multi-app e sensori",
        soonBadge = "Presto",
        proLockedNotice = "ifx Core è previsto per una versione futura.",
        voiceRowTitle = "Voce assistente",
        voicePickerTitle = "Scegli voce",
        femaleLabel = "Femminile",
        maleLabel = "Maschile",
        aoedeDesc = "Calda e naturale",
        koreDesc = "Chiara e brillante",
        puckDesc = "Amichevole e vivace",
        charonDesc = "Calma e profonda",
        fenrirDesc = "Decisa e sicura"
    )
    AppLanguage.PORTUGUESE -> IfxAiPickerStrings(
        autoTitle = "Automático",
        autoSubtitle = "Adapta-se aos seus Sparks",
        quickTitle = "Ajuda diária com Sparks",
        deepTitle = "Análise detalhada de fluxos",
        proTitle = "Lógica multi-app e sensores",
        soonBadge = "Em breve",
        proLockedNotice = "ifx Core está planejado para uma versão futura.",
        voiceRowTitle = "Voz do assistente",
        voicePickerTitle = "Escolher voz",
        femaleLabel = "Feminina",
        maleLabel = "Masculina",
        aoedeDesc = "Acolhedora e natural",
        koreDesc = "Clara e nítida",
        puckDesc = "Amigável e animada",
        charonDesc = "Calma e grave",
        fenrirDesc = "Firme e confiante"
    )
    AppLanguage.ARABIC -> IfxAiPickerStrings(
        autoTitle = "تلقائي",
        autoSubtitle = "يتكيف مع احتياجات Sparks لديك",
        quickTitle = "مساعدة يومية لـ Sparks",
        deepTitle = "تحليل مفصّل لسير العمل",
        proTitle = "منطق متعدد التطبيقات والمستشعرات",
        soonBadge = "قريباً",
        proLockedNotice = "ifx Core مخطط له في إصدار مستقبلي.",
        voiceRowTitle = "صوت المساعد",
        voicePickerTitle = "اختر الصوت",
        femaleLabel = "أنثى",
        maleLabel = "ذكر",
        aoedeDesc = "دافئ وطبيعي",
        koreDesc = "واضح ومشرق",
        puckDesc = "ودود وحيوي",
        charonDesc = "هادئ وعميق",
        fenrirDesc = "واثق وقوي"
    )
    AppLanguage.JAPANESE -> IfxAiPickerStrings(
        autoTitle = "自動",
        autoSubtitle = "Sparkのニーズに合わせて調整",
        quickTitle = "毎日のSparkサポート",
        deepTitle = "詳細なワークフロー分析",
        proTitle = "マルチアプリ・センサー連携",
        soonBadge = "近日公開",
        proLockedNotice = "ifx Coreは今後のアップデートで登場予定です。",
        voiceRowTitle = "アシスタント音声",
        voicePickerTitle = "音声を選択",
        femaleLabel = "女性",
        maleLabel = "男性",
        aoedeDesc = "温かく自然",
        koreDesc = "明るくクリア",
        puckDesc = "親しみやすく軽快",
        charonDesc = "落ち着いた低音",
        fenrirDesc = "力強くはっきり"
    )
    AppLanguage.RUSSIAN -> IfxAiPickerStrings(
        autoTitle = "Авто",
        autoSubtitle = "Подстраивается под ваши Spark",
        quickTitle = "Повседневная помощь со Spark",
        deepTitle = "Подробный анализ сценариев",
        proTitle = "Мульти-приложения и сенсоры",
        soonBadge = "Скоро",
        proLockedNotice = "ifx Core запланирован для будущего обновления.",
        voiceRowTitle = "Голос ассистента",
        voicePickerTitle = "Выберите голос",
        femaleLabel = "Женский",
        maleLabel = "Мужской",
        aoedeDesc = "Тёплый и естественный",
        koreDesc = "Яркий и чёткий",
        puckDesc = "Дружелюбный и живой",
        charonDesc = "Спокойный и глубокий",
        fenrirDesc = "Уверенный и выразительный"
    )
}

fun IfxAiMode.shortChipLabel(language: AppLanguage): String {
    val s = aiPickerStringsFor(language)
    return when (this) {
        IfxAiMode.AUTO -> s.autoTitle
        IfxAiMode.QUICK -> engineLabel
        IfxAiMode.DEEP -> engineLabel
        IfxAiMode.PRO -> engineLabel
    }
}

/**
 * Dynamic 10-language localization for dark action confirmation cards (`SwitchTheme`, `OpenPage`, `SwitchLanguage`),
 * so cards always match the active in-app language and re-translate automatically when language changes.
 */
fun localizedAssistantActionLabel(
    action: IfxAssistantAction,
    language: AppLanguage
): String = when (action) {
    is IfxAssistantAction.SwitchTheme -> when (action.mode) {
        AppThemeMode.DARK -> when (language) {
            AppLanguage.ENGLISH -> "Dark mode enabled"
            AppLanguage.TURKISH -> "Karanlık mod açık"
            AppLanguage.GERMAN -> "Dunkelmodus aktiv"
            AppLanguage.SPANISH -> "Modo oscuro activado"
            AppLanguage.FRENCH -> "Mode sombre activé"
            AppLanguage.ITALIAN -> "Modalità scura attiva"
            AppLanguage.PORTUGUESE -> "Modo escuro ativado"
            AppLanguage.ARABIC -> "الوضع الداكن مفعّل"
            AppLanguage.JAPANESE -> "ダークモード有効"
            AppLanguage.RUSSIAN -> "Тёмная тема включена"
        }
        AppThemeMode.LIGHT -> when (language) {
            AppLanguage.ENGLISH -> "Light mode enabled"
            AppLanguage.TURKISH -> "Aydınlık mod açık"
            AppLanguage.GERMAN -> "Heller Modus aktiv"
            AppLanguage.SPANISH -> "Modo claro activado"
            AppLanguage.FRENCH -> "Mode clair activé"
            AppLanguage.ITALIAN -> "Modalità chiara attiva"
            AppLanguage.PORTUGUESE -> "Modo claro ativado"
            AppLanguage.ARABIC -> "الوضع الفاتح مفعّل"
            AppLanguage.JAPANESE -> "ライトモード有効"
            AppLanguage.RUSSIAN -> "Светлая тема включена"
        }
        AppThemeMode.AUTO -> when (language) {
            AppLanguage.ENGLISH -> "Auto theme enabled"
            AppLanguage.TURKISH -> "Otomatik tema açık"
            AppLanguage.GERMAN -> "Auto-Design aktiv"
            AppLanguage.SPANISH -> "Tema automático activado"
            AppLanguage.FRENCH -> "Thème auto activé"
            AppLanguage.ITALIAN -> "Tema automatico attivo"
            AppLanguage.PORTUGUESE -> "Tema automático ativado"
            AppLanguage.ARABIC -> "السمة التلقائية مفعّلة"
            AppLanguage.JAPANESE -> "自動テーマ有効"
            AppLanguage.RUSSIAN -> "Авто-тема включена"
        }
    }
    is IfxAssistantAction.SwitchLanguage -> action.language.nativeName
    is IfxAssistantAction.OpenPage -> {
        val navStrings = stringsForLanguage(language)
        when (action.tab) {
            HomeNavTab.HOME -> navStrings.navHome
            HomeNavTab.BUILDER -> navStrings.navBuilder
            HomeNavTab.NOTEBOOK -> navStrings.navNotebook
            HomeNavTab.PROFILE -> navStrings.navProfile
        }
    }
    is IfxAssistantAction.ShowSparkCard -> action.spark.localizedTitle(language)
    IfxAssistantAction.None -> ""
}

private fun IfxAiVoicePreset.descriptionFor(s: IfxAiPickerStrings): String = when (this) {
    IfxAiVoicePreset.AOEDE -> s.aoedeDesc
    IfxAiVoicePreset.KORE -> s.koreDesc
    IfxAiVoicePreset.PUCK -> s.puckDesc
    IfxAiVoicePreset.CHARON -> s.charonDesc
    IfxAiVoicePreset.FENRIR -> s.fenrirDesc
}

/**
 * Compact pill button shown in the `ifx AI` header to open the Mode & Voice picker.
 */
@Composable
fun IfxAiModePillButton(
    selectedMode: IfxAiMode,
    appLanguage: AppLanguage,
    isDark: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isDark) Color(0xFF191F1B) else Color(0xFFEEF1E8)
    val borderCol = if (isDark) Color(0xFF2F3832) else Color(0xFFD5DBC8)
    val textCol = if (isDark) Color.White else IfxBlack

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.2.dp, borderCol),
        modifier = modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(IfxLime)
            )
            Text(
                text = selectedMode.shortChipLabel(appLanguage),
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = textCol,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "▾",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFF9CA8A0) else Color(0xFF4B5543)
            )
        }
    }
}

/**
 * Sleek bottom sheet for choosing `ifx AI` Mode (`Auto`, `ifx Pulse`, `ifx Flow`, locked `ifx Core`)
 * AND switching the neural Voice Persona (`Female` / `Male` voices) in all 10 languages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IfxAiModeAndVoiceSheet(
    selectedMode: IfxAiMode,
    selectedVoice: IfxAiVoicePreset,
    appLanguage: AppLanguage,
    isDark: Boolean,
    onSelectMode: (IfxAiMode) -> Unit,
    onSelectVoice: (IfxAiVoicePreset) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = remember(appLanguage) { aiPickerStringsFor(appLanguage) }
    var showVoiceSubpage by remember { mutableStateOf(false) }
    var lockedNotice by remember { mutableStateOf<String?>(null) }

    val sheetBg = if (isDark) Color(0xFF151917) else Color.White
    val primaryText = if (isDark) Color.White else IfxBlack
    val mutedText = if (isDark) Color(0xFF9EA8A1) else Color(0xFF4B5543)
    val dividerColor = if (isDark) Color(0xFF262D28) else Color(0xFFE5EAE0)
    val activeBoxFill = if (isDark) Color(0xFF1D231F) else Color(0xFFF5F8F0)
    val activeBoxBorder = if (isDark) Color.White else IfxBlack
    val lockedPillBg = if (isDark) Color(0xFF232925) else Color(0xFFEEF1E8)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        AnimatedContent(
            targetState = showVoiceSubpage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "aiModeVsVoicePage"
        ) { inVoicePicker ->
            if (!inVoicePicker) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Auto (highlighted outline when selected, matching screenshot)
                    AiModeOptionRow(
                        title = strings.autoTitle,
                        subtitle = strings.autoSubtitle,
                        isSelected = selectedMode == IfxAiMode.AUTO,
                        isLocked = false,
                        soonLabel = strings.soonBadge,
                        isDark = isDark,
                        primaryText = primaryText,
                        mutedText = mutedText,
                        activeBoxFill = activeBoxFill,
                        activeBoxBorder = activeBoxBorder,
                        lockedPillBg = lockedPillBg,
                        onClick = {
                            lockedNotice = null
                            onSelectMode(IfxAiMode.AUTO)
                            onDismiss()
                        }
                    )

                    // 2. Quick — Everyday Spark help (ifx Pulse)
                    AiModeOptionRow(
                        title = strings.quickTitle,
                        subtitle = IfxAiMode.QUICK.engineLabel,
                        isSelected = selectedMode == IfxAiMode.QUICK,
                        isLocked = false,
                        soonLabel = strings.soonBadge,
                        isDark = isDark,
                        primaryText = primaryText,
                        mutedText = mutedText,
                        activeBoxFill = activeBoxFill,
                        activeBoxBorder = activeBoxBorder,
                        lockedPillBg = lockedPillBg,
                        onClick = {
                            lockedNotice = null
                            onSelectMode(IfxAiMode.QUICK)
                            onDismiss()
                        }
                    )

                    // 3. Deep — Detailed workflow analysis (ifx Flow)
                    AiModeOptionRow(
                        title = strings.deepTitle,
                        subtitle = IfxAiMode.DEEP.engineLabel,
                        isSelected = selectedMode == IfxAiMode.DEEP,
                        isLocked = false,
                        soonLabel = strings.soonBadge,
                        isDark = isDark,
                        primaryText = primaryText,
                        mutedText = mutedText,
                        activeBoxFill = activeBoxFill,
                        activeBoxBorder = activeBoxBorder,
                        lockedPillBg = lockedPillBg,
                        onClick = {
                            lockedNotice = null
                            onSelectMode(IfxAiMode.DEEP)
                            onDismiss()
                        }
                    )

                    // 4. Locked Pro — Multi-app & sensor logic (ifx Core · Soon)
                    AiModeOptionRow(
                        title = strings.proTitle,
                        subtitle = IfxAiMode.PRO.engineLabel,
                        isSelected = false,
                        isLocked = true,
                        soonLabel = strings.soonBadge,
                        isDark = isDark,
                        primaryText = primaryText,
                        mutedText = mutedText,
                        activeBoxFill = activeBoxFill,
                        activeBoxBorder = activeBoxBorder,
                        lockedPillBg = lockedPillBg,
                        onClick = {
                            lockedNotice = strings.proLockedNotice
                        }
                    )

                    if (!lockedNotice.isNullOrBlank()) {
                        Text(
                            text = lockedNotice!!,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = mutedText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = dividerColor, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(2.dp))

                    // 5. Bottom row: Voice selection -> opens Female / Male voice picker sub-view
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showVoiceSubpage = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.voiceRowTitle,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = primaryText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val gender = if (selectedVoice.isFemale) strings.femaleLabel else strings.maleLabel
                            Text(
                                text = "${selectedVoice.geminiVoiceName} · $gender",
                                fontFamily = Inter,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = mutedText
                            )
                        }

                        Text(
                            text = "▸",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = mutedText
                        )
                    }
                }
            } else {
                // Subpage: Woman / Man neural voice persona picker
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(lockedPillBg)
                                .clickable { showVoiceSubpage = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "←",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                        }
                        Text(
                            text = strings.voicePickerTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            letterSpacing = (-0.4).sp,
                            color = primaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    IfxAiVoicePreset.entries.forEach { preset ->
                        val isChosen = preset == selectedVoice
                        val genderLabel = if (preset.isFemale) strings.femaleLabel else strings.maleLabel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isChosen) activeBoxFill else Color.Transparent)
                                .border(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) activeBoxBorder else dividerColor,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    onSelectVoice(preset)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Selection check indicator
                            Box(
                                modifier = Modifier.width(22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChosen) {
                                    Text(
                                        text = "✓",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = if (isDark) IfxLime else IfxBlack
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.geminiVoiceName,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = primaryText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.descriptionFor(strings),
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    color = mutedText
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isChosen) IfxLime else lockedPillBg
                            ) {
                                Text(
                                    text = genderLabel,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = if (isChosen) IfxBlack else mutedText,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiModeOptionRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isLocked: Boolean,
    soonLabel: String,
    isDark: Boolean,
    primaryText: Color,
    mutedText: Color,
    activeBoxFill: Color,
    activeBoxBorder: Color,
    lockedPillBg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) activeBoxFill else Color.Transparent)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) activeBoxBorder else Color.Transparent,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.width(22.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLocked -> PickerLockGlyph(tint = mutedText, modifier = Modifier.size(16.dp))
                isSelected -> Text(
                    text = "✓",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = if (isDark) IfxLime else IfxBlack
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (isLocked) mutedText else primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = Inter,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = mutedText
            )
        }

        if (isLocked) {
            Surface(
                shape = CircleShape,
                color = lockedPillBg
            ) {
                Text(
                    text = soonLabel,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = mutedText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PickerLockGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.46f),
            size = Size(w * 0.64f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = stroke
        )
        val shackle = Path().apply {
            moveTo(w * 0.30f, h * 0.46f)
            lineTo(w * 0.30f, h * 0.30f)
            cubicTo(w * 0.30f, h * 0.12f, w * 0.70f, h * 0.12f, w * 0.70f, h * 0.30f)
            lineTo(w * 0.70f, h * 0.46f)
        }
        drawPath(shackle, tint, style = stroke)
    }
}
