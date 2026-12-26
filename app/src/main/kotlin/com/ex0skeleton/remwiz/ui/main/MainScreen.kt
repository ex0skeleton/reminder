package com.ex0skeleton.remwiz.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ex0skeleton.remwiz.R
import com.ex0skeleton.remwiz.data.model.ReminderEntity
import com.ex0skeleton.remwiz.domain.RecurrenceEngine
import com.ex0skeleton.remwiz.ui.components.AdBannerSlot
import com.ex0skeleton.remwiz.ui.components.AddReminderCardOverlay
import com.ex0skeleton.remwiz.ui.components.LiquidGlassCard
import com.ex0skeleton.remwiz.ui.components.MonochromeLiquidBackdrop
import com.ex0skeleton.remwiz.ui.components.ReminderDraft
import com.ex0skeleton.remwiz.ui.components.VoiceQuickTaskDock
import com.ex0skeleton.remwiz.ui.screens.SettingsScreen
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.GlassBorderSubtle
import com.ex0skeleton.remwiz.ui.theme.MutedGrey
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.SoftWhite
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class RemWizTab { ACTIVE, FINISHED }

@Composable
fun RemWizRootScreen(viewModel: MainScreenViewModel) {
  val activeReminders by viewModel.activeReminders.collectAsStateWithLifecycle()
  val finishedReminders by viewModel.finishedReminders.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(RemWizTab.ACTIVE) }
  var showSettings by remember { mutableStateOf(false) }
  var activeDraft by remember { mutableStateOf<ReminderDraft?>(null) }

  val hazeState = remember { HazeState() }

  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(20_000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // Background source for Haze backdrop blur
    Box(
      modifier = Modifier
        .fillMaxSize()
        .hazeSource(hazeState),
    ) {
      MonochromeLiquidBackdrop()
    }

    AnimatedContent(
      targetState = showSettings,
      transitionSpec = {
        (fadeIn() + slideInVertically(spring(dampingRatio = 0.85f)) { it / 12 }) togetherWith
          (fadeOut() + slideOutVertically { it / 12 })
      },
      label = "settings_nav",
    ) { isSettings ->
      if (isSettings) {
        SettingsScreen(
          settings = settings,
          hazeState = hazeState,
          onBack = { showSettings = false },
          onDefaultNagChange = viewModel::updateDefaultNagMinutes,
          onDefaultSoundChange = viewModel::updateDefaultSound,
          onVibrateChange = viewModel::updateVibrateOnAlarm,
          onFloatingOverlayChange = viewModel::updateUseFloatingOverlay,
        )
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        ) {
          // Top Header
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Image(
                painter = painterResource(id = R.drawable.remwiz_logo),
                contentDescription = "RemWiz Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .border(1.dp, GlassBorderBright, RoundedCornerShape(12.dp)),
              )
              Spacer(Modifier.width(12.dp))
              Column {
                Text(
                  text = "RemWiz",
                  color = PureWhite,
                  fontSize = 22.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${activeReminders.size} active",
                  color = CoolSilver,
                  fontSize = 12.sp,
                )
              }
            }

            LiquidGlassCard(
              hazeState = hazeState,
              cornerRadius = 14.dp,
              elevation = 8.dp,
            ) {
              IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = PureWhite)
              }
            }
          }

          // Active / Finished Tabs
          LiquidGlassCard(
            hazeState = hazeState,
            cornerRadius = 18.dp,
            elevation = 6.dp,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              TabPill(
                label = "Active (${activeReminders.size})",
                selected = currentTab == RemWizTab.ACTIVE,
                onClick = { currentTab = RemWizTab.ACTIVE },
                modifier = Modifier.weight(1f),
              )
              TabPill(
                label = "Finished (${finishedReminders.size})",
                selected = currentTab == RemWizTab.FINISHED,
                onClick = { currentTab = RemWizTab.FINISHED },
                modifier = Modifier.weight(1f),
              )
            }
          }

          Spacer(Modifier.height(10.dp))

          // Reminders List (takes remaining space above Voice Dock & Ad Banner)
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) {
            val listToShow = if (currentTab == RemWizTab.ACTIVE) activeReminders else finishedReminders

            if (listToShow.isEmpty()) {
              EmptyStateGlassCard(
                isFinishedTab = currentTab == RemWizTab.FINISHED,
                hazeState = hazeState,
                modifier = Modifier
                  .align(Alignment.Center)
                  .padding(horizontal = 24.dp),
              )
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (currentTab == RemWizTab.FINISHED && finishedReminders.isNotEmpty()) {
                  item(key = "clear_finished_header") {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.End,
                    ) {
                      TextButton(onClick = viewModel::clearFinished) {
                        Text("Clear History", color = CoolSilver, fontSize = 12.sp)
                      }
                    }
                  }
                }

                items(items = listToShow, key = { it.id }) { reminder ->
                  ReminderGlassItemCard(
                    reminder = reminder,
                    nowMillis = nowMillis,
                    hazeState = hazeState,
                    isFinished = currentTab == RemWizTab.FINISHED,
                    onClickEdit = {
                      val zdt = Instant.ofEpochMilli(reminder.triggerAtMillis).atZone(ZoneId.systemDefault())
                      val h24 = zdt.hour
                      val isPm = h24 >= 12
                      val h12 = when {
                        h24 == 0 -> 12
                        h24 > 12 -> h24 - 12
                        else -> h24
                      }
                      activeDraft = ReminderDraft(
                        editingId = reminder.id,
                        title = reminder.title,
                        note = reminder.note,
                        date = zdt.toLocalDate(),
                        hour12 = h12,
                        minute = zdt.minute,
                        isPm = isPm,
                        timeConfigured = true,
                        repeatMode = reminder.repeatMode,
                        weekDaysMask = reminder.weekDaysMask,
                        customIntervalValue = reminder.customIntervalValue,
                        customIntervalUnit = reminder.customIntervalUnit,
                        snoozeEnabled = reminder.snoozeEnabled,
                        snoozeMinutes = reminder.snoozeMinutes,
                        soundUri = reminder.soundUri,
                        soundLabel = reminder.soundLabel,
                      )
                    },
                    onDone = { viewModel.markDone(reminder.id) },
                    onRepeatNext = { viewModel.markRepeatNext(reminder.id) },
                    onDelete = { viewModel.deleteReminder(reminder.id) },
                    modifier = Modifier.animateItem(
                      fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                      fadeOutSpec = spring(stiffness = Spring.StiffnessMedium),
                      placementSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                      ),
                    ),
                  )
                }
              }
            }

            // Plus (+) FAB anchored cleanly above the Voice Dock
            Box(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 14.dp)
                .size(60.dp)
                .shadow(18.dp, CircleShape)
                .clip(CircleShape)
                .background(PureWhite)
                .clickable {
                  activeDraft = ReminderDraft(
                    soundUri = settings.defaultSoundUri,
                    soundLabel = settings.defaultSoundLabel,
                    snoozeMinutes = settings.defaultSnoozeMinutes,
                  )
                },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add Reminder",
                tint = ObsidianBlack,
                modifier = Modifier.size(30.dp),
              )
            }
          }

          // Separate Voice Quick Task Dock on Main Page
          VoiceQuickTaskDock(
            hazeState = hazeState,
            onParsedCommand = viewModel::parseVoiceCommand,
            onSaveParsed = viewModel::saveParsedVoiceReminder,
            onOpenInFullEditor = { parsed ->
              activeDraft = ReminderDraft(
                title = parsed.title,
                date = parsed.date,
                hour12 = parsed.hour12 ?: 9,
                minute = parsed.minute ?: 0,
                isPm = parsed.isPm,
                timeConfigured = parsed.hour12 != null,
                repeatMode = parsed.repeatMode,
                weekDaysMask = parsed.weekDaysMask,
                customIntervalValue = parsed.customValue,
                customIntervalUnit = parsed.customUnit,
                soundUri = settings.defaultSoundUri,
                soundLabel = settings.defaultSoundLabel,
                snoozeMinutes = settings.defaultSnoozeMinutes,
              )
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )

          // Policy-compliant AdMob Adaptive Banner Footer
          AdBannerSlot(enabled = settings.showBottomAdBanner)
        }
      }
    }

    // Spring-zoom upward animation from (+) button into the Add/Edit Reminder Card
    AnimatedVisibility(
      visible = activeDraft != null,
      enter = scaleIn(
        initialScale = 0.16f,
        transformOrigin = TransformOrigin(0.90f, 0.80f),
        animationSpec = spring(
          dampingRatio = 0.72f,
          stiffness = Spring.StiffnessMediumLow,
        ),
      ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
      exit = scaleOut(
        targetScale = 0.16f,
        transformOrigin = TransformOrigin(0.90f, 0.80f),
        animationSpec = spring(
          dampingRatio = 0.85f,
          stiffness = Spring.StiffnessMedium,
        ),
      ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
    ) {
      activeDraft?.let { draft ->
        AddReminderCardOverlay(
          initialDraft = draft,
          hazeState = hazeState,
          onCancel = { activeDraft = null },
          onSave = { entity ->
            viewModel.saveReminder(entity)
            activeDraft = null
          },
        )
      }
    }
  }
}

