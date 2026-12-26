package com.ex0skeleton.remwiz.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pause-tolerant offline speech capture session with automatic fallback across:
 * 1) Android 12+ on-device recognizer, 2) standard SpeechRecognizer, 3) system voice sheet.
 */
class OfflineSpeechSession(
  private val context: Context,
  private val onTranscriptUpdate: (String) -> Unit,
  private val onFinalTranscript: (String) -> Unit,
  private val onError: (String) -> Unit,
  private val onRequestSystemVoiceSheet: () -> Unit = {},
) {
  private var recognizer: SpeechRecognizer? = null
  private val mainHandler = Handler(Looper.getMainLooper())
  private val accumulatedChunks = mutableListOf<String>()
  private var active = false
  private var preferOfflineFlag = true
  private var tryOnDeviceApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  private var lastPartial = ""

  fun start(preferOffline: Boolean = true) {
    stop(deliverAccumulated = false)
    val onDeviceAvail = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
      SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    if (!onDeviceAvail && !SpeechRecognizer.isRecognitionAvailable(context)) {
      onError("Voice recognition is not available on this device.")
      return
    }
    accumulatedChunks.clear()
    lastPartial = ""
    active = true
    preferOfflineFlag = preferOffline
    tryOnDeviceApi = onDeviceAvail && preferOffline
    startSingleListenPass()
  }

  fun finishAndAnalyze() {
    if (!active) return
    active = false
    if (lastPartial.isNotBlank()) {
      accumulatedChunks += lastPartial.trim()
      lastPartial = ""
    }
    destroyRecognizer()
    val full = accumulatedChunks.joinToString(", ").trim()
    if (full.isBlank()) {
      onError("Didn't catch any speech. Tap mic and try again.")
    } else {
      onFinalTranscript(full)
    }
  }

  fun stop(deliverAccumulated: Boolean = false) {
    active = false
    mainHandler.removeCallbacksAndMessages(null)
    destroyRecognizer()
    if (deliverAccumulated) {
      val full = accumulatedChunks.joinToString(", ").trim()
      if (full.isNotBlank()) onFinalTranscript(full)
    }
  }

  private fun destroyRecognizer() {
    recognizer?.let { sr ->
      runCatching {
        sr.stopListening()
        sr.destroy()
      }
    }
    recognizer = null
  }

  private fun startSingleListenPass() {
    if (!active) return
    destroyRecognizer()
    val sr = if (tryOnDeviceApi && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }
        .getOrElse {
          tryOnDeviceApi = false
          SpeechRecognizer.createSpeechRecognizer(context)
        }
    } else {
      SpeechRecognizer.createSpeechRecognizer(context)
    }
    recognizer = sr
    sr.setRecognitionListener(object : RecognitionListener {
      override fun onReadyForSpeech(params: Bundle?) {}
      override fun onBeginningOfSpeech() {}
      override fun onRmsChanged(rmsdB: Float) {}
      override fun onBufferReceived(buffer: ByteArray?) {}
      override fun onEndOfSpeech() {}

      override fun onError(error: Int) {
        if (!active) return
        val isServiceOrOfflineIssue = error == SpeechRecognizer.ERROR_NETWORK ||
          error == SpeechRecognizer.ERROR_SERVER ||
          error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED ||
          error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
          error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE

        if (isServiceOrOfflineIssue && (tryOnDeviceApi || preferOfflineFlag)) {
          tryOnDeviceApi = false
          preferOfflineFlag = false
          mainHandler.postDelayed({ startSingleListenPass() }, 180L)
          return
        }

        if (error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED ||
          error == SpeechRecognizer.ERROR_CLIENT
        ) {
          active = false
          destroyRecognizer()
          onRequestSystemVoiceSheet()
          return
        }

        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
          if (lastPartial.isNotBlank()) {
            accumulatedChunks += lastPartial.trim()
            lastPartial = ""
            onTranscriptUpdate(accumulatedChunks.joinToString(", "))
          }
          mainHandler.postDelayed({ startSingleListenPass() }, 150L)
          return
        }

        active = false
        val msg = when (error) {
          SpeechRecognizer.ERROR_AUDIO -> "Microphone couldn't capture audio. Please try again."
          SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
          SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice service is busy. Tap to try again."
          else -> "Voice recognition couldn't connect. Tap to try again."
        }
        onError(msg)
      }

      override fun onResults(results: Bundle?) {
        val text = results
          ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          ?.firstOrNull()
          .orEmpty()
          .trim()
        lastPartial = ""
        if (text.isNotBlank()) {
          accumulatedChunks += text
          onTranscriptUpdate(accumulatedChunks.joinToString(", "))
        }
        if (active) {
          // Continue listening for further corrections/details until user taps Done
          mainHandler.postDelayed({ startSingleListenPass() }, 140L)
        }
      }

      override fun onPartialResults(partialResults: Bundle?) {
        val text = partialResults
          ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          ?.firstOrNull()
          .orEmpty()
          .trim()
        if (text.isNotBlank()) {
          lastPartial = text
          val combined = (accumulatedChunks + text).joinToString(", ")
          onTranscriptUpdate(combined)
        }
      }

      override fun onEvent(eventType: Int, params: Bundle?) {}
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
      putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      if (preferOfflineFlag) {
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
      }
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4500L)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3500L)
    }
    runCatching { sr.startListening(intent) }.onFailure {
      active = false
      destroyRecognizer()
      onRequestSystemVoiceSheet()
    }
  }
}

