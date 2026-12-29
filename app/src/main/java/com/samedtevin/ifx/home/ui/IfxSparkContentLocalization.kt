package com.samedtevin.ifx.home.ui

import com.samedtevin.ifx.engine.SparkStepTag
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.engine.parseRuleDate
import java.text.SimpleDateFormat

data class IfxBuilderAndDetailStrings(
    val save: String,
    val saved: String,
    val reset: String,
    val startBadge: String,
    val ifLabel: String,
    val thenDoLabel: String,
    val andDoLabel: String,
    val checkLabel: String,
    val triggerRole: String,
    val actionRole: String,
    val conditionRole: String,
    val passedTag: String,
    val fixInputTag: String,
    val aiCreate: String,
    val addStep: String,
    val dryRun: String,
    val testing: String,
    val editNode: String,
    val deleteNode: String,
    val deleteEdge: String,
    val done: String,
    val createWithAi: String,
    val deleteSpark: String,
    val dryRunPassedTitle: String,
    val dryRunPassedBody: String,
    val dryRunIssuesTitle: String,
    val dryRunIssuesBody: String,
    val fixNode: String,
    val gotIt: String,
    val dismiss: String,
    val visualBuilderTitle: String,
    val visualBuilderSub: String,
    val createOwnSparkBtn: String,
    val byIfxInputsTag: String,
    val byYouBuilderTag: String,
    // Detail page
    val byIfx: String,
    val byYou: String,
    val runWord: String,
    val runsWord: String,
    val connected: String,
    val connect: String,
    val aboutThisSpark: String,
    val runNow: String,
    val runningNow: String,
    val openBuilderBtn: String,
    val openGoogleCalendar: String,
    // Service names
    val serviceCalendar: String,
    val serviceNotebook: String,
    val serviceSchedule: String,
    val serviceNotification: String,
    val serviceFocus: String
)