@Composable
private fun TabPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(if (selected) PureWhite else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = if (selected) ObsidianBlack else CoolSilver,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun EmptyStateGlassCard(
  isFinishedTab: Boolean,
  hazeState: HazeState?,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    hazeState = hazeState,
    cornerRadius = 24.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(26.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.NotificationsNone,
        contentDescription = null,
        tint = CoolSilver,
        modifier = Modifier.size(38.dp),
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text = if (isFinishedTab) "No Finished Reminders" else "No Active Reminders",
        color = PureWhite,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = if (isFinishedTab) {
          "Completed reminders will appear here."
        } else {
          "Tap + to add a reminder or use Quick Voice Task below."
        },
        color = CoolSilver,
        fontSize = 13.sp,
      )
    }
  }
}

@Composable
private fun ReminderGlassItemCard(
  reminder: ReminderEntity,
  nowMillis: Long,
  hazeState: HazeState?,
  isFinished: Boolean,
  onClickEdit: () -> Unit,
  onDone: () -> Unit,
  onRepeatNext: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val zdt = Instant.ofEpochMilli(reminder.triggerAtMillis).atZone(ZoneId.systemDefault())
  val timeFormatted = zdt.format(DateTimeFormatter.ofPattern("h:mm a • EEE, MMM d"))
  val countdown = RecurrenceEngine.formatTimeRemaining(reminder.triggerAtMillis, nowMillis)

  LiquidGlassCard(
    hazeState = hazeState,
    cornerRadius = 22.dp,
    elevation = 12.dp,
    modifier = modifier
      .fillMaxWidth()
      .clickable(enabled = !isFinished, onClick = onClickEdit),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = reminder.title,
            color = PureWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(3.dp))
          Text(
            text = timeFormatted,
            color = SoftWhite,
            fontSize = 13.sp,
          )
        }

        if (!isFinished) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0x26FFFFFF))
              .border(1.dp, GlassBorderSubtle, RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 5.dp),
          ) {
            Text(
              text = countdown,
              color = PureWhite,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (reminder.isRepeating) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = RecurrenceEngine.formatRepeatSummary(
            reminder.repeatMode,
            reminder.weekDaysMask,
            reminder.customIntervalValue,
            reminder.customIntervalUnit,
          ),
          color = CoolSilver,
          fontSize = 12.sp,
        )
      }

      if (reminder.note.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = reminder.note,
          color = MutedGrey,
          fontSize = 12.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = buildString {
            append(reminder.soundLabel)
            if (reminder.snoozeEnabled) append(" • Snooze ${reminder.snoozeMinutes}m")
          },
          color = MutedGrey,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          if (!isFinished) {
            if (reminder.isRepeating) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0x22FFFFFF))
                  .border(1.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                  .clickable(onClick = onRepeatNext)
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.Repeat, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Next", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(PureWhite)
                .clickable(onClick = onDone)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Done", color = ObsidianBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          } else {
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CoolSilver)
            }
          }
        }
      }
    }
  }
}
