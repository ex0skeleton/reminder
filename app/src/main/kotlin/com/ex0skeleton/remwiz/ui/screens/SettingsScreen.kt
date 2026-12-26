package com.ex0skeleton.remwiz.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ex0skeleton.remwiz.alarm.AlarmAudioPlayer
import com.ex0skeleton.remwiz.data.prefs.AppSettings
import com.ex0skeleton.remwiz.ui.components.LiquidGlassCard
import com.ex0skeleton.remwiz.ui.components.SnoozeDurationDialog
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.SoftWhite
import dev.chrisbanes.haze.HazeState

@Composable
fun SettingsScreen(
  settings: AppSettings,
  hazeState: HazeState?,
  onBack: () -> Unit,
  onDefaultNagChange: (Int) -> Unit,
  onDefaultSoundChange: (String?, String) -> Unit,
  onVibrateChange: (Boolean) -> Unit,
  onFloatingOverlayChange: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  var showNagDialog by remember { mutableStateOf(false) }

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
  ) {}

  val overlayGranted = Settings.canDrawOverlays(context)
  val exactAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
  } else {
    true
  }
  val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  } else {
    true
  }
  val batteryIgnored = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
    .isIgnoringBatteryOptimizations(context.packageName)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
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

    // Re-alert interval
    LiquidGlassCard(
      hazeState = hazeState,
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
          Text("Swipe-Up Re-Alert Delay", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
          Text(
            text = "Re-pops every ${settings.defaultNagMinutes} mins when Snooze is Off",
            color = CoolSilver,
            fontSize = 12.sp,
          )
        }
        Text("${settings.defaultNagMinutes}m", color = PureWhite, fontWeight = FontWeight.Bold)
      }
    }

    // Default Alarm Tone
    LiquidGlassCard(
      hazeState = hazeState,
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
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Default (Beep)", fontSize = 12.sp)
          }
          Button(
            onClick = { soundPicker.launch(arrayOf("audio/*")) },
            colors = ButtonDefaults.buttonColors(
              containerColor = if (settings.defaultSoundUri != null) PureWhite else Color(0x22FFFFFF),
              contentColor = if (settings.defaultSoundUri != null) ObsidianBlack else PureWhite,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Pick Local Audio", fontSize = 12.sp)
          }
        }
      }
    }

    // Vibration toggle
    LiquidGlassCard(
      hazeState = hazeState,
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

    // Floating Liquid Glass Banner Toggle
    LiquidGlassCard(
      hazeState = hazeState,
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
          Icon(Icons.Rounded.Layers, contentDescription = null, tint = PureWhite)
          Spacer(Modifier.width(12.dp))
          Column {
            Text("Persistent Floating Banner", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Stays popped out until Done/Repeat or Swipe Up", color = CoolSilver, fontSize = 12.sp)
          }
        }
        Switch(
          checked = settings.useFloatingOverlay,
          onCheckedChange = onFloatingOverlayChange,
          colors = SwitchDefaults.colors(
            checkedThumbColor = ObsidianBlack,
            checkedTrackColor = PureWhite,
            uncheckedThumbColor = CoolSilver,
            uncheckedTrackColor = Color(0x28FFFFFF),
          ),
        )
      }
    }

    // System Reliability & Permissions Section
    Text(
      text = "Alarm & Popup Reliability",
      color = SoftWhite,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    )

    PermissionStatusCard(
      hazeState = hazeState,
      icon = Icons.Rounded.NotificationsActive,
      title = "Notifications Permission",
      subtitle = if (notifGranted) "Granted" else "Required for alerts & notification bar",
      granted = notifGranted,
      onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      },
    )

    PermissionStatusCard(
      hazeState = hazeState,
      icon = Icons.Rounded.Layers,
      title = "Display Over Other Apps",
      subtitle = if (overlayGranted) "Granted (persistent pop-out active)" else "Grant so pop-out stays visible until acted on",
      granted = overlayGranted,
      onClick = {
        val intent = Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          Uri.parse("package:${context.packageName}"),
        )
        context.startActivity(intent)
      },
    )

    PermissionStatusCard(
      hazeState = hazeState,
      icon = Icons.Rounded.Schedule,
      title = "Exact Alarms",
      subtitle = if (exactAlarmGranted) "Granted" else "Allow exact timing when phone sleeps",
      granted = exactAlarmGranted,
      onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val intent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.parse("package:${context.packageName}"),
          )
          context.startActivity(intent)
        }
      },
    )

    PermissionStatusCard(
      hazeState = hazeState,
      icon = Icons.Rounded.BatteryChargingFull,
      title = "Unrestricted Battery",
      subtitle = if (batteryIgnored) "Unrestricted (survives deep sleep)" else "Tap to exclude RemWiz from battery killer",
      granted = batteryIgnored,
      onClick = {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        context.startActivity(intent)
      },
    )

    Spacer(Modifier.height(24.dp))
  }

  if (showNagDialog) {
    SnoozeDurationDialog(
      initialMinutes = settings.defaultNagMinutes,
      hazeState = hazeState,
      onDismiss = { showNagDialog = false },
      onConfirm = { mins ->
        onDefaultNagChange(mins)
        showNagDialog = false
      },
    )
  }
}

@Composable
private fun PermissionStatusCard(
  hazeState: HazeState?,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  granted: Boolean,
  onClick: () -> Unit,
) {
  LiquidGlassCard(
    hazeState = hazeState,
    cornerRadius = 18.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = PureWhite)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = CoolSilver, fontSize = 12.sp)
      }
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .padding(horizontal = 10.dp, vertical = 5.dp),
      ) {
        Text(
          text = if (granted) "OK" else "Fix",
          color = if (granted) CoolSilver else PureWhite,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
      }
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