fun builderStringsForLanguage(language: AppLanguage): IfxBuilderAndDetailStrings = when (language) {
    AppLanguage.ENGLISH -> IfxBuilderAndDetailStrings(
        save = "Save",
        saved = "Saved",
        reset = "↺ Reset",
        startBadge = "Start",
        ifLabel = "If",
        thenDoLabel = "Then do",
        andDoLabel = "And do",
        checkLabel = "Check",
        triggerRole = "Trigger",
        actionRole = "Action",
        conditionRole = "Condition",
        passedTag = "✓ Passed",
        fixInputTag = "Fix input",
        aiCreate = "AI Create",
        addStep = "+ Step",
        dryRun = "Dry-run",
        testing = "Testing...",
        editNode = "Edit node",
        deleteNode = "⌫ Delete",
        deleteEdge = "⌫ Delete edge",
        done = "Done",
        createWithAi = "Create with AI",
        deleteSpark = "Delete Spark",
        dryRunPassedTitle = "Dry-run passed",
        dryRunPassedBody = "All steps and inputs are valid and ready to run.",
        dryRunIssuesTitle = "Dry-run found issues",
        dryRunIssuesBody = "Fix these inputs before running or saving this Spark:",
        fixNode = "Fix node",
        gotIt = "Got it",
        dismiss = "Dismiss",
        visualBuilderTitle = "Visual Builder",
        visualBuilderSub = "Customize ifx Sparks or build and fully edit your own flows.",
        createOwnSparkBtn = "+ Create Your Own Spark",
        byIfxInputsTag = "BY IFX · CUSTOMIZE INPUTS",
        byYouBuilderTag = "BY YOU · FULL BUILDER",
        byIfx = "by ifx",
        byYou = "by You",
        runWord = "run",
        runsWord = "runs",
        connected = "Connected",
        connect = "Connect",
        aboutThisSpark = "About this Spark",
        runNow = "▶ Run Now",
        runningNow = "Running…",
        openBuilderBtn = "Builder  →",
        openGoogleCalendar = "Open Google Calendar  ↗",
        serviceCalendar = "Calendar",
        serviceNotebook = "Notebook",
        serviceSchedule = "Schedule",
        serviceNotification = "Notification",
        serviceFocus = "Focus / DND"
    )

    AppLanguage.TURKISH -> IfxBuilderAndDetailStrings(
        save = "Kaydet",
        saved = "Kaydedildi",
        reset = "↺ Sıfırla",
        startBadge = "Başlangıç",
        ifLabel = "Eğer",
        thenDoLabel = "Yap",
        andDoLabel = "Ve yap",
        checkLabel = "Kontrol et",
        triggerRole = "Tetikleyici",
        actionRole = "Eylem",
        conditionRole = "Koşul",
        passedTag = "✓ Geçti",
        fixInputTag = "Girdiyi düzelt",
        aiCreate = "AI Oluştur",
        addStep = "+ Adım",
        dryRun = "Test Et",
        testing = "Test ediliyor...",
        editNode = "Düzenle",
        deleteNode = "⌫ Sil",
        deleteEdge = "⌫ Bağı sil",
        done = "Tamam",
        createWithAi = "AI ile oluştur",
        deleteSpark = "Spark'ı Sil",
        dryRunPassedTitle = "Test başarılı",
        dryRunPassedBody = "Tüm adımlar ve girdiler geçerli ve çalışmaya hazır.",
        dryRunIssuesTitle = "Testte sorun bulundu",
        dryRunIssuesBody = "Çalıştırmadan veya kaydetmeden önce şu girdileri düzeltin:",
        fixNode = "Adımı düzelt",
        gotIt = "Tamam",
        dismiss = "Kapat",
        visualBuilderTitle = "Görsel Oluşturucu",
        visualBuilderSub = "ifx Spark'larını özelleştirin veya kendi akışlarınızı oluşturun.",
        createOwnSparkBtn = "+ Kendi Spark'ını Oluştur",
        byIfxInputsTag = "IFX · GİRDİLERİ ÖZELLEŞTİR",
        byYouBuilderTag = "SENİN · TAM EDİTÖR",
        byIfx = "ifx tarafından",
        byYou = "Senin tarafından",
        runWord = "çalışma",
        runsWord = "çalışma",
        connected = "Bağlı",
        connect = "Bağla",
        aboutThisSpark = "Bu Spark hakkında",
        runNow = "▶ Şimdi Çalıştır",
        runningNow = "Çalışıyor…",
        openBuilderBtn = "Oluşturucu  →",
        openGoogleCalendar = "Google Takvim'i Aç  ↗",
        serviceCalendar = "Takvim",
        serviceNotebook = "Defter",
        serviceSchedule = "Zamanlama",
        serviceNotification = "Bildirim",
        serviceFocus = "Odak / Rahatsız Etme"
    )

    AppLanguage.ARABIC -> IfxBuilderAndDetailStrings(
        save = "حفظ",
        saved = "محفوظ",
        reset = "↺ إعادة ضبط",
        startBadge = "البداية",
        ifLabel = "إذا",
        thenDoLabel = "ثم نفّذ",
        andDoLabel = "وأيضاً",
        checkLabel = "تحقّق",
        triggerRole = "مُشغِّل",
        actionRole = "إجراء",
        conditionRole = "شرط",
        passedTag = "✓ نجح",
        fixInputTag = "صحّح الإدخال",
        aiCreate = "إنشاء ذكي",
        addStep = "+ خطوة",
        dryRun = "اختبار",
        testing = "جارٍ الاختبار...",
        editNode = "تعديل",
        deleteNode = "⌫ حذف",
        deleteEdge = "⌫ حذف الرابط",
        done = "تم",
        createWithAi = "إنشاء بالذكاء الاصطناعي",
        deleteSpark = "حذف Spark",
        dryRunPassedTitle = "نجح الاختبار",
        dryRunPassedBody = "جميع الخطوات والمدخلات صالحة وجاهزة للتشغيل.",
        dryRunIssuesTitle = "عُثر على مشكلات",
        dryRunIssuesBody = "يرجى تصحيح المدخلات التالية قبل التشغيل أو الحفظ:",
        fixNode = "تصحيح الخطوة",
        gotIt = "حسناً",
        dismiss = "إغلاق",
        visualBuilderTitle = "المُنشئ المرئي",
        visualBuilderSub = "خصّص تدفقات ifx أو أنشئ تدفقاتك الخاصة بالكامل.",
        createOwnSparkBtn = "+ أنشئ Spark خاصاً بك",
        byIfxInputsTag = "من IFX · تخصيص المدخلات",
        byYouBuilderTag = "منك · تحرير كامل",
        byIfx = "بواسطة ifx",
        byYou = "بواسطتك",
        runWord = "تشغيل",
        runsWord = "تشغيلات",
        connected = "مفعّل",
        connect = "تفعيل",
        aboutThisSpark = "حول هذا الـ Spark",
        runNow = "▶ تشغيل الآن",
        runningNow = "جارٍ التشغيل…",
        openBuilderBtn = "المُنشئ  ←",
        openGoogleCalendar = "فتح تقويم Google  ↗",
        serviceCalendar = "التقويم",
        serviceNotebook = "المفكرة",
        serviceSchedule = "الجدول",
        serviceNotification = "إشعار",
        serviceFocus = "تركيز"
    )

    AppLanguage.GERMAN -> IfxBuilderAndDetailStrings(
        save = "Speichern",
        saved = "Gespeichert",
        reset = "↺ Zurücksetzen",
        startBadge = "Start",
        ifLabel = "Wenn",
        thenDoLabel = "Dann",
        andDoLabel = "Und",
        checkLabel = "Prüfen",
        triggerRole = "Auslöser",
        actionRole = "Aktion",
        conditionRole = "Bedingung",
        passedTag = "✓ OK",
        fixInputTag = "Prüfen",
        aiCreate = "KI-Erstellen",
        addStep = "+ Schritt",
        dryRun = "Testlauf",
        testing = "Teste...",
        editNode = "Bearbeiten",
        deleteNode = "⌫ Löschen",
        deleteEdge = "⌫ Kante löschen",
        done = "Fertig",
        createWithAi = "Mit KI erstellen",
        deleteSpark = "Spark löschen",
        dryRunPassedTitle = "Testlauf bestanden",
        dryRunPassedBody = "Alle Schritte und Eingaben sind gültig und startbereit.",
        dryRunIssuesTitle = "Probleme gefunden",
        dryRunIssuesBody = "Bitte korrigiere diese Eingaben vor dem Speichern:",
        fixNode = "Korrigieren",
        gotIt = "Verstanden",
        dismiss = "Schließen",
        visualBuilderTitle = "Visueller Editor",
        visualBuilderSub = "Passe IFX-Sparks an oder baue eigene Abläufe.",
        createOwnSparkBtn = "+ Eigenen Spark erstellen",
        byIfxInputsTag = "VON IFX · EINGABEN ANPASSEN",
        byYouBuilderTag = "VON DIR · VOLLER EDITOR",
        byIfx = "von ifx",
        byYou = "von dir",
        runWord = "Lauf",
        runsWord = "Läufe",
        connected = "Verbunden",
        connect = "Verbinden",
        aboutThisSpark = "Über diesen Spark",
        runNow = "▶ Jetzt starten",
        runningNow = "Läuft…",
        openBuilderBtn = "Editor  →",
        openGoogleCalendar = "Google Kalender öffnen  ↗",
        serviceCalendar = "Kalender",
        serviceNotebook = "Notizbuch",
        serviceSchedule = "Zeitplan",
        serviceNotification = "Mitteilung",
        serviceFocus = "Fokus / BNS"
    )

    AppLanguage.SPANISH -> IfxBuilderAndDetailStrings(
        save = "Guardar",
        saved = "Guardado",
        reset = "↺ Reiniciar",
        startBadge = "Inicio",
        ifLabel = "Si",
        thenDoLabel = "Haz",
        andDoLabel = "Y haz",
        checkLabel = "Comprobar",
        triggerRole = "Disparador",
        actionRole = "Acción",
        conditionRole = "Condición",
        passedTag = "✓ Correcto",
        fixInputTag = "Revisar",
        aiCreate = "Crear con IA",
        addStep = "+ Paso",
        dryRun = "Probar",
        testing = "Probando...",
        editNode = "Editar",
        deleteNode = "⌫ Eliminar",
        deleteEdge = "⌫ Borrar unión",
        done = "Listo",
        createWithAi = "Crear con IA",
        deleteSpark = "Eliminar Spark",
        dryRunPassedTitle = "Prueba superada",
        dryRunPassedBody = "Todos los pasos y datos son válidos y están listos.",
        dryRunIssuesTitle = "Problemas detectados",
        dryRunIssuesBody = "Corrige estos campos antes de ejecutar o guardar:",
        fixNode = "Corregir",
        gotIt = "Entendido",
        dismiss = "Cerrar",
        visualBuilderTitle = "Editor Visual",
        visualBuilderSub = "Personaliza Sparks de ifx o crea tus propios flujos.",
        createOwnSparkBtn = "+ Crear mi propio Spark",
        byIfxInputsTag = "DE IFX · AJUSTAR DATOS",
        byYouBuilderTag = "TUYO · EDITOR COMPLETO",
        byIfx = "por ifx",
        byYou = "por ti",
        runWord = "ejecución",
        runsWord = "ejecuciones",
        connected = "Conectado",
        connect = "Conectar",
        aboutThisSpark = "Sobre este Spark",
        runNow = "▶ Ejecutar ahora",
        runningNow = "Ejecutando…",
        openBuilderBtn = "Editor  →",
        openGoogleCalendar = "Abrir Google Calendar  ↗",
        serviceCalendar = "Calendario",
        serviceNotebook = "Cuaderno",
        serviceSchedule = "Horario",
        serviceNotification = "Notificación",
        serviceFocus = "Enfoque"
    )

    AppLanguage.FRENCH -> IfxBuilderAndDetailStrings(
        save = "Enregistrer",
        saved = "Enregistré",
        reset = "↺ Réinitialiser",
        startBadge = "Début",
        ifLabel = "Si",
        thenDoLabel = "Faire",
        andDoLabel = "Et faire",
        checkLabel = "Vérifier",
        triggerRole = "Déclencheur",
        actionRole = "Action",
        conditionRole = "Condition",
        passedTag = "✓ Validé",
        fixInputTag = "À corriger",
        aiCreate = "Créer IA",
        addStep = "+ Étape",
        dryRun = "Tester",
        testing = "Test...",
        editNode = "Modifier",
        deleteNode = "⌫ Supprimer",
        deleteEdge = "⌫ Suppr. lien",
        done = "OK",
        createWithAi = "Créer avec l'IA",
        deleteSpark = "Supprimer le Spark",
        dryRunPassedTitle = "Test réussi",
        dryRunPassedBody = "Toutes les étapes et entrées sont valides.",
        dryRunIssuesTitle = "Problèmes détectés",
        dryRunIssuesBody = "Corrigez ces champs avant d'exécuter ou d'enregistrer :",
        fixNode = "Corriger",
        gotIt = "Compris",
        dismiss = "Fermer",
        visualBuilderTitle = "Éditeur Visuel",
        visualBuilderSub = "Personnalisez les Sparks ifx ou créez vos propres flux.",
        createOwnSparkBtn = "+ Créer mon propre Spark",
        byIfxInputsTag = "PAR IFX · PARAMÈTRES",
        byYouBuilderTag = "PAR VOUS · ÉDITEUR COMPLET",
        byIfx = "par ifx",
        byYou = "par vous",
        runWord = "exécution",
        runsWord = "exécutions",
        connected = "Connecté",
        connect = "Connecter",
        aboutThisSpark = "À propos de ce Spark",
        runNow = "▶ Exécuter",
        runningNow = "En cours…",
        openBuilderBtn = "Éditeur  →",
        openGoogleCalendar = "Ouvrir Google Agenda  ↗",
        serviceCalendar = "Agenda",
        serviceNotebook = "Carnet",
        serviceSchedule = "Horaire",
        serviceNotification = "Notification",
        serviceFocus = "Concentration"
    )

    AppLanguage.ITALIAN -> IfxBuilderAndDetailStrings(
        save = "Salva",
        saved = "Salvato",
        reset = "↺ Ripristina",
        startBadge = "Inizio",
        ifLabel = "Se",
        thenDoLabel = "Fai",
        andDoLabel = "E fai",
        checkLabel = "Controlla",
        triggerRole = "Trigger",
        actionRole = "Azione",
        conditionRole = "Condizione",
        passedTag = "✓ Valido",
        fixInputTag = "Correggi",
        aiCreate = "Crea con IA",
        addStep = "+ Passo",
        dryRun = "Prova",
        testing = "Verifica...",
        editNode = "Modifica",
        deleteNode = "⌫ Elimina",
        deleteEdge = "⌫ Rimuovi arco",
        done = "Fatto",
        createWithAi = "Crea con IA",
        deleteSpark = "Elimina Spark",
        dryRunPassedTitle = "Prova superata",
        dryRunPassedBody = "Tutti i passaggi e i parametri sono validi.",
        dryRunIssuesTitle = "Problemi rilevati",
        dryRunIssuesBody = "Correggi questi campi prima di salvare o avviare:",
        fixNode = "Correggi",
        gotIt = "Capito",
        dismiss = "Chiudi",
        visualBuilderTitle = "Editor Visivo",
        visualBuilderSub = "Personalizza gli Spark ifx o crea i tuoi flussi.",
        createOwnSparkBtn = "+ Crea il tuo Spark",
        byIfxInputsTag = "DI IFX · PERSONALIZZA DATI",
        byYouBuilderTag = "TUO · EDITOR COMPLETO",
        byIfx = "da ifx",
        byYou = "da te",
        runWord = "esecuzione",
        runsWord = "esecuzioni",
        connected = "Connesso",
        connect = "Connetti",
        aboutThisSpark = "Informazioni su questo Spark",
        runNow = "▶ Avvia ora",
        runningNow = "In esecuzione…",
        openBuilderBtn = "Editor  →",
        openGoogleCalendar = "Apri Google Calendar  ↗",
        serviceCalendar = "Calendario",
        serviceNotebook = "Taccuino",
        serviceSchedule = "Orario",
        serviceNotification = "Notifica",
        serviceFocus = "Concentrazione"
    )

    AppLanguage.PORTUGUESE -> IfxBuilderAndDetailStrings(
        save = "Salvar",
        saved = "Salvo",
        reset = "↺ Redefinir",
        startBadge = "Início",
        ifLabel = "Se",
        thenDoLabel = "Faça",
        andDoLabel = "E faça",
        checkLabel = "Verificar",
        triggerRole = "Gatilho",
        actionRole = "Ação",
        conditionRole = "Condição",
        passedTag = "✓ Aprovado",
        fixInputTag = "Corrigir",
        aiCreate = "Criar com IA",
        addStep = "+ Passo",
        dryRun = "Testar",
        testing = "Testando...",
        editNode = "Editar",
        deleteNode = "⌫ Excluir",
        deleteEdge = "⌫ Excluir ligação",
        done = "Concluir",
        createWithAi = "Criar com IA",
        deleteSpark = "Excluir Spark",
        dryRunPassedTitle = "Teste aprovado",
        dryRunPassedBody = "Todos os passos e entradas são válidos.",
        dryRunIssuesTitle = "Problemas encontrados",
        dryRunIssuesBody = "Corrija estes campos antes de executar ou salvar:",
        fixNode = "Corrigir",
        gotIt = "Entendi",
        dismiss = "Fechar",
        visualBuilderTitle = "Editor Visual",
        visualBuilderSub = "Personalize Sparks da ifx ou crie seus próprios fluxos.",
        createOwnSparkBtn = "+ Criar meu próprio Spark",
        byIfxInputsTag = "POR IFX · AJUSTAR ENTRADAS",
        byYouBuilderTag = "POR VOCÊ · EDITOR COMPLETO",
        byIfx = "por ifx",
        byYou = "por você",
        runWord = "execução",
        runsWord = "execuções",
        connected = "Conectado",
        connect = "Conectar",
        aboutThisSpark = "Sobre este Spark",
        runNow = "▶ Executar agora",
        runningNow = "Executando…",
        openBuilderBtn = "Editor  →",
        openGoogleCalendar = "Abrir Google Agenda  ↗",
        serviceCalendar = "Agenda",
        serviceNotebook = "Caderno",
        serviceSchedule = "Horário",
        serviceNotification = "Notificação",
        serviceFocus = "Foco"
    )

    AppLanguage.RUSSIAN -> IfxBuilderAndDetailStrings(
        save = "Сохранить",
        saved = "Сохранено",
        reset = "↺ Сброс",
        startBadge = "Старт",
        ifLabel = "Если",
        thenDoLabel = "Тогда",
        andDoLabel = "И еще",
        checkLabel = "Проверить",
        triggerRole = "Триггер",
        actionRole = "Действие",
        conditionRole = "Условие",
        passedTag = "✓ Пройдено",
        fixInputTag = "Исправить",
        aiCreate = "Создать с ИИ",
        addStep = "+ Шаг",
        dryRun = "Проверка",
        testing = "Проверка...",
        editNode = "Изменить",
        deleteNode = "⌫ Удалить",
        deleteEdge = "⌫ Удал. связь",
        done = "Готово",
        createWithAi = "Создать с ИИ",
        deleteSpark = "Удалить Spark",
        dryRunPassedTitle = "Проверка пройдена",
        dryRunPassedBody = "Все шаги и параметры корректны и готовы к запуску.",
        dryRunIssuesTitle = "Найдены ошибки",
        dryRunIssuesBody = "Исправьте эти поля перед запуском или сохранением:",
        fixNode = "Исправить",
        gotIt = "Понятно",
        dismiss = "Закрыть",
        visualBuilderTitle = "Конструктор",
        visualBuilderSub = "Настройте Spark от ifx или создайте свой сценарий.",
        createOwnSparkBtn = "+ Создать свой Spark",
        byIfxInputsTag = "ОТ IFX · НАСТРОЙКА ПОЛЕЙ",
        byYouBuilderTag = "ВАШ · ПОЛНЫЙ РЕДАКТОР",
        byIfx = "от ifx",
        byYou = "от вас",
        runWord = "запуск",
        runsWord = "запусков",
        connected = "Подключено",
        connect = "Подключить",
        aboutThisSpark = "Об этом Spark",
        runNow = "▶ Запустить",
        runningNow = "Выполняется…",
        openBuilderBtn = "Конструктор  →",
        openGoogleCalendar = "Открыть Google Календарь  ↗",
        serviceCalendar = "Календарь",
        serviceNotebook = "Блокнот",
        serviceSchedule = "Расписание",
        serviceNotification = "Уведомление",
        serviceFocus = "Фокус"
    )

    AppLanguage.JAPANESE -> IfxBuilderAndDetailStrings(
        save = "保存",
        saved = "保存済み",
        reset = "↺ リセット",
        startBadge = "開始",
        ifLabel = "もし",
        thenDoLabel = "実行する",
        andDoLabel = "さらに実行",
        checkLabel = "確認",
        triggerRole = "トリガー",
        actionRole = "アクション",
        conditionRole = "条件",
        passedTag = "✓ 合格",
        fixInputTag = "要修正",
        aiCreate = "AI作成",
        addStep = "+ ステップ",
        dryRun = "テスト実行",
        testing = "テスト中...",
        editNode = "編集",
        deleteNode = "⌫ 削除",
        deleteEdge = "⌫ 接続を削除",
        done = "完了",
        createWithAi = "AIで作成",
        deleteSpark = "Sparkを削除",
        dryRunPassedTitle = "テスト成功",
        dryRunPassedBody = "すべてのステップと入力が有効で実行可能です。",
        dryRunIssuesTitle = "入力エラーが見つかりました",
        dryRunIssuesBody = "実行または保存する前に以下を修正してください：",
        fixNode = "修正する",
        gotIt = "了解",
        dismiss = "閉じる",
        visualBuilderTitle = "ビジュアルビルダー",
        visualBuilderSub = "公式Sparkの調整や独自のフロー作成が行えます。",
        createOwnSparkBtn = "+ 自分のSparkを作成",
        byIfxInputsTag = "IFX公式 · 入力のカスタマイズ",
        byYouBuilderTag = "作成済み · フル編集",
        byIfx = "ifx 公式",
        byYou = "あなた",
        runWord = "回実行",
        runsWord = "回実行",
        connected = "有効",
        connect = "有効にする",
        aboutThisSpark = "このSparkについて",
        runNow = "▶ 今すぐ実行",
        runningNow = "実行中…",
        openBuilderBtn = "ビルダー  →",
        openGoogleCalendar = "Google カレンダーを開く  ↗",
        serviceCalendar = "カレンダー",
        serviceNotebook = "ノートブック",
        serviceSchedule = "スケジュール",
        serviceNotification = "通知",
        serviceFocus = "集中モード"
    )
}

