package com.samedtevin.ifx.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.samedtevin.ifx.welcome.SavedAccountInfo
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ifx_user_preferences"
)

enum class AppThemeMode(val labelEn: String, val labelTr: String) {
    LIGHT("Light", "Açık"),
    DARK("Dark", "Koyu"),
    AUTO("Auto", "Otomatik");

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TURKISH -> labelTr
        AppLanguage.GERMAN -> when (this) {
            LIGHT -> "Hell"
            DARK -> "Dunkel"
            AUTO -> "Auto"
        }
        AppLanguage.SPANISH -> when (this) {
            LIGHT -> "Claro"
            DARK -> "Oscuro"
            AUTO -> "Auto"
        }
        AppLanguage.FRENCH -> when (this) {
            LIGHT -> "Clair"
            DARK -> "Sombre"
            AUTO -> "Auto"
        }
        AppLanguage.ITALIAN -> when (this) {
            LIGHT -> "Chiaro"
            DARK -> "Scuro"
            AUTO -> "Auto"
        }
        AppLanguage.PORTUGUESE -> when (this) {
            LIGHT -> "Claro"
            DARK -> "Escuro"
            AUTO -> "Auto"
        }
        AppLanguage.ARABIC -> when (this) {
            LIGHT -> "فاتح"
            DARK -> "داكن"
            AUTO -> "تلقائي"
        }
        AppLanguage.RUSSIAN -> when (this) {
            LIGHT -> "Светлая"
            DARK -> "Тёмная"
            AUTO -> "Авто"
        }
        AppLanguage.JAPANESE -> when (this) {
            LIGHT -> "ライト"
            DARK -> "ダーク"
            AUTO -> "自動"
        }
    }

    companion object {
        fun fromString(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIGHT
    }
}

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String
) {
    ENGLISH("en", "English", "English"),
    TURKISH("tr", "Türkçe", "Turkish"),
    ARABIC("ar", "العربية", "Arabic"),
    GERMAN("de", "Deutsch", "German"),
    SPANISH("es", "Español", "Spanish"),
    FRENCH("fr", "Français", "French"),
    ITALIAN("it", "Italiano", "Italian"),
    PORTUGUESE("pt", "Português", "Portuguese"),
    RUSSIAN("ru", "Русский", "Russian"),
    JAPANESE("ja", "日本語", "Japanese");

    val shortBadge: String
        get() = code.uppercase(Locale.US)

    fun toJavaLocale(): Locale = Locale.forLanguageTag(code)

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: ENGLISH
    }
}

/**
 * Selectable response/intelligence modes for `ifx AI` (inspired by modern adaptive model pickers,
 * using ifx's own Spark-native terminology).
 */
enum class IfxAiMode(
    val engineLabel: String,
    val isLocked: Boolean = false
) {
    AUTO("ifx Auto"),
    QUICK("ifx Pulse"),
    DEEP("ifx Flow"),
    PRO("ifx Core", isLocked = true);

    companion object {
        fun fromString(raw: String?): IfxAiMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) && !it.isLocked } ?: AUTO
    }
}

/**
 * Selectable Gemini Live prebuilt neural voices (Female & Male personas) for `ifx AI` Live Voice.
 */
enum class IfxAiVoicePreset(
    val geminiVoiceName: String,
    val isFemale: Boolean
) {
    AOEDE("Aoede", isFemale = true),
    KORE("Kore", isFemale = true),
    PUCK("Puck", isFemale = false),
    CHARON("Charon", isFemale = false),
    FENRIR("Fenrir", isFemale = false);

    companion object {
        fun fromString(raw: String?): IfxAiVoicePreset =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.geminiVoiceName.equals(raw, ignoreCase = true)
            } ?: AOEDE
    }
}

data class UserSessionPreferences(
    val onboardingCompleted: Boolean = false,
    val isLoggedIn: Boolean = false,
    val isGuestMode: Boolean = false,
    val savedAccount: SavedAccountInfo? = null,
    val cachedAuthEmail: String? = null,
    val cachedAuthIdToken: String? = null,
    val cachedAuthPassword: String? = null,
    val appTourSkipped: Boolean = false,
    val appTourCompleted: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val aiMode: IfxAiMode = IfxAiMode.AUTO,
    val aiVoicePreset: IfxAiVoicePreset = IfxAiVoicePreset.AOEDE,
    val pendingRegistrationEmail: String? = null
) {
    val hasSeenAppTour: Boolean
        get() = appTourSkipped || appTourCompleted
}

