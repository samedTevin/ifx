package com.samedtevin.ifx.home.ui

import com.samedtevin.ifx.data.AppLanguage

/**
 * Short texts that do not belong to one of the large text tables. Every text needs all ten
 * languages, or it does not compile. `{0}`, `{1}` … are replaced by the arguments of [of].
 */
internal enum class IfxText(
    val en: String,
    private val tr: String,
    private val ar: String,
    private val de: String,
    private val es: String,
    private val fr: String,
    private val it: String,
    private val pt: String,
    private val ru: String,
    private val ja: String
) {
    // The floating ifx AI button
    NEED_A_HAND("Need a hand?", "Yardım mı lazım?", "تحتاج مساعدة؟", "Brauchst du Hilfe?", "¿Necesitas ayuda?", "Besoin d'aide ?", "Serve una mano?", "Precisa de ajuda?", "Нужна помощь?", "お困りですか？"),
    ASK_IFX_AI("Ask ifx AI.", "ifx AI'a sor.", "اسأل ifx AI.", "Frag ifx AI.", "Pregunta a ifx AI.", "Demandez à ifx AI.", "Chiedi a ifx AI.", "Pergunte ao ifx AI.", "Спросите ifx AI.", "ifx AIに聞いてね。"),
    AUTOMATE_A_ROUTINE("Automate a routine?", "Rutin mi kuracaksın?", "تريد أتمتة روتين؟", "Routine automatisieren?", "¿Automatizar una rutina?", "Automatiser une routine ?", "Automatizzare una routine?", "Automatizar uma rotina?", "Автоматизировать рутину?", "ルーティンを自動化？"),
    DRAFT_A_SPARK("Draft a Spark.", "Spark oluştur.", "أنشئ Spark.", "Erstell einen Spark.", "Crea un Spark.", "Créez un Spark.", "Crea uno Spark.", "Crie um Spark.", "Создайте Spark.", "Sparkを作ろう。"),
    WANT_DARK_MODE("Want Dark Mode?", "Karanlık mod mu?", "تبديل الوضع الداكن؟", "Dunkelmodus?", "¿Modo oscuro?", "Mode sombre ?", "Tema scuro?", "Modo escuro?", "Тёмная тема?", "ダークモード？"),
    JUST_ASK("Just ask.", "Söyle yeter.", "اطلب فقط.", "Sag's einfach.", "Solo pídelo.", "Il suffit de demander.", "Basta chiedere.", "É só pedir.", "Просто попросите.", "声をかけるだけ。"),
    CHECK_RECENT_RUNS("Check recent runs?", "Son çalışmalara bakalım mı?", "مراجعة آخر التشغيلات؟", "Letzte Läufe ansehen?", "¿Ver ejecuciones recientes?", "Voir les dernières exécutions ?", "Vedere le ultime esecuzioni?", "Ver execuções recentes?", "Посмотреть запуски?", "最近の実行を確認？"),
    SWITCH_LANGUAGE("Switch language?", "Dil mi değiştireceksin?", "تغيير اللغة؟", "Sprache wechseln?", "¿Cambiar idioma?", "Changer de langue ?", "Cambiare lingua?", "Mudar de idioma?", "Сменить язык?", "言語を切り替える？"),
    SAY_THE_WORD("Say the word.", "Hemen yapayım.", "أخبرني فقط.", "Sag einfach Bescheid.", "Solo dímelo.", "Dites-le-moi.", "Basta dirlo.", "É só falar.", "Только скажите.", "ひと言でOK。"),
    DRAG_TO_DOCK("Drag to an edge to dock", "Sabitlemek için kenara sürükle", "اسحب إلى الحافة للتثبيت", "Zum Andocken an den Rand ziehen", "Arrastra a un borde para fijar", "Glissez vers un bord pour ancrer", "Trascina al bordo per agganciare", "Arraste até a borda para fixar", "Перетащите к краю", "端にドラッグして固定"),
    HIDE_FOR_NOW("HIDE FOR NOW", "ŞİMDİLİK GİZLE", "إخفاء الآن", "VORERST AUSBLENDEN", "OCULTAR POR AHORA", "MASQUER POUR L'INSTANT", "NASCONDI PER ORA", "OCULTAR POR ENQUANTO", "ПОКА СКРЫТЬ", "今は非表示"),

    // Create with AI
    APPLY_WITH_AI("Apply with AI  →", "Yapay zeka ile uygula  →", "تطبيق بالذكاء الاصطناعي  ←", "Mit KI anwenden  →", "Aplicar con IA  →", "Appliquer avec l'IA  →", "Applica con l'IA  →", "Aplicar com IA  →", "Применить с ИИ  →", "AIで適用  →"),
    ADD_TO_IT("Add to it", "Üstüne ekle", "أضف إليه", "Ergänzen", "Añadir", "Ajouter", "Aggiungi", "Adicionar", "Дополнить", "追加する"),
    START_OVER("Start over", "Baştan başla", "ابدأ من جديد", "Neu anfangen", "Empezar de nuevo", "Recommencer", "Ricomincia", "Começar de novo", "Начать заново", "最初から"),
    CONTINUES_CHAT(
        "Remembers this chat",
        "Bu sohbeti hatırlıyor",
        "يتذكر هذه المحادثة",
        "Erinnert sich an diesen Chat",
        "Recuerda este chat",
        "Se souvient de cette discussion",
        "Ricorda questa chat",
        "Lembra desta conversa",
        "Помнит этот чат",
        "このチャットを覚えています"
    ),
    EDITING("Editing", "Düzenleniyor", "قيد التعديل", "Wird bearbeitet", "Editando", "Modification", "Modifica di", "Editando", "Редактируется", "編集中"),
    EDITING_PLACEHOLDER(
        "e.g. Change time to 8:00 AM, add a Notebook step, or delete this Spark",
        "örn. Saati 08:00 yap, Not Defteri adımı ekle veya bu Spark'ı sil",
        "مثال: غيّر الوقت إلى 8:00 صباحاً، أضف خطوة دفتر، أو احذف هذا Spark",
        "z. B. Uhrzeit auf 8:00 ändern, Notizbuch-Schritt hinzufügen oder diesen Spark löschen",
        "ej. Cambia la hora a las 8:00, añade un paso de Cuaderno o borra este Spark",
        "ex. Mets l'heure à 8h00, ajoute une étape Carnet ou supprime ce Spark",
        "es. Cambia l'orario alle 8:00, aggiungi un passaggio Taccuino o elimina questo Spark",
        "ex. Mude o horário para 8:00, adicione uma etapa de Caderno ou exclua este Spark",
        "напр. Поставь 8:00, добавь шаг с заметкой или удали этот Spark",
        "例：時刻を8:00に変更、ノートのステップを追加、このSparkを削除"
    ),
    BUILD_STEP_1("Step 1/3 · Understanding automation", "Adım 1/3 · İstek anlaşılıyor", "الخطوة 1/3 · فهم الأتمتة", "Schritt 1/3 · Automation verstehen", "Paso 1/3 · Entendiendo la automatización", "Étape 1/3 · Analyse de la demande", "Passaggio 1/3 · Analisi della richiesta", "Etapa 1/3 · Entendendo a automação", "Шаг 1/3 · Разбираем задачу", "ステップ 1/3 · 内容を理解中"),
    BUILD_STEP_2("Step 2/3 · Building Trigger & Actions", "Adım 2/3 · Tetikleyici ve eylemler kuruluyor", "الخطوة 2/3 · بناء المُشغّل والإجراءات", "Schritt 2/3 · Auslöser & Aktionen erstellen", "Paso 2/3 · Creando disparador y acciones", "Étape 2/3 · Déclencheur et actions", "Passaggio 2/3 · Trigger e azioni", "Etapa 2/3 · Criando gatilho e ações", "Шаг 2/3 · Триггер и действия", "ステップ 2/3 · トリガーとアクションを構築中"),
    BUILD_STEP_3("Step 3/3 · Validating workflow nodes", "Adım 3/3 · Akış adımları doğrulanıyor", "الخطوة 3/3 · التحقق من خطوات المسار", "Schritt 3/3 · Ablauf wird geprüft", "Paso 3/3 · Validando el flujo", "Étape 3/3 · Validation du flux", "Passaggio 3/3 · Verifica del flusso", "Etapa 3/3 · Validando o fluxo", "Шаг 3/3 · Проверяем сценарий", "ステップ 3/3 · フローを検証中"),
    CANNOT_BUILD_SPARK("Can't build that Spark", "Bu Spark oluşturulamadı", "لا يمكن إنشاء هذا Spark", "Dieser Spark geht nicht", "No se puede crear ese Spark", "Impossible de créer ce Spark", "Impossibile creare questo Spark", "Não dá para criar esse Spark", "Не удалось создать Spark", "このSparkは作成できません"),
    GOT_IT("Got it", "Tamam", "حسناً", "Verstanden", "Entendido", "Compris", "Ho capito", "Entendi", "Понятно", "OK"),
    NO_OPEN_SPARK_TO_DELETE("There is no active Spark open to delete.", "Silinecek açık bir Spark yok. Önce Oluşturucu'da bir Spark aç.", "لا يوجد Spark مفتوح لحذفه حالياً.", "Es ist kein Spark zum Löschen geöffnet.", "No hay ningún Spark abierto para borrar.", "Aucun Spark ouvert à supprimer.", "Non c'è nessuno Spark aperto da eliminare.", "Não há nenhum Spark aberto para excluir.", "Нет открытого Spark, который можно удалить.", "削除できるSparkが開かれていません。"),
    DELETE_SPARK_QUESTION("Delete \"{0}\"?", "\"{0}\" silinsin mi?", "هل تريد حذف \"{0}\"؟", "\"{0}\" löschen?", "¿Eliminar \"{0}\"?", "Supprimer « {0} » ?", "Eliminare \"{0}\"?", "Excluir \"{0}\"?", "Удалить \"{0}\"?", "「{0}」を削除しますか？"),
    DELETE_SPARK_HEADER("DELETE THIS SPARK?", "BU SPARK SİLİNSİN Mİ?", "هل تريد حذف هذا الـ Spark؟", "DIESEN SPARK LÖSCHEN?", "¿ELIMINAR ESTE SPARK?", "SUPPRIMER CE SPARK ?", "ELIMINARE QUESTO SPARK?", "EXCLUIR ESTE SPARK?", "УДАЛИТЬ ЭТОТ SPARK?", "このSparkを削除しますか？"),
    SPARK_DELETED_HEADER("DELETED", "SİLİNDİ", "تم الحذف", "GELÖSCHT", "ELIMINADO", "SUPPRIMÉ", "ELIMINATO", "EXCLUÍDO", "УДАЛЕНО", "削除しました"),
    OPENING_SPARK_HEADER("OPENING SPARK", "SPARK AÇILIYOR", "فتح الـ Spark", "SPARK WIRD GEÖFFNET", "ABRIENDO SPARK", "OUVERTURE DU SPARK", "APERTURA SPARK", "ABRINDO SPARK", "ОТКРЫВАЮ SPARK", "Sparkを開いています"),
    SPARK_STARTED_HEADER("SPARK STARTED", "SPARK BAŞLATILDI", "تم بدء الـ Spark", "SPARK GESTARTET", "SPARK INICIADO", "SPARK LANCÉ", "SPARK AVVIATO", "SPARK INICIADO", "SPARK ЗАПУЩЕН", "Sparkを開始しました"),
    SPARK_DELETED("Deleted \"{0}\".", "\"{0}\" silindi.", "تم حذف \"{0}\".", "\"{0}\" wurde gelöscht.", "Se borró \"{0}\".", "« {0} » a été supprimé.", "\"{0}\" eliminato.", "\"{0}\" foi excluído.", "«{0}» удалён.", "「{0}」を削除しました。"),
    SPARK_UPDATED("Updated \"{0}\".", "\"{0}\" güncellendi.", "تم تحديث \"{0}\".", "\"{0}\" wurde aktualisiert.", "Se actualizó \"{0}\".", "« {0} » a été mis à jour.", "\"{0}\" aggiornato.", "\"{0}\" foi atualizado.", "«{0}» обновлён.", "「{0}」を更新しました。"),
    SPARK_BUILT("Built \"{0}\".", "\"{0}\" oluşturuldu.", "تم إنشاء \"{0}\".", "\"{0}\" wurde erstellt.", "Se creó \"{0}\".", "« {0} » a été créé.", "\"{0}\" creato.", "\"{0}\" foi criado.", "«{0}» создан.", "「{0}」を作成しました。"),
    MORE_DETAIL_TO_EDIT(
        "Please add a bit more detail — for example: \"change time to 8:00 AM\", \"add a Notebook step\", or \"delete this Spark\".",
        "Biraz daha detay yazabilir misin? Örneğin \"saati 08:00 yap\", \"Not Defteri adımı ekle\" veya \"bu Spark'ı sil\".",
        "يرجى كتابة تفاصيل أكثر، مثلاً: \"غيّر الوقت إلى 8:00\" أو \"أضف خطوة دفتر\" أو \"احذف هذا Spark\".",
        "Bitte etwas genauer, zum Beispiel: \"Uhrzeit auf 8:00 ändern\", \"Notizbuch-Schritt hinzufügen\" oder \"diesen Spark löschen\".",
        "Añade un poco más de detalle, por ejemplo: \"cambia la hora a las 8:00\", \"añade un paso de Cuaderno\" o \"borra este Spark\".",
        "Donnez un peu plus de détails, par exemple : « mets l'heure à 8h00 », « ajoute une étape Carnet » ou « supprime ce Spark ».",
        "Aggiungi qualche dettaglio, per esempio: \"cambia l'orario alle 8:00\", \"aggiungi un passaggio Taccuino\" o \"elimina questo Spark\".",
        "Dê um pouco mais de detalhe, por exemplo: \"mude o horário para 8:00\", \"adicione uma etapa de Caderno\" ou \"exclua este Spark\".",
        "Напишите чуть подробнее, например: «поставь 8:00», «добавь шаг с заметкой» или «удали этот Spark».",
        "もう少し詳しく入力してください。例：「時刻を8:00に変更」「ノートのステップを追加」「このSparkを削除」"
    ),
    MORE_DETAIL_TO_CREATE(
        "Please describe an automation in a full sentence — for example: \"Every weekday at 8:00 AM remind me to stretch and save a note.\"",
        "Biraz daha detay yazabilir misin? Örneğin: \"Hafta içi 08:00'de su içmemi hatırlat ve Not Defteri'ne kaydet.\"",
        "يرجى كتابة تفاصيل أكثر، مثلاً: \"ذكّرني بشرب الماء كل صباح الساعة 8\".",
        "Beschreibe die Automation bitte in einem ganzen Satz, zum Beispiel: \"Erinnere mich werktags um 8:00 ans Dehnen und speichere eine Notiz.\"",
        "Describe la automatización en una frase completa, por ejemplo: \"De lunes a viernes a las 8:00 recuérdame estirar y guarda una nota.\"",
        "Décrivez l'automatisation en une phrase complète, par exemple : « En semaine à 8h00, rappelle-moi de m'étirer et enregistre une note. »",
        "Descrivi l'automazione con una frase completa, per esempio: \"Nei giorni feriali alle 8:00 ricordami di fare stretching e salva una nota.\"",
        "Descreva a automação em uma frase completa, por exemplo: \"Nos dias úteis às 8:00, lembre-me de alongar e salve uma nota.\"",
        "Опишите автоматизацию целым предложением, например: «По будням в 8:00 напоминай о разминке и сохраняй заметку».",
        "自動化したい内容を文章で入力してください。例：「平日の朝8:00にストレッチを通知して、ノートに記録する」"
    ),
    NOT_AN_AUTOMATION(
        "That isn't an ifx automation. I can only build or edit workflows using Schedules, Reminders, Calendar, Notebook, Focus, and Email keywords.",
        "Bu istek bir ifx otomasyonu değil. Yalnızca zamanlayıcı, hatırlatıcı, Takvim, Not Defteri, Odak veya E-posta anahtar kelime otomasyonları oluşturabilirim.",
        "هذا الطلب ليس أتمتة ifx. يمكنني فقط إنشاء أتمتة للجداول والتذكيرات والتقويم والدفتر والتركيز والبريد.",
        "Das ist keine ifx-Automation. Ich kann nur Abläufe mit Zeitplänen, Erinnerungen, Kalender, Notizbuch, Fokus und E-Mail-Stichwörtern erstellen.",
        "Eso no es una automatización de ifx. Solo puedo crear flujos con horarios, recordatorios, Calendario, Cuaderno, Enfoque y palabras clave de correo.",
        "Ce n'est pas une automatisation ifx. Je peux seulement créer des flux avec horaires, rappels, Calendrier, Carnet, Concentration et mots-clés d'e-mail.",
        "Questa non è un'automazione ifx. Posso creare solo flussi con orari, promemoria, Calendario, Taccuino, Focus e parole chiave nelle email.",
        "Isso não é uma automação do ifx. Só posso criar fluxos com horários, lembretes, Calendário, Caderno, Foco e palavras-chave de e-mail.",
        "Это не автоматизация ifx. Я создаю сценарии только с расписанием, напоминаниями, Календарём, Заметками, Фокусом и ключевыми словами в почте.",
        "これはifxの自動化ではありません。スケジュール、リマインダー、カレンダー、ノート、集中、メールのキーワードを使ったフローのみ作成できます。"
    ),
    APP_NOT_SUPPORTED(
        "ifx doesn't support that external app yet. I can build automations using Schedules, Notifications, Calendar, Offline Notebook, Focus timers, and Email keywords.",
        "ifx henüz bu harici uygulamayı/özelliği desteklemiyor. Zamanlayıcı, bildirim, Takvim, Not Defteri veya Odak adımlarıyla bir Spark oluşturabilirim.",
        "تطبيق ifx لا يدعم هذا التطبيق الخارجي حالياً. يمكنني بناء Spark باستخدام الجداول والإشعارات والتقويم والدفتر.",
        "ifx unterstützt diese App noch nicht. Ich kann Automationen mit Zeitplänen, Benachrichtigungen, Kalender, Notizbuch, Fokus-Timern und E-Mail-Stichwörtern erstellen.",
        "ifx aún no admite esa app. Puedo crear automatizaciones con horarios, notificaciones, Calendario, Cuaderno, temporizadores de enfoque y palabras clave de correo.",
        "ifx ne prend pas encore en charge cette application. Je peux utiliser les horaires, notifications, Calendrier, Carnet, minuteurs et mots-clés d'e-mail.",
        "ifx non supporta ancora quell'app. Posso creare automazioni con orari, notifiche, Calendario, Taccuino, timer Focus e parole chiave nelle email.",
        "O ifx ainda não é compatível com esse app. Posso criar automações com horários, notificações, Calendário, Caderno, timers de foco e palavras-chave de e-mail.",
        "ifx пока не поддерживает это приложение. Доступны расписание, уведомления, Календарь, Заметки, таймеры фокуса и ключевые слова в почте.",
        "このアプリにはまだ対応していません。スケジュール、通知、カレンダー、ノート、集中タイマー、メールのキーワードで自動化を作成できます。"
    ),

    // Builder
    RENAME_SPARK("Rename Spark", "Spark Başlığını Düzenle", "تعديل عنوان Spark", "Spark umbenennen", "Cambiar nombre del Spark", "Renommer le Spark", "Rinomina Spark", "Renomear Spark", "Переименовать Spark", "Sparkの名前を変更"),
    ONLY_INPUTS_EDITABLE("Official ifx Sparks only allow editing inputs", "Resmi ifx Spark'larında yalnızca değerler düzenlenebilir", "تسمح Sparks الرسمية بتعديل القيم فقط", "Bei offiziellen ifx-Sparks lassen sich nur die Werte ändern", "En los Sparks oficiales solo se pueden editar los valores", "Les Sparks officiels ne permettent de modifier que les valeurs", "Negli Spark ufficiali puoi modificare solo i valori", "Nos Sparks oficiais só é possível editar os valores", "В официальных Spark можно менять только значения", "公式Sparkは入力値のみ編集できます"),
    EDGE_REMOVED("Edge removed", "Bağlantı silindi", "تمت إزالة الرابط", "Verbindung entfernt", "Conexión eliminada", "Lien supprimé", "Collegamento rimosso", "Conexão removida", "Связь удалена", "接続を削除しました"),
    KEEP_ONE_STEP("Keep at least 1 step in the workflow", "Akışta en az 1 adım kalmalı", "يجب أن تبقى خطوة واحدة على الأقل", "Mindestens 1 Schritt muss bleiben", "Debe quedar al menos 1 paso", "Gardez au moins 1 étape", "Deve restare almeno 1 passaggio", "Mantenha pelo menos 1 etapa", "Должен остаться хотя бы 1 шаг", "ステップは1つ以上必要です"),
    NODE_REMOVED("Node removed", "Adım silindi", "تمت إزالة الخطوة", "Schritt entfernt", "Paso eliminado", "Étape supprimée", "Passaggio rimosso", "Etapa removida", "Шаг удалён", "ステップを削除しました"),
    FLOW_RESET("Reset flowchart to beginning", "Akış başlangıç haline döndü", "تمت إعادة ضبط المسار", "Ablauf zurückgesetzt", "Flujo restablecido", "Flux réinitialisé", "Flusso ripristinato", "Fluxo redefinido", "Схема сброшена", "フローを初期状態に戻しました"),
    NEW_STEP("New Workflow Step", "Yeni Akış Adımı", "خطوة جديدة", "Neuer Schritt", "Nuevo paso", "Nouvelle étape", "Nuovo passaggio", "Nova etapa", "Новый шаг", "新しいステップ"),
    RUN_APP_ACTION("Run an app action", "Bir uygulama eylemi çalıştır", "تشغيل إجراء في تطبيق", "Eine App-Aktion ausführen", "Ejecuta una acción", "Exécuter une action", "Esegui un'azione", "Executar uma ação", "Выполнить действие", "アプリのアクションを実行"),
    FILTER_BEFORE_NEXT("Filter before next step", "Sonraki adımdan önce filtrele", "تصفية قبل الخطوة التالية", "Vor dem nächsten Schritt filtern", "Filtra antes del siguiente paso", "Filtrer avant l'étape suivante", "Filtra prima del passaggio successivo", "Filtrar antes da próxima etapa", "Фильтр перед следующим шагом", "次のステップの前に絞り込む"),
    SUMMARIZE_WITH_GEMINI("Summarize or extract with Gemini", "Gemini ile özetle veya bilgi çıkar", "تلخيص أو استخراج باستخدام Gemini", "Mit Gemini zusammenfassen", "Resume o extrae con Gemini", "Résumer ou extraire avec Gemini", "Riassumi o estrai con Gemini", "Resumir ou extrair com Gemini", "Сводка или извлечение с Gemini", "Geminiで要約・抽出"),
    SELECT("Select ▾", "Seç ▾", "اختيار ▾", "Wählen ▾", "Elegir ▾", "Choisir ▾", "Scegli ▾", "Escolher ▾", "Выбрать ▾", "選択 ▾"),
    WHAT_SHOULD_STEP_DO("What should this step do?", "Bu adım ne yapsın?", "ماذا تفعل هذه الخطوة؟", "Was soll dieser Schritt tun?", "¿Qué debe hacer este paso?", "Que doit faire cette étape ?", "Cosa deve fare questo passaggio?", "O que esta etapa deve fazer?", "Что делает этот шаг?", "このステップで何をしますか？"),
    STEP_EXAMPLE("e.g. Save summary into Notebook", "örn. Özeti Not Defteri'ne kaydet", "مثال: احفظ الملخص في الدفتر", "z. B. Zusammenfassung im Notizbuch speichern", "ej. Guardar el resumen en el Cuaderno", "ex. Enregistrer le résumé dans le Carnet", "es. Salva il riepilogo nel Taccuino", "ex. Salvar o resumo no Caderno", "напр. Сохранить сводку в Заметки", "例：要約をノートに保存"),
    CONNECT_AFTER("Connect after", "Şundan sonra bağla", "الربط بعد", "Verbinden nach", "Conectar después de", "Connecter après", "Collega dopo", "Conectar depois de", "Подключить после", "接続元"),
    ENTER_CLEAR_STEP("Enter a clear step description.", "Adımı açıkça yaz.", "أدخل وصفاً واضحاً للخطوة.", "Beschreibe den Schritt genauer.", "Describe el paso con claridad.", "Décrivez clairement l'étape.", "Descrivi chiaramente il passaggio.", "Descreva a etapa com clareza.", "Опишите шаг понятнее.", "ステップの内容を入力してください。"),
    ADD_STEP("Add step to workflow", "Adımı akışa ekle", "إضافة الخطوة إلى المسار", "Schritt hinzufügen", "Añadir paso al flujo", "Ajouter l'étape au flux", "Aggiungi passaggio", "Adicionar etapa ao fluxo", "Добавить шаг", "ステップを追加"),
    AI_STEP("AI Step", "YZ Adımı", "خطوة ذكاء", "KI-Schritt", "Paso de IA", "Étape IA", "Passaggio IA", "Etapa de IA", "Шаг ИИ", "AIステップ"),
    PICK_DATE("Pick specific date...", "Belirli bir tarih seç...", "اختر تاريخاً محدداً...", "Bestimmtes Datum wählen...", "Elegir una fecha...", "Choisir une date...", "Scegli una data...", "Escolher uma data...", "Выбрать дату...", "日付を選択..."),
    NUMBERS_ONLY("Numbers > 0 only", "Yalnızca 0'dan büyük sayılar", "أرقام أكبر من 0 فقط", "Nur Zahlen über 0", "Solo números mayores que 0", "Nombres supérieurs à 0", "Solo numeri maggiori di 0", "Só números maiores que 0", "Только числа больше 0", "0より大きい数字のみ"),
    NONE_DISCONNECT("None (disconnect)", "Yok (bağlantıyı kes)", "بدون (فصل)", "Keiner (trennen)", "Ninguno (desconectar)", "Aucune (déconnecter)", "Nessuno (scollega)", "Nenhuma (desconectar)", "Нет (отключить)", "なし（接続解除）"),

    WATCHES("Watches automatically and starts the flow when matched.", "Otomatik izler, eşleşince akışı başlatır.", "يراقب تلقائياً ويبدأ المسار عند التطابق.", "Beobachtet automatisch und startet den Ablauf.", "Vigila automáticamente e inicia el flujo.", "Surveille et lance le flux automatiquement.", "Controlla e avvia il flusso automaticamente.", "Observa e inicia o fluxo automaticamente.", "Следит сам и запускает сценарий.", "自動で監視し、一致するとフローを開始します。"),
    RUNS_AFTER_PREVIOUS("Runs right after the previous step.", "Önceki adımın hemen ardından çalışır.", "تعمل مباشرة بعد الخطوة السابقة.", "Läuft direkt nach dem vorigen Schritt.", "Se ejecuta justo después del paso anterior.", "S'exécute juste après l'étape précédente.", "Parte subito dopo il passaggio precedente.", "Executa logo após a etapa anterior.", "Запускается сразу после предыдущего шага.", "前のステップの直後に実行されます。"),

    // Values of the Builder's menus, see [localizeBuilderOption]
    REAL_TIME("Real-time", "Gerçek zamanlı", "في الوقت الفعلي", "Echtzeit", "Tiempo real", "Temps réel", "Tempo reale", "Tempo real", "В реальном времени", "リアルタイム"),
    IMMEDIATELY("Immediately", "Hemen", "فوراً", "Sofort", "Al instante", "Immédiatement", "Subito", "Imediatamente", "Сразу", "すぐに"),
    WAIT_5_MIN("Wait 5 min", "5 dk bekle", "انتظر 5 دقائق", "5 Min. warten", "Esperar 5 min", "Attendre 5 min", "Attendi 5 min", "Esperar 5 min", "Подождать 5 мин", "5分待つ"),
    WAIT_15_MIN("Wait 15 min", "15 dk bekle", "انتظر 15 دقيقة", "15 Min. warten", "Esperar 15 min", "Attendre 15 min", "Attendi 15 min", "Esperar 15 min", "Подождать 15 мин", "15分待つ"),
    WEEKDAYS_ONLY("Weekdays only", "Yalnızca hafta içi", "أيام العمل فقط", "Nur werktags", "Solo entre semana", "En semaine seulement", "Solo giorni feriali", "Só dias úteis", "Только по будням", "平日のみ"),
    ASK_CONFIRMATION("Ask confirmation", "Onay iste", "طلب التأكيد", "Nachfragen", "Pedir confirmación", "Demander confirmation", "Chiedi conferma", "Pedir confirmação", "Спросить", "確認する"),
    RETRY_ONCE("Retry once", "Bir kez daha dene", "إعادة المحاولة مرة", "Einmal wiederholen", "Reintentar una vez", "Réessayer une fois", "Riprova una volta", "Tentar mais uma vez", "Повторить один раз", "1回再試行"),
    SKIP_AND_CONTINUE("Skip & continue", "Atla ve devam et", "تخطٍّ ومتابعة", "Überspringen", "Omitir y seguir", "Ignorer et continuer", "Salta e continua", "Pular e continuar", "Пропустить", "スキップして続行"),
    NOTIFY_ME("Notify me", "Bana bildir", "أبلغني", "Benachrichtigen", "Avisarme", "M'avertir", "Avvisami", "Avisar-me", "Уведомить меня", "通知する"),
    LOG_AND_RETRY("Log & retry", "Kaydet ve yeniden dene", "تسجيل وإعادة المحاولة", "Protokollieren & wiederholen", "Registrar y reintentar", "Consigner et réessayer", "Registra e riprova", "Registrar e tentar de novo", "Записать и повторить", "記録して再試行"),
    MONDAY("Monday", "Pazartesi", "الاثنين", "Montag", "Lunes", "Lundi", "Lunedì", "Segunda-feira", "Понедельник", "月曜日"),
    TUESDAY("Tuesday", "Salı", "الثلاثاء", "Dienstag", "Martes", "Mardi", "Martedì", "Terça-feira", "Вторник", "火曜日"),
    WEDNESDAY("Wednesday", "Çarşamba", "الأربعاء", "Mittwoch", "Miércoles", "Mercredi", "Mercoledì", "Quarta-feira", "Среда", "水曜日"),
    THURSDAY("Thursday", "Perşembe", "الخميس", "Donnerstag", "Jueves", "Jeudi", "Giovedì", "Quinta-feira", "Четверг", "木曜日"),
    FRIDAY("Friday", "Cuma", "الجمعة", "Freitag", "Viernes", "Vendredi", "Venerdì", "Sexta-feira", "Пятница", "金曜日"),
    SATURDAY("Saturday", "Cumartesi", "السبت", "Samstag", "Sábado", "Samedi", "Sabato", "Sábado", "Суббота", "土曜日"),
    SUNDAY("Sunday", "Pazar", "الأحد", "Sonntag", "Domingo", "Dimanche", "Domenica", "Domingo", "Воскресенье", "日曜日"),
    MINUTES("min", "dk", "دقيقة", "Min.", "min", "min", "min", "min", "мин", "分"),
    MINUTES_BEFORE("min before", "dk önce", "دقيقة قبل", "Min. vorher", "min antes", "min avant", "min prima", "min antes", "мин до", "分前"),
    HOURS_BEFORE("hours before", "saat önce", "ساعات قبل", "Std. vorher", "horas antes", "h avant", "ore prima", "horas antes", "ч до", "時間前"),
    DAYS_BEFORE("days before", "gün önce", "أيام قبل", "Tage vorher", "días antes", "jours avant", "giorni prima", "dias antes", "дн. до", "日前"),
    CALENDAR_PRIMARY("Primary", "Ana", "الأساسي", "Hauptkalender", "Principal", "Principal", "Principale", "Principal", "Основной", "メイン"),
    CALENDAR_WORK("Work", "İş", "العمل", "Arbeit", "Trabajo", "Travail", "Lavoro", "Trabalho", "Работа", "仕事"),
    CALENDAR_PERSONAL("Personal", "Kişisel", "شخصي", "Persönlich", "Personal", "Personnel", "Personale", "Pessoal", "Личное", "個人"),
    CALENDAR_EXPENSES("Expenses", "Harcamalar", "المصروفات", "Ausgaben", "Gastos", "Dépenses", "Spese", "Despesas", "Расходы", "支出"),
    CALENDAR_ARCHIVE("Archive", "Arşiv", "الأرشيف", "Archiv", "Archivo", "Archives", "Archivio", "Arquivo", "Архив", "アーカイブ"),

    // Profile
    FAILED("FAILED", "BAŞARISIZ", "فشل", "FEHLER", "FALLÓ", "ÉCHEC", "FALLITO", "FALHOU", "ОШИБКА", "失敗"),
    EXECUTION_TRACE("EXECUTION TRACE", "ÇALIŞMA ADIMLARI", "خطوات التنفيذ", "ABLAUFPROTOKOLL", "PASOS EJECUTADOS", "ÉTAPES EXÉCUTÉES", "PASSAGGI ESEGUITI", "ETAPAS EXECUTADAS", "ХОД ВЫПОЛНЕНИЯ", "実行ログ"),
    OPEN_SPARK("Open Spark  →", "Spark'ı Aç  →", "فتح Spark  ←", "Spark öffnen  →", "Abrir Spark  →", "Ouvrir le Spark  →", "Apri Spark  →", "Abrir Spark  →", "Открыть Spark  →", "Sparkを開く  →"),
    NO_CALENDAR_APP("No Calendar app found", "Takvim uygulaması bulunamadı", "لم يتم العثور على تطبيق تقويم", "Keine Kalender-App gefunden", "No hay ninguna app de calendario", "Aucune application de calendrier", "Nessuna app calendario trovata", "Nenhum app de calendário encontrado", "Приложение календаря не найдено", "カレンダーアプリが見つかりません"),
    SHARE_SPARK("Share Spark", "Spark'ı Paylaş", "مشاركة Spark", "Spark teilen", "Compartir Spark", "Partager le Spark", "Condividi Spark", "Compartilhar Spark", "Поделиться Spark", "Sparkを共有"),
    CLOSE("Close", "Kapat", "إغلاق", "Schließen", "Cerrar", "Fermer", "Chiudi", "Fechar", "Закрыть", "閉じる"),
    TAGLINE("Say It. See It. Test It. Run It.", "Söyle. Gör. Dene. Çalıştır.", "قُلها. شاهدها. اختبرها. شغّلها.", "Sagen. Sehen. Testen. Starten.", "Dilo. Míralo. Pruébalo. Ejecútalo.", "Dites. Voyez. Testez. Lancez.", "Dillo. Guardalo. Provalo. Avvialo.", "Diga. Veja. Teste. Execute.", "Скажи. Увидь. Проверь. Запусти.", "話す。見る。試す。動かす。"),
    OFFLINE_FIRST("Offline-First", "Çevrimdışı", "دون اتصال", "Offline", "Sin conexión", "Hors ligne", "Offline", "Offline", "Офлайн", "オフライン"),
    TEN_LANGUAGES("10 Languages", "10 Dil", "10 لغات", "10 Sprachen", "10 idiomas", "10 langues", "10 lingue", "10 idiomas", "10 языков", "10言語"),
    BUILT_BY("Built by", "Geliştirici", "المطور", "Entwickelt von", "Creado por", "Créé par", "Creato da", "Criado por", "Разработчик", "開発者"),
    INSTITUTION("Institution", "Üniversite", "الجامعة", "Universität", "Universidad", "Université", "Università", "Universidade", "Университет", "大学"),
    LICENSE("License", "Lisans", "الرخصة", "Lizenz", "Licencia", "Licence", "Licenza", "Licença", "Лицензия", "ライセンス"),

    // What guests need an account for
    FREE_ACCOUNT("FREE ACCOUNT", "ÜCRETSİZ HESAP", "حساب مجاني", "KOSTENLOSES KONTO", "CUENTA GRATIS", "COMPTE GRATUIT", "ACCOUNT GRATUITO", "CONTA GRÁTIS", "БЕСПЛАТНЫЙ АККАУНТ", "無料アカウント"),
    WITH_GOOGLE("Continue with Google", "Google ile Devam Et", "المتابعة باستخدام Google", "Mit Google fortfahren", "Continuar con Google", "Continuer avec Google", "Continua con Google", "Continuar com o Google", "Продолжить с Google", "Googleで続ける"),
    WITH_EMAIL("Sign in / Create account with Email", "E-posta ile Giriş Yap / Kayıt Ol", "تسجيل الدخول بالبريد الإلكتروني", "Mit E-Mail anmelden / registrieren", "Entrar o registrarse con correo", "Se connecter / S'inscrire par e-mail", "Accedi / Registrati con email", "Entrar / Criar conta com e-mail", "Войти или создать аккаунт по почте", "メールでログイン / 登録"),
    GUEST_DATA_STAYS("Your local Sparks & notes stay intact when you upgrade.", "Mevcut Spark'ların ve notların hesabına aktarılır.", "تبقى ملاحظاتك وإعداداتك المحلية محفوظة عند الترقية.", "Deine Sparks und Notizen bleiben erhalten.", "Tus Sparks y notas se conservan.", "Vos Sparks et notes sont conservés.", "I tuoi Spark e le note restano.", "Seus Sparks e notas são mantidos.", "Ваши Spark и заметки сохранятся.", "Sparkとノートはそのまま引き継がれます。"),
    MAYBE_LATER("Maybe later", "Belki sonra", "ربما لاحقاً", "Vielleicht später", "Quizás más tarde", "Plus tard", "Forse più tardi", "Talvez depois", "Может быть, позже", "あとで"),
    CREATE_AI_SPARKS("Create Custom AI Sparks", "Özel AI Spark Oluştur", "أنشئ Spark مخصصاً بالذكاء الاصطناعي", "Eigene KI-Sparks erstellen", "Crea tus propios Sparks con IA", "Créez vos Sparks avec l'IA", "Crea i tuoi Spark con l'IA", "Crie seus Sparks com IA", "Создавайте свои Spark с ИИ", "AIで自分のSparkを作成"),
    CREATE_AI_SPARKS_WHY("Create a free account to generate, color-customize, and save your own AI Sparks.", "Yapay zeka ile kendi Spark'larını üretmek ve kaydetmek için ücretsiz bir hesap oluştur.", "أنشئ حساباً مجانياً لتوليد وحفظ أتمتة Spark الخاصة بك.", "Mit einem kostenlosen Konto kannst du eigene KI-Sparks erstellen, färben und speichern.", "Crea una cuenta gratis para generar, personalizar y guardar tus propios Sparks.", "Créez un compte gratuit pour générer, personnaliser et enregistrer vos Sparks.", "Crea un account gratuito per generare, personalizzare e salvare i tuoi Spark.", "Crie uma conta grátis para gerar, personalizar e salvar seus Sparks.", "Создайте бесплатный аккаунт, чтобы создавать, настраивать и сохранять свои Spark.", "無料アカウントを作成すると、AIで自分のSparkを作成・保存できます。"),
    AI_LIMIT_REACHED("You've Used Your 2 Free AI Messages", "ifx AI Deneme Limitine Ulaştın", "وصلت إلى حد تجربة ifx AI", "Deine 2 kostenlosen Nachrichten sind weg", "Usaste tus 2 mensajes gratis", "Vos 2 messages gratuits sont utilisés", "Hai usato i 2 messaggi gratuiti", "Você usou suas 2 mensagens grátis", "2 бесплатных сообщения использованы", "無料メッセージ2件を使い切りました"),
    AI_LIMIT_REACHED_WHY("Sign in to unlock unlimited ifx AI chats and save all your conversations.", "Misafir olarak 2 ücretsiz mesaj hakkını kullandın. Sınırsız sohbet ve sohbet geçmişi için giriş yap.", "لقد استخدمت رسالتين مجانيتين كضيف. سجّل الدخول لمحادثات غير محدودة وحفظ السجل.", "Melde dich an, um unbegrenzt mit ifx AI zu chatten und Chats zu speichern.", "Inicia sesión para chatear sin límites con ifx AI y guardar tus conversaciones.", "Connectez-vous pour discuter sans limite avec ifx AI et garder vos conversations.", "Accedi per chattare senza limiti con ifx AI e salvare le conversazioni.", "Entre para conversar sem limites com o ifx AI e salvar suas conversas.", "Войдите, чтобы общаться с ifx AI без ограничений и сохранять чаты.", "ログインすると、ifx AIと無制限にチャットでき、会話も保存されます。"),
    EMAIL_NEEDS_ACCOUNT("Email Sparks Require an Account", "E-posta Spark'ları Hesap Gerektirir", "أتمتة البريد تتطلب حساباً", "E-Mail-Sparks brauchen ein Konto", "Los Sparks de correo requieren una cuenta", "Les Sparks e-mail nécessitent un compte", "Gli Spark email richiedono un account", "Sparks de e-mail exigem uma conta", "Для почтовых Spark нужен аккаунт", "メールSparkにはアカウントが必要です"),
    EMAIL_NEEDS_ACCOUNT_WHY("Connect a Google or Email account to activate inbox Sparks like Deadline Email, Receipt Tracker, and Bill Due Alert.", "Son Tarih E-postası, Fiş Takibi ve Fatura Uyarısı gibi e-posta otomasyonları için hesabını bağla.", "اربط حسابك لتفعيل أتمتة البريد مثل المواعيد النهائية والإيصالات والفواتير.", "Verbinde ein Google- oder E-Mail-Konto, um Sparks für Fristen, Belege und Rechnungen zu nutzen.", "Conecta una cuenta de Google o de correo para activar los Sparks de plazos, recibos y facturas.", "Connectez un compte Google ou e-mail pour activer les Sparks d'échéances, de reçus et de factures.", "Collega un account Google o email per attivare gli Spark di scadenze, ricevute e bollette.", "Conecte uma conta Google ou de e-mail para ativar os Sparks de prazos, recibos e contas.", "Подключите Google или почту, чтобы включить Spark для сроков, чеков и счетов.", "Googleまたはメールアカウントを連携すると、締切・領収書・請求のSparkを使えます。"),
    GUEST_SPARK_LIMIT("Guest Limit: Up to 2 Active Sparks", "Misafir Limiti: En Fazla 2 Aktif Spark", "حد الضيف: Spark نشطان فقط", "Gastlimit: höchstens 2 aktive Sparks", "Límite de invitado: 2 Sparks activos", "Limite invité : 2 Sparks actifs", "Limite ospite: 2 Spark attivi", "Limite de convidado: 2 Sparks ativos", "Лимит гостя: 2 активных Spark", "ゲストは有効なSparkが2つまで"),
    GUEST_SPARK_LIMIT_WHY("Create a free account to run unlimited Sparks at the same time.", "Aynı anda sınırsız Spark çalıştırmak için ücretsiz bir hesapla devam et.", "سجّل الدخول مجاناً لتشغيل عدد غير محدود من Sparks في نفس الوقت.", "Mit einem kostenlosen Konto laufen beliebig viele Sparks gleichzeitig.", "Crea una cuenta gratis para usar Sparks sin límite a la vez.", "Créez un compte gratuit pour lancer autant de Sparks que vous voulez.", "Crea un account gratuito per usare Spark illimitati insieme.", "Crie uma conta grátis para usar Sparks ilimitados ao mesmo tempo.", "Создайте бесплатный аккаунт, чтобы запускать сколько угодно Spark.", "無料アカウントなら、Sparkを同時にいくつでも使えます。"),
    SAVE_BUILDER_CHANGES("Save Visual Builder Changes", "Görsel Oluşturucu Değişikliklerini Kaydet", "احفظ تعديلات المنشئ المرئي", "Änderungen im Editor speichern", "Guarda los cambios del Editor", "Enregistrez les changements de l'Éditeur", "Salva le modifiche dell'Editor", "Salve as mudanças do Editor", "Сохраните изменения Конструктора", "ビルダーの変更を保存"),
    SAVE_BUILDER_CHANGES_WHY("Guests can preview flows and test with Dry-Run. Sign in to save your custom edits.", "Misafir modunda akışları inceleyebilir ve Dry-Run ile test edebilirsin. Değişiklikleri kaydetmek için giriş yap.", "يمكنك المعاينة والتجربة الآمنة كضيف. سجّل الدخول لحفظ تعديلاتك.", "Als Gast kannst du Abläufe ansehen und mit Dry-Run testen. Melde dich an, um Änderungen zu speichern.", "Como invitado puedes ver los flujos y probarlos con Dry-Run. Inicia sesión para guardar tus cambios.", "En invité, vous pouvez voir les flux et tester avec Dry-Run. Connectez-vous pour enregistrer vos changements.", "Come ospite puoi vedere i flussi e provarli con Dry-Run. Accedi per salvare le modifiche.", "Como convidado, você pode ver os fluxos e testar com Dry-Run. Entre para salvar suas mudanças.", "Гость может смотреть сценарии и проверять их через Dry-Run. Войдите, чтобы сохранять изменения.", "ゲストはフローの確認とDry-Runができます。変更を保存するにはログインしてください。"),
    CUSTOMIZE_PROFILE("Customize Your Profile", "Profilini Özelleştir", "خصّص ملفك الشخصي", "Profil anpassen", "Personaliza tu perfil", "Personnalisez votre profil", "Personalizza il tuo profilo", "Personalize seu perfil", "Настройте профиль", "プロフィールをカスタマイズ"),
    CUSTOMIZE_PROFILE_WHY("Create a free account to set a custom photo, display name, and cloud backup.", "Profil fotoğrafı, isim güncelleme ve bulut yedekleme için ücretsiz bir hesap oluştur.", "أنشئ حساباً مجانياً لتخصيص صورتك واسمك والنسخ الاحتياطي.", "Mit einem kostenlosen Konto bekommst du Foto, Anzeigenamen und Cloud-Backup.", "Crea una cuenta gratis para tener foto, nombre visible y copia en la nube.", "Créez un compte gratuit pour la photo, le nom affiché et la sauvegarde cloud.", "Crea un account gratuito per foto, nome visualizzato e backup nel cloud.", "Crie uma conta grátis para ter foto, nome de exibição e backup na nuvem.", "Создайте бесплатный аккаунт, чтобы добавить фото, имя и резервную копию в облаке.", "無料アカウントで、写真・表示名・クラウドバックアップを利用できます。"),

    // Notices of the home screen
    PHOTO_UPDATED("Profile photo updated", "Profil fotoğrafı güncellendi", "تم تحديث صورة الملف الشخصي", "Profilfoto aktualisiert", "Foto de perfil actualizada", "Photo de profil mise à jour", "Foto del profilo aggiornata", "Foto do perfil atualizada", "Фото профиля обновлено", "プロフィール写真を更新しました"),
    SCHEDULED("Scheduled: {0}", "Planlandı: {0}", "تمت الجدولة: {0}", "Geplant: {0}", "Programado: {0}", "Planifié : {0}", "Programmato: {0}", "Agendado: {0}", "Запланировано: {0}", "予定：{0}"),
    IN_SECONDS("in {0}s", "{0} sn sonra", "خلال {0} ث", "in {0} Sek.", "en {0} s", "dans {0} s", "tra {0} s", "em {0} s", "через {0} с", "{0}秒後"),
    TODAY("Today", "Bugün", "اليوم", "Heute", "Hoy", "Aujourd'hui", "Oggi", "Hoje", "Сегодня", "今日"),
    TOMORROW("Tomorrow", "Yarın", "غداً", "Morgen", "Mañana", "Demain", "Domani", "Amanhã", "Завтра", "明日"),
    GMAIL_CHECK("Gmail check · every minute", "Gmail kontrolü · dakikada bir", "فحص Gmail · كل دقيقة", "Gmail-Prüfung · jede Minute", "Revisión de Gmail · cada minuto", "Vérification Gmail · toutes les minutes", "Controllo Gmail · ogni minuto", "Verificação do Gmail · a cada minuto", "Проверка Gmail · каждую минуту", "Gmail確認 · 1分ごと"),
    BEFORE_EVENTS(
        "Before your calendar events",
        "Takvimindeki etkinliklerden önce",
        "قبل مواعيد تقويمك",
        "Vor deinen Kalenderterminen",
        "Antes de tus eventos del calendario",
        "Avant les événements de votre agenda",
        "Prima degli eventi del tuo calendario",
        "Antes dos eventos da sua agenda",
        "Перед событиями вашего календаря",
        "カレンダーの予定の前"
    ),
    NO_EVENT_YET(
        "As soon as your calendar has an event",
        "Takvimine etkinlik eklenince",
        "عند إضافة موعد إلى تقويمك",
        "Sobald dein Kalender einen Termin hat",
        "Cuando tu calendario tenga un evento",
        "Dès que votre agenda contient un événement",
        "Appena c'è un evento nel tuo calendario",
        "Quando houver um evento na sua agenda",
        "Когда в календаре появится событие",
        "カレンダーに予定が入ったとき"
    ),
    EVENT_STARTS_IN(
        "{0} starts in {1} min ({2})",
        "{0} · {1} dk sonra başlıyor ({2})",
        "{0} · يبدأ خلال {1} د ({2})",
        "{0} beginnt in {1} Min. ({2})",
        "{0} empieza en {1} min ({2})",
        "{0} commence dans {1} min ({2})",
        "{0} inizia tra {1} min ({2})",
        "{0} começa em {1} min ({2})",
        "{0} · начало через {1} мин ({2})",
        "{0} · {1}分後に開始（{2}）"
    ),
    EVENT_STARTS_AT("Starts: {0}", "Başlangıç: {0}", "البداية: {0}", "Beginn: {0}", "Empieza: {0}", "Début : {0}", "Inizio: {0}", "Início: {0}", "Начало: {0}", "開始：{0}"),
    NOTE_SAVED_ON("Saved on {0}", "Kaydedildi: {0}", "تم الحفظ: {0}", "Gespeichert: {0}", "Guardado: {0}", "Enregistré : {0}", "Salvato: {0}", "Salvo: {0}", "Сохранено: {0}", "保存：{0}"),
    NOTE_SUMMARY("Summary: {0}", "Özet: {0}", "الملخص: {0}", "Zusammenfassung: {0}", "Resumen: {0}", "Résumé : {0}", "Riassunto: {0}", "Resumo: {0}", "Кратко: {0}", "要約：{0}"),
    NOTE_WHEN("When: {0}", "Zaman: {0}", "الموعد: {0}", "Wann: {0}", "Cuándo: {0}", "Quand : {0}", "Quando: {0}", "Quando: {0}", "Когда: {0}", "日時：{0}"),
    NOTE_FROM("From: {0}", "Gönderen: {0}", "من: {0}", "Von: {0}", "De: {0}", "De : {0}", "Da: {0}", "De: {0}", "От: {0}", "差出人：{0}"),
    EMAIL_MATCHED("Matched \"{0}\"", "Eşleşen e-posta: \"{0}\"", "تمت مطابقة \"{0}\"", "Treffer: \"{0}\"", "Coincide: \"{0}\"", "Trouvé : « {0} »", "Trovata: \"{0}\"", "Encontrado: \"{0}\"", "Найдено: «{0}»", "一致したメール：「{0}」"),
    NO_EMAIL_MATCHED("No inbox emails matching \"{0}\"", "\"{0}\" ile eşleşen e-posta yok", "لا توجد رسائل تطابق \"{0}\"", "Keine E-Mails zu \"{0}\"", "Ningún correo coincide con \"{0}\"", "Aucun e-mail ne correspond à « {0} »", "Nessuna email per \"{0}\"", "Nenhum e-mail com \"{0}\"", "Нет писем со словом «{0}»", "「{0}」に一致するメールはありません"),
    INBOX_CONNECTED("Inbox connected", "Gelen kutusu bağlandı", "تم ربط البريد الوارد", "Posteingang verbunden", "Bandeja conectada", "Boîte de réception connectée", "Posta collegata", "Caixa de entrada conectada", "Почта подключена", "受信トレイを連携しました"),
    DISCONNECTED("Disconnected", "Bağlantı kesildi", "تم قطع الاتصال", "Getrennt", "Desconectado", "Déconnecté", "Scollegato", "Desconectado", "Отключено", "連携を解除しました"),
    GRANT_PERMISSIONS("Grant the requested permissions to run this Spark's actions.", "Bu Spark'ın çalışması için istenen izinleri ver.", "امنح الأذونات المطلوبة لتشغيل هذا Spark.", "Erlaube die angefragten Berechtigungen, damit dieser Spark laufen kann.", "Concede los permisos solicitados para ejecutar este Spark.", "Accordez les autorisations demandées pour exécuter ce Spark.", "Concedi i permessi richiesti per eseguire questo Spark.", "Conceda as permissões solicitadas para executar este Spark.", "Разрешите доступ, чтобы Spark мог работать.", "このSparkを実行するには、権限を許可してください。"),
    ONCE_AT("Once at {0}", "Bir kez, saat {0}", "مرة واحدة عند {0}", "Einmal um {0}", "Una vez a las {0}", "Une fois à {0}", "Una volta alle {0}", "Uma vez às {0}", "Один раз в {0}", "1回だけ {0}"),
    NO_TIME_SET(
        "No time set: it only runs when you tap Run.",
        "Saati yok: sadece sen çalıştırınca çalışır.",
        "لا يوجد وقت محدد: يعمل فقط عندما تشغّله بنفسك.",
        "Keine Uhrzeit: Er läuft nur, wenn du ihn startest.",
        "Sin hora: solo se ejecuta cuando tú lo inicias.",
        "Pas d'heure : il ne s'exécute que si vous le lancez.",
        "Nessun orario: si avvia solo quando lo esegui tu.",
        "Sem horário: só é executado quando você o inicia.",
        "Время не задано: запускается только вручную.",
        "時刻が未設定のため、自分で実行したときだけ動きます。"
    ),
    NEXT_RUN("Scheduled next run: {0}", "Sonraki çalışma: {0}", "التشغيل التالي: {0}", "Nächster Lauf: {0}", "Próxima ejecución: {0}", "Prochaine exécution : {0}", "Prossima esecuzione: {0}", "Próxima execução: {0}", "Следующий запуск: {0}", "次回の実行：{0}"),
    COPY_OF("{0} (Copy)", "{0} (Kopya)", "{0} (نسخة)", "{0} (Kopie)", "{0} (copia)", "{0} (copie)", "{0} (copia)", "{0} (cópia)", "{0} (копия)", "{0}（コピー）"),
    DUPLICATED("Duplicated", "Kopyalandı", "تم النسخ", "Dupliziert", "Duplicado", "Dupliqué", "Duplicato", "Duplicado", "Создана копия", "複製しました"),
    SAVED_TO_NOTEBOOK("Saved to Notebook", "Not Defteri'ne kaydedildi", "تم الحفظ في الدفتر", "Im Notizbuch gespeichert", "Guardado en el Cuaderno", "Enregistré dans le Carnet", "Salvato nel Taccuino", "Salvo no Caderno", "Сохранено в Заметках", "ノートに保存しました"),
    DEFAULTS_RESTORED("Default Sparks restored", "Varsayılan Spark'lar geri yüklendi", "تمت استعادة Sparks الافتراضية", "Standard-Sparks wiederhergestellt", "Sparks predeterminados restaurados", "Sparks par défaut restaurés", "Spark predefiniti ripristinati", "Sparks padrão restaurados", "Стандартные Spark восстановлены", "初期Sparkを復元しました"),
    HISTORY_CLEARED("History cleared", "Geçmiş temizlendi", "تم مسح السجل", "Verlauf gelöscht", "Historial borrado", "Historique effacé", "Cronologia cancellata", "Histórico limpo", "История очищена", "履歴を消去しました"),
    GUEST("Guest", "Misafir", "ضيف", "Gast", "Invitado", "Invité", "Ospite", "Convidado", "Гость", "ゲスト"),
    GUEST_PROFILE("Local guest profile", "Yerel misafir profili", "ملف ضيف محلي", "Lokales Gastprofil", "Perfil de invitado local", "Profil invité local", "Profilo ospite locale", "Perfil de convidado local", "Локальный профиль гостя", "ローカルのゲストプロフィール"),
    SPARK_IS_ACTIVE("New Spark '{0}' is now active and watching.", "Yeni Spark '{0}' etkin ve takipte.", "أصبح Spark الجديد '{0}' نشطاً الآن.", "Der neue Spark '{0}' ist jetzt aktiv.", "El nuevo Spark '{0}' ya está activo.", "Le nouveau Spark '{0}' est maintenant actif.", "Il nuovo Spark '{0}' è ora attivo.", "O novo Spark '{0}' está ativo.", "Новый Spark «{0}» теперь активен.", "新しいSpark「{0}」が有効になりました。"),
    ADDED_TO_SPARKS("Added to your Sparks", "Spark'larına eklendi", "تمت الإضافة إلى Sparks لديك", "Zu deinen Sparks hinzugefügt", "Añadido a tus Sparks", "Ajouté à vos Sparks", "Aggiunto ai tuoi Spark", "Adicionado aos seus Sparks", "Добавлено к вашим Spark", "Sparkに追加しました"),
    CUSTOMIZE_SPARKS("Customize Your Sparks", "Spark'larını Özelleştir", "خصّص Sparks لديك", "Sparks anpassen", "Personaliza tus Sparks", "Personnalisez vos Sparks", "Personalizza i tuoi Spark", "Personalize seus Sparks", "Настройте свои Spark", "Sparkをカスタマイズ"),
    CHOOSE_ICON("Choose Spark Icon", "Spark Simgesi Seç", "اختر أيقونة Spark", "Spark-Symbol wählen", "Elige un icono", "Choisir une icône", "Scegli un'icona", "Escolha um ícone", "Выберите значок", "アイコンを選択"),
    ICON_EMAIL("Email", "E-posta", "بريد", "E-Mail", "Correo", "E-mail", "Email", "E-mail", "Почта", "メール"),
    ICON_ALERT("Alert", "Uyarı", "تنبيه", "Alarm", "Alerta", "Alerte", "Avviso", "Alerta", "Сигнал", "通知"),
    ICON_NOTES("Notes", "Notlar", "ملاحظات", "Notizen", "Notas", "Notes", "Note", "Notas", "Заметки", "ノート"),
    ICON_CALENDAR("Calendar", "Takvim", "تقويم", "Kalender", "Calendario", "Agenda", "Calendario", "Calendário", "Календарь", "予定"),
    SPARK_NAME_HINT("Spark Name (e.g. Flight Check-In)", "Spark adı (örn. Uçuş Check-In)", "اسم Spark (مثال: تسجيل الرحلة)", "Spark-Name (z. B. Flug-Check-in)", "Nombre (ej. Check-in del vuelo)", "Nom du Spark (ex. Enregistrement vol)", "Nome (es. Check-in volo)", "Nome (ex. Check-in do voo)", "Название (напр. Регистрация на рейс)", "Spark名（例：搭乗手続き）"),
    SPARK_ACTION_HINT("Trigger & Action (e.g. Adds boarding pass to Calendar)", "Tetikleyici ve eylem (örn. Biniş kartını Takvim'e ekler)", "المُشغّل والإجراء (مثال: إضافة بطاقة الصعود للتقويم)", "Auslöser & Aktion (z. B. Bordkarte in den Kalender)", "Disparador y acción (ej. Añade la tarjeta de embarque al Calendario)", "Déclencheur et action (ex. Ajoute la carte d'embarquement à l'agenda)", "Trigger e azione (es. Aggiunge la carta d'imbarco al Calendario)", "Gatilho e ação (ex. Adiciona o cartão de embarque ao Calendário)", "Триггер и действие (напр. Посадочный в Календарь)", "トリガーとアクション（例：搭乗券をカレンダーに追加）"),
    ADD_SPARK_TO_HOME("+ Add Spark to Home", "+ Spark'ı Ana Ekrana Ekle", "+ إضافة Spark إلى الرئيسية", "+ Spark hinzufügen", "+ Añadir Spark a Inicio", "+ Ajouter le Spark à l'accueil", "+ Aggiungi Spark alla Home", "+ Adicionar Spark ao Início", "+ Добавить Spark", "+ ホームにSparkを追加"),
    LOAD_DEFAULT_SPARKS("Load Default Sparks", "Varsayılan Spark'ları Yükle", "تحميل Sparks الافتراضية", "Standard-Sparks laden", "Cargar Sparks predeterminados", "Charger les Sparks par défaut", "Carica gli Spark predefiniti", "Carregar Sparks padrão", "Загрузить стандартные Spark", "初期Sparkを読み込む"),
    SWITCH_TO_EMPTY("Switch to Empty State", "Boş Ekrana Geç", "التبديل إلى الحالة الفارغة", "Zur leeren Ansicht", "Cambiar a vista vacía", "Passer à l'écran vide", "Passa alla vista vuota", "Mudar para tela vazia", "Показать пустой экран", "空の画面に切り替え"),

    // Results of a run, see [localizeRunText]
    EMAIL_ARRIVED("New email: {0}", "Yeni mail: {0}", "بريد جديد: {0}", "Neue E-Mail: {0}", "Correo nuevo: {0}", "Nouvel e-mail : {0}", "Nuova email: {0}", "Novo e-mail: {0}", "Новое письмо: {0}", "新着メール: {0}"),
    EMAIL_ARRIVED_FROM("New email from {0}: {1}", "{0} mail gönderdi: {1}", "بريد جديد من {0}: {1}", "Neue E-Mail von {0}: {1}", "Correo nuevo de {0}: {1}", "Nouvel e-mail de {0} : {1}", "Nuova email da {0}: {1}", "Novo e-mail de {0}: {1}", "Новое письмо от {0}: {1}", "{0}さんからの新着メール: {1}"),
    DAY_STARTS("Good morning! Your day is starting, take a look at your plans.", "Günaydın! Gün başlıyor, planlarına bir göz at.", "صباح الخير! يبدأ يومك، ألقِ نظرة على خططك.", "Guten Morgen! Dein Tag beginnt, wirf einen Blick auf deine Pläne.", "¡Buenos días! Empieza tu día, echa un vistazo a tus planes.", "Bonjour ! Votre journée commence, jetez un œil à vos projets.", "Buongiorno! La giornata inizia, dai un'occhiata ai tuoi piani.", "Bom dia! Seu dia está começando, dê uma olhada nos seus planos.", "Доброе утро! День начинается, взгляните на свои планы.", "おはようございます！今日の予定を確認しましょう。"),
    IT_IS_TIME("It's time.", "Vakti geldi.", "حان الوقت.", "Es ist so weit.", "Es la hora.", "C'est l'heure.", "È ora.", "Está na hora.", "Пора.", "時間です。"),
    DONE_CALENDAR_AND_NOTE("Added to your calendar and saved as a note.", "Takvimine eklendi ve not olarak kaydedildi.", "تمت الإضافة إلى تقويمك والحفظ كملاحظة.", "In deinen Kalender eingetragen und als Notiz gespeichert.", "Añadido a tu calendario y guardado como nota.", "Ajouté à votre agenda et enregistré comme note.", "Aggiunto al calendario e salvato come nota.", "Adicionado ao seu calendário e salvo como nota.", "Добавлено в календарь и сохранено как заметка.", "カレンダーに追加し、メモに保存しました。"),
    DONE_CALENDAR("Added to your calendar.", "Takvimine eklendi.", "تمت الإضافة إلى تقويمك.", "In deinen Kalender eingetragen.", "Añadido a tu calendario.", "Ajouté à votre agenda.", "Aggiunto al calendario.", "Adicionado ao seu calendário.", "Добавлено в календарь.", "カレンダーに追加しました。"),
    DONE_NOTE("Saved as a note.", "Not olarak kaydedildi.", "تم الحفظ كملاحظة.", "Als Notiz gespeichert.", "Guardado como nota.", "Enregistré comme note.", "Salvato come nota.", "Salvo como nota.", "Сохранено как заметка.", "メモに保存しました。"),
    DONE_REMINDER("Reminder sent.", "Hatırlatma gönderildi.", "تم إرسال التذكير.", "Erinnerung gesendet.", "Recordatorio enviado.", "Rappel envoyé.", "Promemoria inviato.", "Lembrete enviado.", "Напоминание отправлено.", "リマインダーを送信しました。"),
    RUN_COMPLETED("Completed {0} actions for \"{1}\".", "\"{1}\" çalıştı: {0} eylem tamamlandı.", "\"{1}\": اكتمل عدد الإجراءات {0}.", "\"{1}\": {0} Aktion(en) ausgeführt.", "\"{1}\": {0} acción(es) completada(s).", "« {1} » : {0} action(s) terminée(s).", "\"{1}\": azioni completate: {0}.", "\"{1}\": {0} ação(ões) concluída(s).", "«{1}»: выполнено действий: {0}.", "「{1}」：{0}件のアクションが完了しました。"),
    DRY_RUN_SIMULATED("Dry-run simulated {0} actions cleanly with zero side effects.", "Dry-Run {0} eylemi sorunsuz denedi, hiçbir şey değişmedi.", "جرّب Dry-Run عدد {0} من الإجراءات دون أي تأثير.", "Dry-Run hat {0} Aktion(en) ohne Nebenwirkungen getestet.", "Dry-Run simuló {0} acción(es) sin efectos.", "Le Dry-Run a simulé {0} action(s) sans effet.", "Dry-Run ha simulato {0} azione/i senza effetti.", "O Dry-Run simulou {0} ação(ões) sem efeitos.", "Dry-Run проверил действий: {0}, ничего не изменено.", "Dry-Runで{0}件のアクションを影響なしで確認しました。"),
    DRY_RUN_VALIDATED("Dry-run validated {0} steps with zero errors.", "Dry-Run {0} adımı hatasız doğruladı.", "تحقق Dry-Run من {0} خطوات دون أخطاء.", "Dry-Run hat {0} Schritt(e) fehlerfrei geprüft.", "Dry-Run validó {0} paso(s) sin errores.", "Le Dry-Run a validé {0} étape(s) sans erreur.", "Dry-Run ha verificato {0} passaggio/i senza errori.", "O Dry-Run validou {0} etapa(s) sem erros.", "Dry-Run проверил шагов: {0}, ошибок нет.", "Dry-Runで{0}ステップをエラーなしで確認しました。"),
    BLOCKED_BY_ISSUES("Blocked by {0} validation issues: {1}", "{0} doğrulama sorunu var: {1}", "توقف بسبب {0} من مشكلات التحقق: {1}", "Durch {0} Problem(e) blockiert: {1}", "Bloqueado por {0} problema(s): {1}", "Bloqué par {0} problème(s) : {1}", "Bloccato da {0} problema/i: {1}", "Bloqueado por {0} problema(s): {1}", "Остановлено, проблем: {0}. {1}", "{0}件の問題により停止しました：{1}"),
    BLOCKED_BY_VALIDATION("Blocked by validation: {0}", "Doğrulama geçilemedi: {0}", "توقف بسبب التحقق: {0}", "Prüfung fehlgeschlagen: {0}", "No superó la validación: {0}", "Validation échouée : {0}", "Verifica non superata: {0}", "Falhou na validação: {0}", "Проверка не пройдена: {0}", "検証エラー：{0}"),
    EMAIL_WITHOUT_DATE(
        "No date found in this email, so nothing was added to Calendar.",
        "Bu mailde tarih bulunamadı, takvime eklenmedi.",
        "لا يوجد تاريخ في هذه الرسالة، لذلك لم يُضف شيء إلى التقويم.",
        "In dieser E-Mail steht kein Datum, daher wurde nichts in den Kalender eingetragen.",
        "Este correo no tiene fecha, así que no se añadió nada al Calendario.",
        "Aucune date dans cet e-mail, rien n'a été ajouté à l'Agenda.",
        "In questa email non c'è una data, quindi non è stato aggiunto nulla al Calendario.",
        "Este e-mail não tem data, por isso nada foi adicionado à Agenda.",
        "В этом письме нет даты, поэтому в Календарь ничего не добавлено.",
        "このメールに日付がないため、カレンダーには追加していません。"
    ),
    EMAIL_NOT_READ(
        "AI could not read this email, so nothing was added to Calendar. Try again in a moment.",
        "Yapay zekâ bu maili okuyamadı, takvime eklenmedi. Birazdan tekrar dene.",
        "تعذّر على الذكاء الاصطناعي قراءة هذه الرسالة، لذلك لم يُضف شيء إلى التقويم. حاول مرة أخرى بعد قليل.",
        "Die KI konnte diese E-Mail nicht lesen, daher wurde nichts in den Kalender eingetragen. Versuche es gleich noch einmal.",
        "La IA no pudo leer este correo, así que no se añadió nada al Calendario. Inténtalo de nuevo en un momento.",
        "L'IA n'a pas pu lire cet e-mail, rien n'a été ajouté à l'Agenda. Réessayez dans un instant.",
        "L'IA non è riuscita a leggere questa email, quindi non è stato aggiunto nulla al Calendario. Riprova tra poco.",
        "A IA não conseguiu ler este e-mail, por isso nada foi adicionado à Agenda. Tente novamente em instantes.",
        "ИИ не смог прочитать это письмо, поэтому в Календарь ничего не добавлено. Попробуйте ещё раз чуть позже.",
        "AIがこのメールを読み取れなかったため、カレンダーには追加していません。少し後でもう一度お試しください。"
    ),
    EMAIL_DATE_PASSED(
        "The date in this email has passed, so nothing was added to Calendar.",
        "Bu maildeki tarih geçmiş, takvime eklenmedi.",
        "التاريخ في هذه الرسالة قد مضى، لذلك لم يُضف شيء إلى التقويم.",
        "Das Datum in dieser E-Mail ist vorbei, daher wurde nichts in den Kalender eingetragen.",
        "La fecha de este correo ya pasó, así que no se añadió nada al Calendario.",
        "La date de cet e-mail est passée, rien n'a été ajouté à l'Agenda.",
        "La data in questa email è passata, quindi non è stato aggiunto nulla al Calendario.",
        "A data deste e-mail já passou, por isso nada foi adicionado à Agenda.",
        "Дата в этом письме уже прошла, поэтому в Календарь ничего не добавлено.",
        "このメールの日付は過ぎているため、カレンダーには追加していません。"
    ),
    NEEDS_INTERNET("Connect to the internet and try again.", "İnternete bağlanıp tekrar dene.", "اتصل بالإنترنت وحاول مرة أخرى.", "Stelle eine Internetverbindung her und versuche es erneut.", "Conéctate a internet e inténtalo de nuevo.", "Connectez-vous à Internet et réessayez.", "Connettiti a Internet e riprova.", "Conecte-se à internet e tente novamente.", "Подключитесь к интернету и попробуйте ещё раз.", "インターネットに接続して、もう一度お試しください。"),
    AI_NOT_REACHED("The AI did not answer. Try again in a moment.", "Yapay zeka yanıt vermedi. Birazdan tekrar dene.", "لم يستجب الذكاء الاصطناعي. حاول مرة أخرى بعد قليل.", "Die KI hat nicht geantwortet. Versuche es gleich noch einmal.", "La IA no respondió. Inténtalo de nuevo en un momento.", "L'IA n'a pas répondu. Réessayez dans un instant.", "L'IA non ha risposto. Riprova tra poco.", "A IA não respondeu. Tente novamente em instantes.", "ИИ не ответил. Попробуйте ещё раз чуть позже.", "AIから応答がありません。少し後でもう一度お試しください。"),
    GMAIL_NOT_REACHED("Gmail did not answer. Try again in a moment.", "Gmail yanıt vermedi. Birazdan tekrar dene.", "لم يستجب Gmail. حاول مرة أخرى بعد قليل.", "Gmail hat nicht geantwortet. Versuche es gleich noch einmal.", "Gmail no respondió. Inténtalo de nuevo en un momento.", "Gmail n'a pas répondu. Réessayez dans un instant.", "Gmail non ha risposto. Riprova tra poco.", "O Gmail não respondeu. Tente novamente em instantes.", "Gmail не ответил. Попробуйте ещё раз чуть позже.", "Gmailから応答がありません。少し後でもう一度お試しください。"),
    GMAIL_NOT_ON_PHONE("This email is not a Google account on this phone.", "Bu e-posta, bu telefonda ekli bir Google hesabı değil.", "هذا البريد ليس حساب Google على هذا الهاتف.", "Diese E-Mail ist kein Google-Konto auf diesem Telefon.", "Este correo no es una cuenta de Google en este teléfono.", "Cet e-mail n'est pas un compte Google sur ce téléphone.", "Questa email non è un account Google su questo telefono.", "Este e-mail não é uma conta Google neste telefone.", "Эта почта не является аккаунтом Google на этом телефоне.", "このメールアドレスは、このスマートフォンのGoogleアカウントではありません。"),
    ACCOUNT_KEPT_OFFLINE("Your account was not deleted. Connect to the internet and try again.", "Hesabın silinmedi. İnternete bağlanıp tekrar dene.", "لم يتم حذف حسابك. اتصل بالإنترنت وحاول مرة أخرى.", "Dein Konto wurde nicht gelöscht. Stelle eine Internetverbindung her und versuche es erneut.", "Tu cuenta no se eliminó. Conéctate a internet e inténtalo de nuevo.", "Votre compte n'a pas été supprimé. Connectez-vous à Internet et réessayez.", "Il tuo account non è stato eliminato. Connettiti a Internet e riprova.", "Sua conta não foi excluída. Conecte-se à internet e tente novamente.", "Аккаунт не удалён. Подключитесь к интернету и попробуйте ещё раз.", "アカウントは削除されていません。インターネットに接続して、もう一度お試しください。"),
    ACCOUNT_KEPT_SIGN_IN("Your account was not deleted, because you did not confirm that it is yours.", "Hesabın silinmedi, çünkü sana ait olduğunu onaylamadın.", "لم يتم حذف حسابك لأنك لم تؤكد أنه لك.", "Dein Konto wurde nicht gelöscht, weil du nicht bestätigt hast, dass es dir gehört.", "Tu cuenta no se eliminó porque no confirmaste que es tuya.", "Votre compte n'a pas été supprimé, car vous n'avez pas confirmé qu'il est à vous.", "Il tuo account non è stato eliminato perché non hai confermato che è tuo.", "Sua conta não foi excluída porque você não confirmou que é sua.", "Аккаунт не удалён, потому что вы не подтвердили, что он ваш.", "本人確認ができなかったため、アカウントは削除されていません。"),
    ACCOUNT_GONE("This account can no longer be used here. Sign in again.", "Bu hesap artık burada kullanılamıyor. Tekrar giriş yap.", "لم يعد بالإمكان استخدام هذا الحساب هنا. سجّل الدخول مرة أخرى.", "Dieses Konto kann hier nicht mehr verwendet werden. Melde dich erneut an.", "Esta cuenta ya no se puede usar aquí. Inicia sesión de nuevo.", "Ce compte ne peut plus être utilisé ici. Reconnectez-vous.", "Questo account non può più essere usato qui. Accedi di nuovo.", "Esta conta não pode mais ser usada aqui. Entre novamente.", "Этим аккаунтом здесь больше нельзя пользоваться. Войдите снова.", "このアカウントはここでは使えなくなりました。もう一度ログインしてください。"),
    CONFIRM_WITH_PASSWORD("Enter your password to delete your account.", "Hesabını silmek için şifreni gir.", "أدخل كلمة المرور لحذف حسابك.", "Gib dein Passwort ein, um dein Konto zu löschen.", "Introduce tu contraseña para eliminar tu cuenta.", "Saisissez votre mot de passe pour supprimer votre compte.", "Inserisci la password per eliminare il tuo account.", "Digite sua senha para excluir sua conta.", "Введите пароль, чтобы удалить аккаунт.", "アカウントを削除するにはパスワードを入力してください。"),
    WRONG_PASSWORD("That password is not right.", "Bu şifre doğru değil.", "كلمة المرور غير صحيحة.", "Das Passwort stimmt nicht.", "La contraseña no es correcta.", "Ce mot de passe est incorrect.", "La password non è corretta.", "A senha não está correta.", "Неверный пароль.", "パスワードが正しくありません。"),
    ACCOUNT_KEPT("Your account was not deleted. Try again in a moment.", "Hesabın silinmedi. Birazdan tekrar dene.", "لم يتم حذف حسابك. حاول مرة أخرى بعد قليل.", "Dein Konto wurde nicht gelöscht. Versuche es gleich noch einmal.", "Tu cuenta no se eliminó. Inténtalo de nuevo en un momento.", "Votre compte n'a pas été supprimé. Réessayez dans un instant.", "Il tuo account non è stato eliminato. Riprova tra poco.", "Sua conta não foi excluída. Tente novamente em instantes.", "Аккаунт не удалён. Попробуйте ещё раз чуть позже.", "アカウントは削除されていません。少し後でもう一度お試しください。"),
    EVENT_ALREADY_ADDED("\"{0}\" is already in Calendar", "\"{0}\" zaten takvimde", "\"{0}\" موجود بالفعل في التقويم", "\"{0}\" steht schon im Kalender", "\"{0}\" ya está en el Calendario", "« {0} » est déjà dans l'Agenda", "\"{0}\" è già nel Calendario", "\"{0}\" já está na Agenda", "«{0}» уже есть в Календаре", "「{0}」は既にカレンダーにあります"),
    NOTE_ALREADY_SAVED("Note \"{0}\" is already in Notebook", "\"{0}\" notu zaten Not Defteri'nde", "الملاحظة \"{0}\" موجودة بالفعل في الدفتر", "Notiz \"{0}\" ist schon im Notizbuch", "La nota \"{0}\" ya está en el Cuaderno", "La note « {0} » est déjà dans le Carnet", "La nota \"{0}\" è già nel Taccuino", "A nota \"{0}\" já está no Caderno", "Заметка «{0}» уже есть в Блокноте", "メモ「{0}」は既にノートにあります"),
    TRACE_STEP_SKIPPED("[Skipped] {0}", "[Atlandı] {0}", "[تم التخطي] {0}", "[Übersprungen] {0}", "[Omitido] {0}", "[Ignoré] {0}", "[Saltato] {0}", "[Ignorado] {0}", "[Пропущено] {0}", "[スキップ] {0}"),
    KEYWORD_NOT_FOUND("Incoming text did not contain keyword \"{0}\".", "Gelen metinde \"{0}\" kelimesi yok.", "النص الوارد لا يحتوي على \"{0}\".", "Der Text enthält \"{0}\" nicht.", "El texto no contenía \"{0}\".", "Le texte ne contenait pas « {0} ».", "Il testo non conteneva \"{0}\".", "O texto não continha \"{0}\".", "В тексте нет слова «{0}».", "「{0}」が含まれていませんでした。"),
    NOTIFICATIONS_NOT_ALLOWED("Notification permission is not granted. Allow notifications to receive Spark alerts.", "Bildirim izni verilmemiş. Spark uyarıları için bildirimlere izin ver.", "إذن الإشعارات غير ممنوح. اسمح بالإشعارات لتلقي تنبيهات Spark.", "Benachrichtigungen sind nicht erlaubt. Erlaube sie, um Spark-Hinweise zu erhalten.", "Las notificaciones no están permitidas. Actívalas para recibir avisos de tus Sparks.", "Les notifications ne sont pas autorisées. Activez-les pour recevoir les alertes.", "Le notifiche non sono consentite. Attivale per ricevere gli avvisi.", "As notificações não estão permitidas. Ative-as para receber alertas.", "Уведомления не разрешены. Включите их, чтобы получать сигналы Spark.", "通知が許可されていません。Sparkの通知を受け取るには許可してください。"),
    NOTIFICATIONS_OFF("System notifications are turned off for ifx in Android Settings.", "Android Ayarları'nda ifx bildirimleri kapalı.", "إشعارات ifx متوقفة في إعدادات Android.", "Benachrichtigungen für ifx sind in den Android-Einstellungen aus.", "Las notificaciones de ifx están desactivadas en los ajustes de Android.", "Les notifications d'ifx sont désactivées dans les paramètres Android.", "Le notifiche di ifx sono disattivate nelle impostazioni Android.", "As notificações do ifx estão desativadas nas configurações do Android.", "Уведомления ifx отключены в настройках Android.", "Androidの設定でifxの通知がオフになっています。"),
    NOTIFICATION_SENT("Sent Android notification \"{0}\"", "\"{0}\" bildirimi gönderildi", "تم إرسال الإشعار \"{0}\"", "Benachrichtigung \"{0}\" gesendet", "Notificación \"{0}\" enviada", "Notification « {0} » envoyée", "Notifica \"{0}\" inviata", "Notificação \"{0}\" enviada", "Уведомление «{0}» отправлено", "通知「{0}」を送信しました"),
    NOTE_AUTO_SAVED("Auto-saved \"{0}\" to Offline Notebook.", "\"{0}\" Not Defteri'ne otomatik kaydedildi.", "تم حفظ \"{0}\" تلقائياً في الدفتر.", "\"{0}\" automatisch im Notizbuch gespeichert.", "\"{0}\" se guardó en el Cuaderno.", "« {0} » enregistré dans le Carnet.", "\"{0}\" salvato nel Taccuino.", "\"{0}\" salvo no Caderno.", "«{0}» сохранено в Заметках.", "「{0}」をノートに自動保存しました。"),
    NOTE_SAVED("Saved offline note \"{0}\" to Notebook", "\"{0}\" notu Not Defteri'ne kaydedildi", "تم حفظ الملاحظة \"{0}\" في الدفتر", "Notiz \"{0}\" im Notizbuch gespeichert", "Nota \"{0}\" guardada en el Cuaderno", "Note « {0} » enregistrée dans le Carnet", "Nota \"{0}\" salvata nel Taccuino", "Nota \"{0}\" salva no Caderno", "Заметка «{0}» сохранена", "メモ「{0}」をノートに保存しました"),
    CALENDAR_NOT_ALLOWED("Calendar permission is not granted. Allow Calendar access to add events automatically.", "Takvim izni verilmemiş. Etkinlik eklemek için Takvim erişimine izin ver.", "إذن التقويم غير ممنوح. اسمح بالوصول لإضافة الأحداث تلقائياً.", "Kein Zugriff auf den Kalender. Erlaube ihn, um Termine einzutragen.", "Falta el permiso de Calendario. Concédelo para añadir eventos.", "L'accès au calendrier n'est pas autorisé. Activez-le pour ajouter des événements.", "Manca il permesso per il Calendario. Concedilo per aggiungere eventi.", "Falta a permissão do Calendário. Conceda-a para adicionar eventos.", "Нет доступа к Календарю. Разрешите его, чтобы добавлять события.", "カレンダーへのアクセスが許可されていません。予定を追加するには許可してください。"),
    NO_CALENDAR("No writable Calendar found on this device.", "Bu cihazda yazılabilir bir Takvim bulunamadı.", "لم يتم العثور على تقويم قابل للكتابة.", "Kein beschreibbarer Kalender auf diesem Gerät.", "No hay ningún calendario editable en este dispositivo.", "Aucun calendrier modifiable sur cet appareil.", "Nessun calendario modificabile su questo dispositivo.", "Nenhum calendário editável neste dispositivo.", "На устройстве нет доступного календаря.", "書き込み可能なカレンダーがありません。"),
    CALENDAR_REJECTED("Calendar provider rejected event insertion.", "Takvim etkinliği kabul etmedi.", "رفض التقويم إضافة الحدث.", "Der Kalender hat den Termin abgelehnt.", "El calendario rechazó el evento.", "Le calendrier a refusé l'événement.", "Il calendario ha rifiutato l'evento.", "O calendário recusou o evento.", "Календарь не принял событие.", "カレンダーに予定を追加できませんでした。"),
    CALENDAR_DENIED("Calendar access was denied by Android.", "Android, Takvim erişimini reddetti.", "رفض Android الوصول إلى التقويم.", "Android hat den Kalenderzugriff verweigert.", "Android denegó el acceso al calendario.", "Android a refusé l'accès au calendrier.", "Android ha negato l'accesso al calendario.", "O Android negou o acesso ao calendário.", "Android запретил доступ к календарю.", "Androidによりカレンダーへのアクセスが拒否されました。"),
    EVENT_ADDED("Added \"{0}\" to {1} ({2}).", "\"{0}\", {1} takvimine eklendi ({2}).", "تمت إضافة \"{0}\" إلى {1} ({2}).", "\"{0}\" zu {1} hinzugefügt ({2}).", "\"{0}\" añadido a {1} ({2}).", "« {0} » ajouté à {1} ({2}).", "\"{0}\" aggiunto a {1} ({2}).", "\"{0}\" adicionado a {1} ({2}).", "«{0}» добавлено в {1} ({2}).", "「{0}」を{1}に追加しました（{2}）。"),
    EVENT_ADDED_WITH_ALERT("Added \"{0}\" to {1} ({2}, alert {3}m before)", "\"{0}\", {1} takvimine eklendi ({2}, {3} dk önce uyarı)", "تمت إضافة \"{0}\" إلى {1} ({2}، تنبيه قبل {3} د)", "\"{0}\" zu {1} hinzugefügt ({2}, Hinweis {3} Min. vorher)", "\"{0}\" añadido a {1} ({2}, aviso {3} min antes)", "« {0} » ajouté à {1} ({2}, alerte {3} min avant)", "\"{0}\" aggiunto a {1} ({2}, avviso {3} min prima)", "\"{0}\" adicionado a {1} ({2}, alerta {3} min antes)", "«{0}» добавлено в {1} ({2}, сигнал за {3} мин)", "「{0}」を{1}に追加しました（{2}、{3}分前に通知）"),
    TRACE_MATCHED("[Trigger] {0} — matched", "[Tetikleyici] {0} — eşleşti", "[المُشغّل] {0} — تطابق", "[Auslöser] {0} – erfüllt", "[Disparador] {0} — coincide", "[Déclencheur] {0} — validé", "[Trigger] {0} — corrisponde", "[Gatilho] {0} — correspondeu", "[Триггер] {0} — сработал", "[トリガー] {0} — 一致"),
    TRACE_SKIPPED("[Trigger] {0} — skipped ({1})", "[Tetikleyici] {0} — atlandı ({1})", "[المُشغّل] {0} — تم التخطي ({1})", "[Auslöser] {0} – übersprungen ({1})", "[Disparador] {0} — omitido ({1})", "[Déclencheur] {0} — ignoré ({1})", "[Trigger] {0} — saltato ({1})", "[Gatilho] {0} — ignorado ({1})", "[Триггер] {0} — пропущен ({1})", "[トリガー] {0} — スキップ（{1}）"),
    TRACE_EXECUTED("[Executed] {0}", "[Yapıldı] {0}", "[تم التنفيذ] {0}", "[Ausgeführt] {0}", "[Ejecutado] {0}", "[Exécuté] {0}", "[Eseguito] {0}", "[Executado] {0}", "[Выполнено] {0}", "[実行済み] {0}"),
    TRACE_FAILED("[Action Failed] {0}", "[Eylem başarısız] {0}", "[فشل الإجراء] {0}", "[Aktion fehlgeschlagen] {0}", "[Acción fallida] {0}", "[Échec de l'action] {0}", "[Azione fallita] {0}", "[Ação falhou] {0}", "[Действие не удалось] {0}", "[アクション失敗] {0}"),
    TRACE_VALIDATED("{0} — validated OK", "{0} — doğrulandı", "{0} — تم التحقق", "{0} – geprüft", "{0} — validado", "{0} — validé", "{0} — verificato", "{0} — validado", "{0} — проверено", "{0} — 確認OK");

    fun of(language: AppLanguage, vararg args: Any): String {
        val template = when (language) {
            AppLanguage.ENGLISH -> en
            AppLanguage.TURKISH -> tr
            AppLanguage.ARABIC -> ar
            AppLanguage.GERMAN -> de
            AppLanguage.SPANISH -> es
            AppLanguage.FRENCH -> fr
            AppLanguage.ITALIAN -> it
            AppLanguage.PORTUGUESE -> pt
            AppLanguage.RUSSIAN -> ru
            AppLanguage.JAPANESE -> ja
        }
        return if (args.isEmpty()) template else PLACEHOLDER.replace(template) { args[it.groupValues[1].toInt()].toString() }
    }

    internal companion object {
        val PLACEHOLDER = Regex("""\{(\d)\}""")
    }
}

