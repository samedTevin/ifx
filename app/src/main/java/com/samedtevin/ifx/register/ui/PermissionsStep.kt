package com.samedtevin.ifx.register.ui

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.samedtevin.ifx.R
import com.samedtevin.ifx.data.isOnline
import com.samedtevin.ifx.gmail.GmailAuthManager
import com.samedtevin.ifx.gmail.GmailAuthOutcome
import com.samedtevin.ifx.home.ui.IfxText
import com.samedtevin.ifx.home.ui.LocalIfxIsDark
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import kotlinx.coroutines.launch

/**
 * Step 5 of registering. Each switch shows what is really allowed on this phone, and turning it on asks for it.
 *
 * What Android has allowed stays on here: only the phone's settings can take it back, and that closes the app,
 * which would lose the registration.
 */
@Composable
internal fun PermissionsStep(email: String) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)

    var notificationsOn by remember { mutableStateOf(notificationsAllowed(context)) }
    var alarmsOn by remember { mutableStateOf(exactAlarmsAllowed(context)) }
    var gmailOn by remember { mutableStateOf(GmailAuthManager.isConnected(context)) }
    var isConnectingGmail by remember { mutableStateOf(false) }

    // Some of it is allowed in the phone's settings, so look again when the user is back
    LifecycleResumeEffect(Unit) {
        notificationsOn = notificationsAllowed(context)
        alarmsOn = exactAlarmsAllowed(context)
        onPauseOrDispose { }
    }

    fun say(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    var couldExplainBefore by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOn = notificationsAllowed(context)
        // After two refusals Android no longer shows its question, and only the settings are left
        if (!granted && !couldExplainBefore && !canExplainNotifications(activity)) openNotificationSettings(context)
    }
    fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            couldExplainBefore = canExplainNotifications(activity)
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    val gmailLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        gmailOn = GmailAuthManager.handleConsentResult(context, result.data) is GmailAuthOutcome.Authorized
        if (!gmailOn) say("Gmail is not connected. You can do it later in ifx too.")
    }
    fun connectGmail() {
        if (isConnectingGmail) return
        if (!isOnline(context)) {
            say(IfxText.NEEDS_INTERNET.en)
            return
        }
        isConnectingGmail = true
        scope.launch {
            when (val outcome = GmailAuthManager.authorize(context, email)) {
                is GmailAuthOutcome.Authorized -> gmailOn = true
                is GmailAuthOutcome.NeedsConsent -> gmailLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                is GmailAuthOutcome.Error -> say(outcome.message)
            }
            isConnectingGmail = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Set up ifx",
            fontFamily = Inter,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.5).sp,
            color = fg
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Three quick permissions so your Sparks can run seamlessly.",
            fontFamily = Inter,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            color = subFg
        )

        Spacer(modifier = Modifier.height(28.dp))

        PermissionToggleItem(
            iconRes = R.drawable.ic_bell_outline,
            title = "Notifications",
            subtitle = "So your Sparks can remind you.",
            checked = notificationsOn,
            enabled = !notificationsOn,
            onCheckedChange = { askForNotifications() }
        )

        Spacer(modifier = Modifier.height(20.dp))

        PermissionToggleItem(
            iconRes = R.drawable.ic_clock_outline,
            title = "Exact alarms",
            subtitle = "Required for time triggers: 'every morning at 8:30'.",
            checked = alarmsOn,
            enabled = !alarmsOn,
            onCheckedChange = { openExactAlarmSettings(context) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        PermissionToggleItem(
            iconRes = R.drawable.ic_auth_google,
            title = "Connect Gmail",
            subtitle = "Optional. Email Sparks read your inbox, they never change it.",
            checked = gmailOn,
            enabled = !isConnectingGmail,
            onCheckedChange = { turnOn ->
                if (turnOn) {
                    connectGmail()
                } else {
                    GmailAuthManager.setConnected(context, false)
                    gmailOn = false
                }
            }
        )

        if (notificationsOn || alarmsOn) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Notifications and alarms can be turned off later in your phone's settings.",
                fontFamily = Inter,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = subFg
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun notificationsAllowed(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun exactAlarmsAllowed(context: Context): Boolean {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return AlarmManagerCompat.canScheduleExactAlarms(alarmManager)
}

private fun canExplainNotifications(activity: Activity?): Boolean =
    activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        appSettings(context)
    }
    openSettings(context, intent)
}

private fun openExactAlarmSettings(context: Context) {
    // Before Android 12 it needs no permission
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    openSettings(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null)))
}

/** Not every phone has the exact page, but all of them have the app's own one. */
private fun openSettings(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent) }
        .onFailure { runCatching { context.startActivity(appSettings(context)) } }
}

private fun appSettings(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

@Composable
private fun PermissionToggleItem(
    iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFF1A201D) else Color(0xFFF3F4F6)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = fg
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = Inter,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = subFg
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = IfxBlack,
                checkedTrackColor = IfxLime,
                uncheckedThumbColor = Color(0xFF9CA3AF),
                uncheckedTrackColor = if (isDark) Color(0xFF262D29) else Color(0xFFE5E7EB),
                disabledCheckedThumbColor = IfxBlack,
                disabledCheckedTrackColor = IfxLime
            )
        )
    }
}
