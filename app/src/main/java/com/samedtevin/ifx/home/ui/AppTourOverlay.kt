package com.samedtevin.ifx.home.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter

/**
 * Guided App Tour stop definition linking each explanation directly to a live tab/feature.
 */
data class AppTourStep(
    val index: Int,
    val targetTab: HomeNavTab,
    val category: String,
    val title: String,
    val description: String,
    val showSampleSparksOnHome: Boolean = false
)

object AppTourCatalog {
    val steps: List<AppTourStep> = listOf(
        AppTourStep(
            index = 0,
            targetTab = HomeNavTab.HOME,
            category = "HOME",
            title = "Your Sparks at a glance",
            description = "Switch any Spark on or off with one tap, browse curated categories, or tap + New Spark to draft a routine with Gemini.",
            showSampleSparksOnHome = true
        ),
        AppTourStep(
            index = 1,
            targetTab = HomeNavTab.BUILDER,
            category = "BUILDER",
            title = "Edit visually & dry-run",
            description = "Fine-tune Triggers, Conditions, and Actions on the interactive canvas and dry-run with sample inputs before going live."
        ),
        AppTourStep(
            index = 2,
            targetTab = HomeNavTab.NOTEBOOK,
            category = "NOTEBOOK",
            title = "Auto-saved smart notes",
            description = "Every deadline summary, morning brief, and weekly digest saved by your Sparks lands here automatically."
        ),
        AppTourStep(
            index = 3,
            targetTab = HomeNavTab.PROFILE,
            category = "PROFILE & HISTORY",
            title = "Run history & profile",
            description = "Inspect every Spark execution in your integrated Run History, customize your avatar, or replay this tour anytime from Profile."
        )
    )
}

/**
 * First-time newcomer invitation dialog: "Welcome, [Name]! Would you like a quick tour?"
 * Uses IFX's own `ic_ifx_squircle` brand mark, Electric Lime name highlight, and asymmetric stop pills.
 */
private data class AppTourUiStrings(
    val welcomePrefix: String,
    val friendFallback: String,
    val quickTourQuestion: String,
    val stopsSummary: String,
    val startTourBtn: String,
    val maybeLaterBtn: String,
    val replayHint: String,
    val skipTour: String,
    val backBtn: String,
    val nextBtn: String,
    val finishTourBtn: String,
    val stepTitles: List<String>,
    val stepDescriptions: List<String>,
    val stepCategories: List<String>
)

