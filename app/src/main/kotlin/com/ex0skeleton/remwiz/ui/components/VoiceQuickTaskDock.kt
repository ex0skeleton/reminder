package com.ex0skeleton.remwiz.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.ex0skeleton.remwiz.domain.ParsedVoiceReminder
import com.ex0skeleton.remwiz.domain.RecurrenceEngine
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.GlassBorderSubtle
import com.ex0skeleton.remwiz.ui.theme.MutedGrey
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.SoftWhite
import dev.chrisbanes.haze.HazeState
import java.time.format.DateTimeFormatter

class OfflineSpeechSession(
  private val context: Context,
  private val onPartial: (String) -> Unit,
  private val onFinal: (String) -> Unit,
  private val onError: (String) -> Unit,
) {
  private var recognizer: SpeechRecognizer? = null

  fun start(preferOffline: Boolean = true) {
    stop()
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      onError("Speech recognition service is unavailable on this device.")
      return
    }
    val sr = SpeechRecognizer.createSpeechRecognizer(context)
    recognizer = sr
    sr.setRecognitionListener(object : RecognitionListener {
      override fun onReadyForSpeech(params: Bundle?) {}
      override fun onBeginningOfSpeech() {}
      override fun onRmsChanged(rmsdB: Float) {}
      override fun onBufferReceived(buffer: ByteArray?) {}
      override fun onEndOfSpeech() {}

      override fun onError(error: Int) {
        if (preferOffline && (error == SpeechRecognizer.ERROR_NETWORK ||
            error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
            error == SpeechRecognizer.ERROR_SERVER)
        ) {
          // Retry without strict offline flag if offline language pack isn't downloaded yet
          start(preferOffline = false)
          return
        }
        val msg = when (error) {
          SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Didn't catch that clearly. Tap mic and speak again."
          SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
          SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
          else -> "Could not recognize speech (code $error)."
        }
        onError(msg)
      }

      override fun onResults(results: Bundle?) {
        val text = results
          ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          ?.firstOrNull()
          .orEmpty()
        if (text.isBlank()) {
          onError("Didn't catch that. Try speaking closer to the mic.")
        } else {
          onFinal(text)
        }
      }

      override fun onPartialResults(partialResults: Bundle?) {
        val text = partialResults
          ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          ?.firstOrNull()
          .orEmpty()
        if (text.isNotBlank()) onPartial(text)
      }

      override fun onEvent(eventType: Int, params: Bundle?) {}
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
    }
    sr.startListening(intent)
  }

  fun stop() {
    recognizer?.let { sr ->
      runCatching {
        sr.stopListening()
        sr.destroy()
      }
    }
    recognizer = null
  }
}

@Composable
fun VoiceQuickTaskDock(
  hazeState: HazeState?,
  onParsedCommand: (String) -> ParsedVoiceReminder,
  onSaveParsed: (ParsedVoiceReminder) -> Unit,
  onOpenInFullEditor: (ParsedVoiceReminder) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isListening by remember { mutableStateOf(false) }
  var partialText by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var pendingReview by remember { mutableStateOf<ParsedVoiceReminder?>(null) }

  val speechSession = remember {
    OfflineSpeechSession(
      context = context.applicationContext,
      onPartial = { partialText = it },
      onFinal = { text ->
        isListening = false
        partialText = ""
        errorText = null
        pendingReview = onParsedCommand(text)
      },
      onError = { err ->
        isListening = false
        partialText = ""
        errorText = err
      },
    )
  }

  DisposableEffect(Unit) {
    onDispose { speechSession.stop() }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      errorText = null
      isListening = true
      speechSession.start(preferOffline = true)
    } else {
      errorText = "Microphone permission is needed for Voice Quick Task."
    }
  }

  fun toggleListening() {
    if (isListening) {
      speechSession.stop()
      isListening = false
      partialText = ""
      return
    }
    val hasMic = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
    if (hasMic) {
      errorText = null
      isListening = true
      speechSession.start(preferOffline = true)
    } else {
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  val pulse = rememberInfiniteTransition(label = "mic_pulse")
  val micScale by pulse.animateFloat(
    initialValue = 1f,
    targetValue = if (isListening) 1.14f else 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(650),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "mic_scale",
  )

  LiquidGlassCard(
    hazeState = hazeState,
    cornerRadius = 22.dp,
    elevation = 12.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .scale(micScale)
            .clip(CircleShape)
            .background(if (isListening) PureWhite else Color(0x26FFFFFF))
            .border(1.dp, GlassBorderBright, CircleShape)
            .clickable { toggleListening() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
            contentDescription = "Quick Voice Task",
            tint = if (isListening) ObsidianBlack else PureWhite,
            modifier = Modifier.size(22.dp),
          )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isListening) "Listening offline..." else "Quick Voice Task",
            color = PureWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = when {
              isListening && partialText.isNotBlank() -> "\"$partialText\""
              isListening -> "Speak task, time & repeat in any order"
              else -> "e.g. \"Every 10 days 7 PM check filter\""
            },
            color = CoolSilver,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      AnimatedVisibility(visible = errorText != null) {
        Text(
          text = errorText.orEmpty(),
          color = CoolSilver,
          fontSize = 11.sp,
          modifier = Modifier.padding(top = 6.dp),
        )
      }
    }
  }

  pendingReview?.let { parsed ->
    VoiceReviewDialog(
      parsed = parsed,
      hazeState = hazeState,
      onDismiss = { pendingReview = null },
      onEditFull = {
        pendingReview = null
        onOpenInFullEditor(it)
      },
      onSave = { confirmed ->
        pendingReview = null
        onSaveParsed(confirmed)
      },
    )
  }
}

