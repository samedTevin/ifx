package com.samedtevin.ifx

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.samedtevin.ifx.auth.AuthResult
import com.samedtevin.ifx.auth.AccountDeletion
import com.samedtevin.ifx.auth.FirebaseAuthService
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.UserPreferencesDataStore
import com.samedtevin.ifx.data.local.IfxLocalRepository
import com.samedtevin.ifx.home.ui.HomeScreen
import com.samedtevin.ifx.home.ui.LocalIfxIsDark
import com.samedtevin.ifx.home.ui.LocalIfxLanguage
import com.samedtevin.ifx.home.ui.LocalIfxSetLanguage
import com.samedtevin.ifx.home.ui.LocalIfxSetThemeMode
import com.samedtevin.ifx.home.ui.LocalIfxStrings
import com.samedtevin.ifx.home.ui.LocalIfxThemeMode
import com.samedtevin.ifx.home.ui.stringsForLanguage
import com.samedtevin.ifx.login.ui.ForgotPasswordScreen
import com.samedtevin.ifx.login.ui.LoginScreen
import com.samedtevin.ifx.register.ui.RegisterScreen
import com.samedtevin.ifx.onboarding.ui.OnboardingScreen
import com.samedtevin.ifx.splash.SplashScreen
import com.samedtevin.ifx.ui.components.IfxBackendProgressOverlay
import com.samedtevin.ifx.ui.components.ProfilePhotos
import com.samedtevin.ifx.ui.navigation.BackStack
import com.samedtevin.ifx.ui.theme.IFXTheme
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.Inter
import com.samedtevin.ifx.welcome.SavedAccountInfo
import com.samedtevin.ifx.welcome.WelcomeMode
import com.samedtevin.ifx.welcome.ui.GuestBottomSheet
import com.samedtevin.ifx.welcome.ui.WelcomeScreen
import java.io.Serializable

/**
 * Top-level navigation destinations matching Photo 1.
 */
enum class AppDestination : Serializable {
    ONBOARDING,
    WELCOME,
    LOGIN,
    FORGOT_PASSWORD,
    REGISTER,
    HOME
}

class MainActivity : ComponentActivity() {
    private var deepLinkLoginTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // 1. Initialize AndroidX core-splashscreen BEFORE super.onCreate()
        installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (isLoginRedirectIntent(intent)) {
            deepLinkLoginTrigger++
        }

