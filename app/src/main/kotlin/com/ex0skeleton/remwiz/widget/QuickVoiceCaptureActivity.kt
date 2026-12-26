package com.ex0skeleton.remwiz.widget

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ex0skeleton.remwiz.RemWizApp
import com.ex0skeleton.remwiz.data.model.ReminderEntity
import com.ex0skeleton.remwiz.domain.OfflineVoiceCommandParser
import com.ex0skeleton.remwiz.domain.ParsedVoiceReminder
import com.ex0skeleton.remwiz.ui.components.LiquidGlassCard
import com.ex0skeleton.remwiz.ui.components.OfflineSpeechSession
import com.ex0skeleton.remwiz.ui.components.VoiceReviewDialog
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.RemWizTheme
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Translucent floating voice-capture sheet launched directly from the RemWiz Home Screen Widget.
 */
class QuickVoiceCaptureActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val app = application as RemWizApp

    setContent {
      RemWizTheme {
        QuickVoiceCaptureScreen(
          onParse = { app.container.voiceParser.parse(it) },
          onSave = { parsed, onFinished ->
            val pmFlag = parsed.isPm ?: return@QuickVoiceCaptureScreen
            val h12 = parsed.hour12 ?: return@QuickVoiceCaptureScreen
            val min = parsed.minute ?: 0
            val h24 = OfflineVoiceCommandParser.to24Hour(h12, pmFlag)
            val triggerMs = ZonedDateTime.of(parsed.date, LocalTime.of(h24, min), ZoneId.systemDefault())
              .toInstant()
              .toEpochMilli()

            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
              val settings = app.container.settingsRepository.getCurrent()
              app.container.reminderRepository.saveReminder(
                ReminderEntity(
                  title = parsed.title.ifBlank { "Voice Reminder" },
                  triggerAtMillis = triggerMs,
                  createdAtMillis = System.currentTimeMillis(),
                  repeatMode = parsed.repeatMode,
                  weekDaysMask = parsed.weekDaysMask,
                  customIntervalValue = parsed.customValue,
                  customIntervalUnit = parsed.customUnit,
                  snoozeEnabled = false,
                  snoozeMinutes = settings.defaultSnoozeMinutes,
                  soundUri = settings.defaultSoundUri,
                  soundLabel = settings.defaultSoundLabel,
                )
              )
              runOnUiThread { onFinished() }
            }
          },
          onClose = { finish() },
        )
      }
    }
  }
}

@Composable
private fun QuickVoiceCaptureScreen(
  onParse: (String) -> ParsedVoiceReminder,
  onSave: (ParsedVoiceReminder, () -> Unit) -> Unit,
  onClose: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isListening by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var parsedResult by remember { mutableStateOf<ParsedVoiceReminder?>(null) }

  fun handleFinalTranscript(text: String) {
    isListening = false
    errorText = null
    val parsed = onParse(text)
    if (parsed.title.isNotBlank() && parsed.hour12 != null && parsed.isPm != null) {
      onSave(parsed, onClose)
    } else {
      parsedResult = parsed
    }
  }

  val systemVoiceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    isListening = false
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data
        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull()
        .orEmpty()
        .trim()
      if (spoken.isNotBlank()) {
        handleFinalTranscript(spoken)
      } else {
        errorText = "Didn't catch any speech. Tap to try again."
      }
    }
  }

  val speechSession = remember {
    OfflineSpeechSession(
      context = context.applicationContext,
      onTranscriptUpdate = {},
      onFinalTranscript = { text -> handleFinalTranscript(text) },
      onError = { err ->
        isListening = false
        errorText = err
      },
      onRequestSystemVoiceSheet = {
        isListening = false
        val fallbackIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
          putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
          putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
          putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak task, time and repeat")
        }
        runCatching { systemVoiceLauncher.launch(fallbackIntent) }.onFailure {
          errorText = "Voice input is unavailable on this device."
        }
      },
    )
  }

  DisposableEffect(Unit) {
    onDispose { speechSession.stop(deliverAccumulated = false) }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      errorText = null
      isListening = true
      speechSession.start(preferOffline = true)
    } else {
      errorText = "Microphone permission is required."
    }
  }

  LaunchedEffect(Unit) {
    val hasMic = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
    if (hasMic) {
      isListening = true
      speechSession.start(preferOffline = true)
    } else {
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0x99000000))
      .clickable(onClick = onClose)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (parsedResult == null) {
      LiquidGlassCard(
        cornerRadius = 28.dp,
        fillColor = Color(0xFF141417),
        modifier = Modifier
          .fillMaxWidth()
          .clickable(enabled = false) {},
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "RemWiz Quick Task",
              color = PureWhite,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onClose) {
              Icon(Icons.Rounded.Close, contentDescription = "Close", tint = CoolSilver)
            }
          }

          Spacer(Modifier.height(14.dp))

          Box(
            modifier = Modifier
              .size(72.dp)
              .clip(CircleShape)
              .background(if (isListening) PureWhite else Color(0x26FFFFFF))
              .border(1.5.dp, GlassBorderBright, CircleShape)
              .clickable {
                if (isListening) {
                  speechSession.finishAndAnalyze()
                } else {
                  errorText = null
                  isListening = true
                  speechSession.start(preferOffline = true)
                }
              },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isListening) Icons.Rounded.Check else Icons.Rounded.Mic,
              contentDescription = "Voice Mic",
              tint = if (isListening) ObsidianBlack else PureWhite,
              modifier = Modifier.size(32.dp),
            )
          }

          Spacer(Modifier.height(14.dp))

          Text(
            text = when {
              isListening -> "Listening... Tap check when done"
              errorText != null -> errorText!!
              else -> "Speak freely in any order (tap mic to start)"
            },
            color = CoolSilver,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
          )
        }
      }
    } else {
      VoiceReviewDialog(
        parsed = parsedResult!!,
        onDismiss = onClose,
        onEditFull = { scope.launch { onClose() } },
        onSave = { confirmed -> onSave(confirmed, onClose) },
      )
    }
  }
}