private fun appTourStringsFor(language: AppLanguage): AppTourUiStrings = when (language) {
    AppLanguage.TURKISH -> AppTourUiStrings(
        welcomePrefix = "Hoş geldin,",
        friendFallback = "Dostum",
        quickTourQuestion = "Hızlı bir tura ne dersin?",
        stopsSummary = "4 DURAK · YAKLAŞIK 30 SANİYE",
        startTourBtn = "Turu başlat",
        maybeLaterBtn = "Belki sonra",
        replayHint = "İstediğin zaman Profilden tekrar izleyebilirsin.",
        skipTour = "Turu geç",
        backBtn = "Geri",
        nextBtn = "İleri",
        finishTourBtn = "Turu bitir",
        stepCategories = listOf("ANA SAYFA", "OLUŞTURUCU", "NOT DEFTERİ", "PROFİL VE GEÇMİŞ"),
        stepTitles = listOf(
            "Spark'ların bir bakışta",
            "Görsel düzenle ve test et",
            "Otomatik akıllı notlar",
            "Çalışma geçmişi ve profil"
        ),
        stepDescriptions = listOf(
            "Herhangi bir Spark'ı tek dokunuşla açıp kapat, kategorilere göz at veya ifx AI ile yeni bir rutin tasarla.",
            "Tetikleyici, Koşul ve Eylemleri görsel tuvalde düzenle ve canlıya almadan önce Dry-Run ile güvenle test et.",
            "Spark'larının kaydettiği tüm son tarih özetleri, sabah brifingleri ve haftalık özetler burada çevrimdışı toplanır.",
            "Tüm Spark çalışmalarını Çalışma Geçmişinde incele, avatarını özelleştir veya bu turu dilediğinde tekrar aç."
        )
    )
    AppLanguage.GERMAN -> AppTourUiStrings(
        welcomePrefix = "Willkommen,",
        friendFallback = "Freund",
        quickTourQuestion = "Möchtest du eine kurze Tour?",
        stopsSummary = "4 STATIONEN · CA. 30 SEKUNDEN",
        startTourBtn = "Tour starten",
        maybeLaterBtn = "Später",
        replayHint = "Jederzeit im Profil wiederholbar.",
        skipTour = "Überspringen",
        backBtn = "Zurück",
        nextBtn = "Weiter",
        finishTourBtn = "Tour beenden",
        stepCategories = listOf("START", "BUILDER", "NOTIZBUCH", "PROFIL & VERLAUF"),
        stepTitles = listOf(
            "Deine Sparks auf einen Blick",
            "Visuell bearbeiten & testen",
            "Automatische Notizen",
            "Verlauf & Profil"
        ),
        stepDescriptions = listOf(
            "Schalte jeden Spark mit einem Tipp ein oder aus, durchstöbere Kategorien oder erstelle neue Routinen mit ifx AI.",
            "Passe Auslöser, Bedingungen und Aktionen visuell an und teste alles sicher per Dry-Run.",
            "Alle Fristen, Briefings und Zusammenfassungen deiner Sparks landen automatisch offline hier.",
            "Prüfe jeden Spark-Lauf im Verlauf, passe dein Profil an oder starte diese Tour jederzeit neu."
        )
    )
    AppLanguage.SPANISH -> AppTourUiStrings(
        welcomePrefix = "Bienvenido,",
        friendFallback = "Amigo",
        quickTourQuestion = "¿Quieres un recorrido rápido?",
        stopsSummary = "4 PARADAS · UNOS 30 SEGUNDOS",
        startTourBtn = "Iniciar recorrido",
        maybeLaterBtn = "Quizás luego",
        replayHint = "Puedes repetirlo cuando quieras desde Perfil.",
        skipTour = "Omitir",
        backBtn = "Atrás",
        nextBtn = "Siguiente",
        finishTourBtn = "Finalizar",
        stepCategories = listOf("INICIO", "CONSTRUCTOR", "CUADERNO", "PERFIL E HISTORIAL"),
        stepTitles = listOf(
            "Tus Sparks de un vistazo",
            "Edita y prueba sin riesgos",
            "Notas inteligentes automáticas",
            "Historial y perfil"
        ),
        stepDescriptions = listOf(
            "Activa o pausa cualquier Spark con un toque, explora categorías o crea una rutina con ifx AI.",
            "Ajusta disparadores, condiciones y acciones visualmente y pruébalos con Dry-Run antes de activarlos.",
            "Todos los resúmenes y notas guardadas por tus Sparks llegan aquí automáticamente sin conexión.",
            "Revisa cada ejecución en el Historial, personaliza tu perfil o repite este recorrido cuando quieras."
        )
    )
    AppLanguage.FRENCH -> AppTourUiStrings(
        welcomePrefix = "Bienvenue,",
        friendFallback = "Ami",
        quickTourQuestion = "Voulez-vous une visite rapide ?",
        stopsSummary = "4 ÉTAPES · ENVIRON 30 SECONDES",
        startTourBtn = "Démarrer la visite",
        maybeLaterBtn = "Plus tard",
        replayHint = "Rejouable à tout moment depuis le Profil.",
        skipTour = "Passer",
        backBtn = "Retour",
        nextBtn = "Suivant",
        finishTourBtn = "Terminer",
        stepCategories = listOf("ACCUEIL", "ÉDITEUR", "CARNET", "PROFIL & HISTORIQUE"),
        stepTitles = listOf(
            "Vos Sparks en un coup d'œil",
            "Éditer et tester à blanc",
            "Notes automatiques hors ligne",
            "Historique et profil"
        ),
        stepDescriptions = listOf(
            "Activez un Spark en un geste, parcourez les catégories ou créez une routine avec ifx AI.",
            "Ajustez déclencheurs, conditions et actions visuellement puis testez en toute sécurité avec Dry-Run.",
            "Tous les résumés et notes enregistrés par vos Sparks arrivent ici automatiquement hors ligne.",
            "Consultez chaque exécution dans l'Historique, personnalisez votre profil ou relancez cette visite."
        )
    )
    AppLanguage.ITALIAN -> AppTourUiStrings(
        welcomePrefix = "Benvenuto,",
        friendFallback = "Amico",
        quickTourQuestion = "Vuoi fare un breve tour?",
        stopsSummary = "4 TAPPE · CIRCA 30 SECONDI",
        startTourBtn = "Inizia il tour",
        maybeLaterBtn = "Magari dopo",
        replayHint = "Puoi ripeterlo quando vuoi dal Profilo.",
        skipTour = "Salta",
        backBtn = "Indietro",
        nextBtn = "Avanti",
        finishTourBtn = "Fine tour",
        stepCategories = listOf("HOME", "BUILDER", "TACCUINO", "PROFILO E CRONOLOGIA"),
        stepTitles = listOf(
            "I tuoi Spark a colpo d'occhio",
            "Modifica visiva e Dry-Run",
            "Note intelligenti automatiche",
            "Cronologia e profilo"
        ),
        stepDescriptions = listOf(
            "Attiva o disattiva ogni Spark con un tocco, esplora le categorie o crea una routine con ifx AI.",
            "Personalizza trigger, condizioni e azioni sul canvas e testali in sicurezza con Dry-Run.",
            "Tutti i riepiloghi e le note salvate dai tuoi Spark arrivano qui automaticamente offline.",
            "Controlla ogni esecuzione nella Cronologia, personalizza il profilo o ripeti questo tour."
        )
    )
    AppLanguage.PORTUGUESE -> AppTourUiStrings(
        welcomePrefix = "Bem-vindo,",
        friendFallback = "Amigo",
        quickTourQuestion = "Quer fazer um tour rápido?",
        stopsSummary = "4 PARADAS · CERCA DE 30 SEGUNDOS",
        startTourBtn = "Iniciar tour",
        maybeLaterBtn = "Talvez depois",
        replayHint = "Repita quando quiser pelo Perfil.",
        skipTour = "Pular",
        backBtn = "Voltar",
        nextBtn = "Próximo",
        finishTourBtn = "Concluir",
        stepCategories = listOf("INÍCIO", "CONSTRUTOR", "CADERNO", "PERFIL E HISTÓRICO"),
        stepTitles = listOf(
            "Seus Sparks de relance",
            "Edite visualmente e teste",
            "Notas automáticas offline",
            "Histórico e perfil"
        ),
        stepDescriptions = listOf(
            "Ative qualquer Spark com um toque, navegue pelas categorias ou crie rotinas com o ifx AI.",
            "Ajuste gatilhos, condições e ações visualmente e teste com segurança usando Dry-Run.",
            "Todos os resumos e notas salvos pelos seus Sparks chegam aqui automaticamente offline.",
            "Acompanhe cada execução no Histórico, personalize seu perfil ou repita este tour quando quiser."
        )
    )
    AppLanguage.ARABIC -> AppTourUiStrings(
        welcomePrefix = "مرحباً،",
        friendFallback = "صديقي",
        quickTourQuestion = "هل ترغب في جولة سريعة؟",
        stopsSummary = "4 محطات · حوالي 30 ثانية",
        startTourBtn = "ابدأ الجولة",
        maybeLaterBtn = "لاحقاً",
        replayHint = "يمكنك إعادتها في أي وقت من الملف الشخصي.",
        skipTour = "تخطي",
        backBtn = "رجوع",
        nextBtn = "التالي",
        finishTourBtn = "إنهاء الجولة",
        stepCategories = listOf("الرئيسية", "المنشئ", "الدفتر", "الملف والسجل"),
        stepTitles = listOf(
            "تدفقات Spark بنظرة واحدة",
            "تعديل مرئي واختبار آمن",
            "ملاحظات ذكية محفوظة تلقائياً",
            "سجل التشغيل والملف الشخصي"
        ),
        stepDescriptions = listOf(
            "فعّل أي Spark بلمسة واحدة، وتصفح الفئات، أو أنشئ روتيناً جديداً باستخدام ifx AI.",
            "خصّص المشغّلات والشروط والإجراءات بصرياً واختبرها بأمان قبل التفعيل.",
            "كل الملخصات والملاحظات التي تحفظها تدفقات Spark تصل هنا تلقائياً دون إنترنت.",
            "تابع كل عملية تشغيل في السجل، خصّص ملفك الشخصي، أو أعد الجولة في أي وقت."
        )
    )
    AppLanguage.JAPANESE -> AppTourUiStrings(
        welcomePrefix = "ようこそ、",
        friendFallback = "さん",
        quickTourQuestion = "簡単なツアーを見ますか？",
        stopsSummary = "4ステップ · 約30秒",
        startTourBtn = "ツアーを開始",
        maybeLaterBtn = "あとで",
        replayHint = "プロフィールからいつでも再生できます。",
        skipTour = "スキップ",
        backBtn = "戻る",
        nextBtn = "次へ",
        finishTourBtn = "完了",
        stepCategories = listOf("ホーム", "ビルダー", "ノートブック", "プロフィール＆履歴"),
        stepTitles = listOf(
            "Sparkをひと目で管理",
            "視覚的に編集＆テスト",
            "自動でたまるスマートメモ",
            "実行履歴とプロフィール"
        ),
        stepDescriptions = listOf(
            "ワンタップでSparkのオン・オフを切り替えたり、ifx AIで新しい自動化を作成できます。",
            "トリガー・条件・アクションを視覚的に編集し、ドライランで安全に事前テストできます。",
            "Sparkが保存した締切メモや要約はすべてここにオフラインで自動保存されます。",
            "実行履歴を確認したり、プロフィール設定やツアーの再再生ができます。"
        )
    )
    AppLanguage.RUSSIAN -> AppTourUiStrings(
        welcomePrefix = "Добро пожаловать,",
        friendFallback = "Друг",
        quickTourQuestion = "Пройти быстрый тур по приложению?",
        stopsSummary = "4 ШАГА · ОКОЛО 30 СЕКУНД",
        startTourBtn = "Начать тур",
        maybeLaterBtn = "Позже",
        replayHint = "Можно повторить в любое время в Профиле.",
        skipTour = "Пропустить",
        backBtn = "Назад",
        nextBtn = "Далее",
        finishTourBtn = "Завершить",
        stepCategories = listOf("ГЛАВНАЯ", "КОНСТРУКТОР", "БЛОКНОТ", "ПРОФИЛЬ И ИСТОРИЯ"),
        stepTitles = listOf(
            "Все ваши Spark под рукой",
            "Визуальный редактор и тест",
            "Автосохранение умных заметок",
            "История запусков и профиль"
        ),
        stepDescriptions = listOf(
            "Включайте Spark одним касанием, просматривайте категории или создавайте сценарии с ifx AI.",
            "Настраивайте триггеры, условия и действия на холсте и безопасно проверяйте их через Dry-Run.",
            "Все сводки и заметки, сохранённые вашими Spark, автоматически попадают сюда офлайн.",
            "Просматривайте историю запусков, настраивайте профиль или повторите этот тур в любой момент."
        )
    )
    AppLanguage.ENGLISH -> AppTourUiStrings(
        welcomePrefix = "Welcome,",
        friendFallback = "Friend",
        quickTourQuestion = "Would you like a quick tour?",
        stopsSummary = "4 STOPS · ABOUT 30 SECONDS",
        startTourBtn = "Start the tour",
        maybeLaterBtn = "Maybe later",
        replayHint = "Replay it anytime from Profile.",
        skipTour = "Skip tour",
        backBtn = "Back",
        nextBtn = "Next",
        finishTourBtn = "Finish tour",
        stepCategories = listOf("HOME", "BUILDER", "NOTEBOOK", "PROFILE & HISTORY"),
        stepTitles = listOf(
            "Your Sparks at a glance",
            "Edit visually & dry-run",
            "Auto-saved smart notes",
            "Run history & profile"
        ),
        stepDescriptions = listOf(
            "Switch any Spark on or off with one tap, browse curated categories, or tap + New Spark to draft a routine with ifx AI.",
            "Fine-tune Triggers, Conditions, and Actions on the interactive canvas and dry-run with sample inputs before going live.",
            "Every deadline summary, morning brief, and weekly digest saved by your Sparks lands here automatically.",
            "Inspect every Spark execution in your integrated Run History, customize your avatar, or replay this tour anytime from Profile."
        )
    )
}

