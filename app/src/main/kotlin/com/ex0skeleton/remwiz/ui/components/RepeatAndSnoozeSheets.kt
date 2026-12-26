package com.ex0skeleton.remwiz.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ex0skeleton.remwiz.data.model.RepeatUnit
import com.ex0skeleton.remwiz.ui.theme.CoolSilver
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.GlassBorderSubtle
import com.ex0skeleton.remwiz.ui.theme.MutedGrey
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.PureWhite
import com.ex0skeleton.remwiz.ui.theme.SoftWhite
import kotlinx.coroutines.launch

@Composable
fun CustomRepeatDialog(
  initialValue: Int,
  initialUnit: RepeatUnit,
  onDismiss: () -> Unit,
  onConfirm: (value: Int, unit: RepeatUnit) -> Unit,
) {
  var selectedValue by remember { mutableIntStateOf(initialValue.coerceIn(1, 999)) }
  var typedValue by remember { mutableStateOf(selectedValue.toString()) }
  var selectedUnit by remember { mutableStateOf(initialUnit) }
  var manualTypingMode by remember { mutableStateOf(false) }

  val numbers = remember { (1..120).toList() }
  val listState = rememberLazyListState(
    initialFirstVisibleItemIndex = (selectedValue - 1).coerceIn(0, numbers.lastIndex)
  )
  val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)
  val scope = rememberCoroutineScope()

  // Update selectedValue smoothly as the wheel scrolls
  val centerItemIndex by remember {
    derivedStateOf {
      val layoutInfo = listState.layoutInfo
      val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
      layoutInfo.visibleItemsInfo.minByOrNull { item ->
        kotlin.math.abs((item.offset + item.size / 2) - viewportCenter)
      }?.index ?: listState.firstVisibleItemIndex
    }
  }

  LaunchedEffect(centerItemIndex, manualTypingMode) {
    if (!manualTypingMode && centerItemIndex in numbers.indices) {
      val scrolledNum = numbers[centerItemIndex]
      if (scrolledNum != selectedValue) {
        selectedValue = scrolledNum
        typedValue = scrolledNum.toString()
      }
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    LiquidGlassCard(
      cornerRadius = 26.dp,
      fillColor = Color(0xFF141417),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "Custom Repeat",
          color = PureWhite,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))

        // Animated bigger white number readout
        val previewUnit = if (selectedValue == 1) selectedUnit.singular else selectedUnit.plural
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text("The alarm will repeat every ", color = CoolSilver, fontSize = 13.sp)
          AnimatedContent(
            targetState = selectedValue,
            transitionSpec = {
              (slideInVertically(spring(dampingRatio = 0.8f)) { -it / 2 } + fadeIn()) togetherWith
                (slideOutVertically { it / 2 } + fadeOut())
            },
            label = "repeat_number_anim",
          ) { value ->
            Text(
              text = value.toString(),
              color = PureWhite,
              fontSize = 20.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          }
          Text(" $previewUnit", color = CoolSilver, fontSize = 13.sp)
        }

        Spacer(Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Interval Number", color = SoftWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
          OutlinedButton(
            onClick = {
              manualTypingMode = !manualTypingMode
              typedValue = selectedValue.toString()
            },
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
          ) {
            Text(
              text = if (manualTypingMode) "Use Scroll Picker" else "Type Manually",
              color = PureWhite,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        if (manualTypingMode) {
          OutlinedTextField(
            value = typedValue,
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }.take(4)
              typedValue = digits
              val parsed = digits.toIntOrNull()
              if (parsed != null && parsed > 0) {
                selectedValue = parsed
              }
            },
            label = { Text("Enter number", color = CoolSilver) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = PureWhite,
              unfocusedBorderColor = GlassBorderBright,
              focusedTextColor = PureWhite,
              unfocusedTextColor = PureWhite,
              cursorColor = PureWhite,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(150.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Color(0x14FFFFFF))
              .border(1.dp, GlassBorderSubtle, RoundedCornerShape(18.dp)),
          ) {
            // Subtle center highlight band
            Box(
              modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(48.dp)
                .background(Color(0x22FFFFFF)),
            )

            LazyColumn(
              state = listState,
              flingBehavior = snapBehavior,
              contentPadding = PaddingValues(vertical = 51.dp),
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              items(numbers) { num ->
                val isSelected = num == selectedValue
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable {
                      selectedValue = num
                      typedValue = num.toString()
                      scope.launch { listState.animateScrollToItem(num - 1) }
                    },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = num.toString(),
                    color = if (isSelected) PureWhite else MutedGrey,
                    fontSize = if (isSelected) 28.sp else 16.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        Text(
          text = "Repeat Unit",
          color = SoftWhite,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        // Uniform 3x2 grid: 3 buttons on top row, 3 buttons on bottom row, all equal width
        val topRowUnits = listOf(RepeatUnit.MINUTE, RepeatUnit.HOUR, RepeatUnit.DAY)
        val bottomRowUnits = listOf(RepeatUnit.WEEK, RepeatUnit.MONTH, RepeatUnit.YEAR)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(topRowUnits, bottomRowUnits).forEach { rowUnits ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowUnits.forEach { unit ->
                val selected = unit == selectedUnit
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) PureWhite else Color(0x16FFFFFF))
                    .border(
                      1.dp,
                      if (selected) PureWhite else GlassBorderSubtle,
                      RoundedCornerShape(50),
                    )
                    .clickable { selectedUnit = unit }
                    .padding(vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = unit.singular.replaceFirstChar { it.titlecase() },
                    color = if (selected) ObsidianBlack else SoftWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0x1CFFFFFF),
              contentColor = PureWhite,
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .height(46.dp),
          ) {
            Text("Cancel", color = PureWhite)
          }
          Button(
            onClick = { onConfirm(selectedValue.coerceAtLeast(1), selectedUnit) },
            colors = ButtonDefaults.buttonColors(
              containerColor = PureWhite,
              contentColor = ObsidianBlack,
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .height(46.dp),
          ) {
            Text("Apply", color = ObsidianBlack, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun SnoozeDurationDialog(
  title: String = "Set Default Snooze Time",
  subtitle: String = "Choose how long before RemWiz re-alerts after the initial notification.",
  initialMinutes: Int,
  onDismiss: () -> Unit,
  onConfirm: (Int) -> Unit,
) {
  var minutesText by remember { mutableStateOf(initialMinutes.coerceIn(1, 180).toString()) }
  val presets = listOf(5, 10, 15, 20, 30)

  Dialog(onDismissRequest = onDismiss) {
    LiquidGlassCard(
      cornerRadius = 26.dp,
      fillColor = Color(0xFF141417),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = title,
          color = PureWhite,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = subtitle,
          color = CoolSilver,
          fontSize = 12.sp,
        )
        Spacer(Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          presets.forEach { preset ->
            val active = minutesText.toIntOrNull() == preset
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(if (active) PureWhite else Color(0x16FFFFFF))
                .border(1.dp, if (active) PureWhite else GlassBorderSubtle, RoundedCornerShape(50))
                .clickable { minutesText = preset.toString() }
                .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${preset}m",
                color = if (active) ObsidianBlack else SoftWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
          value = minutesText,
          onValueChange = { raw -> minutesText = raw.filter { it.isDigit() }.take(3) },
          label = { Text("Custom minutes (1-180)", color = CoolSilver) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PureWhite,
            unfocusedBorderColor = GlassBorderBright,
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            cursorColor = PureWhite,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x1CFFFFFF), contentColor = PureWhite),
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .height(46.dp),
          ) {
            Text("Cancel", color = PureWhite)
          }
          Button(
            onClick = {
              val value = (minutesText.toIntOrNull() ?: initialMinutes).coerceIn(1, 180)
              onConfirm(value)
            },
            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .height(46.dp),
          ) {
            Text("Set Snooze", color = ObsidianBlack, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