private val builderOptions = with(IfxText.entries) {
    subList(indexOf(IfxText.REAL_TIME), indexOf(IfxText.CALENDAR_ARCHIVE) + 1).associateBy { it.en }
}

/** The Builder keeps the English values, because the engine reads them. Only what is shown is translated. */
internal fun localizeBuilderOption(raw: String, language: AppLanguage): String =
    builderOptions[raw]?.of(language) ?: localizePresetParamValue(raw, language)

/** "Notification · Immediately", or what a step does in a sentence. */
internal fun localizeStepHint(raw: String, language: AppLanguage): String =
    listOf(IfxText.WATCHES, IfxText.RUNS_AFTER_PREVIOUS).firstOrNull { it.en == raw }?.of(language)
        ?: raw.split(" · ").joinToString(" · ") {
            val service = localizeServiceName(it, builderStringsForLanguage(language))
            if (service == it) localizeBuilderOption(it, language) else service
        }

/** Texts that the engine writes, from the most to the least specific. */
private val runTexts: List<Pair<Regex, IfxText>> = listOf(
    IfxText.EVENT_ADDED_WITH_ALERT, IfxText.EVENT_ADDED,
    IfxText.DONE_CALENDAR_AND_NOTE, IfxText.DONE_CALENDAR, IfxText.DONE_NOTE, IfxText.DONE_REMINDER,
    IfxText.RUN_COMPLETED, IfxText.DRY_RUN_SIMULATED, IfxText.DRY_RUN_VALIDATED,
    IfxText.BLOCKED_BY_ISSUES, IfxText.BLOCKED_BY_VALIDATION, IfxText.KEYWORD_NOT_FOUND,
    IfxText.NO_EMAIL_MATCHED, IfxText.EMAIL_WITHOUT_DATE, IfxText.EMAIL_NOT_READ, IfxText.EMAIL_DATE_PASSED, IfxText.EVENT_ALREADY_ADDED, IfxText.NOTE_ALREADY_SAVED,
    IfxText.NOTIFICATIONS_NOT_ALLOWED, IfxText.NOTIFICATIONS_OFF, IfxText.NOTIFICATION_SENT,
    IfxText.NOTE_AUTO_SAVED, IfxText.NOTE_SAVED,
    IfxText.CALENDAR_NOT_ALLOWED, IfxText.NO_CALENDAR, IfxText.CALENDAR_REJECTED, IfxText.CALENDAR_DENIED,
    IfxText.TRACE_MATCHED, IfxText.TRACE_SKIPPED, IfxText.TRACE_STEP_SKIPPED, IfxText.TRACE_EXECUTED, IfxText.TRACE_FAILED, IfxText.TRACE_VALIDATED
).map { text ->
    val pattern = IfxText.PLACEHOLDER.split(text.en).joinToString("(.+?)") { part ->
        // "1 action", "2 actions": what is optional must stand outside of the quoted text.
        Regex.escape(part).replace(Regex("(action|step|issue)s\\b"), "$1\\\\Es?\\\\Q")
    }
    Regex(pattern, RegexOption.DOT_MATCHES_ALL) to text
}