fun localizeBuilderNodeLabel(
    rawLabel: String,
    b: IfxBuilderAndDetailStrings,
    language: AppLanguage
): String = when (rawLabel) {
    "AI Step" -> IfxText.AI_STEP.of(language)
    "If" -> b.ifLabel
    "Then do" -> b.thenDoLabel
    "And do" -> b.andDoLabel
    "Check" -> b.checkLabel
    else -> rawLabel
}

fun localizeBuilderRoleTag(rawRole: String, b: IfxBuilderAndDetailStrings): String = when (rawRole) {
    "Trigger" -> b.triggerRole
    "Action" -> b.actionRole
    "Condition" -> b.conditionRole
    else -> rawRole
}

fun localizeServiceName(rawService: String, b: IfxBuilderAndDetailStrings): String = when (rawService) {
    "Calendar" -> b.serviceCalendar
    "Notebook" -> b.serviceNotebook
    "Schedule" -> b.serviceSchedule
    "Notification" -> b.serviceNotification
    "Focus / DND" -> b.serviceFocus
    else -> rawService
}

private data class OfficialSparkTranslation(
    val title: String,
    val about: String,
    val triggerTemplate: String,
    val actionTemplates: List<String>
)

private fun officialSparkTranslation(sparkId: String, language: AppLanguage): OfficialSparkTranslation? {
    if (language == AppLanguage.ENGLISH) return null
    return when (sparkId) {
        "deadline_email" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Son Tarih E-postası",
                "Gelen kutunuzdaki son tarih içeren e-postaları izler ve otomatik olarak Takvim ile Defter'e kaydeder.",
                "\"{keyword}\" içeren e-posta geldiğinde",
                listOf("Takvim hatırlatıcısı ekle ({lead_time})", "Özeti Defter'e kaydet")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "بريد المواعيد النهائية",
                "يراقب بريدك الوارد لرسائل المواعيد النهائية ويحفظها تلقائياً في التقويم والمفكرة.",
                "وصول بريد يحتوي على \"{keyword}\"",
                listOf("إضافة تذكير للتقويم ({lead_time})", "حفظ الملخص في المفكرة")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Fristen-E-Mail",
                "Erkennt E-Mails mit Fristen im Posteingang und speichert sie automatisch in Kalender und Notizbuch.",
                "E-Mail enthält \"{keyword}\"",
                listOf("Kalender-Erinnerung ({lead_time})", "Zusammenfassung im Notizbuch speichern")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Correo de Entrega",
                "Detecta correos con fechas límite y los guarda automáticamente en tu Calendario y Cuaderno.",
                "Llega un correo con \"{keyword}\"",
                listOf("Añadir recordatorio al Calendario ({lead_time})", "Guardar resumen en el Cuaderno")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "E-mail d'Échéance",
                "Surveille les e-mails contenant une date limite et les enregistre dans l'Agenda et le Carnet.",
                "Un e-mail arrive contenant \"{keyword}\"",
                listOf("Ajouter un rappel à l'Agenda ({lead_time})", "Enregistrer le résumé dans le Carnet")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Email di Scadenza",
                "Controlla le email con scadenze in arrivo e le salva automaticamente in Calendario e Taccuino.",
                "Arriva un'email contenente \"{keyword}\"",
                listOf("Aggiungi promemoria in Calendario ({lead_time})", "Salva riepilogo nel Taccuino")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "E-mail de Prazo",
                "Monitora e-mails com prazos na caixa de entrada e salva automaticamente na Agenda e no Caderno.",
                "Chega um e-mail contendo \"{keyword}\"",
                listOf("Adicionar lembrete na Agenda ({lead_time})", "Salvar resumo no Caderno")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Письмо о дедлайне",
                "Отслеживает письма со сроками сдачи и автоматически сохраняет их в Календарь и Блокнот.",
                "Приходит письмо со словом «{keyword}»",
                listOf("Напоминание в Календарь ({lead_time})", "Сохранить сводку в Блокнот")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "締切メール自動登録",
                "受信トレイの締切メールを検知し、カレンダーとノートブックに自動保存します。",
                "「{keyword}」を含むメールを受信",
                listOf("カレンダーに通知を追加（{lead_time}）", "要約をノートブックに保存")
            )
            AppLanguage.ENGLISH -> null
        }

        "morning_briefing" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Sabah Özeti",
                "Yaklaşan etkinlikleriniz ve önceliklerinizle kısa bir sabah özeti bildirimi gönderir.",
                "Saat {time} olduğunda ({repeat})",
                listOf("Günlük özet bildirimi gönder")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "موجز الصباح",
                "يرسل إشعاراً صباحياً موجزاً بأهم المواعيد والأولويات القادمة.",
                "عند الساعة {time} ({repeat})",
                listOf("إرسال إشعار الموجز اليومي")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Morgen-Briefing",
                "Sendet eine kurze Übersicht mit anstehenden Terminen und Prioritäten.",
                "Um {time} ({repeat})",
                listOf("Tägliches Briefing senden")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Resumen Matutino",
                "Envía una breve notificación con tus próximos eventos y prioridades del día.",
                "A las {time} ({repeat})",
                listOf("Enviar notificación de resumen diario")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Briefing du Matin",
                "Envoie une courte notification avec vos prochains événements et priorités.",
                "À {time} ({repeat})",
                listOf("Envoyer le briefing quotidien")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Briefing Mattutino",
                "Invia una breve notifica con i prossimi impegni e le priorità della giornata.",
                "Alle {time} ({repeat})",
                listOf("Invia notifica di riepilogo giornaliero")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Resumo da Manhã",
                "Envia uma notificação curta com seus próximos compromissos e prioridades.",
                "Às {time} ({repeat})",
                listOf("Enviar notificação do resumo diário")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Утренняя сводка",
                "Отправляет краткое уведомление с ближайшими событиями и приоритетами на день.",
                "В {time} ({repeat})",
                listOf("Отправить утреннюю сводку")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "モーニングブリーフィング",
                "今日の予定と優先事項をまとめた短い通知を毎朝届けます。",
                "{time} になったとき（{repeat}）",
                listOf("毎日のブリーフィング通知を送信")
            )
            AppLanguage.ENGLISH -> null
        }

        "routine_reminder" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Rutin Hatırlatıcı",
                "Günlük alışkanlıklarınız için tam zamanında bildirim gönderir — saati veya etkinliği istediğiniz zaman değiştirin.",
                "Saat {time} olduğunda",
                listOf("Hatırlatma gönder: \"{activity}\"")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "تذكير الروتين",
                "يذكّرك في الموعد المحدد بأي عادة يومية — غيّر الوقت أو النشاط متى شئت.",
                "عند الساعة {time}",
                listOf("إرسال تذكير: \"{activity}\"")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Routine-Erinnerung",
                "Erinnert dich pünktlich an tägliche Gewohnheiten — Zeit und Aktivität jederzeit anpassbar.",
                "Um {time}",
                listOf("Erinnerung senden: \"{activity}\"")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Recordatorio de Rutina",
                "Te avisa a tiempo para cualquier hábito diario — cambia la hora o actividad cuando quieras.",
                "A las {time}",
                listOf("Enviar recordatorio: \"{activity}\"")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Rappel de Routine",
                "Vous rappelle vos habitudes quotidiennes à l'heure choisie.",
                "À {time}",
                listOf("Envoyer un rappel : \"{activity}\"")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Promemoria Routine",
                "Ti ricorda puntualmente le tue abitudini quotidiane — cambia ora o attività quando vuoi.",
                "Alle {time}",
                listOf("Invia promemoria: \"{activity}\"")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Lembrete de Rotina",
                "Lembra você no horário certo de qualquer hábito diário.",
                "Às {time}",
                listOf("Enviar lembrete: \"{activity}\"")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Напоминание о привычке",
                "Напоминает о ежедневных делах по расписанию — меняйте время и занятие в любой момент.",
                "В {time}",
                listOf("Напомнить: «{activity}»")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "ルーティンリマインダー",
                "毎日の習慣を決まった時間に通知します。時間や内容はいつでも変更できます。",
                "{time} になったとき",
                listOf("リマインダーを送信：「{activity}」")
            )
            AppLanguage.ENGLISH -> null
        }

        "focus_session" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Odak Oturumu",
                "Seçtiğiniz saatte dikkat dağıtmayan bir çalışma bloğu başlatır ve bittiğinde haber verir.",
                "Saat {time} olduğunda",
                listOf("{duration} \"{label}\" oturumu başlat")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "جلسة تركيز",
                "يبدأ فترة عمل خالية من المشتتات في وقتك المفضل وينبهك عند انتهائها.",
                "عند الساعة {time}",
                listOf("بدء جلسة \"{label}\" لمدة {duration}")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Fokus-Sitzung",
                "Startet zur gewünschten Zeit einen ablenkungsfreien Fokusblock.",
                "Um {time}",
                listOf("{duration} „{label}“-Sitzung starten")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Sesión de Enfoque",
                "Inicia un bloque sin distracciones a tu hora preferida y te avisa al terminar.",
                "A las {time}",
                listOf("Iniciar sesión \"{label}\" de {duration}")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Session Focus",
                "Lance un créneau sans distraction à l'heure choisie et vous prévient à la fin.",
                "À {time}",
                listOf("Démarrer {duration} de \"{label}\"")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Sessione Focus",
                "Avvia un blocco senza distrazioni all'ora scelta e ti avvisa al termine.",
                "Alle {time}",
                listOf("Avvia sessione \"{label}\" ({duration})")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Sessão de Foco",
                "Inicia um bloco sem distrações no horário escolhido e avisa quando terminar.",
                "Às {time}",
                listOf("Iniciar sessão \"{label}\" de {duration}")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Фокус-сессия",
                "Запускает блок глубокой работы без отвлечений и уведомляет по завершении.",
                "В {time}",
                listOf("Начать сессию «{label}» ({duration})")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "集中セッション",
                "指定した時間に集中ブロックを開始し、終了時に通知します。",
                "{time} になったとき",
                listOf("{duration}の「{label}」セッションを開始")
            )
            AppLanguage.ENGLISH -> null
        }

        "meeting_headsup" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Toplantı Uyarısı",
                "Takvim etkinlikleri başlamadan önce sizi uyarır ve not almak için hızlı bir sayfa açar.",
                "{calendar} takvimdeki etkinlikten {lead_time}",
                listOf("Uyarı gönder ve hazırlık notu aç")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "تنبيه الاجتماعات",
                "ينبّهك قبل بدء مواعيد التقويم ويفتح ملاحظة سريعة لتدوين النقاط المهمة.",
                "يبدأ موعد {calendar} ({lead_time})",
                listOf("إرسال تنبيه وفتح ملاحظة تحضيرية")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Meeting-Hinweis",
                "Warnt dich rechtzeitig vor Kalenderterminen und legt eine schnelle Notiz an.",
                "{calendar}-Termin beginnt ({lead_time})",
                listOf("Hinweis senden & Notiz öffnen")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Aviso de Reunión",
                "Te avisa antes de tus eventos del Calendario y abre una nota rápida.",
                "Evento de {calendar} ({lead_time})",
                listOf("Enviar aviso y abrir nota")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Rappel de Réunion",
                "Vous alerte avant le début d'un événement et ouvre une note rapide.",
                "Événement {calendar} ({lead_time})",
                listOf("Envoyer une alerte et ouvrir une note")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Avviso Riunione",
                "Ti avvisa prima degli eventi in Calendario e apre una nota rapida.",
                "Evento {calendar} ({lead_time})",
                listOf("Invia avviso e apri nota")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Aviso de Reunião",
                "Avisa antes dos eventos da Agenda começarem e abre uma nota rápida.",
                "Evento {calendar} ({lead_time})",
                listOf("Enviar aviso e abrir nota")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Напоминание о встрече",
                "Предупреждает перед началом событий Календаря и открывает быструю заметку.",
                "Событие ({calendar}) — {lead_time}",
                listOf("Отправить уведомление и открыть заметку")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "ミーティング事前通知",
                "予定が始まる前に通知し、メモ用のクイックノートを用意します。",
                "{calendar}の予定開始（{lead_time}）",
                listOf("事前通知を送り準備ノートを開く")
            )
            AppLanguage.ENGLISH -> null
        }

        "weekly_review" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Haftalık Değerlendirme",
                "Tamamlanan görevlerinizi derler ve Defter'inize düzenli bir haftalık özet kaydeder.",
                "Her {day} saat {time}",
                listOf("Haftalık özeti Defter'e kaydet")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "المراجعة الأسبوعية",
                "يجمع مهامك المنجزة ويحفظ ملخصاً أسبوعياً منظماً في المفكرة.",
                "كل {day} الساعة {time}",
                listOf("حفظ الملخص الأسبوعي في المفكرة")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Wochenrückblick",
                "Fasst deine erledigten Aufgaben zusammen und speichert sie im Notizbuch.",
                "Jeden {day} um {time}",
                listOf("Wochenübersicht im Notizbuch speichern")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Revisión Semanal",
                "Recopila tus tareas completadas y guarda un resumen semanal en tu Cuaderno.",
                "Cada {day} a las {time}",
                listOf("Guardar resumen semanal en el Cuaderno")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Bilan Hebdomadaire",
                "Compile vos tâches terminées et enregistre un bilan propre dans votre Carnet.",
                "Chaque {day} à {time}",
                listOf("Enregistrer le bilan hebdomadaire dans le Carnet")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Riepilogo Settimanale",
                "Raccoglie le attività completate e salva un riepilogo pulito nel Taccuino.",
                "Ogni {day} alle {time}",
                listOf("Salva riepilogo settimanale nel Taccuino")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Revisão Semanal",
                "Reúne suas tarefas concluídas e salva um resumo semanal no Caderno.",
                "Todo(a) {day} às {time}",
                listOf("Salvar resumo semanal no Caderno")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Итоги недели",
                "Собирает выполненные задачи и сохраняет аккуратную сводку недели в Блокнот.",
                "Каждое ({day}) в {time}",
                listOf("Сохранить итоги недели в Блокнот")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "週次レビュー",
                "完了したタスクをまとめ、ノートブックに週次サマリーを保存します。",
                "毎週{day} {time}",
                listOf("週次サマリーをノートブックに保存")
            )
            AppLanguage.ENGLISH -> null
        }

        "night_winddown" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Gece Rahatlaması",
                "Yarına dinlenmiş ve düzenli başlamak için zamanında uykuya hazırlanmanızı hatırlatır.",
                "Saat {time} olduğunda",
                listOf("Hatırlat: \"{activity}\"")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "استرخاء المساء",
                "يذكّرك بالاستعداد للنوم في الوقت المناسب ليبدأ يومك التالي بنشاط وتنظيم.",
                "عند الساعة {time}",
                listOf("تذكير: \"{activity}\"")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Abendroutine",
                "Erinnert dich rechtzeitig ans Abschalten für einen erholsamen Start in den nächsten Tag.",
                "Um {time}",
                listOf("Erinnern: „{activity}“")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Descanso Nocturno",
                "Te recuerda desconectar a tiempo para empezar mañana descansado y organizado.",
                "A las {time}",
                listOf("Recordar: \"{activity}\"")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Détente du Soir",
                "Vous rappelle de déconnecter à l'heure pour bien démarrer le lendemain.",
                "À {time}",
                listOf("Rappeler : \"{activity}\"")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Relax Serale",
                "Ti ricorda di staccare in orario per iniziare domani riposato e organizzato.",
                "Alle {time}",
                listOf("Ricorda: \"{activity}\"")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Descanso Noturno",
                "Lembra você de desacelerar na hora certa para começar o amanhã descansado.",
                "Às {time}",
                listOf("Lembrar: \"{activity}\"")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Вечерний отдых",
                "Напоминает вовремя подготовиться ко сну, чтобы начать завтрашний день бодро.",
                "В {time}",
                listOf("Напомнить: «{activity}»")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "ナイトルーティン",
                "翌朝をすっきり迎えるために、就寝前の準備を時間通りにリマインドします。",
                "{time} になったとき",
                listOf("リマインド：「{activity}」")
            )
            AppLanguage.ENGLISH -> null
        }

        "receipt_tracker" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Fiş Takipçisi",
                "Gelen kutunuzdaki alışveriş onaylarını yakalar ve Defter'inize düzenli şekilde kaydeder.",
                "\"{keyword}\" içeren e-posta geldiğinde",
                listOf("\"{folder}\" Defterine kayıt ekle")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "متتبّع الإيصالات",
                "يلتقط رسائل تأكيد الشراء في بريدك ويسجلها بانتظام في المفكرة.",
                "وصول بريد يحتوي على \"{keyword}\"",
                listOf("تسجيل في مفكرة \"{folder}\"")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Beleg-Tracker",
                "Erfasst Kaufbestätigungen im Posteingang und protokolliert sie ordentlich im Notizbuch.",
                "E-Mail enthält \"{keyword}\"",
                listOf("Eintrag im Notizbuch „{folder}“ speichern")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Control de Recibos",
                "Detecta confirmaciones de compra en tu correo y las registra en tu Cuaderno.",
                "Llega un correo con \"{keyword}\"",
                listOf("Guardar en el Cuaderno \"{folder}\"")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Suivi des Reçus",
                "Repère vos confirmations d'achat et les archive proprement dans votre Carnet.",
                "Un e-mail arrive contenant \"{keyword}\"",
                listOf("Archiver dans le Carnet \"{folder}\"")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Traccia Ricevute",
                "Rileva le conferme d'acquisto nella posta e le registra in ordine nel Taccuino.",
                "Arriva un'email contenente \"{keyword}\"",
                listOf("Registra nel Taccuino \"{folder}\"")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Rastreador de Recibos",
                "Identifica confirmações de compra no e-mail e registra tudo no Caderno.",
                "Chega um e-mail contendo \"{keyword}\"",
                listOf("Registrar no Caderno \"{folder}\"")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Учёт чеков",
                "Находит подтверждения покупок в почте и аккуратно записывает их в Блокнот.",
                "Приходит письмо со словом «{keyword}»",
                listOf("Записать в Блокнот «{folder}»")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "レシート記録",
                "購入確認メールを検出し、ノートブックに自動で整理・記録します。",
                "「{keyword}」を含むメールを受信",
                listOf("「{folder}」ノートに記録")
            )
            AppLanguage.ENGLISH -> null
        }

        "bill_due_alert" -> when (language) {
            AppLanguage.TURKISH -> OfficialSparkTranslation(
                "Fatura Hatırlatıcı",
                "Gelen kutunuzdaki yaklaşan faturaları tespit eder ve son ödeme tarihinden önce hatırlatır.",
                "\"{keyword}\" içeren e-posta geldiğinde",
                listOf("Hatırlatma gönder ({lead_time})")
            )
            AppLanguage.ARABIC -> OfficialSparkTranslation(
                "تنبيه الفواتير",
                "يرصد الفواتير القادمة في بريدك الوارد ويذكّرك قبل موعد الاستحقاق.",
                "وصول بريد يحتوي على \"{keyword}\"",
                listOf("إرسال تذكير ({lead_time})")
            )
            AppLanguage.GERMAN -> OfficialSparkTranslation(
                "Rechnungs-Alarm",
                "Erkennt anstehende Rechnungen im Posteingang und erinnert dich vor Fälligkeit.",
                "E-Mail enthält \"{keyword}\"",
                listOf("Erinnerung senden ({lead_time})")
            )
            AppLanguage.SPANISH -> OfficialSparkTranslation(
                "Alerta de Facturas",
                "Detecta facturas próximas en tu correo y te avisa antes del vencimiento.",
                "Llega un correo con \"{keyword}\"",
                listOf("Enviar recordatorio ({lead_time})")
            )
            AppLanguage.FRENCH -> OfficialSparkTranslation(
                "Alerte Factures",
                "Repère les factures à venir dans vos e-mails et vous prévient avant l'échéance.",
                "Un e-mail arrive contenant \"{keyword}\"",
                listOf("Envoyer un rappel ({lead_time})")
            )
            AppLanguage.ITALIAN -> OfficialSparkTranslation(
                "Avviso Bollette",
                "Individua le fatture in scadenza nelle email e ti avvisa prima della data limite.",
                "Arriva un'email contenente \"{keyword}\"",
                listOf("Invia promemoria ({lead_time})")
            )
            AppLanguage.PORTUGUESE -> OfficialSparkTranslation(
                "Alerta de Contas",
                "Identifica faturas próximas no e-mail e lembra você antes do vencimento.",
                "Chega um e-mail contendo \"{keyword}\"",
                listOf("Enviar lembrete ({lead_time})")
            )
            AppLanguage.RUSSIAN -> OfficialSparkTranslation(
                "Оплата счетов",
                "Находит письма о счетах и заранее напоминает до срока оплаты.",
                "Приходит письмо со словом «{keyword}»",
                listOf("Напомнить ({lead_time})")
            )
            AppLanguage.JAPANESE -> OfficialSparkTranslation(
                "請求期限アラート",
                "受信トレイの請求メールを見つけ、支払期限の前に通知します。",
                "「{keyword}」を含むメールを受信",
                listOf("リマインダーを送信（{lead_time}）")
            )
            AppLanguage.ENGLISH -> null
        }

        else -> null
    }
}

