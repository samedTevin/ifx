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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val PickerRowBgLight = Color(0xFFF3F5EE)
private val PickerRowSelectedBgLight = Color(0xFFEEFFC2)
private val PickerMutedLight = Color(0xFF4B5543)
private val PickerRadioUnselectedLight = Color(0xFFB5BEAC)

data class IfxAiPickerStrings(
    val chooseModelTitle: String,
    val chooseModelSubtitle: String,
    val autoTitle: String,
    val autoSubtitle: String,
    val quickSubtitle: String,
    val deepSubtitle: String,
    val proSubtitle: String,
    val soonBadge: String,
    val voiceRowTitle: String,
    val voiceSheetTitle: String,
    val voiceSheetSubtitle: String,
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
        chooseModelTitle = "Choose model",
        chooseModelSubtitle = "Pick how ifx AI thinks.",
        autoTitle = "Auto",
        autoSubtitle = "Adapts to your Sparks",
        quickSubtitle = "Quick everyday help",
        deepSubtitle = "Detailed workflow analysis",
        proSubtitle = "Multi-app and sensor logic",
        soonBadge = "Soon",
        voiceRowTitle = "Assistant voice",
        voiceSheetTitle = "Voice",
        voiceSheetSubtitle = "Tap play to preview.",
        femaleLabel = "Female",
        maleLabel = "Male",
        aoedeDesc = "Warm and natural",
        koreDesc = "Clear and lively",
        puckDesc = "Friendly and active",
        charonDesc = "Calm and deep",
        fenrirDesc = "Strong and direct"
    )
    AppLanguage.TURKISH -> IfxAiPickerStrings(
        chooseModelTitle = "Model seç",
        chooseModelSubtitle = "ifx AI'nin nasıl düşüneceğini seç.",
        autoTitle = "Otomatik",
        autoSubtitle = "Spark'larına uyum sağlar",
        quickSubtitle = "Hızlı günlük yardım",
        deepSubtitle = "Detaylı akış analizi",
        proSubtitle = "Çoklu uygulama ve sensör mantığı",
        soonBadge = "Yakında",
        voiceRowTitle = "Asistan sesi",
        voiceSheetTitle = "Ses",
        voiceSheetSubtitle = "Önizlemek için oynata dokun.",
        femaleLabel = "Kadın",
        maleLabel = "Erkek",
        aoedeDesc = "Sıcak ve doğal",
        koreDesc = "Net ve canlı",
        puckDesc = "Samimi ve enerjik",
        charonDesc = "Sakin ve tok",
        fenrirDesc = "Güçlü ve doğrudan"
    )
    AppLanguage.GERMAN -> IfxAiPickerStrings(
        chooseModelTitle = "Modell wählen",
        chooseModelSubtitle = "Wähle, wie ifx AI denkt.",
        autoTitle = "Auto",
        autoSubtitle = "Passt sich deinen Sparks an",
        quickSubtitle = "Schnelle Alltagshilfe",
        deepSubtitle = "Detaillierte Workflow-Analyse",
        proSubtitle = "Multi-App- und Sensor-Logik",
        soonBadge = "Bald",
        voiceRowTitle = "Assistentenstimme",
        voiceSheetTitle = "Stimme",
        voiceSheetSubtitle = "Zum Anhören auf Play tippen.",
        femaleLabel = "Weiblich",
        maleLabel = "Männlich",
        aoedeDesc = "Warm und natürlich",
        koreDesc = "Klar und lebendig",
        puckDesc = "Freundlich und aktiv",
        charonDesc = "Ruhig und tief",
        fenrirDesc = "Kraftvoll und direkt"
    )
    AppLanguage.SPANISH -> IfxAiPickerStrings(
        chooseModelTitle = "Elegir modelo",
        chooseModelSubtitle = "Elige cómo piensa ifx AI.",
        autoTitle = "Auto",
        autoSubtitle = "Se adapta a tus Sparks",
        quickSubtitle = "Ayuda rápida diaria",
        deepSubtitle = "Análisis detallado de flujos",
        proSubtitle = "Lógica multi-app y sensores",
        soonBadge = "Pronto",
        voiceRowTitle = "Voz del asistente",
        voiceSheetTitle = "Voz",
        voiceSheetSubtitle = "Toca reproducir para escuchar.",
        femaleLabel = "Femenina",
        maleLabel = "Masculina",
        aoedeDesc = "Cálida y natural",
        koreDesc = "Clara y expresiva",
        puckDesc = "Cercana y activa",
        charonDesc = "Serena y grave",
        fenrirDesc = "Firme y directa"
    )
    AppLanguage.FRENCH -> IfxAiPickerStrings(
        chooseModelTitle = "Choisir le modèle",
        chooseModelSubtitle = "Choisissez comment ifx AI réfléchit.",
        autoTitle = "Auto",
        autoSubtitle = "S'adapte à vos Sparks",
        quickSubtitle = "Aide rapide au quotidien",
        deepSubtitle = "Analyse détaillée des flux",
        proSubtitle = "Logique multi-app et capteurs",
        soonBadge = "Bientôt",
        voiceRowTitle = "Voix de l'assistant",
        voiceSheetTitle = "Voix",
        voiceSheetSubtitle = "Touchez lecture pour écouter.",
        femaleLabel = "Féminine",
        maleLabel = "Masculine",
        aoedeDesc = "Chaleureuse et naturelle",
        koreDesc = "Claire et vive",
        puckDesc = "Amicale et dynamique",
        charonDesc = "Calme et posée",
        fenrirDesc = "Forte et directe"
    )
    AppLanguage.ITALIAN -> IfxAiPickerStrings(
        chooseModelTitle = "Scegli modello",
        chooseModelSubtitle = "Scegli come ragiona ifx AI.",
        autoTitle = "Auto",
        autoSubtitle = "Si adatta ai tuoi Spark",
        quickSubtitle = "Aiuto rapido quotidiano",
        deepSubtitle = "Analisi dettagliata dei flussi",
        proSubtitle = "Logica multi-app e sensori",
        soonBadge = "Presto",
        voiceRowTitle = "Voce assistente",
        voiceSheetTitle = "Voce",
        voiceSheetSubtitle = "Tocca play per l'anteprima.",
        femaleLabel = "Femminile",
        maleLabel = "Maschile",
        aoedeDesc = "Calda e naturale",
        koreDesc = "Chiara e vivace",
        puckDesc = "Amichevole e attiva",
        charonDesc = "Calma e profonda",
        fenrirDesc = "Decisa e diretta"
    )
    AppLanguage.PORTUGUESE -> IfxAiPickerStrings(
        chooseModelTitle = "Escolher modelo",
        chooseModelSubtitle = "Escolha como o ifx AI pensa.",
        autoTitle = "Auto",
        autoSubtitle = "Adapta-se aos seus Sparks",
        quickSubtitle = "Ajuda rápida no dia a dia",
        deepSubtitle = "Análise detalhada de fluxos",
        proSubtitle = "Lógica multi-app e sensores",
        soonBadge = "Em breve",
        voiceRowTitle = "Voz do assistente",
        voiceSheetTitle = "Voz",
        voiceSheetSubtitle = "Toque em play para ouvir.",
        femaleLabel = "Feminina",
        maleLabel = "Masculina",
        aoedeDesc = "Acolhedora e natural",
        koreDesc = "Clara e viva",
        puckDesc = "Amigável e ativa",
        charonDesc = "Calma e grave",
        fenrirDesc = "Forte e direta"
    )
    AppLanguage.ARABIC -> IfxAiPickerStrings(
        chooseModelTitle = "اختر النموذج",
        chooseModelSubtitle = "اختر طريقة تفكير ifx AI.",
        autoTitle = "تلقائي",
        autoSubtitle = "يتكيف مع Sparks لديك",
        quickSubtitle = "مساعدة يومية سريعة",
        deepSubtitle = "تحليل مفصّل لسير العمل",
        proSubtitle = "منطق متعدد التطبيقات والمستشعرات",
        soonBadge = "قريباً",
        voiceRowTitle = "صوت المساعد",
        voiceSheetTitle = "الصوت",
        voiceSheetSubtitle = "اضغط تشغيل للمعاينة.",
        femaleLabel = "أنثى",
        maleLabel = "ذكر",
        aoedeDesc = "دافئ وطبيعي",
        koreDesc = "واضح وحيوي",
        puckDesc = "ودود ونشيط",
        charonDesc = "هادئ وعميق",
        fenrirDesc = "قوي ومباشر"
    )
    AppLanguage.JAPANESE -> IfxAiPickerStrings(
        chooseModelTitle = "モデルを選択",
        chooseModelSubtitle = "ifx AIの思考スタイルを選択。",
        autoTitle = "自動",
        autoSubtitle = "Sparkに合わせて最適化",
        quickSubtitle = "毎日の素早いサポート",
        deepSubtitle = "詳細なワークフロー分析",
        proSubtitle = "マルチアプリ・センサー連携",
        soonBadge = "近日公開",
        voiceRowTitle = "アシスタント音声",
        voiceSheetTitle = "音声",
        voiceSheetSubtitle = "再生をタップして試聴。",
        femaleLabel = "女性",
        maleLabel = "男性",
        aoedeDesc = "温かく自然",
        koreDesc = "クリアで軽快",
        puckDesc = "親しみやすく活発",
        charonDesc = "落ち着いた低音",
        fenrirDesc = "力強く明快"
    )
    AppLanguage.RUSSIAN -> IfxAiPickerStrings(
        chooseModelTitle = "Выберите модель",
        chooseModelSubtitle = "Выберите, как думает ifx AI.",
        autoTitle = "Авто",
        autoSubtitle = "Подстраивается под ваши Spark",
        quickSubtitle = "Быстрая помощь на каждый день",
        deepSubtitle = "Подробный анализ сценариев",
        proSubtitle = "Мульти-приложения и сенсоры",
        soonBadge = "Скоро",
        voiceRowTitle = "Голос ассистента",
        voiceSheetTitle = "Голос",
        voiceSheetSubtitle = "Нажмите play для прослушивания.",
        femaleLabel = "Женский",
        maleLabel = "Мужской",
        aoedeDesc = "Тёплый и естественный",
        koreDesc = "Чёткий и живой",
        puckDesc = "Дружелюбный и активный",
        charonDesc = "Спокойный и глубокий",
        fenrirDesc = "Сильный и прямой"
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
    is IfxAssistantAction.OpenSpark -> action.spark.localizedTitle(language)
    is IfxAssistantAction.DeleteSpark -> action.spark.localizedTitle(language)
    is IfxAssistantAction.RunSpark -> action.spark.localizedTitle(language)
    IfxAssistantAction.ClearConversation -> when (language) {
        AppLanguage.ENGLISH -> "Conversation cleared"
        AppLanguage.TURKISH -> "Konuşma temizlendi"
        AppLanguage.GERMAN -> "Unterhaltung gelöscht"
        AppLanguage.SPANISH -> "Conversación borrada"
        AppLanguage.FRENCH -> "Conversation effacée"
        AppLanguage.ITALIAN -> "Conversazione eliminata"
        AppLanguage.PORTUGUESE -> "Conversa limpa"
        AppLanguage.ARABIC -> "تم مسح المحادثة"
        AppLanguage.JAPANESE -> "会話を削除しました"
        AppLanguage.RUSSIAN -> "Чат очищен"
    }
    IfxAssistantAction.StartNewChat -> when (language) {
        AppLanguage.ENGLISH -> "New chat started"
        AppLanguage.TURKISH -> "Yeni sohbet başlatıldı"
        AppLanguage.GERMAN -> "Neuer Chat gestartet"
        AppLanguage.SPANISH -> "Nuevo chat iniciado"
        AppLanguage.FRENCH -> "Nouveau chat démarré"
        AppLanguage.ITALIAN -> "Nuova chat avviata"
        AppLanguage.PORTUGUESE -> "Novo chat iniciado"
        AppLanguage.ARABIC -> "بدأت محادثة جديدة"
        AppLanguage.JAPANESE -> "新しいチャットを開始"
        AppLanguage.RUSSIAN -> "Новый чат начат"
    }
    IfxAssistantAction.CloseAssistant -> when (language) {
        AppLanguage.ENGLISH -> "Closing ifx AI"
        AppLanguage.TURKISH -> "ifx AI kapatılıyor"
        AppLanguage.GERMAN -> "ifx AI wird geschlossen"
        AppLanguage.SPANISH -> "Cerrando ifx AI"
        AppLanguage.FRENCH -> "Fermeture d'ifx AI"
        AppLanguage.ITALIAN -> "Chiusura di ifx AI"
        AppLanguage.PORTUGUESE -> "Fechando ifx AI"
        AppLanguage.ARABIC -> "جاري إغلاق ifx AI"
        AppLanguage.JAPANESE -> "ifx AIを終了中"
        AppLanguage.RUSSIAN -> "Закрытие ifx AI"
    }
    IfxAssistantAction.CloseApp -> when (language) {
        AppLanguage.ENGLISH -> "Closing ifx"
        AppLanguage.TURKISH -> "ifx kapatılıyor"
        AppLanguage.GERMAN -> "ifx wird geschlossen"
        AppLanguage.SPANISH -> "Cerrando ifx"
        AppLanguage.FRENCH -> "Fermeture d'ifx"
        AppLanguage.ITALIAN -> "Chiusura di ifx"
        AppLanguage.PORTUGUESE -> "Fechando ifx"
        AppLanguage.ARABIC -> "جاري إغلاق ifx"
        AppLanguage.JAPANESE -> "ifxを終了中"
        AppLanguage.RUSSIAN -> "Закрытие ifx"
    }
    IfxAssistantAction.StopVoiceSession -> when (language) {
        AppLanguage.ENGLISH -> "Voice session ended"
        AppLanguage.TURKISH -> "Sesli konuşma kapatıldı"
        AppLanguage.GERMAN -> "Sprachsitzung beendet"
        AppLanguage.SPANISH -> "Sesión de voz cerrada"
        AppLanguage.FRENCH -> "Session vocale fermée"
        AppLanguage.ITALIAN -> "Sessione vocale chiusa"
        AppLanguage.PORTUGUESE -> "Sessão de voz encerrada"
        AppLanguage.ARABIC -> "تم إنهاء الجلسة الصوتية"
        AppLanguage.JAPANESE -> "音声セッションを終了"
        AppLanguage.RUSSIAN -> "Голосовой сеанс завершён"
    }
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
 * Model selector button placed on the bottom row of the chat composer box:
 * - 40dp visual pill (44dp accessible touch target), fill #F3F5EE, no border.
 * - 28dp ink circle with lime spark icon + 14sp bold model name + small chevron-down.
 */
@Composable
fun IfxComposerModelButton(
    selectedMode: IfxAiMode,
    appLanguage: AppLanguage,
    isDark: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = selectedMode.shortChipLabel(appLanguage)
    val pillFill = if (isDark) Color(0xFF222824) else PickerRowBgLight
    val textCol = if (isDark) Color.White else IfxBlack
    val iconCircleBg = if (isDark) IfxBlack else IfxBlack

    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .semantics { contentDescription = "Model: $label. Change model" }
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(40.dp)
                .clip(CircleShape)
                .background(pillFill)
                .padding(start = 6.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconCircleBg),
                contentAlignment = Alignment.Center
            ) {
                ModelModeIconGlyph(
                    mode = selectedMode,
                    tint = IfxLime,
                    modifier = Modifier.size(15.dp)
                )
            }

            Text(
                text = label,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = textCol,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            SmallChevronGlyph(
                direction = ChevronDirection.DOWN,
                tint = textCol,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

/**
 * Clean, high-contrast bottom sheet for Choose Model & Choose Voice (36dp top radius, no black top border).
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
    val coroutineScope = rememberCoroutineScope()
    var showVoiceSubpage by remember { mutableStateOf(false) }
    var previewingVoice by remember { mutableStateOf<IfxAiVoicePreset?>(null) }
    var previewJob by remember { mutableStateOf<Job?>(null) }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
        previewingVoice = null
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    val sheetBg = if (isDark) Color(0xFF151917) else Color.White
    val primaryText = if (isDark) Color.White else IfxBlack
    val mutedText = if (isDark) Color(0xFFB5BEB8) else PickerMutedLight
    val rowBg = if (isDark) Color(0xFF1E2420) else PickerRowBgLight
    val selectedRowBg = if (isDark) Color(0xFF233018) else PickerRowSelectedBgLight
    val selectedBorderCol = if (isDark) IfxLime else IfxBlack
    val iconCircleUnselectedBg = if (isDark) Color(0xFF29312B) else Color.White
    val radioUnselectedBorder = if (isDark) Color(0xFF566059) else PickerRadioUnselectedLight
    val headerCircleBg = if (isDark) Color(0xFF222824) else PickerRowBgLight

    ModalBottomSheet(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF39423B) else Color(0xFFD5DBC8))
            )
        }
    ) {
        AnimatedContent(
            targetState = showVoiceSubpage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "ifxModelVsVoiceSheet"
        ) { inVoicePicker ->
            if (!inVoicePicker) {
                // SCREEN 2: CHOOSE MODEL
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp, bottom = 24.dp)
                ) {
                    // Header: Title + Subtitle + 44dp Close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.chooseModelTitle,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp,
                                lineHeight = 30.sp,
                                letterSpacing = (-0.6).sp,
                                color = primaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.chooseModelSubtitle,
                                fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = mutedText
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .semantics { contentDescription = "Close" }
                                .clip(CircleShape)
                                .background(headerCircleBg)
                                .clickable(role = Role.Button) {
                                    stopPreview()
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            CloseCrossGlyph(tint = primaryText, modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 4 Model Rows + Assistant voice row (8dp apart, >=68dp high, 22dp radius)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModelChoiceRow(
                            mode = IfxAiMode.AUTO,
                            title = strings.autoTitle,
                            subtitle = strings.autoSubtitle,
                            isSelected = selectedMode == IfxAiMode.AUTO,
                            isLocked = false,
                            soonBadge = strings.soonBadge,
                            primaryText = primaryText,
                            mutedText = mutedText,
                            rowBg = rowBg,
                            selectedRowBg = selectedRowBg,
                            selectedBorderCol = selectedBorderCol,
                            iconCircleUnselectedBg = iconCircleUnselectedBg,
                            radioUnselectedBorder = radioUnselectedBorder,
                            onClick = {
                                onSelectMode(IfxAiMode.AUTO)
                                onDismiss()
                            }
                        )

                        ModelChoiceRow(
                            mode = IfxAiMode.QUICK,
                            title = IfxAiMode.QUICK.engineLabel,
                            subtitle = strings.quickSubtitle,
                            isSelected = selectedMode == IfxAiMode.QUICK,
                            isLocked = false,
                            soonBadge = strings.soonBadge,
                            primaryText = primaryText,
                            mutedText = mutedText,
                            rowBg = rowBg,
                            selectedRowBg = selectedRowBg,
                            selectedBorderCol = selectedBorderCol,
                            iconCircleUnselectedBg = iconCircleUnselectedBg,
                            radioUnselectedBorder = radioUnselectedBorder,
                            onClick = {
                                onSelectMode(IfxAiMode.QUICK)
                                onDismiss()
                            }
                        )

                        ModelChoiceRow(
                            mode = IfxAiMode.DEEP,
                            title = IfxAiMode.DEEP.engineLabel,
                            subtitle = strings.deepSubtitle,
                            isSelected = selectedMode == IfxAiMode.DEEP,
                            isLocked = false,
                            soonBadge = strings.soonBadge,
                            primaryText = primaryText,
                            mutedText = mutedText,
                            rowBg = rowBg,
                            selectedRowBg = selectedRowBg,
                            selectedBorderCol = selectedBorderCol,
                            iconCircleUnselectedBg = iconCircleUnselectedBg,
                            radioUnselectedBorder = radioUnselectedBorder,
                            onClick = {
                                onSelectMode(IfxAiMode.DEEP)
                                onDismiss()
                            }
                        )

                        ModelChoiceRow(
                            mode = IfxAiMode.PRO,
                            title = IfxAiMode.PRO.engineLabel,
                            subtitle = strings.proSubtitle,
                            isSelected = false,
                            isLocked = true,
                            soonBadge = strings.soonBadge,
                            primaryText = primaryText,
                            mutedText = mutedText,
                            rowBg = rowBg,
                            selectedRowBg = selectedRowBg,
                            selectedBorderCol = selectedBorderCol,
                            iconCircleUnselectedBg = iconCircleUnselectedBg,
                            radioUnselectedBorder = radioUnselectedBorder,
                            onClick = {}
                        )

                        // Assistant voice navigation row
                        val genderLabel = if (selectedVoice.isFemale) strings.femaleLabel else strings.maleLabel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(rowBg)
                                .clickable { showVoiceSubpage = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(iconCircleUnselectedBg),
                                contentAlignment = Alignment.Center
                            ) {
                                IfxMicVectorGlyph(tint = primaryText, modifier = Modifier.size(20.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.voiceRowTitle,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = primaryText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${selectedVoice.geminiVoiceName} · $genderLabel",
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = mutedText
                                )
                            }

                            Box(
                                modifier = Modifier.size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SmallChevronGlyph(
                                    direction = ChevronDirection.RIGHT,
                                    tint = primaryText,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // SCREEN 3: CHOOSE VOICE
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp, bottom = 24.dp)
                ) {
                    // Header: 44dp Back + Title "Voice" + 44dp Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .semantics { contentDescription = "Back" }
                                .clip(CircleShape)
                                .background(headerCircleBg)
                                .clickable(role = Role.Button) {
                                    stopPreview()
                                    showVoiceSubpage = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BackArrowSimpleGlyph(tint = primaryText, modifier = Modifier.size(18.dp))
                        }

                        Text(
                            text = strings.voiceSheetTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            letterSpacing = (-0.6).sp,
                            color = primaryText,
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .semantics { contentDescription = "Close" }
                                .clip(CircleShape)
                                .background(headerCircleBg)
                                .clickable(role = Role.Button) {
                                    stopPreview()
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            CloseCrossGlyph(tint = primaryText, modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = strings.voiceSheetSubtitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = mutedText,
                        modifier = Modifier.padding(start = 56.dp, top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IfxAiVoicePreset.entries.forEach { preset ->
                            val isSelected = preset == selectedVoice
                            val isPlayingThis = previewingVoice == preset
                            val genderLabel = if (preset.isFemale) strings.femaleLabel else strings.maleLabel
                            val descLine = "${preset.descriptionFor(strings)} · $genderLabel"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 68.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (isSelected) selectedRowBg else rowBg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.dp, selectedBorderCol, RoundedCornerShape(22.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        onSelectVoice(preset)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // 44dp circular Play / Stop preview button
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .semantics {
                                            contentDescription = if (isPlayingThis) {
                                                "Stop ${preset.geminiVoiceName} preview"
                                            } else {
                                                "Preview ${preset.geminiVoiceName}"
                                            }
                                        }
                                        .clip(CircleShape)
                                        .background(if (isSelected) IfxBlack else iconCircleUnselectedBg)
                                        .clickable(role = Role.Button) {
                                            if (isPlayingThis) {
                                                stopPreview()
                                            } else {
                                                stopPreview()
                                                previewingVoice = preset
                                                previewJob = coroutineScope.launch {
                                                    try {
                                                        playIfxVoicePreview(preset, appLanguage)
                                                    } finally {
                                                        if (previewingVoice == preset) {
                                                            previewingVoice = null
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isPlayingThis) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (isSelected) IfxLime else primaryText)
                                        )
                                    } else {
                                        PlayTriangleGlyph(
                                            tint = if (isSelected) IfxLime else primaryText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.geminiVoiceName,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = primaryText
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = descLine,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = mutedText
                                    )
                                }

                                SelectionRadioMark(
                                    isSelected = isSelected,
                                    unselectedBorder = radioUnselectedBorder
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
private fun ModelChoiceRow(
    mode: IfxAiMode,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isLocked: Boolean,
    soonBadge: String,
    primaryText: Color,
    mutedText: Color,
    rowBg: Color,
    selectedRowBg: Color,
    selectedBorderCol: Color,
    iconCircleUnselectedBg: Color,
    radioUnselectedBorder: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(if (isSelected) selectedRowBg else rowBg)
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, selectedBorderCol, shape)
                } else {
                    Modifier
                }
            )
            .clickable(enabled = !isLocked, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (isSelected) IfxBlack else iconCircleUnselectedBg),
            contentAlignment = Alignment.Center
        ) {
            ModelModeIconGlyph(
                mode = mode,
                tint = when {
                    isSelected -> IfxLime
                    isLocked -> mutedText
                    else -> primaryText
                },
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = if (isLocked) mutedText else primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = mutedText
            )
        }

        if (isLocked) {
            Surface(
                shape = CircleShape,
                color = iconCircleUnselectedBg
            ) {
                Text(
                    text = soonBadge,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = mutedText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            SelectionRadioMark(
                isSelected = isSelected,
                unselectedBorder = radioUnselectedBorder
            )
        }
    }
}

@Composable
private fun SelectionRadioMark(
    isSelected: Boolean,
    unselectedBorder: Color
) {
    if (isSelected) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(IfxBlack),
            contentAlignment = Alignment.Center
        ) {
            CheckmarkGlyph(tint = IfxLime, modifier = Modifier.size(14.dp))
        }
    } else {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .border(1.5.dp, unselectedBorder, CircleShape)
        )
    }
}

private enum class ChevronDirection { DOWN, RIGHT }

@Composable
private fun SmallChevronGlyph(
    direction: ChevronDirection,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path()
        when (direction) {
            ChevronDirection.DOWN -> {
                path.moveTo(w * 0.20f, h * 0.34f)
                path.lineTo(w * 0.50f, h * 0.68f)
                path.lineTo(w * 0.80f, h * 0.34f)
            }
            ChevronDirection.RIGHT -> {
                path.moveTo(w * 0.34f, h * 0.20f)
                path.lineTo(w * 0.68f, h * 0.50f)
                path.lineTo(w * 0.34f, h * 0.80f)
            }
        }
        drawPath(path, tint, style = stroke)
    }
}

@Composable
private fun CloseCrossGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 2.dp.toPx()
        drawLine(tint, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.80f, h * 0.20f), Offset(w * 0.20f, h * 0.80f), sw, StrokeCap.Round)
    }
}

@Composable
private fun BackArrowSimpleGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(w * 0.82f, h * 0.50f), Offset(w * 0.22f, h * 0.50f), stroke.width, StrokeCap.Round)
        val head = Path().apply {
            moveTo(w * 0.48f, h * 0.22f)
            lineTo(w * 0.20f, h * 0.50f)
            lineTo(w * 0.48f, h * 0.78f)
        }
        drawPath(head, tint, style = stroke)
    }
}

@Composable
private fun CheckmarkGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun PlayTriangleGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.86f)
            close()
        }
        drawPath(path = path, color = tint, style = Fill)
    }
}

@Composable
private fun ModelModeIconGlyph(
    mode: IfxAiMode,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (mode) {
            IfxAiMode.AUTO -> {
                // 4-point spark star
                val star = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    quadraticTo(w * 0.54f, h * 0.46f, w * 0.92f, h * 0.50f)
                    quadraticTo(w * 0.54f, h * 0.54f, w * 0.50f, h * 0.92f)
                    quadraticTo(w * 0.46f, h * 0.54f, w * 0.08f, h * 0.50f)
                    quadraticTo(w * 0.46f, h * 0.46f, w * 0.50f, h * 0.08f)
                    close()
                }
                drawPath(star, tint, style = stroke)
            }
            IfxAiMode.QUICK -> {
                // Lightning bolt
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.10f)
                    lineTo(w * 0.22f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.42f, h * 0.90f)
                    lineTo(w * 0.78f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.44f)
                    close()
                }
                drawPath(bolt, tint, style = stroke)
            }
            IfxAiMode.DEEP -> {
                // Branching flow nodes
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.26f, h * 0.26f), style = stroke)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.74f, h * 0.74f), style = stroke)
                val wire = Path().apply {
                    moveTo(w * 0.37f, h * 0.26f)
                    cubicTo(w * 0.68f, h * 0.26f, w * 0.68f, h * 0.50f, w * 0.74f, h * 0.63f)
                }
                drawPath(wire, tint, style = stroke)
            }
            IfxAiMode.PRO -> {
                // Crisp padlock
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.46f),
                    size = Size(w * 0.64f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                val shackle = Path().apply {
                    moveTo(w * 0.31f, h * 0.46f)
                    lineTo(w * 0.31f, h * 0.30f)
                    cubicTo(w * 0.31f, h * 0.12f, w * 0.69f, h * 0.12f, w * 0.69f, h * 0.30f)
                    lineTo(w * 0.69f, h * 0.46f)
                }
                drawPath(shackle, tint, style = stroke)
            }
        }
    }
}