/**
 * Jetpack DataStore manager persisting onboarding completion and active authentication state.
 * - Ensures Onboarding is only shown on first launch (until skipped or completed).
 * - Automatically routes to Welcome when Onboarding is done and user is logged out.
 * - Automatically routes to Home when the user has an active logged-in session.
 * - Persists Guided App Tour skipped/completed flags so newcomers are only prompted once.
 */
object UserPreferencesDataStore {

    private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    private val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
    private val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
    private val SAVED_FULL_NAME = stringPreferencesKey("saved_full_name")
    private val SAVED_EMAIL = stringPreferencesKey("saved_email")
    private val SAVED_PROVIDER = stringPreferencesKey("saved_provider")
    private val SAVED_INITIALS = stringPreferencesKey("saved_initials")
    private val SAVED_PHOTO_URI = stringPreferencesKey("saved_photo_uri")
    private val CACHED_AUTH_EMAIL = stringPreferencesKey("cached_auth_email")
    private val CACHED_AUTH_ID_TOKEN = stringPreferencesKey("cached_auth_id_token")
    private val CACHED_AUTH_PASSWORD = stringPreferencesKey("cached_auth_password")
    private val APP_TOUR_SKIPPED = booleanPreferencesKey("app_tour_skipped")
    private val APP_TOUR_COMPLETED = booleanPreferencesKey("app_tour_completed")
    private val HOME_EMPTY_STATE = booleanPreferencesKey("home_empty_state")
    private val THEME_MODE = stringPreferencesKey("app_theme_mode")
    private val APP_LANGUAGE = stringPreferencesKey("app_language_code")
    private val AI_MODE = stringPreferencesKey("ifx_ai_mode")
    private val AI_VOICE_PRESET = stringPreferencesKey("ifx_ai_voice_preset")
    private val PENDING_REGISTRATION_EMAIL = stringPreferencesKey("pending_registration_email")

    private fun ownName(email: String) = stringPreferencesKey("own_name:${email.trim().lowercase()}")
    private fun ownPhoto(email: String) = stringPreferencesKey("own_photo:${email.trim().lowercase()}")

    /** Keeps the name and photo of the account in use for the next time its email signs in, however that happens. */
    internal fun rememberProfile(prefs: MutablePreferences) {
        val email = prefs[SAVED_EMAIL]?.ifBlank { null } ?: return
        prefs[ownName(email)] = prefs[SAVED_FULL_NAME]?.ifBlank { null } ?: return
        val photo = prefs[SAVED_PHOTO_URI]
        if (photo.isNullOrBlank()) prefs.remove(ownPhoto(email)) else prefs[ownPhoto(email)] = photo
    }

    internal fun forgetSavedAccount(prefs: MutablePreferences) {
        listOf(SAVED_FULL_NAME, SAVED_EMAIL, SAVED_PROVIDER, SAVED_INITIALS, SAVED_PHOTO_URI).forEach { prefs.remove(it) }
    }

    /** [account] with the name and photo its email had in ifx before, if it was used on this phone. */
    suspend fun withOwnProfile(context: Context, account: SavedAccountInfo): SavedAccountInfo =
        withOwnProfile(context.userPreferencesDataStore.data.first(), account)

    internal fun withOwnProfile(prefs: Preferences, account: SavedAccountInfo): SavedAccountInfo {
        val inUse = prefs[SAVED_EMAIL].equals(account.email, ignoreCase = true)
        val name = prefs[if (inUse) SAVED_FULL_NAME else ownName(account.email)] ?: return account
        val photo = prefs[if (inUse) SAVED_PHOTO_URI else ownPhoto(account.email)]
        return account.withProfileOf(SavedAccountInfo(fullName = name, email = account.email, photoUri = photo))
    }