fun SparkEditableParam.localizedLabel(language: AppLanguage): String {
    if (language == AppLanguage.ENGLISH) return label
    return when (label) {
        "Keyword" -> when (language) {
            AppLanguage.TURKISH -> "Anahtar kelime"
            AppLanguage.ARABIC -> "الكلمة المفتاحية"
            AppLanguage.GERMAN -> "Stichwort"
            AppLanguage.SPANISH -> "Palabra clave"
            AppLanguage.FRENCH -> "Mot-clé"
            AppLanguage.ITALIAN -> "Parola chiave"
            AppLanguage.PORTUGUESE -> "Palavra-chave"
            AppLanguage.RUSSIAN -> "Ключевое слово"
            AppLanguage.JAPANESE -> "キーワード"
            AppLanguage.ENGLISH -> label
        }
        "Reminder", "Alert before" -> when (language) {
            AppLanguage.TURKISH -> "Hatırlatma"
            AppLanguage.ARABIC -> "التذكير"
            AppLanguage.GERMAN -> "Erinnerung"
            AppLanguage.SPANISH -> "Recordatorio"
            AppLanguage.FRENCH -> "Rappel"
            AppLanguage.ITALIAN -> "Promemoria"
            AppLanguage.PORTUGUESE -> "Lembrete"
            AppLanguage.RUSSIAN -> "Напоминание"
            AppLanguage.JAPANESE -> "リマインド"
            AppLanguage.ENGLISH -> label
        }
        "Time", "Start time", "Bedtime" -> when (language) {
            AppLanguage.TURKISH -> "Saat"
            AppLanguage.ARABIC -> "الوقت"
            AppLanguage.GERMAN -> "Uhrzeit"
            AppLanguage.SPANISH -> "Hora"
            AppLanguage.FRENCH -> "Heure"
            AppLanguage.ITALIAN -> "Ora"
            AppLanguage.PORTUGUESE -> "Horário"
            AppLanguage.RUSSIAN -> "Время"
            AppLanguage.JAPANESE -> "時刻"
            AppLanguage.ENGLISH -> label
        }
        "Repeat" -> when (language) {
            AppLanguage.TURKISH -> "Tekrar"
            AppLanguage.ARABIC -> "التكرار"
            AppLanguage.GERMAN -> "Wiederholung"
            AppLanguage.SPANISH -> "Repetir"
            AppLanguage.FRENCH -> "Répétition"
            AppLanguage.ITALIAN -> "Ripeti"
            AppLanguage.PORTUGUESE -> "Repetir"
            AppLanguage.RUSSIAN -> "Повтор"
            AppLanguage.JAPANESE -> "繰り返し"
            AppLanguage.ENGLISH -> label
        }
        "Activity", "Session" -> when (language) {
            AppLanguage.TURKISH -> "Etkinlik"
            AppLanguage.ARABIC -> "النشاط"
            AppLanguage.GERMAN -> "Aktivität"
            AppLanguage.SPANISH -> "Actividad"
            AppLanguage.FRENCH -> "Activité"
            AppLanguage.ITALIAN -> "Attività"
            AppLanguage.PORTUGUESE -> "Atividade"
            AppLanguage.RUSSIAN -> "Занятие"
            AppLanguage.JAPANESE -> "内容"
            AppLanguage.ENGLISH -> label
        }
        "Duration" -> when (language) {
            AppLanguage.TURKISH -> "Süre"
            AppLanguage.ARABIC -> "المدة"
            AppLanguage.GERMAN -> "Dauer"
            AppLanguage.SPANISH -> "Duración"
            AppLanguage.FRENCH -> "Durée"
            AppLanguage.ITALIAN -> "Durata"
            AppLanguage.PORTUGUESE -> "Duração"
            AppLanguage.RUSSIAN -> "Длительность"
            AppLanguage.JAPANESE -> "時間"
            AppLanguage.ENGLISH -> label
        }
        "Day" -> when (language) {
            AppLanguage.TURKISH -> "Gün"
            AppLanguage.ARABIC -> "اليوم"
            AppLanguage.GERMAN -> "Tag"
            AppLanguage.SPANISH -> "Día"
            AppLanguage.FRENCH -> "Jour"
            AppLanguage.ITALIAN -> "Giorno"
            AppLanguage.PORTUGUESE -> "Dia"
            AppLanguage.RUSSIAN -> "День"
            AppLanguage.JAPANESE -> "曜日"
            AppLanguage.ENGLISH -> label
        }
        "Calendar" -> builderStringsForLanguage(language).serviceCalendar
        "Notebook" -> builderStringsForLanguage(language).serviceNotebook
        else -> label
    }
}

