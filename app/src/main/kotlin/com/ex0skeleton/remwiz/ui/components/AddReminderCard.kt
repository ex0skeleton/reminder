package com.ex0skeleton.remwiz.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ex0skeleton.remwiz.data.model.ReminderEntity
import com.ex0skeleton.remwiz.data.model.RepeatMode
import com.ex0skeleton.remwiz.data.model.RepeatUnit
import com.ex0skeleton.remwiz.domain.OfflineVoiceCommandParser
import com.ex0skeleton.remwiz.domain.RecurrenceEngine
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.GlassBorderSubtle
import com.ex0skeleton.remwiz.ui.theme.MutedGrey
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.SoftWhite
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class ReminderDraft(
  val editingId: Long = 0L,
  val title: String = "",
  val note: String = "",
  val date: LocalDate = LocalDate.now(),
  val hour12: Int = 9,
  val minute: Int = 0,
  val isPm: Boolean? = null,
  val timeConfigured: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.NONE,
  val weekDaysMask: Int = 0,
  val customIntervalValue: Int = 1,
  val customIntervalUnit: RepeatUnit = RepeatUnit.DAY,
  val snoozeEnabled: Boolean = false,
  val snoozeMinutes: Int = 15,
  val soundUri: String? = null,
  val soundLabel: String = "Default (Beep)",
)