    fun observePreferences(context: Context): Flow<UserSessionPreferences> {
        return context.userPreferencesDataStore.data.map { prefs ->
            val fullName = prefs[SAVED_FULL_NAME]
            val email = prefs[SAVED_EMAIL]
            val provider = prefs[SAVED_PROVIDER]
            val initials = prefs[SAVED_INITIALS]
            val photoUri = prefs[SAVED_PHOTO_URI]?.ifBlank { null }

            val account = if (!fullName.isNullOrBlank()) {
                SavedAccountInfo(
                    fullName = fullName,
                    email = email ?: "",
                    provider = provider ?: "Email",
                    initials = initials ?: SavedAccountInfo.computeInitials(fullName),
                    photoUri = photoUri
                )
            } else {
                null
            }

            UserSessionPreferences(
                onboardingCompleted = prefs[ONBOARDING_COMPLETED] ?: false,
                isLoggedIn = prefs[IS_LOGGED_IN] ?: false,
                isGuestMode = prefs[IS_GUEST_MODE] ?: false,
                savedAccount = account,
                cachedAuthEmail = prefs[CACHED_AUTH_EMAIL],
                cachedAuthIdToken = prefs[CACHED_AUTH_ID_TOKEN],
                cachedAuthPassword = null,
                appTourSkipped = prefs[APP_TOUR_SKIPPED] ?: false,
                appTourCompleted = prefs[APP_TOUR_COMPLETED] ?: false,
                themeMode = AppThemeMode.fromString(prefs[THEME_MODE]),
                language = AppLanguage.fromCode(prefs[APP_LANGUAGE]),
                aiMode = IfxAiMode.fromString(prefs[AI_MODE]),
                aiVoicePreset = IfxAiVoicePreset.fromString(prefs[AI_VOICE_PRESET]),
                pendingRegistrationEmail = prefs[PENDING_REGISTRATION_EMAIL]?.ifBlank { null }
            )
        }
    }

    suspend fun readPreferences(context: Context): UserSessionPreferences {
        return observePreferences(context).first()
    }

