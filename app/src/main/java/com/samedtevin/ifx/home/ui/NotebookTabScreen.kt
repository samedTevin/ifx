package com.samedtevin.ifx.home.ui

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.NotebookEntry
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NbSoftFillLight = Color(0xFFF3F5EE)
private val NbMutedLight = Color(0xFF4B5543)
private val NbDisabledFillLight = Color(0xFFE3E8DB)
private val NbTrackOffLight = Color(0xFFCFD5C7)
private val NbDeleteBgLight = Color(0xFFFCEBEB)
private val NbDeleteFgLight = Color(0xFFC62828)

private val NbCardBgDark = Color(0xFF151917)
private val NbSoftFillDark = Color(0xFF1E2420)
private val NbMutedDark = Color(0xFFB5BEB8)
private val NbDisabledFillDark = Color(0xFF222824)
private val NbTrackOffDark = Color(0xFF333B36)
private val NbDeleteBgDark = Color(0xFF2B181A)
private val NbDeleteFgDark = Color(0xFFF87171)

private enum class NotebookFilter {
    ALL,
    AUTO,
    MANUAL,
    PINNED;

    fun localizedLabel(s: IfxLocalizedStrings): String = when (this) {
        ALL -> s.catAll
        AUTO -> s.nbFilterAutoSaved
        MANUAL -> s.nbFilterManual
        PINNED -> s.nbFilterPinned
    }
}

private data class NotebookPolishStrings(
    val savedOfflineHint: String,
    val titlePlaceholder: String,
    val detailsPlaceholder: String,
    val tagsTapToAdd: String,
    val tagsPlaceholder: String,
    val pinKeepsFirst: String,
    val addTitleToSave: String,
    val capturedByPrefix: String,
    val savedAutomaticallyBy: (String) -> String,
    val pinnedSectionHeader: String,
    val allNotesSectionHeader: String,
    val invalidInputDialogTitle: String,
    val invalidTagsSymbolsMsg: String,
    val invalidTagsEmptyCommaMsg: String,
    val invalidTagsTooLongMsg: String,
    val invalidTagsTooManyMsg: String,
    val invalidTitleMsg: String,
    val okButton: String
)

