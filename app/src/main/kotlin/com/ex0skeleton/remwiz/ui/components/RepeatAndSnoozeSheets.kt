package com.ex0skeleton.remwiz.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import dev.chrisbanes.haze.HazeState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomRepeatDialog(
  initialValue: Int,
  initialUnit: RepeatUnit,
  hazeState: HazeState?,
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

  LaunchedEffect(selectedValue) {
    if (!manualTypingMode && selectedValue in 1..120) {
      listState.animateScrollToItem((selectedValue - 1).coerceIn(0, numbers.lastIndex))
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    LiquidGlassCard(
      hazeState = hazeState,
      cornerRadius = 26.dp,
      surfaceAlpha = 0.90f,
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
        Spacer(Modifier.height(4.dp))
        val previewUnit = if (selectedValue == 1) selectedUnit.singular else selectedUnit.plural
        Text(
          text = "The alarm will repeat every $selectedValue $previewUnit",
          color = CoolSilver,
          fontSize = 13.sp,
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(14.dp))

        // Toggle between scrolling wheel and manual numeric typing
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Interval Number", color = SoftWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
          TextButton(onClick = {
            manualTypingMode = !manualTypingMode
            typedValue = selectedValue.toString()
          }) {
            Text(
              text = if (manualTypingMode) "Use Scroll Picker" else "Type Manually",
              color = PureWhite,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        if (manualTypingMode) {
          OutlinedTextField(
            value = typedValue,
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }.take(3)
              typedValue = digits
              val parsed = digits.toIntOrNull()
              if (parsed != null && parsed > 0) {
                selectedValue = parsed
              }
            },
            label = { Text("Enter number (1–999)", color = CoolSilver) },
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
          // Scrollable number picker wheel
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(132.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Color(0x14FFFFFF))
              .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp)),
          ) {
            LazyColumn(
              state = listState,
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              items(numbers) { num ->
                val isSelected = num == selectedValue
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      selectedValue = num
                      typedValue = num.toString()
                    }
                    .background(if (isSelected) Color(0x28FFFFFF) else Color.Transparent)
                    .padding(vertical = 8.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = num.toString(),
                    color = if (isSelected) PureWhite else MutedGrey,
                    fontSize = if (isSelected) 20.sp else 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(14.dp))

        Text(
          text = "Repeat Unit",
          color = SoftWhite,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RepeatUnit.entries.forEach { unit ->
            val selected = unit == selectedUnit
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) PureWhite else Color(0x16FFFFFF))
                .border(
                  1.dp,
                  if (selected) PureWhite else GlassBorderSubtle,
                  RoundedCornerShape(12.dp),
                )
                .clickable { selectedUnit = unit }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text(
                text = unit.singular.replaceFirstChar { it.titlecase() },
                color = if (selected) ObsidianBlack else SoftWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
              )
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
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Cancel")
          }
          Button(
            onClick = { onConfirm(selectedValue.coerceAtLeast(1), selectedUnit) },
            colors = ButtonDefaults.buttonColors(
              containerColor = PureWhite,
              contentColor = ObsidianBlack,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Apply", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SnoozeDurationDialog(
  initialMinutes: Int,
  hazeState: HazeState?,
  onDismiss: () -> Unit,
  onConfirm: (Int) -> Unit,
) {
  var minutesText by remember { mutableStateOf(initialMinutes.coerceIn(1, 180).toString()) }
  val presets = listOf(5, 10, 15, 20, 30, 45, 60)

  Dialog(onDismissRequest = onDismiss) {
    LiquidGlassCard(
      hazeState = hazeState,
      cornerRadius = 26.dp,
      surfaceAlpha = 0.90f,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = "Set Snooze Time",
          color = PureWhite,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "When you swipe up while Snooze is ON, RemWiz re-alerts after this duration.",
          color = CoolSilver,
          fontSize = 12.sp,
        )
        Spacer(Modifier.height(14.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          presets.forEach { preset ->
            val active = minutesText.toIntOrNull() == preset
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (active) PureWhite else Color(0x16FFFFFF))
                .border(1.dp, if (active) PureWhite else GlassBorderSubtle, RoundedCornerShape(12.dp))
                .clickable { minutesText = preset.toString() }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
              Text(
                text = "${preset}m",
                color = if (active) ObsidianBlack else SoftWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
          value = minutesText,
          onValueChange = { raw -> minutesText = raw.filter { it.isDigit() }.take(3) },
          label = { Text("Custom minutes (1–180)", color = CoolSilver) },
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
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              val value = (minutesText.toIntOrNull() ?: initialMinutes).coerceIn(1, 180)
              onConfirm(value)
            },
            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text("Set Snooze", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
