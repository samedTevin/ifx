package com.samedtevin.ifx.home.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.ui.theme.Inter

data class ConnectedAppsStrings(
    val sectionHeaderCaps: String,
    val manageLink: String,
    val titlePrefix: String,
    val titleHighlight: String,
    val subtitle: String,
    val availableNowCaps: String,
    val comingSoonCaps: String,
    val usedByEmailSparks: String,
    val profileReadOnlySub: String,
    val connectedPill: String,
    val connectAction: String,
    val onPill: String,
    val offPill: String,
    val readOnlyBullet: String,
    val onlyTurnedOnBullet: String,
    val manageAccessBtn: String,
    val disconnectBtn: String,
    val connectGmailBtn: String,
    val moreTriggersTitle: String,
    val moreTriggersSub: String,
    val soonPill: String,
    val notifTriggerSub: String,
    val healthTriggerSub: String,
    val andMoreTitle: String,
    val andMoreSub: String,
    val manageGmailTitle: String,
    val connectedGoogleAccount: String,
    val readOnlyHeading: String,
    val readOnlyBody: String,
    val openGooglePermissions: String,
    val refreshConnection: String,
    val comingSoonLine1: (String) -> String,
    val comingSoonHighlight: String,
    val comingSoonBodyNotif: (String) -> String,
    val comingSoonBodyHealth: String,
    val gotItBtn: String
)