@Composable
fun VoiceReviewDialog(
  parsed: ParsedVoiceReminder,
  hazeState: HazeState?,
  onDismiss: () -> Unit,
  onEditFull: (ParsedVoiceReminder) -> Unit,
  onSave: (ParsedVoiceReminder) -> Unit,
) {
  var title by remember(parsed) { mutableStateOf(parsed.title) }
  var isPm by remember(parsed) { mutableStateOf(parsed.isPm) }
  val hour12 = parsed.hour12 ?: 9
  val minute = parsed.minute ?: 0
  val hasTime = parsed.hour12 != null
  val canQuickSave = title.isNotBlank() && hasTime && isPm != null

  Dialog(onDismissRequest = onDismiss) {
    LiquidGlassCard(
      hazeState = hazeState,
      cornerRadius = 26.dp,
      surfaceAlpha = 0.92f,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = "Voice Task Parsed",
          color = PureWhite,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Heard: \"${parsed.rawTranscript}\"",
          color = MutedGrey,
          fontSize = 12.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Task Name", color = CoolSilver) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PureWhite,
            unfocusedBorderColor = GlassBorderSubtle,
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            cursorColor = PureWhite,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (hasTime) {
                "Time: %d:%02d".format(hour12, minute)
              } else {
                "Time not detected"
              },
              color = PureWhite,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Date: ${parsed.date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))}",
              color = CoolSilver,
              fontSize = 12.sp,
            )
            Text(
              text = RecurrenceEngine.formatRepeatSummary(
                parsed.repeatMode,
                parsed.weekDaysMask,
                parsed.customValue,
                parsed.customUnit,
              ),
              color = CoolSilver,
              fontSize = 12.sp,
            )
          }

          if (hasTime) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                val selected = isPm == pmFlag
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) PureWhite else Color(0xFF232329))
                    .border(
                      1.dp,
                      if (selected) PureWhite else GlassBorderSubtle,
                      RoundedCornerShape(10.dp),
                    )
                    .clickable { isPm = pmFlag }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                  Text(
                    text = label,
                    color = if (selected) ObsidianBlack else if (isPm == null) MutedGrey else SoftWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        if (hasTime && isPm == null) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = "Select AM or PM above, or open full editor.",
            color = SoftWhite,
            fontSize = 12.sp,
          )
        }

        Spacer(Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = {
              onEditFull(
                parsed.copy(
                  title = title.trim(),
                  isPm = isPm,
                )
              )
            },
            modifier = Modifier.weight(1f),
          ) {
            Text("Edit Details", color = SoftWhite)
          }
          Button(
            onClick = {
              onSave(
                parsed.copy(
                  title = title.trim(),
                  hour12 = hour12,
                  minute = minute,
                  isPm = isPm,
                )
              )
            },
            enabled = canQuickSave,
            colors = ButtonDefaults.buttonColors(
              containerColor = PureWhite,
              contentColor = ObsidianBlack,
              disabledContainerColor = Color(0xFF2A2A30),
              disabledContentColor = MutedGrey,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Save", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