    suspend fun setOnboardingCompleted(context: Context, completed: Boolean = true) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setAppTourSkipped(context: Context, skipped: Boolean = true) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[APP_TOUR_SKIPPED] = skipped
        }
    }

    suspend fun setAppTourCompleted(context: Context, completed: Boolean = true) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[APP_TOUR_COMPLETED] = completed
            if (completed) {
                prefs[APP_TOUR_SKIPPED] = false
            }
        }
    }

    suspend fun resetAppTour(context: Context) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[APP_TOUR_SKIPPED] = false
            prefs[APP_TOUR_COMPLETED] = false
        }
    }

    private fun emptyHome(ownerKey: String) = booleanPreferencesKey("home_empty_state:$ownerKey")

    suspend fun setHomeEmptyState(context: Context, isEmpty: Boolean, ownerKey: String) {
        context.userPreferencesDataStore.edit { prefs -> prefs[emptyHome(ownerKey)] = isEmpty }
    }

    /** Null for an account that is new here. [isFirstAccount] still has it from before every account had its own. */
    suspend fun isHomeEmpty(context: Context, ownerKey: String, isFirstAccount: Boolean): Boolean? {
        val prefs = context.userPreferencesDataStore.data.first()
        prefs[emptyHome(ownerKey)]?.let { return it }
        return prefs[HOME_EMPTY_STATE]?.takeIf { isFirstAccount }?.also { setHomeEmptyState(context, it, ownerKey) }
    }

    suspend fun setThemeMode(context: Context, mode: AppThemeMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[THEME_MODE] = mode.name
        }
    }

    suspend fun setAppLanguage(context: Context, language: AppLanguage) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[APP_LANGUAGE] = language.code
        }
    }

    suspend fun setAiMode(context: Context, mode: IfxAiMode) {
        if (mode.isLocked) return
        context.userPreferencesDataStore.edit { prefs ->
            prefs[AI_MODE] = mode.name
        }
    }

    suspend fun setAiVoicePreset(context: Context, voice: IfxAiVoicePreset) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[AI_VOICE_PRESET] = voice.name
        }
    }

    suspend fun clearAccountCompletely(context: Context) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[IS_LOGGED_IN] = false
            prefs[IS_GUEST_MODE] = false
            prefs[HOME_EMPTY_STATE] = true
            prefs[APP_LANGUAGE] = AppLanguage.ENGLISH.code
            prefs[THEME_MODE] = AppThemeMode.LIGHT.name
            prefs[SAVED_EMAIL]?.let { email ->
                prefs.remove(ownName(email))
                prefs.remove(ownPhoto(email))
            }
            forgetSavedAccount(prefs)
            prefs.remove(CACHED_AUTH_EMAIL)
            prefs.remove(CACHED_AUTH_ID_TOKEN)
            prefs.remove(CACHED_AUTH_PASSWORD)
            prefs.remove(PENDING_REGISTRATION_EMAIL)
        }
    }

    suspend fun setPendingRegistrationEmail(context: Context, email: String?) {
        context.userPreferencesDataStore.edit { prefs ->
            val clean = email?.trim().orEmpty()
            if (clean.isBlank()) {
                prefs.remove(PENDING_REGISTRATION_EMAIL)
            } else {
                prefs[PENDING_REGISTRATION_EMAIL] = clean
            }
        }
    }

    suspend fun saveLoggedInAccount(
        context: Context,
        account: SavedAccountInfo,
        idToken: String? = null,
        password: String? = null
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            rememberProfile(prefs)
            prefs[ONBOARDING_COMPLETED] = true
            prefs[IS_LOGGED_IN] = true
            prefs[IS_GUEST_MODE] = false
            prefs[SAVED_FULL_NAME] = account.fullName
            // A new account must not get the photo of the one before
            if (!prefs[SAVED_EMAIL].equals(account.email, ignoreCase = true)) prefs.remove(SAVED_PHOTO_URI)
            prefs[SAVED_EMAIL] = account.email
            prefs[SAVED_PROVIDER] = account.provider
            prefs[SAVED_INITIALS] = account.initials
            if (!account.photoUri.isNullOrBlank()) {
                prefs[SAVED_PHOTO_URI] = account.photoUri
            }
            if (account.email.isNotBlank()) {
                prefs[CACHED_AUTH_EMAIL] = account.email.trim()
            }
            if (!idToken.isNullOrBlank()) {
                prefs[CACHED_AUTH_ID_TOKEN] = idToken
            }
            // Security: never store plaintext passwords in unencrypted DataStore
            prefs.remove(CACHED_AUTH_PASSWORD)
            prefs.remove(PENDING_REGISTRATION_EMAIL)
        }
    }

    suspend fun saveAuthToken(
        context: Context,
        email: String,
        idToken: String,
        @Suppress("UNUSED_PARAMETER") password: String? = null
    ) {
        if (email.isBlank() || idToken.isBlank()) return
        context.userPreferencesDataStore.edit { prefs ->
            prefs[CACHED_AUTH_EMAIL] = email.trim()
            prefs[CACHED_AUTH_ID_TOKEN] = idToken
            prefs.remove(CACHED_AUTH_PASSWORD)
        }
    }

    suspend fun getCachedAuthToken(context: Context, email: String): String? {
        val prefs = readPreferences(context)
        val cachedEmail = prefs.cachedAuthEmail ?: return null
        return if (cachedEmail.equals(email.trim(), ignoreCase = true)) {
            prefs.cachedAuthIdToken
        } else {
            null
        }
    }

    @Suppress("UNUSED_PARAMETER")
    suspend fun getCachedAuthPassword(context: Context, email: String): String? = null

    suspend fun updateProfilePhoto(context: Context, photoUri: String?) {
        context.userPreferencesDataStore.edit { prefs ->
            if (photoUri.isNullOrBlank()) {
                prefs.remove(SAVED_PHOTO_URI)
            } else {
                prefs[SAVED_PHOTO_URI] = photoUri
            }
        }
    }

    suspend fun updateDisplayName(context: Context, fullName: String) {
        val clean = fullName.trim()
        if (clean.isBlank()) return
        context.userPreferencesDataStore.edit { prefs ->
            prefs[SAVED_FULL_NAME] = clean
            prefs[SAVED_INITIALS] = SavedAccountInfo.computeInitials(clean)
        }
    }

    suspend fun saveGuestSession(context: Context) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[ONBOARDING_COMPLETED] = true
            prefs[IS_LOGGED_IN] = true
            prefs[IS_GUEST_MODE] = true
        }
    }

    suspend fun setLoggedOut(context: Context, clearSavedAccount: Boolean = false) {
        context.userPreferencesDataStore.edit { prefs ->
            rememberProfile(prefs)
            prefs[IS_LOGGED_IN] = false
            prefs[IS_GUEST_MODE] = false
            prefs.remove(CACHED_AUTH_PASSWORD)
            if (clearSavedAccount) forgetSavedAccount(prefs)
        }
    }
}