private fun notebookPolishStringsFor(language: AppLanguage): NotebookPolishStrings = when (language) {
    AppLanguage.ENGLISH -> NotebookPolishStrings(
        savedOfflineHint = "Saved on this device. Works offline.",
        titlePlaceholder = "e.g. Project ideas",
        detailsPlaceholder = "Write your note",
        tagsTapToAdd = "Tags — tap to add",
        tagsPlaceholder = "e.g. Inbox, Study",
        pinKeepsFirst = "Keeps this note first",
        addTitleToSave = "Add a title to save",
        capturedByPrefix = "CAPTURED BY",
        savedAutomaticallyBy = { "Saved automatically by $it" },
        pinnedSectionHeader = "PINNED",
        allNotesSectionHeader = "ALL NOTES",
        invalidInputDialogTitle = "Check your input",
        invalidTagsSymbolsMsg = "Tags can only use letters, numbers, and hyphens. Separate multiple tags with a comma (e.g. Study, Work).",
        invalidTagsEmptyCommaMsg = "Remove extra commas between tags (e.g. Study, Work).",
        invalidTagsTooLongMsg = "Each tag must be short (max 24 characters). Separate multiple tags with a comma (e.g. Study, Work).",
        invalidTagsTooManyMsg = "You can add up to 8 tags per note.",
        invalidTitleMsg = "Please enter a valid title using letters or numbers.",
        okButton = "Got it"
    )
    AppLanguage.TURKISH -> NotebookPolishStrings(
        savedOfflineHint = "Bu cihazda saklanır. Çevrimdışı çalışır.",
        titlePlaceholder = "örn. Proje fikirleri",
        detailsPlaceholder = "Notunu yaz",
        tagsTapToAdd = "Etiketler — eklemek için dokun",
        tagsPlaceholder = "örn. Gelen Kutusu, Çalışma",
        pinKeepsFirst = "Bu notu en üstte tutar",
        addTitleToSave = "Kaydetmek için başlık ekle",
        capturedByPrefix = "KAYDEDEN SPARK",
        savedAutomaticallyBy = { "$it tarafından otomatik kaydedildi" },
        pinnedSectionHeader = "SABİTLENENLER",
        allNotesSectionHeader = "TÜM NOTLAR",
        invalidInputDialogTitle = "Girişini kontrol et",
        invalidTagsSymbolsMsg = "Etiketlerde yalnızca harf, rakam ve tire kullanılabilir. Birden fazla etiketi virgülle ayır (örn. Çalışma, İş).",
        invalidTagsEmptyCommaMsg = "Etiketler arasındaki fazla virgülleri kaldır (örn. Çalışma, İş).",
        invalidTagsTooLongMsg = "Her etiket kısa olmalıdır (en fazla 24 karakter). Birden fazla etiketi virgülle ayır (örn. Çalışma, İş).",
        invalidTagsTooManyMsg = "Bir nota en fazla 8 etiket ekleyebilirsin.",
        invalidTitleMsg = "Lütfen harf veya rakam içeren geçerli bir başlık gir.",
        okButton = "Tamam"
    )
    AppLanguage.GERMAN -> NotebookPolishStrings(
        savedOfflineHint = "Auf diesem Gerät gespeichert. Funktioniert offline.",
        titlePlaceholder = "z. B. Projektideen",
        detailsPlaceholder = "Notiz schreiben",
        tagsTapToAdd = "Tags — zum Hinzufügen tippen",
        tagsPlaceholder = "z. B. Posteingang, Studium",
        pinKeepsFirst = "Hält diese Notiz ganz oben",
        addTitleToSave = "Titel hinzufügen zum Speichern",
        capturedByPrefix = "ERFASST VON",
        savedAutomaticallyBy = { "Automatisch gespeichert von $it" },
        pinnedSectionHeader = "ANGEHEFTET",
        allNotesSectionHeader = "ALLE NOTIZEN",
        invalidInputDialogTitle = "Eingabe prüfen",
        invalidTagsSymbolsMsg = "Tags dürfen nur Buchstaben, Zahlen und Bindestriche enthalten. Mehrere Tags mit Komma trennen (z. B. Studium, Arbeit).",
        invalidTagsEmptyCommaMsg = "Entferne überflüssige Kommas zwischen Tags (z. B. Studium, Arbeit).",
        invalidTagsTooLongMsg = "Jeder Tag darf höchstens 24 Zeichen lang sein. Trenne mehrere Tags mit Komma.",
        invalidTagsTooManyMsg = "Du kannst höchstens 8 Tags pro Notiz hinzufügen.",
        invalidTitleMsg = "Bitte gib einen gültigen Titel mit Buchstaben oder Zahlen ein.",
        okButton = "Verstanden"
    )
    AppLanguage.SPANISH -> NotebookPolishStrings(
        savedOfflineHint = "Guardado en este dispositivo. Funciona sin conexión.",
        titlePlaceholder = "ej. Ideas del proyecto",
        detailsPlaceholder = "Escribe tu nota",
        tagsTapToAdd = "Etiquetas — toca para añadir",
        tagsPlaceholder = "ej. Bandeja, Estudio",
        pinKeepsFirst = "Mantiene esta nota arriba",
        addTitleToSave = "Añade un título para guardar",
        capturedByPrefix = "CAPTURADO POR",
        savedAutomaticallyBy = { "Guardado automáticamente por $it" },
        pinnedSectionHeader = "FIJADAS",
        allNotesSectionHeader = "TODAS LAS NOTAS",
        invalidInputDialogTitle = "Revisa los datos",
        invalidTagsSymbolsMsg = "Las etiquetas solo pueden llevar letras, números y guiones. Separa varias con comas (ej. Estudio, Trabajo).",
        invalidTagsEmptyCommaMsg = "Quita las comas sobrantes entre etiquetas (ej. Estudio, Trabajo).",
        invalidTagsTooLongMsg = "Cada etiqueta debe tener como máximo 24 caracteres. Separa varias con comas.",
        invalidTagsTooManyMsg = "Puedes añadir hasta 8 etiquetas por nota.",
        invalidTitleMsg = "Escribe un título válido con letras o números.",
        okButton = "Entendido"
    )
    AppLanguage.FRENCH -> NotebookPolishStrings(
        savedOfflineHint = "Enregistré sur cet appareil. Fonctionne hors ligne.",
        titlePlaceholder = "ex. Idées de projet",
        detailsPlaceholder = "Écrivez votre note",
        tagsTapToAdd = "Tags — touchez pour ajouter",
        tagsPlaceholder = "ex. Boîte, Études",
        pinKeepsFirst = "Garde cette note en premier",
        addTitleToSave = "Ajoutez un titre pour enregistrer",
        capturedByPrefix = "CAPTURÉ PAR",
        savedAutomaticallyBy = { "Enregistré automatiquement par $it" },
        pinnedSectionHeader = "ÉPINGLÉES",
        allNotesSectionHeader = "TOUTES LES NOTES",
        invalidInputDialogTitle = "Vérifiez votre saisie",
        invalidTagsSymbolsMsg = "Les tags ne peuvent contenir que des lettres, chiffres et tirets. Séparez-les par une virgule (ex. Études, Travail).",
        invalidTagsEmptyCommaMsg = "Supprimez les virgules en trop entre les tags (ex. Études, Travail).",
        invalidTagsTooLongMsg = "Chaque tag doit faire 24 caractères maximum. Séparez plusieurs tags par une virgule.",
        invalidTagsTooManyMsg = "Vous pouvez ajouter jusqu'à 8 tags par note.",
        invalidTitleMsg = "Veuillez saisir un titre valide avec des lettres ou des chiffres.",
        okButton = "Compris"
    )
    AppLanguage.ITALIAN -> NotebookPolishStrings(
        savedOfflineHint = "Salvata su questo dispositivo. Funziona offline.",
        titlePlaceholder = "es. Idee progetto",
        detailsPlaceholder = "Scrivi la tua nota",
        tagsTapToAdd = "Tag — tocca per aggiungere",
        tagsPlaceholder = "es. Posta, Studio",
        pinKeepsFirst = "Mantiene questa nota in cima",
        addTitleToSave = "Aggiungi un titolo per salvare",
        capturedByPrefix = "ACQUISITA DA",
        savedAutomaticallyBy = { "Salvata automaticamente da $it" },
        pinnedSectionHeader = "IN EVIDENZA",
        allNotesSectionHeader = "TUTTE LE NOTE",
        invalidInputDialogTitle = "Controlla i dati",
        invalidTagsSymbolsMsg = "I tag possono contenere solo lettere, numeri e trattini. Separa più tag con una virgola (es. Studio, Lavoro).",
        invalidTagsEmptyCommaMsg = "Rimuovi le virgole in eccesso tra i tag (es. Studio, Lavoro).",
        invalidTagsTooLongMsg = "Ogni tag può avere al massimo 24 caratteri. Separa più tag con una virgola.",
        invalidTagsTooManyMsg = "Puoi aggiungere fino a 8 tag per nota.",
        invalidTitleMsg = "Inserisci un titolo valido con lettere o numeri.",
        okButton = "Ho capito"
    )
    AppLanguage.PORTUGUESE -> NotebookPolishStrings(
        savedOfflineHint = "Salva neste dispositivo. Funciona offline.",
        titlePlaceholder = "ex. Ideias de projeto",
        detailsPlaceholder = "Escreva sua nota",
        tagsTapToAdd = "Tags — toque para adicionar",
        tagsPlaceholder = "ex. Entrada, Estudo",
        pinKeepsFirst = "Mantém esta nota no topo",
        addTitleToSave = "Adicione um título para salvar",
        capturedByPrefix = "CAPTURADO POR",
        savedAutomaticallyBy = { "Salvo automaticamente por $it" },
        pinnedSectionHeader = "FIXADAS",
        allNotesSectionHeader = "TODAS AS NOTAS",
        invalidInputDialogTitle = "Verifique os dados",
        invalidTagsSymbolsMsg = "As tags só podem ter letras, números e hífens. Separe várias com vírgula (ex. Estudo, Trabalho).",
        invalidTagsEmptyCommaMsg = "Remova vírgulas extras entre as tags (ex. Estudo, Trabalho).",
        invalidTagsTooLongMsg = "Cada tag deve ter no máximo 24 caracteres. Separe várias com vírgula.",
        invalidTagsTooManyMsg = "Você pode adicionar até 8 tags por nota.",
        invalidTitleMsg = "Digite um título válido usando letras ou números.",
        okButton = "Entendi"
    )
    AppLanguage.ARABIC -> NotebookPolishStrings(
        savedOfflineHint = "محفوظة على هذا الجهاز. تعمل دون إنترنت.",
        titlePlaceholder = "مثال: أفكار المشروع",
        detailsPlaceholder = "اكتب ملاحظتك",
        tagsTapToAdd = "الوسوم — اضغط للإضافة",
        tagsPlaceholder = "مثال: الوارد، دراسة",
        pinKeepsFirst = "يُبقي هذه الملاحظة في الأعلى",
        addTitleToSave = "أضف عنواناً للحفظ",
        capturedByPrefix = "تم الالتقاط بواسطة",
        savedAutomaticallyBy = { "حُفظت تلقائياً بواسطة $it" },
        pinnedSectionHeader = "المثبّتة",
        allNotesSectionHeader = "كل الملاحظات",
        invalidInputDialogTitle = "تحقق من الإدخال",
        invalidTagsSymbolsMsg = "يمكن أن تحتوي الوسوم على أحرف وأرقام فقط. افصل بين الوسوم بفاصلة (مثال: دراسة، عمل).",
        invalidTagsEmptyCommaMsg = "أزل الفواصل الزائدة بين الوسوم.",
        invalidTagsTooLongMsg = "يجب ألا يتجاوز طول كل وسم 24 حرفاً. افصل بين الوسوم بفاصلة.",
        invalidTagsTooManyMsg = "يمكنك إضافة ما يصل إلى 8 وسوم لكل ملاحظة.",
        invalidTitleMsg = "يرجى إدخال عنوان صالح يحتوي على أحرف أو أرقام.",
        okButton = "حسناً"
    )
    AppLanguage.JAPANESE -> NotebookPolishStrings(
        savedOfflineHint = "この端末に保存されます。オフライン対応。",
        titlePlaceholder = "例：プロジェクトのアイデア",
        detailsPlaceholder = "メモを入力",
        tagsTapToAdd = "タグ — タップして追加",
        tagsPlaceholder = "例：受信箱, 学習",
        pinKeepsFirst = "このメモを先頭に固定します",
        addTitleToSave = "保存するにはタイトルを入力",
        capturedByPrefix = "自動保存",
        savedAutomaticallyBy = { "${it}により自動保存" },
        pinnedSectionHeader = "ピン留め",
        allNotesSectionHeader = "すべてのメモ",
        invalidInputDialogTitle = "入力を確認してください",
        invalidTagsSymbolsMsg = "タグには文字・数字・ハイフンのみ使えます。複数のタグはカンマで区切ってください（例：学習, 仕事）。",
        invalidTagsEmptyCommaMsg = "タグ間の余分なカンマを削除してください。",
        invalidTagsTooLongMsg = "各タグは24文字以内にしてください。複数のタグはカンマで区切ってください。",
        invalidTagsTooManyMsg = "1つのメモに追加できるタグは最大8個です。",
        invalidTitleMsg = "文字または数字を含む有効なタイトルを入力してください。",
        okButton = "OK"
    )
    AppLanguage.RUSSIAN -> NotebookPolishStrings(
        savedOfflineHint = "Сохраняется на устройстве. Работает офлайн.",
        titlePlaceholder = "напр. Идеи проекта",
        detailsPlaceholder = "Напишите заметку",
        tagsTapToAdd = "Теги — нажмите, чтобы добавить",
        tagsPlaceholder = "напр. Входящие, Учёба",
        pinKeepsFirst = "Закрепляет заметку наверху",
        addTitleToSave = "Добавьте заголовок для сохранения",
        capturedByPrefix = "СОЗДАНО SPARK",
        savedAutomaticallyBy = { "Автоматически сохранено: $it" },
        pinnedSectionHeader = "ЗАКРЕПЛЁННЫЕ",
        allNotesSectionHeader = "ВСЕ ЗАМЕТКИ",
        invalidInputDialogTitle = "Проверьте ввод",
        invalidTagsSymbolsMsg = "Теги могут содержать только буквы, цифры и дефисы. Разделяйте теги запятой (напр. Учёба, Работа).",
        invalidTagsEmptyCommaMsg = "Удалите лишние запятые между тегами (напр. Учёба, Работа).",
        invalidTagsTooLongMsg = "Длина каждого тега не должна превышать 24 символа. Разделяйте теги запятой.",
        invalidTagsTooManyMsg = "К одной заметке можно добавить до 8 тегов.",
        invalidTitleMsg = "Введите корректный заголовок с буквами или цифрами.",
        okButton = "Понятно"
    )
}