private val minutesBefore = Regex("""\d{1,3} min before""")

private operator fun Regex.contains(text: String): Boolean = matches(text)

fun localizePresetParamValue(raw: String, language: AppLanguage): String {
    if (language == AppLanguage.ENGLISH) return raw
    return when (raw) {
        "1 hour before" -> when (language) {
            AppLanguage.TURKISH -> "1 saat önce"
            AppLanguage.ARABIC -> "قبل ساعة"
            AppLanguage.GERMAN -> "1 Std. vorher"
            AppLanguage.SPANISH -> "1 hora antes"
            AppLanguage.FRENCH -> "1 h avant"
            AppLanguage.ITALIAN -> "1 ora prima"
            AppLanguage.PORTUGUESE -> "1 hora antes"
            AppLanguage.RUSSIAN -> "за 1 час"
            AppLanguage.JAPANESE -> "1時間前"
            AppLanguage.ENGLISH -> raw
        }
        "1 day before" -> when (language) {
            AppLanguage.TURKISH -> "1 gün önce"
            AppLanguage.ARABIC -> "قبل يوم واحد"
            AppLanguage.GERMAN -> "1 Tag vorher"
            AppLanguage.SPANISH -> "1 día antes"
            AppLanguage.FRENCH -> "1 jour avant"
            AppLanguage.ITALIAN -> "1 giorno prima"
            AppLanguage.PORTUGUESE -> "1 dia antes"
            AppLanguage.RUSSIAN -> "за 1 день"
            AppLanguage.JAPANESE -> "1日前"
            AppLanguage.ENGLISH -> raw
        }
        "2 days before" -> when (language) {
            AppLanguage.TURKISH -> "2 gün önce"
            AppLanguage.ARABIC -> "قبل يومين"
            AppLanguage.GERMAN -> "2 Tage vorher"
            AppLanguage.SPANISH -> "2 días antes"
            AppLanguage.FRENCH -> "2 jours avant"
            AppLanguage.ITALIAN -> "2 giorni prima"
            AppLanguage.PORTUGUESE -> "2 dias antes"
            AppLanguage.RUSSIAN -> "за 2 дня"
            AppLanguage.JAPANESE -> "2日前"
            AppLanguage.ENGLISH -> raw
        }
        "3 days before" -> when (language) {
            AppLanguage.TURKISH -> "3 gün önce"
            AppLanguage.ARABIC -> "قبل 3 أيام"
            AppLanguage.GERMAN -> "3 Tage vorher"
            AppLanguage.SPANISH -> "3 días antes"
            AppLanguage.FRENCH -> "3 jours avant"
            AppLanguage.ITALIAN -> "3 giorni prima"
            AppLanguage.PORTUGUESE -> "3 dias antes"
            AppLanguage.RUSSIAN -> "за 3 дня"
            AppLanguage.JAPANESE -> "3日前"
            AppLanguage.ENGLISH -> raw
        }
        in minutesBefore -> {
            val mins = raw.substringBefore(" ")
            when (language) {
                AppLanguage.TURKISH -> "$mins dk önce"
                AppLanguage.ARABIC -> "قبل $mins د"
                AppLanguage.GERMAN -> "$mins Min. vorher"
                AppLanguage.SPANISH -> "$mins min antes"
                AppLanguage.FRENCH -> "$mins min avant"
                AppLanguage.ITALIAN -> "$mins min prima"
                AppLanguage.PORTUGUESE -> "$mins min antes"
                AppLanguage.RUSSIAN -> "за $mins мин"
                AppLanguage.JAPANESE -> "${mins}分前"
                AppLanguage.ENGLISH -> raw
            }
        }
        "Daily" -> when (language) {
            AppLanguage.TURKISH -> "Her gün"
            AppLanguage.ARABIC -> "يومياً"
            AppLanguage.GERMAN -> "Täglich"
            AppLanguage.SPANISH -> "Diario"
            AppLanguage.FRENCH -> "Tous les jours"
            AppLanguage.ITALIAN -> "Ogni giorno"
            AppLanguage.PORTUGUESE -> "Diariamente"
            AppLanguage.RUSSIAN -> "Ежедневно"
            AppLanguage.JAPANESE -> "毎日"
            AppLanguage.ENGLISH -> raw
        }
        "Weekdays" -> when (language) {
            AppLanguage.TURKISH -> "Hafta içi"
            AppLanguage.ARABIC -> "أيام الأسبوع"
            AppLanguage.GERMAN -> "Werktags"
            AppLanguage.SPANISH -> "Entre semana"
            AppLanguage.FRENCH -> "Jours ouvrés"
            AppLanguage.ITALIAN -> "Giorni feriali"
            AppLanguage.PORTUGUESE -> "Dias úteis"
            AppLanguage.RUSSIAN -> "По будням"
            AppLanguage.JAPANESE -> "平日"
            AppLanguage.ENGLISH -> raw
        }
        "Weekends" -> when (language) {
            AppLanguage.TURKISH -> "Hafta sonu"
            AppLanguage.ARABIC -> "عطلة الأسبوع"
            AppLanguage.GERMAN -> "Wochenende"
            AppLanguage.SPANISH -> "Fines de semana"
            AppLanguage.FRENCH -> "Week-ends"
            AppLanguage.ITALIAN -> "Fine settimana"
            AppLanguage.PORTUGUESE -> "Fins de semana"
            AppLanguage.RUSSIAN -> "По выходным"
            AppLanguage.JAPANESE -> "週末"
            AppLanguage.ENGLISH -> raw
        }
        "Sunday" -> when (language) {
            AppLanguage.TURKISH -> "Pazar"
            AppLanguage.ARABIC -> "الأحد"
            AppLanguage.GERMAN -> "Sonntag"
            AppLanguage.SPANISH -> "Domingo"
            AppLanguage.FRENCH -> "Dimanche"
            AppLanguage.ITALIAN -> "Domenica"
            AppLanguage.PORTUGUESE -> "Domingo"
            AppLanguage.RUSSIAN -> "Воскресенье"
            AppLanguage.JAPANESE -> "日曜日"
            AppLanguage.ENGLISH -> raw
        }
        "Go to school" -> when (language) {
            AppLanguage.TURKISH -> "Okula git"
            AppLanguage.ARABIC -> "الذهاب إلى الجامعة"
            AppLanguage.GERMAN -> "Zur Uni gehen"
            AppLanguage.SPANISH -> "Ir a clase"
            AppLanguage.FRENCH -> "Aller en cours"
            AppLanguage.ITALIAN -> "Andare a lezione"
            AppLanguage.PORTUGUESE -> "Ir para a aula"
            AppLanguage.RUSSIAN -> "Пойти на учёбу"
            AppLanguage.JAPANESE -> "学校へ行く"
            AppLanguage.ENGLISH -> raw
        }
        "Deep Work" -> when (language) {
            AppLanguage.TURKISH -> "Derin Çalışma"
            AppLanguage.ARABIC -> "عمل عميق"
            AppLanguage.GERMAN -> "Fokusarbeit"
            AppLanguage.SPANISH -> "Trabajo profundo"
            AppLanguage.FRENCH -> "Travail profond"
            AppLanguage.ITALIAN -> "Lavoro intenso"
            AppLanguage.PORTUGUESE -> "Foco profundo"
            AppLanguage.RUSSIAN -> "Глубокая работа"
            AppLanguage.JAPANESE -> "ディープワーク"
            AppLanguage.ENGLISH -> raw
        }
        "Prepare for sleep" -> when (language) {
            AppLanguage.TURKISH -> "Uykuya hazırlan"
            AppLanguage.ARABIC -> "الاستعداد للنوم"
            AppLanguage.GERMAN -> "Schlafenszeit vorbereiten"
            AppLanguage.SPANISH -> "Prepararse para dormir"
            AppLanguage.FRENCH -> "Se préparer à dormir"
            AppLanguage.ITALIAN -> "Prepararsi a dormire"
            AppLanguage.PORTUGUESE -> "Preparar para dormir"
            AppLanguage.RUSSIAN -> "Подготовка ко сну"
            AppLanguage.JAPANESE -> "就寝の準備"
            AppLanguage.ENGLISH -> raw
        }
        "Primary" -> when (language) {
            AppLanguage.TURKISH -> "Birincil"
            AppLanguage.ARABIC -> "الرئيسي"
            AppLanguage.GERMAN -> "Hauptkalender"
            AppLanguage.SPANISH -> "Principal"
            AppLanguage.FRENCH -> "Principal"
            AppLanguage.ITALIAN -> "Principale"
            AppLanguage.PORTUGUESE -> "Principal"
            AppLanguage.RUSSIAN -> "Основной"
            AppLanguage.JAPANESE -> "メイン"
            AppLanguage.ENGLISH -> raw
        }
        "Work" -> IfxText.CALENDAR_WORK.of(language)
        "University" -> when (language) {
            AppLanguage.TURKISH -> "Üniversite"
            AppLanguage.ARABIC -> "الجامعة"
            AppLanguage.GERMAN -> "Universität"
            AppLanguage.SPANISH -> "Universidad"
            AppLanguage.FRENCH -> "Université"
            AppLanguage.ITALIAN -> "Università"
            AppLanguage.PORTUGUESE -> "Universidade"
            AppLanguage.RUSSIAN -> "Университет"
            AppLanguage.JAPANESE -> "大学"
            AppLanguage.ENGLISH -> raw
        }
        "Expenses" -> when (language) {
            AppLanguage.TURKISH -> "Harcamalar"
            AppLanguage.ARABIC -> "المصروفات"
            AppLanguage.GERMAN -> "Ausgaben"
            AppLanguage.SPANISH -> "Gastos"
            AppLanguage.FRENCH -> "Dépenses"
            AppLanguage.ITALIAN -> "Spese"
            AppLanguage.PORTUGUESE -> "Despesas"
            AppLanguage.RUSSIAN -> "Расходы"
            AppLanguage.JAPANESE -> "経費"
            AppLanguage.ENGLISH -> raw
        }
        else -> parseRuleDate(raw)?.let { SimpleDateFormat("d MMM yyyy", language.toJavaLocale()).format(it.time) } ?: raw
    }
}