fun connectedAppsStringsFor(language: AppLanguage): ConnectedAppsStrings = when (language) {
    AppLanguage.ENGLISH -> ConnectedAppsStrings(
        sectionHeaderCaps = "CONNECTED APPS",
        manageLink = "Manage ›",
        titlePrefix = "Connected",
        titleHighlight = "apps",
        subtitle = "Let Sparks start from the apps you use. You stay in control of every connection.",
        availableNowCaps = "AVAILABLE NOW",
        comingSoonCaps = "COMING SOON",
        usedByEmailSparks = "Used by Email Sparks",
        profileReadOnlySub = "Read-only access for Email Sparks",
        connectedPill = "Connected ✓",
        connectAction = "Connect",
        onPill = "On ✓",
        offPill = "Off",
        readOnlyBullet = "Read-only access.",
        onlyTurnedOnBullet = "Only used by Sparks you turn on.",
        manageAccessBtn = "Manage access",
        disconnectBtn = "Disconnect",
        connectGmailBtn = "Connect Gmail",
        moreTriggersTitle = "More triggers",
        moreTriggersSub = "Messaging, health",
        soonPill = "Soon",
        notifTriggerSub = "Start Sparks from notifications",
        healthTriggerSub = "Heart rate and other sensor triggers",
        andMoreTitle = "And more",
        andMoreSub = "New apps and triggers can be added over time.",
        manageGmailTitle = "Manage Gmail access",
        connectedGoogleAccount = "Connected Google account",
        readOnlyHeading = "Read-only access",
        readOnlyBody = "ifx only reads your inbox for Email Sparks you turn on. It never sends or deletes emails.",
        openGooglePermissions = "Google Account Permissions ↗",
        refreshConnection = "Refresh connection",
        comingSoonLine1 = { "$it is coming" },
        comingSoonHighlight = "soon",
        comingSoonBodyNotif = { "Sparks will be able to start from $it notifications. It is planned for a later release and is not part of this version." },
        comingSoonBodyHealth = "Sparks will be able to start from Health Connect heart rate and sensor triggers. It is planned for a later release and is not part of this version.",
        gotItBtn = "Got it"
    )
    AppLanguage.TURKISH -> ConnectedAppsStrings(
        sectionHeaderCaps = "BAĞLI UYGULAMALAR",
        manageLink = "Yönet ›",
        titlePrefix = "Bağlı",
        titleHighlight = "uygulamalar",
        subtitle = "Spark'ların kullandığın uygulamalardan başlamasını sağla. Her bağlantının kontrolü sende.",
        availableNowCaps = "ŞİMDİ KULLANILABİLİR",
        comingSoonCaps = "YAKINDA",
        usedByEmailSparks = "E-posta Spark'ları kullanır",
        profileReadOnlySub = "E-posta Spark'ları için salt okunur erişim",
        connectedPill = "Bağlı ✓",
        connectAction = "Bağla",
        onPill = "Açık ✓",
        offPill = "Kapalı",
        readOnlyBullet = "Salt okunur erişim.",
        onlyTurnedOnBullet = "Yalnızca açtığın Spark'lar kullanır.",
        manageAccessBtn = "Erişimi yönet",
        disconnectBtn = "Bağlantıyı kes",
        connectGmailBtn = "Gmail'i Bağla",
        moreTriggersTitle = "Daha fazla tetikleyici",
        moreTriggersSub = "Mesajlaşma, sağlık",
        soonPill = "Yakında",
        notifTriggerSub = "Bildirimlerden Spark başlat",
        healthTriggerSub = "Nabız ve diğer sensör tetikleyicileri",
        andMoreTitle = "Ve daha fazlası",
        andMoreSub = "Zamanla yeni uygulamalar ve tetikleyiciler eklenecek.",
        manageGmailTitle = "Gmail Erişimini Yönet",
        connectedGoogleAccount = "Bağlı Google hesabı",
        readOnlyHeading = "Salt okunur erişim",
        readOnlyBody = "ifx yalnızca açtığın E-posta Spark'ları için gelen kutusunu okur. Hiçbir zaman e-posta göndermez veya silmez.",
        openGooglePermissions = "Google Hesap İzinlerini Aç ↗",
        refreshConnection = "Bağlantıyı Yenile",
        comingSoonLine1 = { "$it yakında" },
        comingSoonHighlight = "geliyor",
        comingSoonBodyNotif = { "Spark'lar $it bildirimleriyle başlayabilecek. Sonraki sürümler için planlandı ve bu sürümde yer almıyor." },
        comingSoonBodyHealth = "Spark'lar Health Connect nabız ve sensör verileriyle başlayabilecek. Sonraki sürümler için planlandı ve bu sürümde yer almıyor.",
        gotItBtn = "Anladım"
    )
    AppLanguage.GERMAN -> ConnectedAppsStrings(
        sectionHeaderCaps = "VERBUNDENE APPS",
        manageLink = "Verwalten ›",
        titlePrefix = "Verbundene",
        titleHighlight = "Apps",
        subtitle = "Starte Sparks direkt aus deinen Apps. Du behältst jederzeit die Kontrolle über jede Verbindung.",
        availableNowCaps = "JETZT VERFÜGBAR",
        comingSoonCaps = "DEMNÄCHST",
        usedByEmailSparks = "Genutzt von E-Mail-Sparks",
        profileReadOnlySub = "Nur-Lesezugriff für E-Mail-Sparks",
        connectedPill = "Verbunden ✓",
        connectAction = "Verbinden",
        onPill = "An ✓",
        offPill = "Aus",
        readOnlyBullet = "Nur-Lesezugriff.",
        onlyTurnedOnBullet = "Nur für von dir aktivierte Sparks genutzt.",
        manageAccessBtn = "Zugriff verwalten",
        disconnectBtn = "Trennen",
        connectGmailBtn = "Gmail verbinden",
        moreTriggersTitle = "Weitere Auslöser",
        moreTriggersSub = "Nachrichten, Gesundheit",
        soonPill = "Bald",
        notifTriggerSub = "Sparks über Benachrichtigungen starten",
        healthTriggerSub = "Herzfrequenz- und andere Sensor-Auslöser",
        andMoreTitle = "Und mehr",
        andMoreSub = "Neue Apps und Auslöser können mit der Zeit folgen.",
        manageGmailTitle = "Gmail-Zugriff verwalten",
        connectedGoogleAccount = "Verbundenes Google-Konto",
        readOnlyHeading = "Nur-Lesezugriff",
        readOnlyBody = "ifx liest dein Postfach nur für aktivierte E-Mail-Sparks. Es sendet oder löscht niemals E-Mails.",
        openGooglePermissions = "Google-Kontoberechtigungen ↗",
        refreshConnection = "Verbindung aktualisieren",
        comingSoonLine1 = { "$it kommt" },
        comingSoonHighlight = "bald",
        comingSoonBodyNotif = { "Sparks werden über $it-Benachrichtigungen starten können. Dies ist für eine spätere Version geplant." },
        comingSoonBodyHealth = "Sparks werden über Herzfrequenz- und Sensordaten von Health Connect starten können. Geplant für eine spätere Version.",
        gotItBtn = "Verstanden"
    )
    AppLanguage.SPANISH -> ConnectedAppsStrings(
        sectionHeaderCaps = "APPS CONECTADAS",
        manageLink = "Gestionar ›",
        titlePrefix = "Apps",
        titleHighlight = "conectadas",
        subtitle = "Deja que tus Sparks empiecen desde tus apps. Tú mantienes el control de cada conexión.",
        availableNowCaps = "DISPONIBLE AHORA",
        comingSoonCaps = "PRÓXIMAMENTE",
        usedByEmailSparks = "Usado por Sparks de correo",
        profileReadOnlySub = "Acceso de solo lectura para Sparks de correo",
        connectedPill = "Conectado ✓",
        connectAction = "Conectar",
        onPill = "Activo ✓",
        offPill = "Inactivo",
        readOnlyBullet = "Acceso de solo lectura.",
        onlyTurnedOnBullet = "Solo usado por los Sparks que actives.",
        manageAccessBtn = "Gestionar acceso",
        disconnectBtn = "Desconectar",
        connectGmailBtn = "Conectar Gmail",
        moreTriggersTitle = "Más activadores",
        moreTriggersSub = "Mensajería, salud",
        soonPill = "Pronto",
        notifTriggerSub = "Inicia Sparks desde notificaciones",
        healthTriggerSub = "Ritmo cardíaco y otros sensores",
        andMoreTitle = "Y más",
        andMoreSub = "Se podrán añadir nuevas apps y activadores con el tiempo.",
        manageGmailTitle = "Gestionar acceso a Gmail",
        connectedGoogleAccount = "Cuenta de Google conectada",
        readOnlyHeading = "Acceso de solo lectura",
        readOnlyBody = "ifx solo lee tu bandeja para los Sparks de correo activos. Nunca envía ni borra correos.",
        openGooglePermissions = "Permisos de cuenta Google ↗",
        refreshConnection = "Actualizar conexión",
        comingSoonLine1 = { "$it llegará" },
        comingSoonHighlight = "pronto",
        comingSoonBodyNotif = { "Los Sparks podrán iniciarse desde notificaciones de $it. Está planeado para una versión futura." },
        comingSoonBodyHealth = "Los Sparks podrán iniciarse con datos de ritmo cardíaco y sensores de Health Connect en una futura versión.",
        gotItBtn = "Entendido"
    )
    AppLanguage.FRENCH -> ConnectedAppsStrings(
        sectionHeaderCaps = "APPS CONNECTÉES",
        manageLink = "Gérer ›",
        titlePrefix = "Apps",
        titleHighlight = "connectées",
        subtitle = "Laissez vos Sparks démarrer depuis vos apps. Vous gardez le contrôle de chaque connexion.",
        availableNowCaps = "DISPONIBLE",
        comingSoonCaps = "BIENTÔT",
        usedByEmailSparks = "Utilisé par les Sparks e-mail",
        profileReadOnlySub = "Accès lecture seule pour les Sparks e-mail",
        connectedPill = "Connecté ✓",
        connectAction = "Connecter",
        onPill = "Actif ✓",
        offPill = "Inactif",
        readOnlyBullet = "Accès en lecture seule.",
        onlyTurnedOnBullet = "Utilisé uniquement par vos Sparks actifs.",
        manageAccessBtn = "Gérer l'accès",
        disconnectBtn = "Déconnecter",
        connectGmailBtn = "Connecter Gmail",
        moreTriggersTitle = "Plus de déclencheurs",
        moreTriggersSub = "Messagerie, santé",
        soonPill = "Bientôt",
        notifTriggerSub = "Démarrer des Sparks depuis les notifications",
        healthTriggerSub = "Fréquence cardiaque et autres capteurs",
        andMoreTitle = "Et plus encore",
        andMoreSub = "De nouvelles apps et déclencheurs pourront être ajoutés.",
        manageGmailTitle = "Gérer l'accès Gmail",
        connectedGoogleAccount = "Compte Google connecté",
        readOnlyHeading = "Accès en lecture seule",
        readOnlyBody = "ifx lit votre boîte uniquement pour les Sparks e-mail activés. Il n'envoie et ne supprime jamais d'e-mails.",
        openGooglePermissions = "Autorisations du compte Google ↗",
        refreshConnection = "Actualiser la connexion",
        comingSoonLine1 = { "$it arrive" },
        comingSoonHighlight = "bientôt",
        comingSoonBodyNotif = { "Les Sparks pourront démarrer depuis les notifications $it. Prévu pour une version ultérieure." },
        comingSoonBodyHealth = "Les Sparks pourront démarrer depuis les capteurs Health Connect dans une version ultérieure.",
        gotItBtn = "Compris"
    )
    AppLanguage.ITALIAN -> ConnectedAppsStrings(
        sectionHeaderCaps = "APP CONNESSE",
        manageLink = "Gestisci ›",
        titlePrefix = "App",
        titleHighlight = "connesse",
        subtitle = "Avvia gli Spark dalle app che usi. Hai sempre il controllo su ogni connessione.",
        availableNowCaps = "DISPONIBILE ORA",
        comingSoonCaps = "IN ARRIVO",
        usedByEmailSparks = "Usato dagli Spark email",
        profileReadOnlySub = "Accesso in sola lettura per gli Spark email",
        connectedPill = "Connesso ✓",
        connectAction = "Connetti",
        onPill = "Attivo ✓",
        offPill = "Spento",
        readOnlyBullet = "Accesso in sola lettura.",
        onlyTurnedOnBullet = "Usato solo dagli Spark che attivi.",
        manageAccessBtn = "Gestisci accesso",
        disconnectBtn = "Disconnetti",
        connectGmailBtn = "Connetti Gmail",
        moreTriggersTitle = "Altri trigger",
        moreTriggersSub = "Messaggistica, salute",
        soonPill = "Presto",
        notifTriggerSub = "Avvia Spark dalle notifiche",
        healthTriggerSub = "Battito cardiaco e altri sensori",
        andMoreTitle = "E altro ancora",
        andMoreSub = "Nuove app e trigger possono essere aggiunti nel tempo.",
        manageGmailTitle = "Gestisci accesso Gmail",
        connectedGoogleAccount = "Account Google connesso",
        readOnlyHeading = "Accesso in sola lettura",
        readOnlyBody = "ifx legge la posta solo per gli Spark email attivi. Non invia né elimina mai email.",
        openGooglePermissions = "Autorizzazioni account Google ↗",
        refreshConnection = "Aggiorna connessione",
        comingSoonLine1 = { "$it arriva" },
        comingSoonHighlight = "presto",
        comingSoonBodyNotif = { "Gli Spark potranno avviarsi dalle notifiche di $it. È previsto per una versione futura." },
        comingSoonBodyHealth = "Gli Spark potranno avviarsi dai sensori Health Connect in una versione futura.",
        gotItBtn = "Ho capito"
    )
    AppLanguage.PORTUGUESE -> ConnectedAppsStrings(
        sectionHeaderCaps = "APPS CONECTADOS",
        manageLink = "Gerenciar ›",
        titlePrefix = "Apps",
        titleHighlight = "conectados",
        subtitle = "Deixe os Sparks começarem nos apps que você usa. Você controla cada conexão.",
        availableNowCaps = "DISPONÍVEL AGORA",
        comingSoonCaps = "EM BREVE",
        usedByEmailSparks = "Usado por Sparks de e-mail",
        profileReadOnlySub = "Acesso somente leitura para Sparks de e-mail",
        connectedPill = "Conectado ✓",
        connectAction = "Conectar",
        onPill = "Ativo ✓",
        offPill = "Inativo",
        readOnlyBullet = "Acesso somente leitura.",
        onlyTurnedOnBullet = "Usado apenas pelos Sparks que você ativar.",
        manageAccessBtn = "Gerenciar acesso",
        disconnectBtn = "Desconectar",
        connectGmailBtn = "Conectar Gmail",
        moreTriggersTitle = "Mais gatilhos",
        moreTriggersSub = "Mensagens, saúde",
        soonPill = "Em breve",
        notifTriggerSub = "Iniciar Sparks por notificações",
        healthTriggerSub = "Batimentos cardíacos e outros sensores",
        andMoreTitle = "E mais",
        andMoreSub = "Novos apps e gatilhos podem ser adicionados com o tempo.",
        manageGmailTitle = "Gerenciar acesso ao Gmail",
        connectedGoogleAccount = "Conta Google conectada",
        readOnlyHeading = "Acesso somente leitura",
        readOnlyBody = "O ifx lê sua caixa apenas para Sparks de e-mail ativados. Ele nunca envia nem apaga e-mails.",
        openGooglePermissions = "Permissões da conta Google ↗",
        refreshConnection = "Atualizar conexão",
        comingSoonLine1 = { "$it chega" },
        comingSoonHighlight = "em breve",
        comingSoonBodyNotif = { "Os Sparks poderão iniciar pelas notificações do $it. Planejado para uma versão futura." },
        comingSoonBodyHealth = "Os Sparks poderão iniciar por sensores do Health Connect em uma versão futura.",
        gotItBtn = "Entendi"
    )
    AppLanguage.ARABIC -> ConnectedAppsStrings(
        sectionHeaderCaps = "التطبيقات المتصلة",
        manageLink = "إدارة ‹",
        titlePrefix = "التطبيقات",
        titleHighlight = "المتصلة",
        subtitle = "دع Sparks تبدأ من التطبيقات التي تستخدمها. أنت تتحكم في كل اتصال.",
        availableNowCaps = "متاح الآن",
        comingSoonCaps = "قريباً",
        usedByEmailSparks = "مستخدم لأتمتة البريد الإلكتروني",
        profileReadOnlySub = "وصول للقراءة فقط لأتمتة البريد",
        connectedPill = "متصل ✓",
        connectAction = "اتصال",
        onPill = "مفعّل ✓",
        offPill = "متوقف",
        readOnlyBullet = "وصول للقراءة فقط.",
        onlyTurnedOnBullet = "يُستخدم فقط مع Sparks التي تفعّلها.",
        manageAccessBtn = "إدارة الوصول",
        disconnectBtn = "قطع الاتصال",
        connectGmailBtn = "ربط Gmail",
        moreTriggersTitle = "المزيد من المشغّلات",
        moreTriggersSub = "الرسائل، الصحة",
        soonPill = "قريباً",
        notifTriggerSub = "بدء Sparks من الإشعارات",
        healthTriggerSub = "نبض القلب ومستشعرات أخرى",
        andMoreTitle = "والمزيد",
        andMoreSub = "يمكن إضافة تطبيقات ومشغّلات جديدة لاحقاً.",
        manageGmailTitle = "إدارة وصول Gmail",
        connectedGoogleAccount = "حساب Google المتصل",
        readOnlyHeading = "وصول للقراءة فقط",
        readOnlyBody = "يقرأ ifx بريدك الوارد فقط لأتمتة البريد المفعّلة، ولا يرسل أو يحذف أي رسائل أبداً.",
        openGooglePermissions = "أذونات حساب Google ↗",
        refreshConnection = "تحديث الاتصال",
        comingSoonLine1 = { "$it قادم" },
        comingSoonHighlight = "قريباً",
        comingSoonBodyNotif = { "ستتمكن Sparks من البدء من إشعارات $it في إصدار مستقبلي." },
        comingSoonBodyHealth = "ستتمكن Sparks من البدء من بيانات نبض القلب ومستشعرات Health Connect في إصدار مستقبلي.",
        gotItBtn = "حسناً"
    )
    AppLanguage.JAPANESE -> ConnectedAppsStrings(
        sectionHeaderCaps = "連携アプリ",
        manageLink = "管理 ›",
        titlePrefix = "連携",
        titleHighlight = "アプリ",
        subtitle = "普段のアプリからSparkを開始できます。すべての連携は自分で管理できます。",
        availableNowCaps = "利用可能",
        comingSoonCaps = "近日公開",
        usedByEmailSparks = "メールSparkで使用",
        profileReadOnlySub = "メールSpark用の読み取り専用アクセス",
        connectedPill = "連携済み ✓",
        connectAction = "連携する",
        onPill = "オン ✓",
        offPill = "オフ",
        readOnlyBullet = "読み取り専用アクセス。",
        onlyTurnedOnBullet = "有効にしたSparkのみが使用します。",
        manageAccessBtn = "アクセス管理",
        disconnectBtn = "連携解除",
        connectGmailBtn = "Gmailを連携",
        moreTriggersTitle = "その他のトリガー",
        moreTriggersSub = "メッセージ、ヘルスケア",
        soonPill = "近日",
        notifTriggerSub = "通知からSparkを開始",
        healthTriggerSub = "心拍数やセンサーのトリガー",
        andMoreTitle = "さらに追加予定",
        andMoreSub = "新しいアプリやトリガーは順次追加されます。",
        manageGmailTitle = "Gmailアクセスを管理",
        connectedGoogleAccount = "連携済みGoogleアカウント",
        readOnlyHeading = "読み取り専用アクセス",
        readOnlyBody = "ifxは有効なメールSparkのために受信箱のみを読み取ります。メール送信や削除は行いません。",
        openGooglePermissions = "Googleアカウントの権限を開く ↗",
        refreshConnection = "連携を更新",
        comingSoonLine1 = { "${it}は近日" },
        comingSoonHighlight = "公開予定",
        comingSoonBodyNotif = { "${it}の通知からSparkを開始できるようになります。今後のバージョンで対応予定です。" },
        comingSoonBodyHealth = "Health Connectの心拍数やセンサーからSparkを開始できるようになります。今後のバージョンで対応予定です。",
        gotItBtn = "了解"
    )
    AppLanguage.RUSSIAN -> ConnectedAppsStrings(
        sectionHeaderCaps = "ПОДКЛЮЧЁННЫЕ ПРИЛОЖЕНИЯ",
        manageLink = "Управлять ›",
        titlePrefix = "Связанные",
        titleHighlight = "приложения",
        subtitle = "Запускайте Spark из ваших приложений. Вы полностью контролируете каждое подключение.",
        availableNowCaps = "ДОСТУПНО СЕЙЧАС",
        comingSoonCaps = "СКОРО",
        usedByEmailSparks = "Для почтовых Spark",
        profileReadOnlySub = "Доступ только для чтения для почтовых Spark",
        connectedPill = "Подключено ✓",
        connectAction = "Подключить",
        onPill = "Вкл ✓",
        offPill = "Выкл",
        readOnlyBullet = "Доступ только для чтения.",
        onlyTurnedOnBullet = "Используется только включёнными Spark.",
        manageAccessBtn = "Доступ",
        disconnectBtn = "Отключить",
        connectGmailBtn = "Подключить Gmail",
        moreTriggersTitle = "Другие триггеры",
        moreTriggersSub = "Мессенджеры, здоровье",
        soonPill = "Скоро",
        notifTriggerSub = "Запуск Spark из уведомлений",
        healthTriggerSub = "Пульс и другие датчики",
        andMoreTitle = "И не только",
        andMoreSub = "Новые приложения и триггеры будут добавляться позже.",
        manageGmailTitle = "Доступ к Gmail",
        connectedGoogleAccount = "Подключённый аккаунт Google",
        readOnlyHeading = "Доступ только для чтения",
        readOnlyBody = "ifx читает входящие только для включённых почтовых Spark и никогда не отправляет и не удаляет письма.",
        openGooglePermissions = "Права аккаунта Google ↗",
        refreshConnection = "Обновить подключение",
        comingSoonLine1 = { "$it появится" },
        comingSoonHighlight = "скоро",
        comingSoonBodyNotif = { "Spark смогут запускаться по уведомлениям $it. Функция запланирована для будущей версии." },
        comingSoonBodyHealth = "Spark смогут запускаться по данным пульса и датчиков Health Connect в будущей версии.",
        gotItBtn = "Понятно"
    )
}