private val stepNumber = Regex("""^(\d+\. )(.*)$""", RegexOption.DOT_MATCHES_ALL)

/**
 * What the engine reports about a run is stored in English, so that a run can be read in whatever
 * language the app is in later. Returns [raw] if it is something else, such as the user's words.
 */
internal fun localizeRunText(raw: String, language: AppLanguage): String {
    if (language == AppLanguage.ENGLISH) return raw
    stepNumber.matchEntire(raw)?.groupValues?.get(2)?.let { step ->
        return raw.removeSuffix(step) + localizeRunText(step, language)
    }
    for ((pattern, text) in runTexts) {
        val values = pattern.matchEntire(raw)?.groupValues?.drop(1) ?: continue
        val shown = values.map { localizeKnownSparkTitle(localizeRunText(it, language), language) }
        return text.of(language, *shown.toTypedArray())
    }
    return raw
}

/** When a Spark runs next, as the scheduler tells it: "Today · 08:00 AM", "in 20s", "Mon · 08:00 AM". */
internal fun localizeSchedule(raw: String, language: AppLanguage): String {
    if (language == AppLanguage.ENGLISH) return raw
    listOf(IfxText.GMAIL_CHECK, IfxText.BEFORE_EVENTS, IfxText.NO_EVENT_YET).firstOrNull { it.en == raw }?.let { return it.of(language) }
    Regex("""in (\d+)s""").matchEntire(raw)?.let { return IfxText.IN_SECONDS.of(language, it.groupValues[1]) }
    val (day, time) = raw.split(" · ", limit = 2).takeIf { it.size == 2 } ?: return raw
    val shownDay = listOf(IfxText.TODAY, IfxText.TOMORROW).firstOrNull { it.en == day }?.of(language)
        ?: IfxText.entries.firstOrNull { it in IfxText.MONDAY..IfxText.SUNDAY && it.en.take(3) == day }?.of(language)
        ?: localizePresetParamValue(day, language)
    return "$shownDay · $time"
}