@Composable
fun AppTourInviteDialog(
    userName: String,
    onStartTour: () -> Unit,
    onSkip: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val navStrings = stringsForLanguage(appLanguage)
    val tourStrings = appTourStringsFor(appLanguage)
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFFB4BBC5) else Color(0xFF4B525E)

    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isDark) Color(0xFF151917) else Color.White,
            border = if (isDark) BorderStroke(1.dp, Color(0xFF2D3530)) else null,
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                // Top Row: IFX Brand Mark (replacing generic star icon) + Soft Circular Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ifx_squircle),
                        contentDescription = "ifx",
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )

                    Surface(
                        onClick = onSkip,
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF222824) else Color(0xFFF3F5F0),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(13.dp)) {
                                val stroke = 2.dp.toPx()
                                drawLine(
                                    color = fg,
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = stroke,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = fg,
                                    start = Offset(size.width, 0f),
                                    end = Offset(0f, size.height),
                                    strokeWidth = stroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Stacked Headline: "Welcome," + "[Name]!" with Electric Lime highlight
                Text(
                    text = tourStrings.welcomePrefix,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                    letterSpacing = (-1.1).sp,
                    color = fg
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(14.dp))
                            .background(IfxLime)
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = userName.ifBlank { tourStrings.friendFallback },
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                            letterSpacing = (-1.1).sp,
                            color = IfxBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "!",
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-1.0).sp,
                        color = fg,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = tourStrings.quickTourQuestion,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.5.sp,
                    lineHeight = 24.sp,
                    letterSpacing = (-0.2).sp,
                    color = subFg
                )

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = tourStrings.stopsSummary,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.1.sp,
                    color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF525866)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 2x2 Asymmetric Leaf-Corner Tour Stop Pills
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TourStopPill(number = "1", label = navStrings.navHome, isLime = true)
                        TourStopPill(number = "2", label = navStrings.navBuilder, isLime = false)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TourStopPill(number = "3", label = navStrings.navNotebook, isLime = true)
                        TourStopPill(number = "4", label = navStrings.navProfile, isLime = false)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Primary CTA
                val ctaBg = if (isDark) IfxLime else IfxBlack
                val ctaFg = if (isDark) IfxBlack else IfxLime
                Button(
                    onClick = onStartTour,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ctaBg,
                        contentColor = ctaFg
                    ),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = tourStrings.startTourBtn,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        letterSpacing = (-0.2).sp,
                        color = ctaFg
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Canvas(modifier = Modifier.size(15.dp)) {
                        val stroke = 2.2.dp.toPx()
                        val cy = size.height / 2f
                        drawLine(
                            color = ctaFg,
                            start = Offset(1.dp.toPx(), cy),
                            end = Offset(size.width - 1.5.dp.toPx(), cy),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        val head = androidx.compose.ui.graphics.Path().apply {
                            moveTo(size.width * 0.56f, size.height * 0.22f)
                            lineTo(size.width - 1.5.dp.toPx(), cy)
                            lineTo(size.width * 0.56f, size.height * 0.78f)
                        }
                        drawPath(
                            path = head,
                            color = ctaFg,
                            style = Stroke(
                                width = stroke,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = tourStrings.maybeLaterBtn,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = fg,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = tourStrings.replayHint,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.5.sp,
                    color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF686D76),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TourStopPill(
    number: String,
    label: String,
    isLime: Boolean,
    modifier: Modifier = Modifier
) {
    val pillBg = if (isLime) IfxLime else IfxBlack
    val badgeBg = if (isLime) IfxBlack else IfxLime
    val badgeText = if (isLime) IfxLime else IfxBlack
    val labelColor = if (isLime) IfxBlack else Color.White

    Surface(
        shape = RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp,
            bottomEnd = 22.dp,
            bottomStart = 6.dp
        ),
        color = pillBg,
        modifier = modifier.height(42.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    color = badgeText
                )
            }
            Text(
                text = label,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                letterSpacing = (-0.2).sp,
                color = labelColor
            )
        }
    }
}