private val knownNotebookTagTranslations: Map<String, Map<AppLanguage, String>> = mapOf(
    "Deadline" to mapOf(
        AppLanguage.ENGLISH to "Deadline",
        AppLanguage.TURKISH to "Son Tarih",
        AppLanguage.GERMAN to "Frist",
        AppLanguage.SPANISH to "Fecha límite",
        AppLanguage.FRENCH to "Échéance",
        AppLanguage.ITALIAN to "Scadenza",
        AppLanguage.PORTUGUESE to "Prazo",
        AppLanguage.ARABIC to "موعد نهائي",
        AppLanguage.JAPANESE to "締切",
        AppLanguage.RUSSIAN to "Дедлайн"
    ),
    "Study" to mapOf(
        AppLanguage.ENGLISH to "Study",
        AppLanguage.TURKISH to "Çalışma",
        AppLanguage.GERMAN to "Studium",
        AppLanguage.SPANISH to "Estudio",
        AppLanguage.FRENCH to "Études",
        AppLanguage.ITALIAN to "Studio",
        AppLanguage.PORTUGUESE to "Estudo",
        AppLanguage.ARABIC to "دراسة",
        AppLanguage.JAPANESE to "学習",
        AppLanguage.RUSSIAN to "Учёба"
    ),
    "Personal" to mapOf(
        AppLanguage.ENGLISH to "Personal",
        AppLanguage.TURKISH to "Kişisel",
        AppLanguage.GERMAN to "Persönlich",
        AppLanguage.SPANISH to "Personal",
        AppLanguage.FRENCH to "Personnel",
        AppLanguage.ITALIAN to "Personale",
        AppLanguage.PORTUGUESE to "Pessoal",
        AppLanguage.ARABIC to "شخصي",
        AppLanguage.JAPANESE to "個人",
        AppLanguage.RUSSIAN to "Личное"
    ),
    "Review" to mapOf(
        AppLanguage.ENGLISH to "Review",
        AppLanguage.TURKISH to "İnceleme",
        AppLanguage.GERMAN to "Prüfen",
        AppLanguage.SPANISH to "Revisión",
        AppLanguage.FRENCH to "Revue",
        AppLanguage.ITALIAN to "Revisione",
        AppLanguage.PORTUGUESE to "Revisão",
        AppLanguage.ARABIC to "مراجعة",
        AppLanguage.JAPANESE to "見直し",
        AppLanguage.RUSSIAN to "Обзор"
    ),
    "Work" to mapOf(
        AppLanguage.ENGLISH to "Work",
        AppLanguage.TURKISH to "İş",
        AppLanguage.GERMAN to "Arbeit",
        AppLanguage.SPANISH to "Trabajo",
        AppLanguage.FRENCH to "Travail",
        AppLanguage.ITALIAN to "Lavoro",
        AppLanguage.PORTUGUESE to "Trabalho",
        AppLanguage.ARABIC to "عمل",
        AppLanguage.JAPANESE to "仕事",
        AppLanguage.RUSSIAN to "Работа"
    ),
    "Idea" to mapOf(
        AppLanguage.ENGLISH to "Idea",
        AppLanguage.TURKISH to "Fikir",
        AppLanguage.GERMAN to "Idee",
        AppLanguage.SPANISH to "Idea",
        AppLanguage.FRENCH to "Idée",
        AppLanguage.ITALIAN to "Idea",
        AppLanguage.PORTUGUESE to "Ideia",
        AppLanguage.ARABIC to "فكرة",
        AppLanguage.JAPANESE to "アイデア",
        AppLanguage.RUSSIAN to "Идея"
    ),
    "Inbox" to mapOf(
        AppLanguage.ENGLISH to "Inbox",
        AppLanguage.TURKISH to "Gelen Kutusu",
        AppLanguage.GERMAN to "Posteingang",
        AppLanguage.SPANISH to "Bandeja",
        AppLanguage.FRENCH to "Boîte",
        AppLanguage.ITALIAN to "Posta",
        AppLanguage.PORTUGUESE to "Entrada",
        AppLanguage.ARABIC to "الوارد",
        AppLanguage.JAPANESE to "受信箱",
        AppLanguage.RUSSIAN to "Входящие"
    ),
    "Email" to mapOf(
        AppLanguage.ENGLISH to "Email",
        AppLanguage.TURKISH to "E-posta",
        AppLanguage.GERMAN to "E-Mail",
        AppLanguage.SPANISH to "Correo",
        AppLanguage.FRENCH to "E-mail",
        AppLanguage.ITALIAN to "Email",
        AppLanguage.PORTUGUESE to "E-mail",
        AppLanguage.ARABIC to "بريد",
        AppLanguage.JAPANESE to "メール",
        AppLanguage.RUSSIAN to "Почта"
    ),
    "Finance" to mapOf(
        AppLanguage.ENGLISH to "Finance",
        AppLanguage.TURKISH to "Finans",
        AppLanguage.GERMAN to "Finanzen",
        AppLanguage.SPANISH to "Finanzas",
        AppLanguage.FRENCH to "Finances",
        AppLanguage.ITALIAN to "Finanza",
        AppLanguage.PORTUGUESE to "Finanças",
        AppLanguage.ARABIC to "مالية",
        AppLanguage.JAPANESE to "家計",
        AppLanguage.RUSSIAN to "Финансы"
    ),
    "Focus" to mapOf(
        AppLanguage.ENGLISH to "Focus",
        AppLanguage.TURKISH to "Odak",
        AppLanguage.GERMAN to "Fokus",
        AppLanguage.SPANISH to "Enfoque",
        AppLanguage.FRENCH to "Focus",
        AppLanguage.ITALIAN to "Focus",
        AppLanguage.PORTUGUESE to "Foco",
        AppLanguage.ARABIC to "تركيز",
        AppLanguage.JAPANESE to "集中",
        AppLanguage.RUSSIAN to "Фокус"
    ),
    "Routine" to mapOf(
        AppLanguage.ENGLISH to "Routine",
        AppLanguage.TURKISH to "Rutin",
        AppLanguage.GERMAN to "Routine",
        AppLanguage.SPANISH to "Rutina",
        AppLanguage.FRENCH to "Routine",
        AppLanguage.ITALIAN to "Routine",
        AppLanguage.PORTUGUESE to "Rotina",
        AppLanguage.ARABIC to "روتين",
        AppLanguage.JAPANESE to "ルーティン",
        AppLanguage.RUSSIAN to "Рутина"
    ),
    "Night" to mapOf(
        AppLanguage.ENGLISH to "Night",
        AppLanguage.TURKISH to "Gece",
        AppLanguage.GERMAN to "Nacht",
        AppLanguage.SPANISH to "Noche",
        AppLanguage.FRENCH to "Nuit",
        AppLanguage.ITALIAN to "Notte",
        AppLanguage.PORTUGUESE to "Noite",
        AppLanguage.ARABIC to "ليل",
        AppLanguage.JAPANESE to "夜",
        AppLanguage.RUSSIAN to "Ночь"
    ),
    "Calendar" to mapOf(
        AppLanguage.ENGLISH to "Calendar",
        AppLanguage.TURKISH to "Takvim",
        AppLanguage.GERMAN to "Kalender",
        AppLanguage.SPANISH to "Calendario",
        AppLanguage.FRENCH to "Calendrier",
        AppLanguage.ITALIAN to "Calendario",
        AppLanguage.PORTUGUESE to "Calendário",
        AppLanguage.ARABIC to "تقويم",
        AppLanguage.JAPANESE to "カレンダー",
        AppLanguage.RUSSIAN to "Календарь"
    ),
    "Reminder" to mapOf(
        AppLanguage.ENGLISH to "Reminder",
        AppLanguage.TURKISH to "Hatırlatıcı",
        AppLanguage.GERMAN to "Erinnerung",
        AppLanguage.SPANISH to "Recordatorio",
        AppLanguage.FRENCH to "Rappel",
        AppLanguage.ITALIAN to "Promemoria",
        AppLanguage.PORTUGUESE to "Lembrete",
        AppLanguage.ARABIC to "تذكير",
        AppLanguage.JAPANESE to "リマインダー",
        AppLanguage.RUSSIAN to "Напоминание"
    ),
    "Summary" to mapOf(
        AppLanguage.ENGLISH to "Summary",
        AppLanguage.TURKISH to "Özet",
        AppLanguage.GERMAN to "Übersicht",
        AppLanguage.SPANISH to "Resumen",
        AppLanguage.FRENCH to "Résumé",
        AppLanguage.ITALIAN to "Riepilogo",
        AppLanguage.PORTUGUESE to "Resumo",
        AppLanguage.ARABIC to "ملخص",
        AppLanguage.JAPANESE to "要約",
        AppLanguage.RUSSIAN to "Сводка"
    ),
    "Meeting" to mapOf(
        AppLanguage.ENGLISH to "Meeting",
        AppLanguage.TURKISH to "Toplantı",
        AppLanguage.GERMAN to "Meeting",
        AppLanguage.SPANISH to "Reunión",
        AppLanguage.FRENCH to "Réunion",
        AppLanguage.ITALIAN to "Riunione",
        AppLanguage.PORTUGUESE to "Reunião",
        AppLanguage.ARABIC to "اجتماع",
        AppLanguage.JAPANESE to "会議",
        AppLanguage.RUSSIAN to "Встреча"
    ),
    "Briefing" to mapOf(
        AppLanguage.ENGLISH to "Briefing",
        AppLanguage.TURKISH to "Özet",
        AppLanguage.GERMAN to "Briefing",
        AppLanguage.SPANISH to "Resumen",
        AppLanguage.FRENCH to "Briefing",
        AppLanguage.ITALIAN to "Briefing",
        AppLanguage.PORTUGUESE to "Resumo",
        AppLanguage.ARABIC to "ملخص",
        AppLanguage.JAPANESE to "ブリーフィング",
        AppLanguage.RUSSIAN to "Сводка"
    ),
    "Receipt" to mapOf(
        AppLanguage.ENGLISH to "Receipt",
        AppLanguage.TURKISH to "Fiş",
        AppLanguage.GERMAN to "Beleg",
        AppLanguage.SPANISH to "Recibo",
        AppLanguage.FRENCH to "Reçu",
        AppLanguage.ITALIAN to "Ricevuta",
        AppLanguage.PORTUGUESE to "Recibo",
        AppLanguage.ARABIC to "إيصال",
        AppLanguage.JAPANESE to "領収書",
        AppLanguage.RUSSIAN to "Чек"
    ),
    "Auto" to mapOf(
        AppLanguage.ENGLISH to "Auto",
        AppLanguage.TURKISH to "Oto",
        AppLanguage.GERMAN to "Auto",
        AppLanguage.SPANISH to "Auto",
        AppLanguage.FRENCH to "Auto",
        AppLanguage.ITALIAN to "Auto",
        AppLanguage.PORTUGUESE to "Auto",
        AppLanguage.ARABIC to "تلقائي",
        AppLanguage.JAPANESE to "自動",
        AppLanguage.RUSSIAN to "Авто"
    )
)