        setContent {
            IFXTheme {
                // 2. rememberSaveable persists the splash state across configuration changes (rotation)
                var showSplash by rememberSaveable { mutableStateOf(deepLinkLoginTrigger == 0) }

                LaunchedEffect(deepLinkLoginTrigger) {
                    if (deepLinkLoginTrigger > 0) {
                        showSplash = false
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Main app content
                    AppContent(deepLinkLoginTrigger = deepLinkLoginTrigger)

                    // Splash screen overlay
                    if (showSplash) {
                        SplashScreen(
                            onFinished = {
                                showSplash = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isLoginRedirectIntent(intent)) {
            deepLinkLoginTrigger++
        }
    }

    private fun isLoginRedirectIntent(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        return (data.scheme == "ifx" && data.host == "login") ||
            (data.host == "ifx-project-2c493.firebaseapp.com" && data.path?.startsWith("/login") == true)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContent(deepLinkLoginTrigger: Int = 0) {
    val context = LocalContext.current
    val view = LocalView.current
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.ONBOARDING) }
    var isSessionInitialized by rememberSaveable { mutableStateOf(false) }
    var lastResetEmail by rememberSaveable { mutableStateOf("") }
    var appLanguage by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }
    var themeMode by rememberSaveable { mutableStateOf(AppThemeMode.LIGHT) }

    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.AUTO -> systemDark
    }

    if (!view.isInEditMode) {
        SideEffect {
            val window = (context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                val useDarkIcons = !isDarkTheme && currentDestination != AppDestination.WELCOME
                controller.isAppearanceLightStatusBars = useDarkIcons
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val appStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val setAppLanguage: (AppLanguage) -> Unit = remember(context) {
        { chosen ->
            appLanguage = chosen
            coroutineScope.launch {
                UserPreferencesDataStore.setAppLanguage(context, chosen)
            }
        }
    }
    val setAppThemeMode: (AppThemeMode) -> Unit = remember(context) {
        { chosenMode ->
            themeMode = chosenMode
            coroutineScope.launch {
                UserPreferencesDataStore.setThemeMode(context, chosenMode)
            }
        }
    }
    val currentFirebaseUser = remember { FirebaseAuthService.currentUser }

    val fallbackFirebaseAccount = remember(currentFirebaseUser) {
        currentFirebaseUser?.takeIf { user ->
            val isGoogle = user.providerData.any { it.providerId == "google.com" }
            val hasCompletedProfile = isGoogle || !user.displayName.isNullOrBlank()
            !user.isAnonymous && hasCompletedProfile && (user.isEmailVerified || isGoogle)
        }?.let { user ->
            val isGoogle = user.providerData.any { it.providerId == "google.com" }
            val name = user.displayName?.ifBlank { null }
                ?: user.email?.substringBefore("@")?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                ?: "User"
            SavedAccountInfo(
                fullName = name,
                email = user.email ?: "",
                provider = if (isGoogle) "Google" else "Email",
                initials = SavedAccountInfo.computeInitials(name),
                photoUri = user.photoUrl?.toString()
            )
        }
    }

    // Dynamic saved account state backed by a custom Compose Saver for safe Bundle preservation
    var savedAccount by rememberSaveable(stateSaver = SavedAccountInfo.Saver) {
        mutableStateOf<SavedAccountInfo?>(fallbackFirebaseAccount)
    }

    // Load persisted Onboarding & Login state locally first (~2ms) without blocking on network
    LaunchedEffect(Unit) {
        if (!isSessionInitialized) {
            // Pre-warm SQLite connection in parallel on IO while Splash animates
            launch(Dispatchers.IO) {
                IfxLocalRepository.getInstance(context)
            }
            // Refresh Firebase token asynchronously in background so slow/offline networks never delay startup
            launch(Dispatchers.IO) {
                FirebaseAuthService.refreshAndCacheCurrentUserToken()?.let { (email, token) ->
                    UserPreferencesDataStore.saveAuthToken(context, email, token)
                }
            }

            val prefs = UserPreferencesDataStore.readPreferences(context)
            appLanguage = prefs.language
            themeMode = prefs.themeMode

            // Security: if the user closed/killed the app mid-registration (before completing
            // Steps 2–5), discard the incomplete Firebase Auth user and block auto-login!
            val hadAbandonedRegistration = !prefs.pendingRegistrationEmail.isNullOrBlank() ||
                FirebaseAuthService.isIncompleteEmailRegistration()
            if (hadAbandonedRegistration) {
                FirebaseAuthService.discardIncompleteRegistrationUser()
                UserPreferencesDataStore.setPendingRegistrationEmail(context, null)
            }

            val safeFallbackAccount = if (hadAbandonedRegistration) null else fallbackFirebaseAccount
            val resolvedAccount = prefs.savedAccount ?: safeFallbackAccount
            // Load the photo while the splash is shown, so it is there on the first screen
            launch { ProfilePhotos.load(context, resolvedAccount?.photoUri) }

            when {
                deepLinkLoginTrigger > 0 -> {
                    savedAccount = resolvedAccount
                    currentDestination = AppDestination.LOGIN
                }
                hadAbandonedRegistration && !prefs.isLoggedIn -> {
                    savedAccount = prefs.savedAccount
                    currentDestination = if (prefs.onboardingCompleted) AppDestination.WELCOME else AppDestination.ONBOARDING
                }
                prefs.isLoggedIn -> {
                    if (prefs.isGuestMode) {
                        savedAccount = null
                        currentDestination = AppDestination.HOME
                    } else if (resolvedAccount != null) {
                        val isEmailProvider = resolvedAccount.provider.equals("Email", ignoreCase = true)
                        if (isEmailProvider && (FirebaseAuthService.currentUser == null || FirebaseAuthService.isIncompleteEmailRegistration())) {
                            savedAccount = resolvedAccount
                            lastResetEmail = resolvedAccount.email
                            UserPreferencesDataStore.setLoggedOut(context, clearSavedAccount = false)
                            currentDestination = AppDestination.LOGIN
                        } else {
                            savedAccount = resolvedAccount
                            currentDestination = AppDestination.HOME
                        }
                    } else {
                        currentDestination = if (prefs.onboardingCompleted) AppDestination.WELCOME else AppDestination.ONBOARDING
                    }
                }
                prefs.onboardingCompleted -> {
                    savedAccount = prefs.savedAccount
                    currentDestination = AppDestination.WELCOME
                }
                safeFallbackAccount != null -> {
                    savedAccount = safeFallbackAccount
                    UserPreferencesDataStore.saveLoggedInAccount(context, safeFallbackAccount)
                    currentDestination = AppDestination.HOME
                }
                else -> {
                    currentDestination = AppDestination.ONBOARDING
                }
            }
            isSessionInitialized = true
        }
    }

    LaunchedEffect(deepLinkLoginTrigger) {
        if (deepLinkLoginTrigger > 0) {
            currentDestination = AppDestination.LOGIN
        }
    }

    // Modal BottomSheet & Backend Loading States
    var showGuestSheet by rememberSaveable { mutableStateOf(false) }
    var authErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isGoogleLoading by rememberSaveable { mutableStateOf(false) }
    var isGuestLoading by rememberSaveable { mutableStateOf(false) }
    var isVerifyingSavedAccount by rememberSaveable { mutableStateOf(false) }

    fun launchGoogleSignIn() {
        if (isGoogleLoading) return
        coroutineScope.launch {
            isGoogleLoading = true
            val result = FirebaseAuthService.signInWithGoogle(context)
            isGoogleLoading = false
            when (result) {
                is AuthResult.Success -> {
                    val user = result.data
                    val name = user.displayName?.ifBlank { null }
                        ?: user.email?.substringBefore("@")?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        ?: "Google User"
                    val email = user.email ?: ""
                    val newAccount = UserPreferencesDataStore.withOwnProfile(
                        context,
                        SavedAccountInfo(
                            fullName = name,
                            email = email,
                            provider = "Google",
                            initials = SavedAccountInfo.computeInitials(name),
                            photoUri = user.photoUrl?.toString()
                        )
                    )
                    savedAccount = newAccount
                    UserPreferencesDataStore.saveLoggedInAccount(
                        context = context,
                        account = newAccount,
                        idToken = FirebaseAuthService.lastKnownIdToken
                    )
                    currentDestination = AppDestination.HOME
                }
                is AuthResult.Error -> {
                    if (!result.message.contains("canceled", ignoreCase = true)) {
                        authErrorMessage = result.message
                    }
                }
            }
        }
    }

    if (!isSessionInitialized) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    // The screens that the back button returns to
    var backStack by rememberSaveable { mutableStateOf(emptyList<AppDestination>()) }
    var shownDestination by rememberSaveable { mutableStateOf(currentDestination) }
    LaunchedEffect(currentDestination) {
        if (currentDestination != shownDestination) {
            backStack = BackStack.afterMove(
                stack = backStack,
                from = shownDestination,
                to = currentDestination,
                toRoot = currentDestination in setOf(AppDestination.ONBOARDING, AppDestination.WELCOME, AppDestination.HOME),
                reuse = true
            )
            shownDestination = currentDestination
        }
    }

    fun goBack() {
        val previous = backStack.lastOrNull() ?: AppDestination.WELCOME
        backStack = backStack.dropLast(1)
        shownDestination = previous
        currentDestination = previous
    }

    BackHandler(enabled = currentDestination == AppDestination.LOGIN || currentDestination == AppDestination.FORGOT_PASSWORD) {
        goBack()
    }

    IFXTheme(darkTheme = isDarkTheme) {
    CompositionLocalProvider(
        LocalIfxLanguage provides appLanguage,
        LocalIfxStrings provides appStrings,
        LocalIfxSetLanguage provides setAppLanguage,
        LocalIfxThemeMode provides themeMode,
        LocalIfxIsDark provides isDarkTheme,
        LocalIfxSetThemeMode provides setAppThemeMode
    ) {
    Crossfade(
        targetState = currentDestination,
        animationSpec = tween(350),
        label = "appNavigationCrossfade"
    ) { destination ->
        when (destination) {
            AppDestination.ONBOARDING -> {
                OnboardingScreen(
                    onFinished = {
                        coroutineScope.launch {
                            UserPreferencesDataStore.setOnboardingCompleted(context, true)
                        }
                        currentDestination = AppDestination.WELCOME
                    }
                )
            }
            AppDestination.WELCOME -> {
                WelcomeScreen(
                    savedAccount = savedAccount,
                    initialMode = if (savedAccount != null) WelcomeMode.SAVED_ACCOUNT else WelcomeMode.NEW_DEVICE,
                    onEmailPasswordClick = {
                        currentDestination = AppDestination.REGISTER
                    },
                    onGoogleClick = {
                        launchGoogleSignIn()
                    },
                    onGuestClick = {
                        showGuestSheet = true
                    },
                    onSignInClick = {
                        lastResetEmail = ""
                        currentDestination = AppDestination.LOGIN
                    },
                    onContinueAsAccount = { account ->
                        if (account != null) {
                            if (isVerifyingSavedAccount) return@WelcomeScreen
                            coroutineScope.launch {
                                isVerifyingSavedAccount = true
                                val isGoogle = account.provider.equals("Google", ignoreCase = true)
                                val isEmailProvider = account.provider.equals("Email", ignoreCase = true)
                                val isVerified = isGoogle || FirebaseAuthService.checkEmailVerified()
                                isVerifyingSavedAccount = false
                                if (isEmailProvider && FirebaseAuthService.isIncompleteEmailRegistration()) {
                                    FirebaseAuthService.discardIncompleteRegistrationUser()
                                    UserPreferencesDataStore.setPendingRegistrationEmail(context, null)
                                    Toast.makeText(context, "Registration was not completed. Please create your account again.", Toast.LENGTH_LONG).show()
                                    currentDestination = AppDestination.REGISTER
                                } else if (isEmailProvider && FirebaseAuthService.currentUser == null) {
                                    lastResetEmail = account.email
                                    Toast.makeText(context, "Please sign in with your password to continue.", Toast.LENGTH_SHORT).show()
                                    currentDestination = AppDestination.LOGIN
                                } else if (FirebaseAuthService.currentUser != null && !isVerified) {
                                    Toast.makeText(context, "Please verify your email before continuing.", Toast.LENGTH_LONG).show()
                                    currentDestination = AppDestination.LOGIN
                                } else {
                                    savedAccount = account
                                    UserPreferencesDataStore.saveLoggedInAccount(context, account)
                                    currentDestination = AppDestination.HOME
                                }
                            }
                        } else {
                            showGuestSheet = true
                        }
                    }
                )
            }
            AppDestination.LOGIN -> {
                LoginScreen(
                    initialEmail = lastResetEmail,
                    initialPassword = "",
                    onBackClick = { goBack() },
                    onSignInClick = { email, password ->
                        val user = FirebaseAuthService.currentUser
                        val name = user?.displayName?.ifBlank { null }
                            ?: email.substringBefore("@").replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        coroutineScope.launch {
                            val newAccount = UserPreferencesDataStore.withOwnProfile(
                                context,
                                SavedAccountInfo(fullName = name, email = email, provider = "Email")
                            )
                            savedAccount = newAccount
                            currentDestination = AppDestination.HOME
                            UserPreferencesDataStore.saveLoggedInAccount(
                                context = context,
                                account = newAccount,
                                idToken = FirebaseAuthService.lastKnownIdToken
                            )
                        }
                    },
                    onForgotPasswordClick = { typedEmail ->
                        if (typedEmail.isNotBlank()) {
                            lastResetEmail = typedEmail
                        }
                        currentDestination = AppDestination.FORGOT_PASSWORD
                    },
                    onGoogleClick = {
                        launchGoogleSignIn()
                    },
                    onGuestClick = {
                        showGuestSheet = true
                    },
                    onCreateAccountClick = {
                        currentDestination = AppDestination.REGISTER
                    }
                )
            }
            AppDestination.FORGOT_PASSWORD -> {
                ForgotPasswordScreen(
                    initialEmail = lastResetEmail,
                    onBackClick = { goBack() },
                    onSendResetLinkClick = { email ->
                        lastResetEmail = email
                        Toast.makeText(context, "Reset link sent to $email", Toast.LENGTH_SHORT).show()
                    },
                    onBackToSignInClick = { resetEmail ->
                        if (resetEmail.isNotBlank()) {
                            lastResetEmail = resetEmail
                        }
                        currentDestination = AppDestination.LOGIN
                    }
                )
            }
            AppDestination.REGISTER -> {
                RegisterScreen(
                    onBackClick = { goBack() },
                    onFinishRegister = { registeredData ->
                        val combinedName = "${registeredData.firstName} ${registeredData.lastName}".trim()
                        val validName = combinedName.ifEmpty { "User" }
                        val initialsStr = registeredData.initials

                        val newAccount = SavedAccountInfo(
                            fullName = validName,
                            email = registeredData.email,
                            provider = "Email",
                            initials = initialsStr,
                            photoUri = registeredData.photoUri
                        )
                        savedAccount = newAccount

                        coroutineScope.launch {
                            FirebaseAuthService.updateUserProfile(validName)
                            FirebaseAuthService.refreshAndCacheCurrentUserToken()
                            UserPreferencesDataStore.saveLoggedInAccount(
                                context = context,
                                account = newAccount,
                                idToken = FirebaseAuthService.lastKnownIdToken
                            )
                        }

                        currentDestination = AppDestination.HOME
                    }
                )
            }
            AppDestination.HOME -> {
                HomeScreen(
                    account = savedAccount,
                    onAccountUpdated = { updatedAccount ->
                        savedAccount = updatedAccount
                    },
                    onLogoutClick = {
                        // Keep Firebase token in background so Forgot Password polling can detect
                        // token revocation / passwordUpdatedAt changes, while clearing app session.
                        savedAccount = null
                        lastResetEmail = ""
                        FirebaseAuthService.clearVolatilePassword()
                        com.samedtevin.ifx.gmail.GmailAuthManager.setConnected(context, false)
                        coroutineScope.launch {
                            FirebaseAuthService.clearCredentialState(context)
                            UserPreferencesDataStore.setLoggedOut(context, clearSavedAccount = true)
                        }
                        currentDestination = AppDestination.WELCOME
                    },
                    onSwitchAccountClick = {
                        lastResetEmail = ""
                        coroutineScope.launch {
                            FirebaseAuthService.clearCredentialState(context)
                            UserPreferencesDataStore.setLoggedOut(context, clearSavedAccount = false)
                        }
                        currentDestination = AppDestination.WELCOME
                    },
                    onSignInClick = {
                        lastResetEmail = ""
                        currentDestination = AppDestination.LOGIN
                    },
                    onGoogleSignInClick = {
                        launchGoogleSignIn()
                    },
                    onDeleteAccount = {
                        val isGuest = savedAccount == null || savedAccount?.provider.equals("Guest", ignoreCase = true)
                        val ownerKeyToClear = com.samedtevin.ifx.ai.SparkAssistantStore.resolveOwnerKey(isGuest, savedAccount?.email)
                        FirebaseAuthService.deleteCurrentAccount(context, isGuest).also {
                            if (it == AccountDeletion.DELETED) com.samedtevin.ifx.ai.SparkAssistantStore.clearForOwner(context, ownerKeyToClear)
                        }
                    },
                    onAccountDeleted = {
                        savedAccount = null
                        // Deleting account resets language back to English & theme back to Light Mode
                        appLanguage = AppLanguage.ENGLISH
                        themeMode = AppThemeMode.LIGHT
                        com.samedtevin.ifx.gmail.GmailAuthManager.setConnected(context, false)
                        coroutineScope.launch {
                            UserPreferencesDataStore.clearAccountCompletely(context)
                        }
                        currentDestination = AppDestination.WELCOME
                    }
                )
            }
        }
    }

    // Modal BottomSheet for Guest Mode (Firebase Anonymous Auth with offline fallback)
    if (showGuestSheet) {
        GuestBottomSheet(
            onDismissRequest = { if (!isGuestLoading) showGuestSheet = false },
            onContinueAsGuest = {
                if (isGuestLoading) return@GuestBottomSheet
                showGuestSheet = false
                isGuestLoading = true
                coroutineScope.launch {
                    val anonResult = FirebaseAuthService.signInAnonymously()
                    isGuestLoading = false
                    savedAccount = null
                    UserPreferencesDataStore.saveGuestSession(context)
                    currentDestination = AppDestination.HOME
                }
            },
            onSignInInstead = {
                showGuestSheet = false
                currentDestination = AppDestination.LOGIN
            }
        )
    }

    // Authentication Error Dialog
    authErrorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { authErrorMessage = null },
            title = {
                Text(
                    text = "Authentication Error",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (isDarkTheme) Color.White else IfxBlack
                )
            },
            text = {
                Text(
                    text = message,
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    color = if (isDarkTheme) Color(0xFFD1D5DB) else Color(0xFF4B5563)
                )
            },
            confirmButton = {
                TextButton(onClick = { authErrorMessage = null }) {
                    Text(
                        text = "Dismiss",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) com.samedtevin.ifx.ui.theme.IfxLime else IfxBlack
                    )
                }
            },
            containerColor = if (isDarkTheme) Color(0xFF161A18) else Color.White
        )
    }

    // Global Backend Progress Bar Overlay for Google Sign-In, Guest Auth & Saved Session Verification
    IfxBackendProgressOverlay(
        visible = isGoogleLoading || isGuestLoading || isVerifyingSavedAccount,
        title = when {
            isGoogleLoading -> "Signing in with Google..."
            isGuestLoading -> "Starting guest session..."
            else -> "Restoring session..."
        }
    )
    }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    IFXTheme {
        AppContent()
    }
}
