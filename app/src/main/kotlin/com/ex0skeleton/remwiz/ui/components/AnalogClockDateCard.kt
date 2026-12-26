package com.ex0skeleton.remwiz.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.DisabledGrey
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.GlassBorderSubtle
import com.ex0skeleton.remwiz.ui.theme.MutedGrey
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.SoftWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ClockDialMode { HOUR, MINUTE }

@Composable
fun TimeAndDatePickerDialog(
  initialDate: LocalDate,
  initialHour12: Int,
  initialMinute: Int,
  initialIsPm: Boolean?,
  onDismiss: () -> Unit,
  onConfirm: (date: LocalDate, hour12: Int, minute: Int, isPm: Boolean) -> Unit,
) {
  var selectedDate by remember { mutableStateOf(initialDate) }
  var displayedMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
  var hour12 by remember { mutableIntStateOf(initialHour12.coerceIn(1, 12)) }
  var minute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }
  var isPm by remember { mutableStateOf(initialIsPm) }
  var dialMode by remember { mutableStateOf(ClockDialMode.HOUR) }
  var showAmPmWarning by remember { mutableStateOf(false) }
  var flashAmPmRed by remember { mutableStateOf(false) }

  val amPmShake = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    LiquidGlassCard(
      cornerRadius = 28.dp,
      fillColor = Color(0xFF141417),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 20.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Set Time & Date",
            color = PureWhite,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = CoolSilver)
          }
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TimeSegmentChip(
            text = "%02d".format(hour12),
            selected = dialMode == ClockDialMode.HOUR,
            onClick = { dialMode = ClockDialMode.HOUR },
          )
          Text(
            text = ":",
            color = PureWhite,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp),
          )
          TimeSegmentChip(
            text = "%02d".format(minute),
            selected = dialMode == ClockDialMode.MINUTE,
            onClick = { dialMode = ClockDialMode.MINUTE },
          )

          Spacer(Modifier.width(14.dp))

          Column(
            modifier = Modifier.graphicsLayer { translationX = amPmShake.value },
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AmPmPill(
              label = "AM",
              selected = isPm == false,
              unselectedAtAll = isPm == null,
              flashRed = flashAmPmRed,
              onClick = {
                isPm = false
                showAmPmWarning = false
                flashAmPmRed = false
              },
            )
            AmPmPill(
              label = "PM",
              selected = isPm == true,
              unselectedAtAll = isPm == null,
              flashRed = flashAmPmRed,
              onClick = {
                isPm = true
                showAmPmWarning = false
                flashAmPmRed = false
              },
            )
          }
        }

        if (isPm == null || showAmPmWarning) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = if (showAmPmWarning) "Please choose AM or PM to continue" else "Tap AM or PM (required)",
            color = if (showAmPmWarning) Color(0xFFFF6B6B) else CoolSilver,
            fontSize = 12.sp,
            fontWeight = if (showAmPmWarning) FontWeight.SemiBold else FontWeight.Normal,
          )
        }

        Spacer(Modifier.height(14.dp))

        AnalogClockDial(
          mode = dialMode,
          hour12 = hour12,
          minute = minute,
          onHourSelected = { h, finished ->
            hour12 = h
            if (finished) dialMode = ClockDialMode.MINUTE
          },
          onMinuteSelected = { m -> minute = m },
        )

        Spacer(Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${displayedMonth.month.getDisplayName(JavaTextStyle.FULL, Locale.getDefault())} ${displayedMonth.year}",
            color = PureWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Row {
            IconButton(
              onClick = { displayedMonth = displayedMonth.minusMonths(1) },
              modifier = Modifier.size(34.dp),
            ) {
              Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = CoolSilver)
            }
            IconButton(
              onClick = { displayedMonth = displayedMonth.plusMonths(1) },
              modifier = Modifier.size(34.dp),
            ) {
              Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = CoolSilver)
            }
          }
        }

        Spacer(Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val today = LocalDate.now()
          QuickDateChip(
            label = "Today",
            selected = selectedDate == today,
            onClick = {
              selectedDate = today
              displayedMonth = YearMonth.from(today)
            },
          )
          QuickDateChip(
            label = "Tomorrow",
            selected = selectedDate == today.plusDays(1),
            onClick = {
              selectedDate = today.plusDays(1)
              displayedMonth = YearMonth.from(today.plusDays(1))
            },
          )
        }

        Spacer(Modifier.height(10.dp))

        MonochromeCalendarGrid(
          month = displayedMonth,
          selectedDate = selectedDate,
          onDateSelected = { selectedDate = it },
        )

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = {
            val chosenPm = isPm
            if (chosenPm == null) {
              showAmPmWarning = true
              scope.launch {
                flashAmPmRed = true
                amPmShake.snapTo(0f)
                amPmShake.animateTo(14f, spring(stiffness = Spring.StiffnessHigh))
                amPmShake.animateTo(-14f, spring(stiffness = Spring.StiffnessHigh))
                amPmShake.animateTo(8f, spring(stiffness = Spring.StiffnessHigh))
                amPmShake.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                delay(450L)
                flashAmPmRed = false
              }
            } else {
              onConfirm(selectedDate, hour12, minute, chosenPm)
            }
          },
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isPm != null) PureWhite else Color(0xFF2D2D34),
            contentColor = if (isPm != null) ObsidianBlack else CoolSilver,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Text(
            text = if (isPm != null) "Confirm Time & Date" else "Select AM / PM First",
            color = if (isPm != null) ObsidianBlack else CoolSilver,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun TimeSegmentChip(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(14.dp))
      .background(if (selected) Color(0x2EFFFFFF) else Color(0x12FFFFFF))
      .border(
        width = 1.dp,
        color = if (selected) PureWhite else GlassBorderSubtle,
        shape = RoundedCornerShape(14.dp),
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = PureWhite,
      fontSize = 32.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun AmPmPill(
  label: String,
  selected: Boolean,
  unselectedAtAll: Boolean,
  flashRed: Boolean,
  onClick: () -> Unit,
) {
  val targetBg = when {
    flashRed -> Color(0x70E53935)
    selected -> PureWhite
    unselectedAtAll -> Color(0xFF202026)
    else -> Color(0x14FFFFFF)
  }
  val targetBorder = when {
    flashRed -> Color(0xFFFF5252)
    selected -> PureWhite
    else -> GlassBorderSubtle
  }
  val bg by animateColorAsState(targetValue = targetBg, animationSpec = tween(160), label = "ampm_bg")
  val border by animateColorAsState(targetValue = targetBorder, animationSpec = tween(160), label = "ampm_border")

  val textColor = when {
    flashRed -> PureWhite
    selected -> ObsidianBlack
    unselectedAtAll -> MutedGrey
    else -> CoolSilver
  }

  Box(
    modifier = Modifier
      .width(60.dp)
      .clip(RoundedCornerShape(50))
      .background(bg)
      .border(1.dp, border, RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .padding(vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = textColor,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun AnalogClockDial(
  mode: ClockDialMode,
  hour12: Int,
  minute: Int,
  onHourSelected: (Int, Boolean) -> Unit,
  onMinuteSelected: (Int) -> Unit,
) {
  val textMeasurer: TextMeasurer = rememberTextMeasurer()
  val targetAngleDeg = when (mode) {
    ClockDialMode.HOUR -> (hour12 % 12) * 30f
    ClockDialMode.MINUTE -> minute * 6f
  }
  val animatedAngle by animateFloatAsState(
    targetValue = targetAngleDeg,
    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
    label = "clock_hand_angle",
  )

  fun angleToValue(offset: Offset, center: Offset, isFinished: Boolean) {
    val dx = offset.x - center.x
    val dy = offset.y - center.y
    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
    if (deg < 0f) deg += 360f
    if (mode == ClockDialMode.HOUR) {
      val h = ((deg / 30f).roundToInt() % 12).let { if (it == 0) 12 else it }
      onHourSelected(h, isFinished)
    } else {
      val m = (deg / 6f).roundToInt() % 60
      onMinuteSelected(m)
    }
  }

  Box(
    modifier = Modifier
      .size(236.dp)
      .clip(CircleShape)
      .background(Color(0x16FFFFFF))
      .border(1.dp, GlassBorderBright, CircleShape)
      .pointerInput(mode) {
        detectTapGestures { pos ->
          val c = Offset(size.width / 2f, size.height / 2f)
          angleToValue(pos, c, isFinished = true)
        }
      }
      .pointerInput(mode) {
        detectDragGestures(
          onDragEnd = {
            if (mode == ClockDialMode.HOUR) {
              onHourSelected(hour12, true)
            }
          },
        ) { change, _ ->
          change.consume()
          val c = Offset(size.width / 2f, size.height / 2f)
          angleToValue(change.position, c, isFinished = false)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(236.dp)) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val outerRadius = size.minDimension / 2f
      val labelRadius = outerRadius - 28.dp.toPx()

      drawCircle(
        color = Color(0x1CFFFFFF),
        radius = outerRadius - 8.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx()),
      )

      val rad = (animatedAngle - 90f) * (PI / 180.0)
      val tip = Offset(
        x = center.x + (labelRadius * cos(rad)).toFloat(),
        y = center.y + (labelRadius * sin(rad)).toFloat(),
      )

      drawLine(
        color = PureWhite,
        start = center,
        end = tip,
        strokeWidth = 2.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawCircle(
        color = PureWhite,
        radius = 18.dp.toPx(),
        center = tip,
      )
      drawCircle(
        color = PureWhite,
        radius = 5.dp.toPx(),
        center = center,
      )

      val count = 12
      for (i in 0 until count) {
        val number = if (mode == ClockDialMode.HOUR) {
          if (i == 0) 12 else i
        } else {
          i * 5
        }
        val labelText = if (mode == ClockDialMode.HOUR) number.toString() else "%02d".format(number)
        val itemRad = (i * 30f - 90f) * (PI / 180.0)
        val pos = Offset(
          x = center.x + (labelRadius * cos(itemRad)).toFloat(),
          y = center.y + (labelRadius * sin(itemRad)).toFloat(),
        )
        val isSelected = if (mode == ClockDialMode.HOUR) {
          number == hour12
        } else {
          number == minute
        }
        val measured = textMeasurer.measure(
          text = labelText,
          style = TextStyle(
            color = if (isSelected) ObsidianBlack else SoftWhite,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
          ),
        )
        drawText(
          textLayoutResult = measured,
          topLeft = Offset(
            pos.x - measured.size.width / 2f,
            pos.y - measured.size.height / 2f,
          ),
        )
      }
    }
  }
}

@Composable
private fun QuickDateChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .background(if (selected) PureWhite else Color(0x16FFFFFF))
      .border(1.dp, if (selected) PureWhite else GlassBorderSubtle, RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 7.dp),
  ) {
    Text(
      text = label,
      color = if (selected) ObsidianBlack else SoftWhite,
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun MonochromeCalendarGrid(
  month: YearMonth,
  selectedDate: LocalDate,
  onDateSelected: (LocalDate) -> Unit,
) {
  val today = LocalDate.now()
  val firstDay = month.atDay(1)
  val leadingBlanks = (firstDay.dayOfWeek.value % 7)
  val daysInMonth = month.lengthOfMonth()
  val totalCells = leadingBlanks + daysInMonth
  val rows = (totalCells + 6) / 7

  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(modifier = Modifier.fillMaxWidth()) {
      listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
        Text(
          text = d,
          color = MutedGrey,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
      }
    }

    for (row in 0 until rows) {
      Row(modifier = Modifier.fillMaxWidth()) {
        for (col in 0..6) {
          val index = row * 7 + col
          val dayNum = index - leadingBlanks + 1
          if (dayNum in 1..daysInMonth) {
            val date = month.atDay(dayNum)
            val isSelected = date == selectedDate
            val isPast = date.isBefore(today)
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(1.15f)
                .padding(2.dp)
                .clip(CircleShape)
                .background(if (isSelected) PureWhite else Color.Transparent)
                .border(
                  width = if (date == today && !isSelected) 1.dp else 0.dp,
                  color = if (date == today && !isSelected) GlassBorderBright else Color.Transparent,
                  shape = CircleShape,
                )
                .clickable(enabled = !isPast) { onDateSelected(date) },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = dayNum.toString(),
                color = when {
                  isSelected -> ObsidianBlack
                  isPast -> DisabledGrey
                  else -> PureWhite
                },
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
              )
            }
          } else {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}