/**
 * Translates any known Notebook tag into the active [language] while keeping custom user tags unchanged.
 */
fun localizeNotebookTag(rawTag: String, language: AppLanguage): String {
    val clean = rawTag.trim().removePrefix("#")
    if (clean.isEmpty()) return ""
    val canonical = canonicalizeNotebookTag(clean)
    return knownNotebookTagTranslations[canonical]?.get(language) ?: clean
}

/**
 * Maps a localized known tag back to its canonical storage key so notes stay dynamically translated
 * whenever the user switches app languages, while preserving custom tags verbatim.
 */
fun canonicalizeNotebookTag(rawTag: String): String {
    val clean = rawTag.trim().removePrefix("#")
    if (clean.isEmpty()) return ""
    knownNotebookTagTranslations.forEach { (canonical, translations) ->
        if (canonical.equals(clean, ignoreCase = true) ||
            translations.values.any { it.equals(clean, ignoreCase = true) }
        ) {
            return canonical
        }
    }
    return clean
}

private val notebookTagValidCharRegex = Regex("^[\\p{L}\\p{N}\\s_-]+$")
private val notebookHasLetterOrDigitRegex = Regex("[\\p{L}\\p{N}]")

/**
 * Validates user-typed tags in the Notebook editor, returning a localized friendly error message
 * when invalid characters, stray commas, overly long tags, or too many tags are entered.
 */