@Composable
fun AddReminderCardOverlay(
  initialDraft: ReminderDraft,
  onCancel: () -> Unit,
  onSave: (ReminderEntity) -> Unit,
) {
  val context = LocalContext.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val titleFocusRequester = remember { FocusRequester() }

  var title by remember(initialDraft) { mutableStateOf(initialDraft.title) }
  var note by remember(initialDraft) { mutableStateOf(initialDraft.note) }
  var showNoteField by remember(initialDraft) { mutableStateOf(initialDraft.note.isNotBlank()) }
  var selectedDate by remember(initialDraft) { mutableStateOf(initialDraft.date) }
  var hour12 by remember(initialDraft) { mutableIntStateOf(initialDraft.hour12) }
  var minute by remember(initialDraft) { mutableIntStateOf(initialDraft.minute) }
  var isPm by remember(initialDraft) { mutableStateOf(initialDraft.isPm) }
  var timeConfigured by remember(initialDraft) { mutableStateOf(initialDraft.timeConfigured) }

  var repeatMode by remember(initialDraft) { mutableStateOf(initialDraft.repeatMode) }
  var weekDaysMask by remember(initialDraft) { mutableIntStateOf(initialDraft.weekDaysMask) }
  var customValue by remember(initialDraft) { mutableIntStateOf(initialDraft.customIntervalValue) }
  var customUnit by remember(initialDraft) { mutableStateOf(initialDraft.customIntervalUnit) }

  var snoozeEnabled by remember(initialDraft) { mutableStateOf(initialDraft.snoozeEnabled) }
  var snoozeMinutes by remember(initialDraft) { mutableIntStateOf(initialDraft.snoozeMinutes) }
  var soundUri by remember(initialDraft) { mutableStateOf(initialDraft.soundUri) }
  var soundLabel by remember(initialDraft) { mutableStateOf(initialDraft.soundLabel) }

  var showClockDialog by remember { mutableStateOf(false) }
  var showCustomRepeatDialog by remember { mutableStateOf(false) }
  var showSnoozeDialog by remember { mutableStateOf(false) }
  var showSoundMenu by remember { mutableStateOf(false) }
  var showDiscardConfirm by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  // Intercept hardware Back inside the Add/Edit card to confirm exiting without saving
  BackHandler(enabled = !showClockDialog && !showCustomRepeatDialog && !showSnoozeDialog) {
    showDiscardConfirm = true
  }

  // Smoothly focus "What needs to be done?" and open keyboard when adding a new task
  LaunchedEffect(initialDraft.editingId) {
    if (initialDraft.editingId == 0L && initialDraft.title.isBlank()) {
      delay(180L)
      runCatching {
        titleFocusRequester.requestFocus()
        keyboardController?.show()
      }
    }
  }

  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(15_000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  val pickAudioLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      soundUri = uri.toString()
      soundLabel = resolveAudioDisplayName(context, uri)
      showSoundMenu = false
    }
  }

  val computedTriggerMillis: Long? = remember(selectedDate, hour12, minute, isPm, timeConfigured) {
    val pmFlag = isPm
    if (!timeConfigured || pmFlag == null) {
      null
    } else {
      val h24 = OfflineVoiceCommandParser.to24Hour(hour12, pmFlag)
      ZonedDateTime.of(selectedDate, LocalTime.of(h24, minute), ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xA6000000))
      .padding(horizontal = 14.dp, vertical = 22.dp),
    contentAlignment = Alignment.Center,
  ) {
    LiquidGlassCard(
      cornerRadius = 30.dp,
      fillColor = Color(0xFF141417),
      elevation = 20.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (initialDraft.editingId == 0L) "New Reminder" else "Edit Reminder",
            color = PureWhite,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = { showDiscardConfirm = true }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = CoolSilver)
          }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            validationError = null
          },
          placeholder = { Text("What needs to be done?", color = MutedGrey) },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF1D1D22),
            unfocusedContainerColor = Color(0xFF18181C),
            focusedBorderColor = PureWhite,
            unfocusedBorderColor = GlassBorderSubtle,
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            cursorColor = PureWhite,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(titleFocusRequester),
        )

        Spacer(Modifier.height(18.dp))

        // Clean Clock Icon with transparent interior + outward radial flash until time is picked
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          RadialFlashClockButton(
            shouldFlash = !timeConfigured || isPm == null,
            onClick = {
              keyboardController?.hide()
              showClockDialog = true
            },
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = if (timeConfigured && isPm != null) {
              "Tap clock to adjust Time & Date"
            } else {
              "Tap clock to set Time & Date"
            },
            color = CoolSilver,
            fontSize = 12.sp,
          )
        }

        // Final Review Summary Card
        AnimatedVisibility(
          visible = computedTriggerMillis != null,
          enter = fadeIn() + expandVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
          exit = fadeOut() + shrinkVertically(),
        ) {
          computedTriggerMillis?.let { triggerMs ->
            val zdt = Instant.ofEpochMilli(triggerMs).atZone(ZoneId.systemDefault())
            val formattedTime = zdt.format(DateTimeFormatter.ofPattern("h:mm a"))
            val formattedDate = zdt.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
            val statusLine = RecurrenceEngine.formatReminderStatusLine(triggerMs, nowMillis)

            LiquidGlassCard(
              cornerRadius = 20.dp,
              fillColor = Color(0xFF1B1B20),
              elevation = 6.dp,
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = formattedTime,
                  color = PureWhite,
                  fontSize = 24.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = formattedDate,
                  color = CoolSilver,
                  fontSize = 13.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                  text = statusLine,
                  color = SoftWhite,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        // Alarm Tone Row
        LiquidGlassCard(
          cornerRadius = 18.dp,
          fillColor = Color(0xFF1A1A1E),
          elevation = 4.dp,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { showSoundMenu = !showSoundMenu },
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = PureWhite)
                Spacer(Modifier.width(10.dp))
                Column {
                  Text("Alarm Tone", color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                  Text(
                    text = soundLabel,
                    color = CoolSilver,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Text("Change", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            AnimatedVisibility(visible = showSoundMenu) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    soundUri = null
                    soundLabel = "Default (Beep)"
                    showSoundMenu = false
                  },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (soundUri == null) PureWhite else Color(0x22FFFFFF),
                    contentColor = if (soundUri == null) ObsidianBlack else PureWhite,
                  ),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = "Default (Beep)",
                    color = if (soundUri == null) ObsidianBlack else PureWhite,
                    fontSize = 12.sp,
                  )
                }
                Button(
                  onClick = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (soundUri != null) PureWhite else Color(0x22FFFFFF),
                    contentColor = if (soundUri != null) ObsidianBlack else PureWhite,
                  ),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = "Local Sound",
                    color = if (soundUri != null) ObsidianBlack else PureWhite,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        // Snooze Row (OFF by default; turning ON prompts user to set snooze time, Cancel keeps it OFF)
        LiquidGlassCard(
          cornerRadius = 18.dp,
          fillColor = Color(0xFF1A1A1E),
          elevation = 4.dp,
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              showSnoozeDialog = true
            },
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.Snooze, contentDescription = null, tint = PureWhite)
              Spacer(Modifier.width(10.dp))
              Column {
                Text("Snooze", color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                  text = if (snoozeEnabled) "Re-alerts every $snoozeMinutes mins" else "Off",
                  color = CoolSilver,
                  fontSize = 12.sp,
                )
              }
            }
            Switch(
              checked = snoozeEnabled,
              onCheckedChange = { checked ->
                if (checked) {
                  // Only enable snooze once the user confirms a duration in the dialog
                  showSnoozeDialog = true
                } else {
                  snoozeEnabled = false
                }
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = PureWhite,
                uncheckedThumbColor = CoolSilver,
                uncheckedTrackColor = Color(0x28FFFFFF),
              ),
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        // Repeat Section
        LiquidGlassCard(
          cornerRadius = 18.dp,
          fillColor = Color(0xFF1A1A1E),
          elevation = 4.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Repeat, contentDescription = null, tint = PureWhite)
                Spacer(Modifier.width(8.dp))
                Text("Repeat", color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
              }
              TextButton(onClick = { showCustomRepeatDialog = true }) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Custom Repeat", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
              }
            }

            Spacer(Modifier.height(8.dp))

            val daysOrder = listOf(
              DayOfWeek.SUNDAY to "S",
              DayOfWeek.MONDAY to "M",
              DayOfWeek.TUESDAY to "T",
              DayOfWeek.WEDNESDAY to "W",
              DayOfWeek.THURSDAY to "T",
              DayOfWeek.FRIDAY to "F",
              DayOfWeek.SATURDAY to "S",
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              daysOrder.forEach { (day, label) ->
                val selected = repeatMode == RepeatMode.WEEKLY_DAYS &&
                  RecurrenceEngine.isDaySelected(weekDaysMask, day)
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (selected) PureWhite else Color(0x16FFFFFF))
                    .border(
                      1.dp,
                      if (selected) PureWhite else GlassBorderSubtle,
                      CircleShape,
                    )
                    .clickable {
                      val nextMask = if (repeatMode != RepeatMode.WEEKLY_DAYS) {
                        RecurrenceEngine.dayBit(day)
                      } else {
                        RecurrenceEngine.toggleDay(weekDaysMask, day)
                      }
                      weekDaysMask = nextMask
                      repeatMode = if (nextMask == 0) RepeatMode.NONE else RepeatMode.WEEKLY_DAYS
                    },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = label,
                    color = if (selected) ObsidianBlack else SoftWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Spacer(Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = RecurrenceEngine.formatRepeatSummary(
                  repeatMode = repeatMode,
                  weekDaysMask = weekDaysMask,
                  customValue = customValue,
                  customUnit = customUnit,
                ),
                color = CoolSilver,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
              )
              if (repeatMode != RepeatMode.NONE) {
                Text(
                  text = "Clear",
                  color = PureWhite,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier
                    .clickable {
                      repeatMode = RepeatMode.NONE
                      weekDaysMask = 0
                    }
                    .padding(start = 8.dp),
                )
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        // Optional Note Button + Field
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { showNoteField = !showNoteField }
            .padding(vertical = 6.dp, horizontal = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.EditNote, contentDescription = null, tint = CoolSilver)
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (showNoteField) "Hide Note" else "Add Optional Note",
            color = SoftWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
          )
        }

        AnimatedVisibility(visible = showNoteField) {
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            placeholder = { Text("Extra details or checklist...", color = MutedGrey) },
            minLines = 2,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = Color(0xFF1D1D22),
              unfocusedContainerColor = Color(0xFF18181C),
              focusedBorderColor = PureWhite,
              unfocusedBorderColor = GlassBorderSubtle,
              focusedTextColor = PureWhite,
              unfocusedTextColor = PureWhite,
              cursorColor = PureWhite,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp),
          )
        }

        if (validationError != null) {
          Spacer(Modifier.height(8.dp))
          Text(
            text = validationError!!,
            color = Color(0xFFFF8A80),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Spacer(Modifier.height(18.dp))

        // Round-sided Save button with crisp ObsidianBlack text
        Button(
          onClick = {
            val trimmedTitle = title.trim()
            val triggerMs = computedTriggerMillis
            when {
              trimmedTitle.isBlank() -> {
                validationError = "Please enter what you need to do."
              }
              triggerMs == null -> {
                validationError = "Tap the clock icon and confirm Time (including AM/PM) & Date."
                showClockDialog = true
              }
              else -> {
                keyboardController?.hide()
                onSave(
                  ReminderEntity(
                    id = initialDraft.editingId,
                    title = trimmedTitle,
                    note = note.trim(),
                    triggerAtMillis = triggerMs,
                    createdAtMillis = System.currentTimeMillis(),
                    repeatMode = repeatMode,
                    weekDaysMask = weekDaysMask,
                    customIntervalValue = customValue,
                    customIntervalUnit = customUnit,
                    snoozeEnabled = snoozeEnabled,
                    snoozeMinutes = snoozeMinutes,
                    soundUri = soundUri,
                    soundLabel = soundLabel,
                  )
                )
              }
            }
          },
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = PureWhite,
            contentColor = ObsidianBlack,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        ) {
          Text(
            text = "Save Reminder",
            color = ObsidianBlack,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  if (showClockDialog) {
    TimeAndDatePickerDialog(
      initialDate = selectedDate,
      initialHour12 = hour12,
      initialMinute = minute,
      initialIsPm = isPm,
      onDismiss = { showClockDialog = false },
      onConfirm = { date, h12, min, pm ->
        selectedDate = date
        hour12 = h12
        minute = min
        isPm = pm
        timeConfigured = true
        validationError = null
        showClockDialog = false
      },
    )
  }

  if (showCustomRepeatDialog) {
    CustomRepeatDialog(
      initialValue = customValue,
      initialUnit = customUnit,
      onDismiss = { showCustomRepeatDialog = false },
      onConfirm = { value, unit ->
        customValue = value
        customUnit = unit
        repeatMode = RepeatMode.CUSTOM_INTERVAL
        showCustomRepeatDialog = false
      },
    )
  }

  if (showSnoozeDialog) {
    SnoozeDurationDialog(
      title = "Set Snooze Time",
      subtitle = "Choose how often this reminder should re-alert when Snooze is ON.",
      initialMinutes = snoozeMinutes,
      onDismiss = { showSnoozeDialog = false },
      onConfirm = { mins ->
        snoozeMinutes = mins
        snoozeEnabled = true
        showSnoozeDialog = false
      },
    )
  }

  if (showDiscardConfirm) {
    Dialog(onDismissRequest = { showDiscardConfirm = false }) {
      LiquidGlassCard(
        cornerRadius = 24.dp,
        fillColor = Color(0xFF16161A),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "Exit without saving?",
            color = PureWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = "Your changes for this reminder will be discarded.",
            color = CoolSilver,
            fontSize = 13.sp,
          )
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { showDiscardConfirm = false },
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0x22FFFFFF),
                contentColor = PureWhite,
              ),
              modifier = Modifier.weight(1f),
            ) {
              Text("Keep Editing", color = PureWhite, fontSize = 13.sp)
            }
            Button(
              onClick = {
                showDiscardConfirm = false
                keyboardController?.hide()
                onCancel()
              },
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(
                containerColor = PureWhite,
                contentColor = ObsidianBlack,
              ),
              modifier = Modifier.weight(1f),
            ) {
              Text("Exit", color = ObsidianBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RadialFlashClockButton(
  shouldFlash: Boolean,
  onClick: () -> Unit,
) {
  val transition = rememberInfiniteTransition(label = "clock_radial_flash")
  val pulseProgress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1500, easing = LinearEasing),
      repeatMode = AnimRepeatMode.Restart,
    ),
    label = "clock_pulse_progress",
  )

  Box(
    modifier = Modifier.size(116.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (shouldFlash) {
      Canvas(modifier = Modifier.size(116.dp)) {
        val baseRadius = 38.dp.toPx()
        val maxExpand = 18.dp.toPx()
        val currentRadius = baseRadius + maxExpand * pulseProgress
        val alpha = (1f - pulseProgress) * 0.55f
        drawCircle(
          color = PureWhite.copy(alpha = alpha),
          radius = currentRadius,
          style = Stroke(width = 2.dp.toPx()),
        )
      }
    }

    // Transparent interior behind the white clock symbol, crisp circular border only
    Box(
      modifier = Modifier
        .size(76.dp)
        .clip(CircleShape)
        .border(1.5.dp, GlassBorderBright, CircleShape)
        .clickable(onClick = onClick),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.AccessTime,
        contentDescription = "Pick Time and Date",
        tint = PureWhite,
        modifier = Modifier.size(38.dp),
      )
    }
  }
}

private fun resolveAudioDisplayName(context: android.content.Context, uri: Uri): String {
  runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) return cursor.getString(idx)
        }
      }
  }
  return uri.lastPathSegment?.substringAfterLast('/') ?: "Custom Sound"
}