@Composable
fun VoiceQuickTaskDock(
  onParsedCommand: (String) -> ParsedVoiceReminder,
  onSaveParsed: (ParsedVoiceReminder) -> Unit,
  onOpenInFullEditor: (ParsedVoiceReminder) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isListening by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var pendingReview by remember { mutableStateOf<ParsedVoiceReminder?>(null) }

  fun handleFinalTranscript(text: String) {
    isListening = false
    errorText = null
    val parsed = onParsedCommand(text)
    if (parsed.title.isNotBlank() && parsed.hour12 != null && parsed.isPm != null) {
      onSaveParsed(parsed)
    } else {
      pendingReview = parsed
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
      errorText = "Microphone permission is needed for Voice Quick Task."
    }
  }

  fun startOrFinishListening() {
    if (isListening) {
      speechSession.finishAndAnalyze()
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
    targetValue = if (isListening) 1.12f else 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(650),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "mic_scale",
  )

  LiquidGlassCard(
    cornerRadius = 22.dp,
    fillColor = Color(0xFF151519),
    elevation = 10.dp,
    modifier = modifier
      .fillMaxWidth()
      .clickable(enabled = !isListening) { startOrFinishListening() },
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
            .clickable { startOrFinishListening() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isListening) Icons.Rounded.Check else Icons.Rounded.Mic,
            contentDescription = if (isListening) "Finish and Analyze" else "Quick Voice Task",
            tint = if (isListening) ObsidianBlack else PureWhite,
            modifier = Modifier.size(22.dp),
          )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          if (isListening) {
            Text(
              text = "Listening... Tap check when done",
              color = PureWhite,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
            )
          } else {
            Text(
              text = "Quick Voice Task",
              color = PureWhite,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Speak freely in any order (tap mic to start)",
              color = CoolSilver,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (isListening) {
          IconButton(
            onClick = {
              speechSession.stop(deliverAccumulated = false)
              isListening = false
              errorText = null
            },
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Cancel Voice Input",
              tint = CoolSilver,
            )
          }
        }
      }

      AnimatedVisibility(visible = errorText != null && !isListening) {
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
      cornerRadius = 26.dp,
      fillColor = Color(0xFF141417),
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
          maxLines = 3,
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
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) PureWhite else Color(0xFF232329))
                    .border(
                      1.dp,
                      if (selected) PureWhite else GlassBorderSubtle,
                      RoundedCornerShape(50),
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
            shape = RoundedCornerShape(50),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = "Save",
              color = if (canQuickSave) ObsidianBlack else MutedGrey,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