private fun interpolateLocalized(template: String, params: List<SparkEditableParam>, language: AppLanguage): String {
    var result = template
    params.forEach { param ->
        val displayVal = localizePresetParamValue(param.value, language).ifBlank { "…" }
        result = result.replace("{${param.key}}", displayVal)
    }
    return result
}

fun SparkRoutineItem.localizedTitle(language: AppLanguage): String {
    if (!isOfficial) return title
    return officialSparkTranslation(id, language)?.title ?: title
}

fun SparkRoutineItem.localizedAbout(language: AppLanguage): String {
    if (!isOfficial) return about
    return officialSparkTranslation(id, language)?.about ?: about
}

fun SparkRoutineItem.localizedTriggerText(language: AppLanguage): String {
    if (!isOfficial) return resolvedTriggerText()
    val tr = officialSparkTranslation(id, language) ?: return resolvedTriggerText()
    return interpolateLocalized(tr.triggerTemplate, params, language)
}

fun SparkRoutineItem.localizedActions(language: AppLanguage): List<String> {
    if (!isOfficial) return resolvedActions().map { SparkStepTag.strip(it) }
    val tr = officialSparkTranslation(id, language) ?: return resolvedActions()
    return tr.actionTemplates.map { interpolateLocalized(it, params, language) }
}

fun localizeKnownSparkTitle(rawTitle: String, language: AppLanguage): String {
    if (language == AppLanguage.ENGLISH) return rawTitle
    val mappedId = when (rawTitle) {
        "Deadline Email" -> "deadline_email"
        "Morning Briefing" -> "morning_briefing"
        "Routine Reminder" -> "routine_reminder"
        "Focus Session" -> "focus_session"
        "Meeting Heads-Up" -> "meeting_headsup"
        "Weekly Review" -> "weekly_review"
        "Night Wind-Down" -> "night_winddown"
        "Receipt Tracker" -> "receipt_tracker"
        "Bill Due Alert" -> "bill_due_alert"
        else -> return rawTitle
    }
    return officialSparkTranslation(mappedId, language)?.title ?: rawTitle
}

