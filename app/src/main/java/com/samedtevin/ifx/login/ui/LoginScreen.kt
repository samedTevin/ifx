package com.samedtevin.ifx.login.ui

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.samedtevin.ifx.auth.FirebaseAuthService
import com.samedtevin.ifx.auth.AuthResult
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.samedtevin.ifx.R
import com.samedtevin.ifx.home.ui.IfxCompactHeaderControls
import com.samedtevin.ifx.home.ui.LocalIfxIsDark
import com.samedtevin.ifx.home.ui.LocalIfxStrings
import com.samedtevin.ifx.ui.components.IfxButtonProgressContent
import com.samedtevin.ifx.ui.components.IfxProgressBar
import com.samedtevin.ifx.ui.components.hideKeyboardOnTap
import com.samedtevin.ifx.ui.theme.IFXTheme
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter

/**
 * Modern IFX Login Screen with Regex Validation:
 * - Empty by default, user enters credentials
 * - Email regex validation: ^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$
 * - Password required validation
 * - Working eye show/hide password toggle
 */
@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    initialEmail: String = "",
    initialPassword: String = "",
    onBackClick: () -> Unit = {},
    onSignInClick: (String, String) -> Unit = { _, _ -> },
    onForgotPasswordClick: (String) -> Unit = {},
    onGoogleClick: () -> Unit = {},
    onGuestClick: () -> Unit = {},
    onCreateAccountClick: () -> Unit = {}
) {
    var email by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    var password by rememberSaveable(initialPassword) { mutableStateOf(initialPassword) }
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val strings = LocalIfxStrings.current
    val isDark = LocalIfxIsDark.current
    val pageBg = if (isDark) Color(0xFF0C0E0D) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    val linkFg = if (isDark) IfxLime else IfxBlack
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = if (isDark) IfxLime else IfxBlack,
        unfocusedBorderColor = if (isDark) Color(0xFF343B36) else Color(0xFF9CA3AF),
        errorBorderColor = Color(0xFFDC2626),
        focusedLabelColor = if (isDark) IfxLime else IfxBlack,
        unfocusedLabelColor = subFg,
        focusedTextColor = fg,
        unfocusedTextColor = fg,
        focusedContainerColor = if (isDark) Color(0xFF141816) else Color.Transparent,
        unfocusedContainerColor = if (isDark) Color(0xFF141816) else Color.Transparent,
        cursorColor = if (isDark) IfxLime else IfxBlack
    )
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var generalError by rememberSaveable { mutableStateOf<String?>(null) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var isDialogActionLoading by rememberSaveable { mutableStateOf(false) }
    var showUnverifiedDialog by rememberSaveable { mutableStateOf(false) }
    var showIncompleteRegistrationDialog by rememberSaveable { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val emailRegex = remember { Regex("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$") }
    val keyboardController = LocalSoftwareKeyboardController.current

    fun attemptSignIn() {
        if (isLoading) return
        val cleanEmail = email.trim()
        val emailValid = cleanEmail.isNotBlank() && emailRegex.matches(cleanEmail)
        val passValid = password.isNotBlank()

        emailError = when {
            cleanEmail.isBlank() -> "Email address is required."
            !emailValid -> "Please enter a valid email address."
            else -> null
        }

        passwordError = if (!passValid) "Password cannot be empty." else null

        if (emailValid && passValid) {
            keyboardController?.hide()
            isLoading = true
            generalError = null
            coroutineScope.launch {
                when (val result = FirebaseAuthService.loginWithEmail(cleanEmail, password)) {
                    is AuthResult.Success -> {
                        val isVerified = FirebaseAuthService.checkEmailVerified()
                        val isIncomplete = FirebaseAuthService.isIncompleteEmailRegistration(result.data)
                        if (isIncomplete) {
                            FirebaseAuthService.discardIncompleteRegistrationUser()
                            com.samedtevin.ifx.data.UserPreferencesDataStore.setPendingRegistrationEmail(context, null)
                            isLoading = false
                            showIncompleteRegistrationDialog = true
                        } else if (!isVerified) {
                            isLoading = false
                            showUnverifiedDialog = true
                        } else {
                            isLoading = false
                            onSignInClick(cleanEmail, password)
                        }
                    }
                    is AuthResult.Error -> {
                        isLoading = false
                        when (result.exception) {
                            is FirebaseAuthInvalidUserException -> {
                                emailError = result.message
                            }
                            is FirebaseAuthInvalidCredentialsException -> {
                                passwordError = result.message
                            }
                            else -> {
                                generalError = result.message
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUnverifiedDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDialogActionLoading) showUnverifiedDialog = false },
            containerColor = if (isDark) Color(0xFF151917) else Color.White,
            title = {
                Text(
                    text = "Email Not Verified",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = fg
                )
            },
            text = {
                Column {
                    Text(
                        text = "Your account (${email.trim()}) has not been verified yet. Please check your inbox (and spam folder) and click the verification link before logging in.",
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = subFg
                    )
                    if (isDialogActionLoading) {
                        Spacer(modifier = Modifier.height(14.dp))
                        IfxProgressBar(
                            modifier = Modifier.fillMaxWidth(),
                            height = 4.dp,
                            trackColor = if (isDark) Color(0xFF282E2A) else Color(0xFFE5E7EB),
                            indicatorColor = if (isDark) IfxLime else IfxBlack
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isDialogActionLoading) return@Button
                        coroutineScope.launch {
                            isDialogActionLoading = true
                            val res = FirebaseAuthService.resendEmailVerification()
                            isDialogActionLoading = false
                            when (res) {
                                is AuthResult.Success -> {
                                    Toast.makeText(context, "Verification email resent! Check your inbox.", Toast.LENGTH_LONG).show()
                                }
                                is AuthResult.Error -> {
                                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    enabled = !isDialogActionLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IfxLime,
                        contentColor = IfxBlack
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Resend Email",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDialogActionLoading,
                    onClick = {
                        if (isDialogActionLoading) return@TextButton
                        coroutineScope.launch {
                            isDialogActionLoading = true
                            val verified = FirebaseAuthService.checkEmailVerified()
                            val isIncomplete = FirebaseAuthService.isIncompleteEmailRegistration()
                            if (isIncomplete) {
                                FirebaseAuthService.discardIncompleteRegistrationUser()
                                com.samedtevin.ifx.data.UserPreferencesDataStore.setPendingRegistrationEmail(context, null)
                                isDialogActionLoading = false
                                showUnverifiedDialog = false
                                showIncompleteRegistrationDialog = true
                            } else if (verified) {
                                isDialogActionLoading = false
                                showUnverifiedDialog = false
                                Toast.makeText(context, "Email verified successfully!", Toast.LENGTH_SHORT).show()
                                onSignInClick(email.trim(), password)
                            } else {
                                isDialogActionLoading = false
                                Toast.makeText(context, "Still not verified. Please click the link in your email.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text(
                        text = "I've Verified",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = linkFg
                    )
                }
            }
        )
    }

    if (showIncompleteRegistrationDialog) {
        AlertDialog(
            onDismissRequest = { showIncompleteRegistrationDialog = false },
            containerColor = if (isDark) Color(0xFF151917) else Color.White,
            title = {
                Text(
                    text = "Registration Incomplete",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = fg
                )
            },
            text = {
                Text(
                    text = "You exited registration before completing your profile details, so this incomplete account was removed. Please complete all steps to create your account.",
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = subFg
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showIncompleteRegistrationDialog = false
                        onCreateAccountClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IfxLime,
                        contentColor = IfxBlack
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = strings.createAccountLink,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showIncompleteRegistrationDialog = false }) {
                    Text(
                        text = "Close",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = linkFg
                    )
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .hideKeyboardOnTap()
                .padding(horizontal = 24.dp)
        ) {
        // 1. Top Navigation Bar: Back Arrow + Compact Theme & Language Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back_arrow),
                    contentDescription = "Back",
                    tint = fg,
                    modifier = Modifier.size(22.dp)
                )
            }

            IfxCompactHeaderControls()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
        Spacer(modifier = Modifier.height(12.dp))

        // 2. Headline & Subtitle
        Text(
            text = strings.loginWelcomeBack,
            fontFamily = Inter,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.5).sp,
            color = fg
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = strings.loginSubtitle,
            fontFamily = Inter,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            color = subFg
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 3. Email Outlined Text Field with Regex Validation
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                if (emailError != null) emailError = null
            },
            label = {
                Text(
                    text = strings.emailLabel,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            },
            placeholder = {
                Text(
                    text = "name@example.com",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    color = Color(0xFF9CA3AF)
                )
            },
            isError = emailError != null,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            colors = fieldColors
        )
        if (emailError != null) {
            Text(
                text = emailError ?: "",
                fontFamily = Inter,
                fontSize = 12.sp,
                color = Color(0xFFDC2626),
                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Password Outlined Text Field
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                if (passwordError != null) passwordError = null
            },
            label = {
                Text(
                    text = strings.passwordLabel,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            },
            placeholder = {
                Text(
                    text = strings.enterPasswordPlaceholder,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    color = Color(0xFF9CA3AF)
                )
            },
            isError = passwordError != null,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPasswordVisible) KeyboardType.Text else KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { attemptSignIn() }
            ),
            trailingIcon = {
                IconButton(
                    onClick = { isPasswordVisible = !isPasswordVisible }
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isPasswordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
                        ),
                        contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                        tint = subFg,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            colors = fieldColors
        )
        if (passwordError != null) {
            Text(
                text = passwordError ?: "",
                fontFamily = Inter,
                fontSize = 12.sp,
                color = Color(0xFFDC2626),
                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 5. "Forgot password?" Link
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = strings.forgotPasswordLink,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textDecoration = TextDecoration.Underline,
                color = linkFg,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 20.dp),
                    onClick = { onForgotPasswordClick(email.trim()) }
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (generalError != null) {
            Text(
                text = generalError ?: "",
                fontFamily = Inter,
                fontSize = 13.sp,
                color = Color(0xFFDC2626),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // 6. Primary "Sign in" Action Button (Integrated with Firebase Auth)
        Button(
            onClick = { attemptSignIn() },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = IfxLime,
                contentColor = IfxBlack,
                disabledContainerColor = IfxLime.copy(alpha = 0.85f),
                disabledContentColor = IfxBlack
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            if (isLoading) {
                IfxButtonProgressContent(text = strings.signingIn)
            } else {
                Text(
                    text = strings.signIn,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                    color = IfxBlack
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 7. "or continue with" Divider
        val divCol = if (isDark) Color(0xFF282E2A) else Color(0xFFE5E7EB)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = divCol,
                thickness = 1.dp
            )
            Text(
                text = strings.orContinueWith,
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                color = subFg,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = divCol,
                thickness = 1.dp
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 8. Social Auth Options Row (Google + Guest)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SocialAuthButton(
                text = "Google",
                iconRes = R.drawable.ic_auth_google,
                onClick = onGoogleClick,
                modifier = Modifier.weight(1f)
            )
            SocialAuthButton(
                text = strings.guestShort,
                iconRes = R.drawable.ic_auth_guest,
                onClick = onGuestClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        }

        // 9. Footer Link: "New to ifx? Create account"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.newToIfxPrefix,
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                color = subFg
            )
            Text(
                text = strings.createAccountLink,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textDecoration = TextDecoration.Underline,
                color = linkFg,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 20.dp),
                    onClick = onCreateAccountClick
                )
            )
        }
        }
    }
}

/**
 * Outlined social authentication pill button with icon and title.
 */
@Composable
fun SocialAuthButton(
    text: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF151917) else Color(0xFFF9FAFB))
            .border(1.dp, if (isDark) Color(0xFF2A312D) else Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = fg
            )
        }
    }
}

@Preview(name = "Login Screen - Default", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun LoginScreenPreview() {
    IFXTheme {
        LoginScreen()
    }
}
