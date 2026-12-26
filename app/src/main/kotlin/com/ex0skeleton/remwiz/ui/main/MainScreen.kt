package com.ex0skeleton.remwiz.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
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

  // On Finished tab, Back returns logically to Active tab; on Active tab, system Back exits normally
  BackHandler(enabled = !showSettings && activeDraft == null && currentTab == RemWizTab.FINISHED) {
    currentTab = RemWizTab.ACTIVE
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        nowMillis = System.currentTimeMillis()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }
  LaunchedEffect(Unit) {
    while (true) {
      delay(5_000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    MonochromeLiquidBackdrop()

    AnimatedContent(
      targetState = showSettings,
      transitionSpec = {
        if (targetState) {
          (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)) { it / 4 } +
            fadeIn(tween(180))) togetherWith
            (slideOutHorizontally { -it / 6 } + fadeOut(tween(140)))
        } else {
          (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)) { -it / 4 } +
            fadeIn(tween(180))) togetherWith
            (slideOutHorizontally { it / 4 } + fadeOut(tween(140)))
        }
      },
      label = "settings_nav",
    ) { isSettings ->
      if (isSettings) {
        SettingsScreen(
          settings = settings,
          onBack = { showSettings = false },
          onDefaultNagEnabledChange = viewModel::updateDefaultNagEnabled,
          onDefaultNagChange = viewModel::updateDefaultNagMinutes,
          onDefaultSoundChange = viewModel::updateDefaultSound,
          onVibrateChange = viewModel::updateVibrateOnAlarm,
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
              cornerRadius = 16.dp,
              elevation = 6.dp,
            ) {
              IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = PureWhite)
              }
            }
          }

          // Round-sided Sliding Glide Pill Tab Bar (Active <-> Finished)
          SlidingTabBar(
            currentTab = currentTab,
            activeCount = activeReminders.size,
            finishedCount = finishedReminders.size,
            onSelectTab = { currentTab = it },
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          )

          Spacer(Modifier.height(10.dp))

          // Reminders List with Smooth Horizontal Swap Transition
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) {
            AnimatedContent(
              targetState = currentTab,
              transitionSpec = {
                val toFinished = targetState == RemWizTab.FINISHED
                val enter = slideInHorizontally(
                  animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                  initialOffsetX = { if (toFinished) it / 3 else -it / 3 },
                ) + fadeIn(tween(180))
                val exit = slideOutHorizontally(
                  animationSpec = tween(160),
                  targetOffsetX = { if (toFinished) -it / 3 else it / 3 },
                ) + fadeOut(tween(140))
                enter togetherWith exit
              },
              label = "tab_swap_transition",
            ) { tab ->
              val listToShow = if (tab == RemWizTab.ACTIVE) activeReminders else finishedReminders

              if (listToShow.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  EmptyStateGlassCard(
                    isFinishedTab = tab == RemWizTab.FINISHED,
                    modifier = Modifier.padding(horizontal = 24.dp),
                  )
                }
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  if (tab == RemWizTab.FINISHED && finishedReminders.isNotEmpty()) {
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
                      isFinished = tab == RemWizTab.FINISHED,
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
                        fadeInSpec = spring(stiffness = Spring.StiffnessMedium),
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
            }

            // Plus (+) FAB: default time = current time + 15 minutes
            Box(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 14.dp)
                .size(60.dp)
                .shadow(16.dp, CircleShape)
                .clip(CircleShape)
                .background(PureWhite)
                .clickable {
                  val defaultTime = ZonedDateTime.now().plusMinutes(15)
                  val h24 = defaultTime.hour
                  val defaultHour12 = when {
                    h24 == 0 -> 12
                    h24 > 12 -> h24 - 12
                    else -> h24
                  }
                  activeDraft = ReminderDraft(
                    date = defaultTime.toLocalDate(),
                    hour12 = defaultHour12,
                    minute = defaultTime.minute,
                    isPm = null,
                    timeConfigured = false,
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

          // Separate Voice Quick Task Dock
          VoiceQuickTaskDock(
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

    // Smooth hardware-accelerated spring-zoom into Add/Edit Reminder Card (zero Haze lag)
    AnimatedVisibility(
      visible = activeDraft != null,
      enter = scaleIn(
        initialScale = 0.85f,
        transformOrigin = TransformOrigin(0.88f, 0.82f),
        animationSpec = spring(
          dampingRatio = 0.82f,
          stiffness = Spring.StiffnessMedium,
        ),
      ) + fadeIn(animationSpec = tween(150)),
      exit = scaleOut(
        targetScale = 0.88f,
        transformOrigin = TransformOrigin(0.88f, 0.82f),
        animationSpec = tween(140),
      ) + fadeOut(animationSpec = tween(130)),
    ) {
      activeDraft?.let { draft ->
        AddReminderCardOverlay(
          initialDraft = draft,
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
private fun SlidingTabBar(
  currentTab: RemWizTab,
  activeCount: Int,
  finishedCount: Int,
  onSelectTab: (RemWizTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    shape = RoundedCornerShape(50),
    elevation = 6.dp,
    modifier = modifier.height(48.dp),
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(4.dp),
    ) {
      val pillWidth = maxWidth / 2
      val pillOffset by animateDpAsState(
        targetValue = if (currentTab == RemWizTab.ACTIVE) 0.dp else pillWidth,
        animationSpec = spring(
          dampingRatio = 0.78f,
          stiffness = Spring.StiffnessMedium,
        ),
        label = "tab_pill_glide",
      )

      // Gliding white pill indicator
      Box(
        modifier = Modifier
          .offset(x = pillOffset)
          .width(pillWidth)
          .fillMaxHeight()
          .clip(RoundedCornerShape(50))
          .background(PureWhite),
      )

      Row(modifier = Modifier.fillMaxSize()) {
        val activeSelected = currentTab == RemWizTab.ACTIVE
        val activeTextColor by animateColorAsState(
          targetValue = if (activeSelected) ObsidianBlack else CoolSilver,
          animationSpec = tween(160),
          label = "active_tab_text",
        )
        val finishedTextColor by animateColorAsState(
          targetValue = if (!activeSelected) ObsidianBlack else CoolSilver,
          animationSpec = tween(160),
          label = "finished_tab_text",
        )

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(50))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelectTab(RemWizTab.ACTIVE) },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Active ($activeCount)",
            color = activeTextColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          )
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(50))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelectTab(RemWizTab.FINISHED) },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Finished ($finishedCount)",
            color = finishedTextColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyStateGlassCard(
  isFinishedTab: Boolean,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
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
  isFinished: Boolean,
  onClickEdit: () -> Unit,
  onDone: () -> Unit,
  onRepeatNext: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val zdt = Instant.ofEpochMilli(reminder.triggerAtMillis).atZone(ZoneId.systemDefault())
  val timeFormatted = zdt.format(DateTimeFormatter.ofPattern("h:mm a • EEE, MMM d"))
  val isMissed = !isFinished && nowMillis > reminder.triggerAtMillis
  val statusMessage = RecurrenceEngine.formatReminderStatusLine(reminder.triggerAtMillis, nowMillis)

  LiquidGlassCard(
    cornerRadius = 22.dp,
    elevation = 10.dp,
    isMissedAlert = isMissed,
    modifier = modifier
      .fillMaxWidth()
      .clickable(enabled = !isFinished, onClick = onClickEdit),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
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
          maxLines = 1,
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
          text = if (isFinished) "Completed" else statusMessage,
          color = if (isMissed) Color(0xFFFF8A80) else CoolSilver,
          fontSize = 11.5.sp,
          fontWeight = if (isMissed) FontWeight.SemiBold else FontWeight.Normal,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .weight(1f)
            .padding(end = 8.dp),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          if (!isFinished) {
            if (reminder.isRepeating) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(Color(0x22FFFFFF))
                  .border(1.dp, GlassBorderSubtle, RoundedCornerShape(50))
                  .clickable(onClick = onRepeatNext)
                  .padding(horizontal = 12.dp, vertical = 7.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.Repeat, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Repeat", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(PureWhite)
                .clickable(onClick = onDone)
                .padding(horizontal = 14.dp, vertical = 7.dp),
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