internal fun validateNotebookTagsInput(
    rawTags: String,
    language: AppLanguage
): String? {
    val polish = notebookPolishStringsFor(language)
    val trimmed = rawTags.trim()
    if (trimmed.isEmpty()) return null

    // Support both ASCII comma `,`, Arabic comma `،`, and Japanese comma `、`
    val normalized = trimmed.replace('،', ',').replace('、', ',')
    val parts = normalized.split(",")
    if (parts.any { it.trim().isEmpty() }) {
        return polish.invalidTagsEmptyCommaMsg
    }
    if (parts.size > 8) {
        return polish.invalidTagsTooManyMsg
    }
    for (part in parts) {
        val clean = part.trim().removePrefix("#").trim()
        if (clean.isEmpty() || !notebookHasLetterOrDigitRegex.containsMatchIn(clean)) {
            return polish.invalidTagsSymbolsMsg
        }
        if (!notebookTagValidCharRegex.matches(clean)) {
            return polish.invalidTagsSymbolsMsg
        }
        val words = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (clean.length > 24 || words.size > 2) {
            return polish.invalidTagsTooLongMsg
        }
    }
    return null
}

internal fun validateNotebookTitleInput(
    rawTitle: String,
    language: AppLanguage
): String? {
    val polish = notebookPolishStringsFor(language)
    val trimmed = rawTitle.trim()
    if (trimmed.isEmpty() || !notebookHasLetterOrDigitRegex.containsMatchIn(trimmed)) {
        return polish.invalidTitleMsg
    }
    return null
}

/**
 * Full Offline Notebook Tab backed by SQLite (`notebook_entries`).
 * Supports instant search, category filtering (All / Auto-saved / Manual / Pinned),
 * pinning, creating new notes, editing, and deleting — 100% offline.
 */