/**
 * Floating Coachmark Card displayed during the active Guided Tour.
 * Sits cleanly above the bottom navigation bar while the screen behind switches
 * to each real tab (`Home` -> `Builder` -> `Notebook` -> `History`).
 */
@Composable
fun AppTourCoachmarkCard(
    step: AppTourStep,
    totalSteps: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFirst = step.index == 0
    val isLast = step.index == totalSteps - 1

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = IfxBlack,
        border = BorderStroke(1.5.dp, IfxLime),
        shadowElevation = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Top bar: Asymmetric leaf step badge + Skip link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(
                                RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 12.dp,
                                    bottomEnd = 12.dp,
                                    bottomStart = 4.dp
                                )
                            )
                            .background(IfxLime)
                            .padding(horizontal = 10.dp, vertical = 3.5.dp)
                    ) {
                        Text(
                            text = "${step.index + 1} / $totalSteps",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = IfxBlack
                        )
                    }
                    val tourStrings = appTourStringsFor(LocalIfxLanguage.current)
                    Text(
                        text = tourStrings.stepCategories.getOrElse(step.index) { step.category },
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.sp,
                        color = IfxLime
                    )
                }

                val coachTourStrings = appTourStringsFor(LocalIfxLanguage.current)
                Text(
                    text = coachTourStrings.skipTour,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textDecoration = TextDecoration.Underline,
                    color = Color(0xFF9CA3AF),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Animated step title & description
            val stepStrings = appTourStringsFor(LocalIfxLanguage.current)
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tourStepContent"
            ) { current ->
                Column {
                    Text(
                        text = stepStrings.stepTitles.getOrElse(current.index) { current.title },
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.4).sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stepStrings.stepDescriptions.getOrElse(current.index) { current.description },
                        fontFamily = Inter,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.5.sp,
                        lineHeight = 19.5.sp,
                        color = Color(0xFFD1D5DB)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact step segments progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until totalSteps) {
                    val isDoneOrCurrent = i <= step.index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (isDoneOrCurrent) IfxLime else Color(0xFF2B2F36))
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Controls: Back + Next / Finish
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFirst) {
                    Button(
                        onClick = onPrevious,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1F2228),
                            contentColor = Color.White
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = stepStrings.backBtn,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IfxLime,
                        contentColor = IfxBlack
                    ),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(46.dp)
                ) {
                    Text(
                        text = if (isLast) stepStrings.finishTourBtn else stepStrings.nextBtn,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = IfxBlack
                    )
                    if (!isLast) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Canvas(modifier = Modifier.size(13.dp)) {
                            val stroke = 2.dp.toPx()
                            val cy = size.height / 2f
                            drawLine(
                                color = IfxBlack,
                                start = Offset(1.dp.toPx(), cy),
                                end = Offset(size.width - 1.dp.toPx(), cy),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                            )
                            val head = androidx.compose.ui.graphics.Path().apply {
                                moveTo(size.width * 0.56f, size.height * 0.22f)
                                lineTo(size.width - 1.dp.toPx(), cy)
                                lineTo(size.width * 0.56f, size.height * 0.78f)
                            }
                            drawPath(
                                path = head,
                                color = IfxBlack,
                                style = Stroke(
                                    width = stroke,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