enum class ComingSoonIntegration(
    val displayName: String,
    val isHealth: Boolean = false
) {
    WHATSAPP("WhatsApp"),
    TELEGRAM("Telegram"),
    INSTAGRAM("Instagram"),
    HEALTH_CONNECT("Health Connect", isHealth = true);

    fun subtitleFor(s: ConnectedAppsStrings): String =
        if (isHealth) s.healthTriggerSub else s.notifTriggerSub

    fun sheetBodyFor(s: ConnectedAppsStrings): String =
        if (isHealth) s.comingSoonBodyHealth else s.comingSoonBodyNotif(displayName)
}

private val CaInk = Color(0xFF0B0B0C)
private val CaLime = Color(0xFFC6FF3D)
private val CaMuted = Color(0xFF4B5543)
private val CaBorder = Color(0xFFD5DBC8)
private val CaSoftFill = Color(0xFFEEF1E8)

/**
 * Full-screen Connected Apps page matching the IFX brand spec:
 *  - AVAILABLE NOW: Electric Lime Gmail Inbox card with Read-only & User-controlled checks + Manage/Disconnect
 *  - COMING SOON: Greyscale WhatsApp, Telegram, Instagram, Health Connect rows + dashed "And more" tile
 *  - Tapping any Coming Soon app opens the dimmed Coming Soon bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedAppsScreen(
    isGmailConnected: Boolean,
    connectedEmail: String? = null,
    onBack: () -> Unit,
    onConnectOrManageGmail: () -> Unit,
    onDisconnectGmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isDark = LocalIfxIsDark.current
    val appLanguage = LocalIfxLanguage.current
    val layoutDir = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val ca = remember(appLanguage) { connectedAppsStringsFor(appLanguage) }

    val pageBg = if (isDark) Color(0xFF0C0E0D) else Color(0xFFFCFDF9)
    val cardBg = if (isDark) Color(0xFF151917) else Color.White
    val fg = if (isDark) Color.White else CaInk
    val subFg = if (isDark) Color(0xFFA0A89E) else CaMuted
    val cardBorder = if (isDark) Color(0xFF2B312D) else CaBorder
    val softChipBg = if (isDark) Color(0xFF202622) else CaSoftFill
    val greyIconTint = if (isDark) Color(0xFFA8B0A6) else CaMuted

    var selectedComingSoon by remember { mutableStateOf<ComingSoonIntegration?>(null) }
    var showManageGmailSheet by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(pageBg)
                .ifxSquareGridBackground(isDark = isDark)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Back button (44dp circle, 2dp outline)
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = cardBg,
                border = BorderStroke(2.dp, if (isDark) cardBorder else CaInk),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val s = 2.4.dp.toPx()
                        val cy = size.height / 2f
                        drawLine(fg, Offset(size.width * 0.84f, cy), Offset(size.width * 0.18f, cy), strokeWidth = s, cap = StrokeCap.Round)
                        drawLine(fg, Offset(size.width * 0.44f, size.height * 0.22f), Offset(size.width * 0.16f, cy), strokeWidth = s, cap = StrokeCap.Round)
                        drawLine(fg, Offset(size.width * 0.44f, size.height * 0.78f), Offset(size.width * 0.16f, cy), strokeWidth = s, cap = StrokeCap.Round)
                    }
                }
            }

            // Editorial Title: "Connected [apps]" + subtitle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ca.titlePrefix,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        letterSpacing = (-1.0).sp,
                        color = fg,
                        maxLines = 1,
                        softWrap = false
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(CaLime)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = ca.titleHighlight,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 28.sp,
                            lineHeight = 36.sp,
                            letterSpacing = (-0.9).sp,
                            color = CaInk,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Text(
                    text = ca.subtitle,
                    fontFamily = Inter,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = subFg
                )
            }

            // SECTION 1: AVAILABLE NOW
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = ca.availableNowCaps,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.1.sp,
                    color = subFg
                )

                // Lime Gmail Inbox Hero Card with 2dp Black Outline
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = CaLime,
                    border = BorderStroke(2.dp, CaInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(CaInk),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GmailMGlyph(tint = CaLime, modifier = Modifier.size(22.dp))
                                }
                                Column {
                                    Text(
                                        text = "Gmail Inbox",
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp,
                                        letterSpacing = (-0.4).sp,
                                        color = CaInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ca.usedByEmailSparks,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = CaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CaInk)
                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isGmailConnected) ca.onPill else ca.offPill,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    color = CaLime,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Two check items
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GmailCheckBullet(text = ca.readOnlyBullet)
                            GmailCheckBullet(text = ca.onlyTurnedOnBullet)
                        }

                        // Action buttons (44dp+ height)
                        if (isGmailConnected) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = { showManageGmailSheet = true },
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = BorderStroke(2.dp, CaInk),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = ca.manageAccessBtn,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = CaInk,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onDisconnectGmail,
                                    shape = CircleShape,
                                    color = CaInk,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = ca.disconnectBtn,
                                            fontFamily = Inter,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = onConnectOrManageGmail,
                                shape = CircleShape,
                                color = CaInk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ca.connectGmailBtn,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        color = CaLime,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: COMING SOON
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = ca.comingSoonCaps,
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.1.sp,
                    color = subFg
                )

                // Messaging Card (WhatsApp, Telegram, Instagram)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardBg,
                    border = BorderStroke(1.5.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val messagingApps = listOf(
                        ComingSoonIntegration.WHATSAPP,
                        ComingSoonIntegration.TELEGRAM,
                        ComingSoonIntegration.INSTAGRAM
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        messagingApps.forEachIndexed { idx, app ->
                            ComingSoonAppRow(
                                app = app,
                                strings = ca,
                                fg = fg,
                                subFg = subFg,
                                softChipBg = softChipBg,
                                iconTint = greyIconTint,
                                onClick = { selectedComingSoon = app }
                            )
                            if (idx < messagingApps.lastIndex) {
                                HorizontalDivider(color = cardBorder.copy(alpha = 0.7f))
                            }
                        }
                    }
                }

                // Separate Health Connect Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardBg,
                    border = BorderStroke(1.5.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ComingSoonAppRow(
                        app = ComingSoonIntegration.HEALTH_CONNECT,
                        strings = ca,
                        fg = fg,
                        subFg = subFg,
                        softChipBg = softChipBg,
                        iconTint = greyIconTint,
                        onClick = { selectedComingSoon = ComingSoonIntegration.HEALTH_CONNECT }
                    )
                }

                // Dashed "And more" Tile
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            color = if (isDark) Color(0xFF343B36) else CaMuted,
                            cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = if (isDark) Color(0xFF4B5543) else CaMuted,
                                    style = Stroke(
                                        width = 1.4.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)
                                    )
                                )
                            }
                            Text("+", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = subFg)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ca.andMoreTitle,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = fg
                            )
                            Text(
                                text = ca.andMoreSub,
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = subFg
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // MANAGE GMAIL ACCESS BOTTOM SHEET
        if (showManageGmailSheet) {
            ModalBottomSheet(
                onDismissRequest = { showManageGmailSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = cardBg,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CaInk),
                            contentAlignment = Alignment.Center
                        ) {
                            GmailMGlyph(tint = CaLime, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ca.manageGmailTitle,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = fg
                            )
                            Text(
                                text = connectedEmail?.ifBlank { null } ?: ca.connectedGoogleAccount,
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                color = subFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = softChipBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ca.readOnlyHeading,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = fg
                            )
                            Text(
                                text = ca.readOnlyBody,
                                fontFamily = Inter,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = subFg
                            )
                        }
                    }

                    // Open Google Account third-party permissions page
                    Surface(
                        onClick = {
                            showManageGmailSheet = false
                            runCatching {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://myaccount.google.com/permissions")
                                )
                                context.startActivity(intent)
                            }
                        },
                        shape = CircleShape,
                        color = cardBg,
                        border = BorderStroke(2.dp, if (isDark) cardBorder else CaInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ca.openGooglePermissions,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = fg
                            )
                        }
                    }

                    // Refresh / Re-verify connection
                    Button(
                        onClick = {
                            showManageGmailSheet = false
                            onConnectOrManageGmail()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaInk,
                            contentColor = CaLime
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = ca.refreshConnection,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            color = CaLime
                        )
                    }
                }
            }
        }

        // SCREEN 3: COMING SOON BOTTOM SHEET
        selectedComingSoon?.let { targetApp ->
            ModalBottomSheet(
                onDismissRequest = { selectedComingSoon = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = cardBg,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(softChipBg),
                            contentAlignment = Alignment.Center
                        ) {
                            ComingSoonBrandGlyph(
                                app = targetApp,
                                tint = greyIconTint,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        SoonLockPill(
                            label = ca.soonPill,
                            bg = softChipBg,
                            fg = subFg
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = ca.comingSoonLine1(targetApp.displayName),
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            letterSpacing = (-0.8).sp,
                            color = fg
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CaLime)
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = ca.comingSoonHighlight,
                                fontFamily = Inter,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                lineHeight = 28.sp,
                                letterSpacing = (-0.6).sp,
                                color = CaInk
                            )
                        }
                    }

                    Text(
                        text = targetApp.sheetBodyFor(ca),
                        fontFamily = Inter,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = subFg
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { selectedComingSoon = null },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CaInk,
                            contentColor = CaLime
                        ),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = ca.gotItBtn,
                            fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = CaLime
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GmailCheckBullet(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(CaInk),
            contentAlignment = Alignment.Center
        ) {
            Text("✓", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = CaLime)
        }
        Text(
            text = text,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = CaInk
        )
    }
}

@Composable
private fun ComingSoonAppRow(
    app: ComingSoonIntegration,
    strings: ConnectedAppsStrings,
    fg: Color,
    subFg: Color,
    softChipBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(softChipBg),
            contentAlignment = Alignment.Center
        ) {
            ComingSoonBrandGlyph(
                app = app,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.displayName,
                fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.subtitleFor(strings),
                fontFamily = Inter,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = subFg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        SoonLockPill(
            label = strings.soonPill,
            bg = softChipBg,
            fg = subFg
        )
    }
}

@Composable
fun SoonLockPill(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        SmallLockGlyph(tint = fg, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ComingSoonBrandGlyph(
    app: ComingSoonIntegration,
    tint: Color,
    modifier: Modifier = Modifier
) {
    when (app) {
        ComingSoonIntegration.WHATSAPP -> WhatsAppGlyph(tint, modifier)
        ComingSoonIntegration.TELEGRAM -> TelegramGlyph(tint, modifier)
        ComingSoonIntegration.INSTAGRAM -> InstagramGlyph(tint, modifier)
        ComingSoonIntegration.HEALTH_CONNECT -> HealthConnectGlyph(tint, modifier)
    }
}

@Composable
fun GmailMGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = (size.minDimension * 0.14f).coerceAtLeast(2.dp.toPx())
        val p = Path().apply {
            moveTo(size.width * 0.14f, size.height * 0.78f)
            lineTo(size.width * 0.14f, size.height * 0.24f)
            lineTo(size.width * 0.50f, size.height * 0.56f)
            lineTo(size.width * 0.86f, size.height * 0.24f)
            lineTo(size.width * 0.86f, size.height * 0.78f)
        }
        drawPath(p, color = tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun WhatsAppGlyph(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_whatsapp),
        contentDescription = "WhatsApp",
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun TelegramGlyph(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_telegram),
        contentDescription = "Telegram",
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun InstagramGlyph(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_brand_instagram),
        contentDescription = "Instagram",
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HealthConnectGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 2.dp.toPx()
        val cy = size.height * 0.54f
        val pulse = Path().apply {
            moveTo(size.width * 0.10f, cy)
            lineTo(size.width * 0.30f, cy)
            lineTo(size.width * 0.42f, size.height * 0.24f)
            lineTo(size.width * 0.56f, size.height * 0.80f)
            lineTo(size.width * 0.68f, cy)
            lineTo(size.width * 0.90f, cy)
        }
        drawPath(pulse, color = tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SmallLockGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = 1.5.dp.toPx()
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.28f, size.height * 0.12f),
            size = Size(size.width * 0.44f, size.height * 0.44f),
            style = Stroke(width = s, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.18f, size.height * 0.44f),
            size = Size(size.width * 0.64f, size.height * 0.46f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = s)
        )
    }
}