@Composable
fun NotebookTabSection(
    notes: List<NotebookEntry>,
    onSaveNote: (NotebookEntry) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    isDarkTheme: Boolean = false,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val strings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val polishStrings = remember(appLanguage) { notebookPolishStringsFor(appLanguage) }
    val swipeStrings = remember(appLanguage) { swipeStringsFor(appLanguage) }
    val layoutDirection = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(NotebookFilter.ALL) }
    var editingNote by remember { mutableStateOf<NotebookEntry?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    val filteredNotes = remember(notes, searchQuery, activeFilter, appLanguage) {
        val q = searchQuery.trim().lowercase()
        notes.filter { note ->
            val matchesFilter = when (activeFilter) {
                NotebookFilter.ALL -> true
                NotebookFilter.AUTO -> note.isAutoGenerated
                NotebookFilter.MANUAL -> !note.isAutoGenerated
                NotebookFilter.PINNED -> note.isPinned
            }
            val matchesSearch = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                (note.sourceSparkTitle?.lowercase()?.contains(q) == true) ||
                note.tags.any { tag ->
                    tag.lowercase().contains(q) ||
                        localizeNotebookTag(tag, appLanguage).lowercase().contains(q)
                }
            matchesFilter && matchesSearch
        }
    }

    val primaryText = if (isDarkTheme) Color.White else IfxBlack
    val mutedText = if (isDarkTheme) NbMutedDark else NbMutedLight
    val softFill = if (isDarkTheme) NbSoftFillDark else NbSoftFillLight
    val cardBg = if (isDarkTheme) NbCardBgDark else Color.White

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header Row: Notebook [OFFLINE] on left, [+ Note] lime pill on right, full-width subtitle below
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = strings.notebookTitle,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 31.sp,
                            lineHeight = 35.sp,
                            letterSpacing = (-0.9).sp,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDarkTheme) IfxLime else IfxBlack)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = strings.offlineBadge,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp,
                                color = if (isDarkTheme) IfxBlack else IfxLime,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        onClick = {
                            editingNote = null
                            isCreatingNew = true
                        },
                        shape = CircleShape,
                        color = IfxLime,
                        border = BorderStroke(1.8.dp, IfxBlack),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.addNoteShort,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = IfxBlack,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Text(
                    text = strings.notebookSubtitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = mutedText
                )
            }

            // 2. Soft Borderless Pill Search Bar
            var searchFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(CircleShape)
                    .background(softFill)
                    .then(
                        if (searchFocused) {
                            Modifier.border(
                                width = 1.6.dp,
                                color = if (isDarkTheme) IfxLime else IfxBlack,
                                shape = CircleShape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = strings.searchNotesPlaceholder,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.5.sp,
                                color = mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = primaryText
                            ),
                            cursorBrush = SolidColor(if (isDarkTheme) IfxLime else IfxBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { searchFocused = it.isFocused }
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isDarkTheme) Color(0xFF2B332E) else Color.White)
                                .clickable(role = Role.Button) { searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            NotebookCloseCrossGlyph(tint = primaryText, modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }

            // 3. Soft Borderless Filter Pills with Circular Counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotebookFilter.entries.forEach { filter ->
                    val isSelected = activeFilter == filter
                    val count = remember(notes, filter) {
                        when (filter) {
                            NotebookFilter.ALL -> notes.size
                            NotebookFilter.AUTO -> notes.count { it.isAutoGenerated }
                            NotebookFilter.MANUAL -> notes.count { !it.isAutoGenerated }
                            NotebookFilter.PINNED -> notes.count { it.isPinned }
                        }
                    }
                    val pillBg by animateColorAsState(
                        targetValue = when {
                            isSelected && isDarkTheme -> IfxLime
                            isSelected -> IfxBlack
                            else -> softFill
                        },
                        animationSpec = tween(180),
                        label = "nbPillBg"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = when {
                            isSelected && isDarkTheme -> IfxBlack
                            isSelected -> Color.White
                            else -> primaryText
                        },
                        animationSpec = tween(180),
                        label = "nbLabelColor"
                    )
                    val badgeBg by animateColorAsState(
                        targetValue = when {
                            isSelected && isDarkTheme -> IfxBlack
                            isSelected -> IfxLime
                            isDarkTheme -> Color(0xFF29312C)
                            else -> Color.White
                        },
                        animationSpec = tween(180),
                        label = "nbBadgeBg"
                    )
                    val badgeFg = when {
                        isSelected && isDarkTheme -> IfxLime
                        isSelected -> IfxBlack
                        else -> primaryText
                    }

                    Surface(
                        onClick = { activeFilter = filter },
                        shape = CircleShape,
                        color = pillBg,
                        modifier = Modifier.height(44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = filter.localizedLabel(strings),
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = labelColor,
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$count",
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = badgeFg
                                )
                            }
                        }
                    }
                }
            }

            // 4. Notes Feed or Empty State
            if (filteredNotes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (isDarkTheme) Color(0xFF171C19) else Color.White,
                    shadowElevation = if (isDarkTheme) 0.dp else 6.dp,
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (isDarkTheme) Color(0xFF2E3732) else Color(0xFFD5DBC8)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) strings.noMatchingNotes else strings.noNotesYet,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            letterSpacing = (-0.3).sp,
                            color = primaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.notebookSubtitle,
                            fontFamily = Inter,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                if (searchQuery.isNotBlank()) {
                                    searchQuery = ""
                                    activeFilter = NotebookFilter.ALL
                                } else {
                                    editingNote = null
                                    isCreatingNew = true
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkTheme) IfxLime else IfxBlack,
                                contentColor = if (isDarkTheme) IfxBlack else IfxLime
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                            modifier = Modifier.heightIn(min = 46.dp)
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) strings.resetFilter else strings.createNoteButton,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else {
                val context = LocalContext.current
                var longPressedNote by remember { mutableStateOf<NotebookEntry?>(null) }
                val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.isPinned } }
                val unpinnedNotes = remember(filteredNotes) { filteredNotes.filter { !it.isPinned } }
                val showSectionHeaders = pinnedNotes.isNotEmpty() && activeFilter != NotebookFilter.PINNED

                @Composable
                fun RenderNotebookSwipeCard(note: NotebookEntry) {
                    key(note.id) {
                        IfxSwipeActionCard(
                            cornerRadius = 26.dp,
                            swipeRightLabel = if (note.isPinned) swipeStrings.unpinStamp else swipeStrings.pinStamp,
                            swipeRightGlyph = IfxSwipeGlyph.PIN,
                            onSwipeRight = { onTogglePin(note.id) },
                            swipeLeftLabel = swipeStrings.deleteStamp,
                            swipeLeftGlyph = IfxSwipeGlyph.TRASH,
                            onSwipeLeft = { onDeleteNote(note.id) },
                            enableTilt = false,
                            showTopStamp = false
                        ) {
                            OfflineNotebookCard(
                                note = note,
                                appLanguage = appLanguage,
                                strings = strings,
                                isDarkTheme = isDarkTheme,
                                onClick = {
                                    editingNote = note
                                    isCreatingNew = false
                                },
                                onLongPress = { longPressedNote = note },
                                onTogglePin = { onTogglePin(note.id) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (showSectionHeaders) {
                        Text(
                            text = polishStrings.pinnedSectionHeader,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.2.sp,
                            color = mutedText,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        )
                        pinnedNotes.forEach { note -> RenderNotebookSwipeCard(note) }

                        if (unpinnedNotes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = polishStrings.allNotesSectionHeader,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.2.sp,
                                color = mutedText,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                            unpinnedNotes.forEach { note -> RenderNotebookSwipeCard(note) }
                        }
                    } else {
                        filteredNotes.forEach { note -> RenderNotebookSwipeCard(note) }
                    }
                }

                longPressedNote?.let { target ->
                    NotebookLongPressSheet(
                        note = target,
                        isDarkTheme = isDarkTheme,
                        onDismiss = { longPressedNote = null },
                        onTogglePin = { onTogglePin(target.id) },
                        onEdit = {
                            editingNote = target
                            isCreatingNew = false
                        },
                        onShare = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, target.title)
                                putExtra(Intent.EXTRA_TEXT, "${target.title}\n\n${target.content}")
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share note"))
                            }
                        },
                        onDelete = { onDeleteNote(target.id) }
                    )
                }
            }
        }

        if (isCreatingNew || editingNote != null) {
            NotebookEditorSheet(
                initialNote = editingNote,
                appLanguage = appLanguage,
                strings = strings,
                polishStrings = polishStrings,
                onDismiss = {
                    isCreatingNew = false
                    editingNote = null
                },
                onSave = { saved ->
                    onSaveNote(saved)
                    isCreatingNew = false
                    editingNote = null
                },
                onDelete = { id ->
                    onDeleteNote(id)
                    isCreatingNew = false
                    editingNote = null
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OfflineNotebookCard(
    note: NotebookEntry,
    appLanguage: AppLanguage,
    strings: IfxLocalizedStrings,
    isDarkTheme: Boolean = false,
    onClick: () -> Unit,
    onLongPress: () -> Unit = {},
    onTogglePin: () -> Unit
) {
    val cardBg = if (isDarkTheme) Color(0xFF171C19) else Color.White
    val primaryText = if (isDarkTheme) Color.White else IfxBlack
    val mutedText = if (isDarkTheme) NbMutedDark else NbMutedLight
    val softFill = if (isDarkTheme) NbSoftFillDark else NbSoftFillLight

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = cardBg,
        border = when {
            note.isPinned && isDarkTheme -> BorderStroke(1.8.dp, IfxLime)
            note.isPinned -> BorderStroke(1.8.dp, IfxBlack)
            isDarkTheme -> BorderStroke(1.2.dp, Color(0xFF2E3732))
            else -> BorderStroke(1.2.dp, Color(0xFFD5DBC8))
        },
        shadowElevation = if (isDarkTheme) 0.dp else 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongPress
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top metadata row: Lime-ring dot + inline "Auto · Spark" + "· 2m ago" + 44dp circular Pin icon button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    NotebookStatusDot(
                        isAuto = note.isAutoGenerated,
                        isDark = isDarkTheme,
                        size = 15.dp
                    )

                    val sourceLabel = if (note.isAutoGenerated) {
                        "${strings.autoBadge} · ${localizeKnownSparkTitle(note.sourceSparkTitle ?: "Spark", appLanguage)}"
                    } else {
                        strings.manualBadge
                    }

                    Text(
                        text = sourceLabel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Text(
                        text = "· ${formatRelativeTimeLocalized(note.updatedAtMillis, appLanguage, strings)}",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = mutedText,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 44dp accessible circular Pin toggle icon button
                val pinBg = when {
                    note.isPinned && isDarkTheme -> IfxLime
                    note.isPinned -> IfxBlack
                    else -> softFill
                }
                val pinIconTint = when {
                    note.isPinned && isDarkTheme -> IfxBlack
                    note.isPinned -> IfxLime
                    else -> primaryText
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .semantics {
                            contentDescription = if (note.isPinned) strings.pinnedState else strings.pinAction
                        }
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onTogglePin),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(pinBg),
                        contentAlignment = Alignment.Center
                    ) {
                        IfxSwipeGlyphIcon(
                            glyph = IfxSwipeGlyph.PIN,
                            tint = pinIconTint,
                            size = 17.dp
                        )
                    }
                }
            }

            // Title & Content Preview
            Text(
                text = note.title,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                letterSpacing = (-0.4).sp,
                color = primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = note.content,
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = mutedText,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Tag pills
            if (note.tags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .horizontalScroll(rememberScrollState())
                ) {
                    note.tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(softFill)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "#${localizeNotebookTag(tag, appLanguage)}",
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = mutedText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NotebookEditorSheet(
    initialNote: NotebookEntry?,
    appLanguage: AppLanguage,
    strings: IfxLocalizedStrings,
    polishStrings: NotebookPolishStrings,
    onDismiss: () -> Unit,
    onSave: (NotebookEntry) -> Unit,
    onDelete: (String) -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val sheetBg = if (isDark) NbCardBgDark else Color.White
    val primaryText = if (isDark) Color.White else IfxBlack
    val mutedText = if (isDark) NbMutedDark else NbMutedLight
    val softFill = if (isDark) NbSoftFillDark else NbSoftFillLight
    val iconCircleBg = if (isDark) Color(0xFF29312B) else Color.White
    val focusBorderColor = if (isDark) IfxLime else IfxBlack

    val isEditing = initialNote != null
    var title by rememberSaveable(initialNote?.id) { mutableStateOf(initialNote?.title ?: "") }
    var content by rememberSaveable(initialNote?.id) { mutableStateOf(initialNote?.content ?: "") }
    var tagsText by rememberSaveable(initialNote?.id, appLanguage) {
        mutableStateOf(
            initialNote?.tags
                ?.map { localizeNotebookTag(it, appLanguage) }
                ?.filter { it.isNotEmpty() }
                ?.joinToString(", ")
                ?: ""
        )
    }
    var isPinned by rememberSaveable(initialNote?.id) { mutableStateOf(initialNote?.isPinned ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickTags = remember { listOf("Deadline", "Study", "Personal", "Review", "Work", "Idea") }

    val saveCurrentNote: () -> Unit = {
        val titleError = validateNotebookTitleInput(title, appLanguage)
        val tagsError = validateNotebookTagsInput(tagsText, appLanguage)
        when {
            titleError != null -> validationError = titleError
            tagsError != null -> validationError = tagsError
            else -> {
                val cleanTitle = title.trim()
                val cleanContent = content.trim()
                val parsedTags = tagsText
                    .replace('،', ',')
                    .replace('、', ',')
                    .split(",")
                    .map { canonicalizeNotebookTag(it) }
                    .filter { it.isNotEmpty() }
                    .distinct()
                val now = System.currentTimeMillis()
                val entry = (initialNote ?: NotebookEntry(
                    id = "note_${now}",
                    title = cleanTitle,
                    content = cleanContent,
                    isAutoGenerated = false,
                    createdAtMillis = now
                )).copy(
                    title = cleanTitle,
                    content = cleanContent.ifBlank { cleanTitle },
                    tags = parsedTags,
                    isPinned = isPinned,
                    updatedAtMillis = now
                )
                onSave(entry)
            }
        }
    }

    validationError?.let { errorMessage ->
        AlertDialog(
            onDismissRequest = { validationError = null },
            containerColor = sheetBg,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = polishStrings.invalidInputDialogTitle,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    letterSpacing = (-0.4).sp,
                    color = primaryText
                )
            },
            text = {
                Text(
                    text = errorMessage,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    color = mutedText
                )
            },
            confirmButton = {
                Surface(
                    onClick = { validationError = null },
                    shape = CircleShape,
                    color = if (isDark) IfxLime else IfxBlack,
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = polishStrings.okButton,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = if (isDark) IfxBlack else IfxLime
                        )
                    }
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 4.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header: Title + Lime-dot status subtitle + 44dp Close circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isEditing) strings.editNoteTitle else strings.newNoteTitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp,
                        lineHeight = 31.sp,
                        letterSpacing = (-0.7).sp,
                        color = primaryText
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotebookStatusDot(
                            isAuto = true,
                            isDark = isDark,
                            size = 13.dp
                        )
                        val subtitleText = if (isEditing && initialNote != null) {
                            val stamp = formatSheetDateTime(initialNote.updatedAtMillis, appLanguage)
                            val origin = if (initialNote.isAutoGenerated) strings.nbFilterAutoSaved else strings.manualBadge
                            "$origin · $stamp"
                        } else {
                            polishStrings.savedOfflineHint
                        }
                        Text(
                            text = subtitleText,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .semantics { contentDescription = "Close" }
                        .clip(CircleShape)
                        .background(softFill)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    NotebookCloseCrossGlyph(tint = primaryText, modifier = Modifier.size(16.dp))
                }
            }

            // 2. Auto-Captured Source Banner Card (shown on Edit note when saved by a Spark)
            if (isEditing && initialNote?.isAutoGenerated == true && !initialNote.sourceSparkTitle.isNullOrBlank()) {
                val localizedSpark = localizeKnownSparkTitle(initialNote.sourceSparkTitle, appLanguage)
                val triggerLine = remember(initialNote.content, localizedSpark) {
                    extractTriggerSummaryOrNull(initialNote.content)
                        ?: polishStrings.savedAutomaticallyBy(localizedSpark)
                }
                val isEmailSpark = initialNote.sourceSparkId?.contains("email", ignoreCase = true) == true ||
                    initialNote.sourceSparkTitle.contains("email", ignoreCase = true) ||
                    initialNote.sourceSparkTitle.contains("mail", ignoreCase = true)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(softFill)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(IfxBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        NotebookSourceGlyph(
                            isEmail = isEmailSpark,
                            tint = IfxLime,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${polishStrings.capturedByPrefix} ${localizedSpark.uppercase(Locale.forLanguageTag(appLanguage.code))}",
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = triggerLine,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            color = primaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Title Soft Field
            NotebookSoftInputField(
                label = strings.noteTitleLabel,
                value = title,
                onValueChange = { title = it },
                placeholder = polishStrings.titlePlaceholder,
                singleLine = true,
                minHeight = 54.dp,
                cornerRadius = 20.dp,
                softFill = softFill,
                primaryText = primaryText,
                mutedText = mutedText,
                focusBorderColor = focusBorderColor,
                textWeight = FontWeight.Bold
            )

            // 4. Details Soft Multiline Field
            NotebookSoftInputField(
                label = strings.noteDetailsLabel,
                value = content,
                onValueChange = { content = it },
                placeholder = polishStrings.detailsPlaceholder,
                singleLine = false,
                minHeight = 128.dp,
                cornerRadius = 22.dp,
                softFill = softFill,
                primaryText = primaryText,
                mutedText = mutedText,
                focusBorderColor = focusBorderColor,
                textWeight = FontWeight.Medium
            )

            // 5. Tags Section:
            //    - New note: "Tags — tap to add" with 2-row wrapping FlowRow of 6 quick-toggle pills (lime + check when selected)
            //    - Edit note: Clean editable "Tags" soft input field (plus existing custom tags preserved)
            if (!isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = polishStrings.tagsTapToAdd,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = mutedText
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val currentCanonicalTags = tagsText
                            .replace('،', ',')
                            .replace('、', ',')
                            .split(",")
                            .map { canonicalizeNotebookTag(it) }
                            .filter { it.isNotEmpty() }

                        quickTags.forEach { preset ->
                            val localizedPreset = localizeNotebookTag(preset, appLanguage)
                            val hasTag = currentCanonicalTags.any { it.equals(preset, ignoreCase = true) }
                            Surface(
                                onClick = {
                                    val next = if (hasTag) {
                                        currentCanonicalTags.filterNot { it.equals(preset, ignoreCase = true) }
                                    } else {
                                        currentCanonicalTags + preset
                                    }
                                    tagsText = next.joinToString(", ") { localizeNotebookTag(it, appLanguage) }
                                },
                                shape = CircleShape,
                                color = if (hasTag) IfxLime else softFill,
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (hasTag) {
                                        NotebookCheckGlyph(
                                            tint = IfxBlack,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "#$localizedPreset",
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = if (hasTag) IfxBlack else primaryText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                NotebookSoftInputField(
                    label = strings.noteTagsLabel,
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    placeholder = polishStrings.tagsPlaceholder,
                    singleLine = true,
                    minHeight = 54.dp,
                    cornerRadius = 20.dp,
                    softFill = softFill,
                    primaryText = primaryText,
                    mutedText = mutedText,
                    focusBorderColor = focusBorderColor,
                    textWeight = FontWeight.Bold
                )
            }

            // 6. Pin to top Card Row with Custom Pill Toggle Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(softFill)
                    .clickable(role = Role.Switch) { isPinned = !isPinned }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(iconCircleBg),
                    contentAlignment = Alignment.Center
                ) {
                    IfxSwipeGlyphIcon(
                        glyph = IfxSwipeGlyph.PIN,
                        tint = primaryText,
                        size = 19.dp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.pinToTopLabel,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = primaryText
                    )
                    Text(
                        text = polishStrings.pinKeepsFirst,
                        fontFamily = Inter,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = mutedText
                    )
                }

                NotebookPinToggleSwitch(
                    checked = isPinned,
                    isDark = isDark
                )
            }

            // 7. Bottom Actions:
            //    - New note: "Add a title to save" helper when empty + Full-width 54dp "Save offline" pill
            //    - Edit note: Dual row [Soft Red Delete pill] + [Black/Lime Save offline pill]
            val canSave = title.isNotBlank()
            if (!isEditing) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!canSave) {
                        Text(
                            text = polishStrings.addTitleToSave,
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )
                    }

                    Surface(
                        onClick = saveCurrentNote,
                        enabled = canSave,
                        shape = CircleShape,
                        color = when {
                            canSave && isDark -> IfxLime
                            canSave -> IfxBlack
                            isDark -> NbDisabledFillDark
                            else -> NbDisabledFillLight
                        },
                        shadowElevation = if (canSave && !isDark) 6.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.saveOfflineButton,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = when {
                                    canSave && isDark -> IfxBlack
                                    canSave -> IfxLime
                                    else -> mutedText
                                }
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val deleteBg = if (isDark) NbDeleteBgDark else NbDeleteBgLight
                    val deleteFg = if (isDark) NbDeleteFgDark else NbDeleteFgLight

                    Surface(
                        onClick = { initialNote?.let { onDelete(it.id) } },
                        shape = CircleShape,
                        color = deleteBg,
                        modifier = Modifier
                            .weight(0.85f)
                            .height(54.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            IfxSwipeGlyphIcon(
                                glyph = IfxSwipeGlyph.TRASH,
                                tint = deleteFg,
                                size = 18.dp
                            )
                            Text(
                                text = strings.deleteShort,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = deleteFg,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        onClick = saveCurrentNote,
                        enabled = canSave,
                        shape = CircleShape,
                        color = when {
                            canSave && isDark -> IfxLime
                            canSave -> IfxBlack
                            isDark -> NbDisabledFillDark
                            else -> NbDisabledFillLight
                        },
                        shadowElevation = if (canSave && !isDark) 6.dp else 0.dp,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.saveOfflineButton,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp,
                                color = when {
                                    canSave && isDark -> IfxBlack
                                    canSave -> IfxLime
                                    else -> mutedText
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotebookSoftInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    minHeight: Dp,
    cornerRadius: Dp,
    softFill: Color,
    primaryText: Color,
    mutedText: Color,
    focusBorderColor: Color,
    textWeight: FontWeight
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerRadius)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = mutedText
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clip(shape)
                .background(softFill)
                .then(
                    if (focused) {
                        Modifier.border(1.8.dp, focusBorderColor, shape)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 18.dp, vertical = 15.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = mutedText
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else 8,
                textStyle = TextStyle(
                    fontFamily = Inter,
                    fontWeight = textWeight,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = primaryText
                ),
                cursorBrush = SolidColor(focusBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
    }
}

@Composable
private fun NotebookPinToggleSwitch(
    checked: Boolean,
    isDark: Boolean
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            checked && isDark -> IfxLime
            checked -> IfxBlack
            isDark -> NbTrackOffDark
            else -> NbTrackOffLight
        },
        animationSpec = tween(180),
        label = "pinSwitchTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            checked && isDark -> IfxBlack
            checked -> IfxLime
            else -> Color.White
        },
        animationSpec = tween(180),
        label = "pinSwitchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = tween(180),
        label = "pinSwitchOffset"
    )

    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(24.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun NotebookStatusDot(
    isAuto: Boolean,
    isDark: Boolean,
    size: Dp
) {
    val outerColor = when {
        isAuto -> IfxLime
        isDark -> Color(0xFF333B36)
        else -> Color(0xFFDCE3D0)
    }
    val innerColor = when {
        isAuto -> IfxBlack
        isDark -> NbMutedDark
        else -> NbMutedLight
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(outerColor),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.44f)
                .clip(CircleShape)
                .background(innerColor)
        )
    }
}

@Composable
private fun NotebookCloseCrossGlyph(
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
private fun NotebookCheckGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.16f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.78f)
            lineTo(w * 0.86f, h * 0.24f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun NotebookSourceGlyph(
    isEmail: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (isEmail) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.12f, h * 0.22f),
                size = Size(w * 0.76f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                style = stroke
            )
            val flap = Path().apply {
                moveTo(w * 0.16f, h * 0.28f)
                lineTo(w * 0.50f, h * 0.54f)
                lineTo(w * 0.84f, h * 0.28f)
            }
            drawPath(flap, tint, style = stroke)
        } else {
            val star = Path().apply {
                moveTo(w * 0.50f, h * 0.10f)
                quadraticTo(w * 0.54f, h * 0.46f, w * 0.90f, h * 0.50f)
                quadraticTo(w * 0.54f, h * 0.54f, w * 0.50f, h * 0.90f)
                quadraticTo(w * 0.46f, h * 0.54f, w * 0.10f, h * 0.50f)
                quadraticTo(w * 0.46f, h * 0.46f, w * 0.50f, h * 0.10f)
                close()
            }
            drawPath(star, tint, style = stroke)
        }
    }
}

private fun formatSheetDateTime(timestampMillis: Long, language: AppLanguage): String {
    val locale = when (language) {
        AppLanguage.TURKISH -> Locale("tr", "TR")
        AppLanguage.GERMAN -> Locale.GERMAN
        AppLanguage.SPANISH -> Locale("es", "ES")
        AppLanguage.FRENCH -> Locale.FRENCH
        AppLanguage.ITALIAN -> Locale.ITALIAN
        AppLanguage.PORTUGUESE -> Locale("pt", "BR")
        AppLanguage.ARABIC -> Locale("ar", "SA")
        AppLanguage.JAPANESE -> Locale.JAPANESE
        AppLanguage.RUSSIAN -> Locale("ru", "RU")
        AppLanguage.ENGLISH -> Locale.ENGLISH
    }
    return runCatching {
        SimpleDateFormat("d MMM · HH:mm", locale).format(Date(timestampMillis))
    }.getOrElse {
        SimpleDateFormat("d MMM · HH:mm", Locale.ENGLISH).format(Date(timestampMillis))
    }
}

private fun extractTriggerSummaryOrNull(content: String): String? {
    val line = content.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.startsWith("Trigger:", ignoreCase = true) }
        ?: return null
    val cleaned = line.substringAfter(":").trim().removeSuffix(".")
    if (cleaned.isBlank()) return null
    return cleaned.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
}
