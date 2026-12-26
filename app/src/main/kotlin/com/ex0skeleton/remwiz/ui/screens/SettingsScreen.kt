package com.ex0skeleton.remwiz.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ex0skeleton.remwiz.alarm.AlarmAudioPlayer
import com.ex0skeleton.remwiz.data.prefs.AppSettings
import com.ex0skeleton.remwiz.ui.components.LiquidGlassCard
import com.ex0skeleton.remwiz.ui.components.SnoozeDurationDialog
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.SoftWhite

@Composable
fun SettingsScreen(
  settings: AppSettings,
  onBack: () -> Unit,
  onDefaultNagEnabledChange: (Boolean) -> Unit,
  onDefaultNagChange: (Int) -> Unit,
  onDefaultSoundChange: (String?, String) -> Unit,
  onVibrateChange: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var showNagDialog by remember { mutableStateOf(false) }
  var showAdhdBubble by remember { mutableStateOf(false) }

  fun checkNotifGranted(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun checkBatteryIgnored(): Boolean {
    return (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
      .isIgnoringBatteryOptimizations(context.packageName)
  }

  var notifGranted by remember { mutableStateOf(checkNotifGranted()) }
  var batteryIgnored by remember { mutableStateOf(checkBatteryIgnored()) }

  // Refresh permission states immediately whenever returning from system dialogs or app settings
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        notifGranted = checkNotifGranted()
        batteryIgnored = checkBatteryIgnored()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler { onBack() }

  val soundPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      val name = resolveDisplayName(context, uri)
      onDefaultSoundChange(uri.toString(), name)
    }
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    notifGranted = granted || checkNotifGranted()
    if (!notifGranted) {
      // If user previously permanently denied, take them to Android App Notification settings
      val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
      }
      runCatching { context.startActivity(intent) }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
      }
      Spacer(Modifier.width(4.dp))
      Text(
        text = "Settings",
        color = PureWhite,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
      )
    }

    // Default Snooze (10 minutes) toggle + subtle (?) bubble
    LiquidGlassCard(
      cornerRadius = 20.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.Snooze, contentDescription = null, tint = PureWhite)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "Default Snooze (${settings.defaultNagMinutes} minutes)",
                  color = PureWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(6.dp))
                Box(
                  modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable { showAdhdBubble = !showAdhdBubble },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = "About Default Snooze",
                    tint = CoolSilver,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(
                text = if (settings.defaultNagEnabled) {
                  "Auto re-alerts until marked Done or Repeat"
                } else {
                  "Off — rings once unless per-task Snooze is On"
                },
                color = CoolSilver,
                fontSize = 12.sp,
              )
            }
          }
          Switch(
            checked = settings.defaultNagEnabled,
            onCheckedChange = onDefaultNagEnabledChange,
            colors = SwitchDefaults.colors(
              checkedThumbColor = ObsidianBlack,
              checkedTrackColor = PureWhite,
              uncheckedThumbColor = CoolSilver,
              uncheckedTrackColor = Color(0x28FFFFFF),
            ),
          )
        }

        AnimatedVisibility(
          visible = showAdhdBubble,
          enter = fadeIn() + scaleIn(initialScale = 0.94f),
          exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 10.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Color(0xFF222228))
              .border(1.dp, GlassBorderBright, RoundedCornerShape(16.dp))
              .clickable { showAdhdBubble = false }
              .padding(12.dp),
          ) {
            Text(
              text = "This button was set by the developer for himself because of his ADHD and forgetting to follow through even after the initial reminder",
              color = SoftWhite,
              fontSize = 12.sp,
              lineHeight = 17.sp,
            )
          }
        }
      }
    }

    // Re-Alert Delay
    LiquidGlassCard(
      cornerRadius = 20.dp,
      modifier = Modifier
        .fillMaxWidth()
        .clickable { showNagDialog = true },
    ) {
      Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Timer, contentDescription = null, tint = PureWhite)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("Re-Alert Delay", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
          Text(
            text = "Re-alerts every ${settings.defaultNagMinutes} mins when Default Snooze is On",
            color = CoolSilver,
            fontSize = 12.sp,
          )
        }
        Text("${settings.defaultNagMinutes}m", color = PureWhite, fontWeight = FontWeight.Bold)
      }
    }

    // Default Alarm Sound
    LiquidGlassCard(
      cornerRadius = 20.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = PureWhite)
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("Default Alarm Sound", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(settings.defaultSoundLabel, color = CoolSilver, fontSize = 12.sp)
          }
          IconButton(onClick = {
            AlarmAudioPlayer.play(context, settings.defaultSoundUri, settings.vibrateOnAlarm)
          }) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Test Sound", tint = PureWhite)
          }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onDefaultSoundChange(null, "Default (Beep)") },
            colors = ButtonDefaults.buttonColors(
              containerColor = if (settings.defaultSoundUri == null) PureWhite else Color(0x22FFFFFF),
              contentColor = if (settings.defaultSoundUri == null) ObsidianBlack else PureWhite,
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = "Default (Beep)",
              color = if (settings.defaultSoundUri == null) ObsidianBlack else PureWhite,
              fontSize = 12.sp,
            )
          }
          Button(
            onClick = { soundPicker.launch(arrayOf("audio/*")) },
            colors = ButtonDefaults.buttonColors(
              containerColor = if (settings.defaultSoundUri != null) PureWhite else Color(0x22FFFFFF),
              contentColor = if (settings.defaultSoundUri != null) ObsidianBlack else PureWhite,
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = "Pick Local Audio",
              color = if (settings.defaultSoundUri != null) ObsidianBlack else PureWhite,
              fontSize = 12.sp,
            )
          }
        }
      }
    }

    // Vibration toggle
    LiquidGlassCard(
      cornerRadius = 20.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.Vibration, contentDescription = null, tint = PureWhite)
          Spacer(Modifier.width(12.dp))
          Column {
            Text("Vibrate on Alarm", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Plays alongside Alarm Volume", color = CoolSilver, fontSize = 12.sp)
          }
        }
        Switch(
          checked = settings.vibrateOnAlarm,
          onCheckedChange = onVibrateChange,
          colors = SwitchDefaults.colors(
            checkedThumbColor = ObsidianBlack,
            checkedTrackColor = PureWhite,
            uncheckedThumbColor = CoolSilver,
            uncheckedTrackColor = Color(0x28FFFFFF),
          ),
        )
      }
    }

    Text(
      text = "Alarm & Notification Reliability",
      color = SoftWhite,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    )

    PermissionToggleCard(
      icon = Icons.Rounded.NotificationsActive,
      title = "Notifications Permission",
      subtitle = if (notifGranted) "Allowed" else "Toggle on to allow reminder alerts",
      checked = notifGranted,
      onToggle = { wantEnable ->
        if (wantEnable) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          }
        } else {
          val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
          }
          runCatching { context.startActivity(intent) }
        }
      },
    )

    PermissionToggleCard(
      icon = Icons.Rounded.BatteryChargingFull,
      title = "Unrestricted Battery",
      subtitle = if (batteryIgnored) "Unrestricted (survives deep sleep)" else "Toggle on to exclude from battery killer",
      checked = batteryIgnored,
      onToggle = {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        runCatching { context.startActivity(intent) }
      },
    )

    Spacer(Modifier.height(24.dp))
  }

  if (showNagDialog) {
    SnoozeDurationDialog(
      title = "Set Default Snooze Time",
      subtitle = "Choose how long before RemWiz re-alerts when Default Snooze is On.",
      initialMinutes = settings.defaultNagMinutes,
      onDismiss = { showNagDialog = false },
      onConfirm = { mins ->
        onDefaultNagChange(mins)
        showNagDialog = false
      },
    )
  }
}

@Composable
private fun PermissionToggleCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: (Boolean) -> Unit,
) {
  LiquidGlassCard(
    cornerRadius = 20.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(icon, contentDescription = null, tint = PureWhite)
        Spacer(Modifier.width(12.dp))
        Column {
          Text(title, color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          Text(subtitle, color = CoolSilver, fontSize = 12.sp)
        }
      }
      Switch(
        checked = checked,
        onCheckedChange = onToggle,
        colors = SwitchDefaults.colors(
          checkedThumbColor = ObsidianBlack,
          checkedTrackColor = PureWhite,
          uncheckedThumbColor = CoolSilver,
          uncheckedTrackColor = Color(0x28FFFFFF),
        ),
      )
    }
  }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
  runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { c ->
        if (c.moveToFirst()) {
          val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (i >= 0) return c.getString(i)
        }
      }
  }
  return uri.lastPathSegment?.substringAfterLast('/') ?: "Custom Sound"
}
