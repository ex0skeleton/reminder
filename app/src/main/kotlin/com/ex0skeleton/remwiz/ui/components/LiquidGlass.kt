package com.ex0skeleton.remwiz.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack

/**
 * Clean static obsidian backdrop with a subtle upper-left ambient light falloff and zero
 * drifting blobs or per-frame redraws so UI spring animations stay locked at full frame rate.
 */
@Composable
fun MonochromeLiquidBackdrop(modifier: Modifier = Modifier) {
  Canvas(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBlack)
  ) {
    val w = size.width
    val h = size.height
    // Subtle upper-left corner ambient light + gentle reduced top falloff
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x1CFFFFFF), Color(0x08FFFFFF), Color.Transparent),
        center = Offset(0f, 0f),
        radius = w * 0.85f,
      ),
      center = Offset(0f, 0f),
      radius = w * 0.85f,
    )
    drawRect(
      brush = Brush.verticalGradient(
        colors = listOf(Color(0x09FFFFFF), Color.Transparent),
        startY = 0f,
        endY = h * 0.42f,
      ),
    )
  }
}

/**
 * Matte frosted glass card: flat matte frosted dark fill, crisp uniform hairline border,
 * soft drop shadow, and optional subtle red alert tint for missed reminders.
 */
@Composable
fun LiquidGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 22.dp,
  shape: Shape = RoundedCornerShape(cornerRadius),
  elevation: Dp = 10.dp,
  isMissedAlert: Boolean = false,
  fillColor: Color = if (isMissedAlert) Color(0xFF211315) else Color(0xFF151518),
  borderColor: Color = if (isMissedAlert) Color(0x66EF5350) else Color(0x28FFFFFF),
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = Color.Black,
        spotColor = Color.Black,
      )
      .clip(shape)
      .background(fillColor)
      .border(width = 1.dp, color = borderColor, shape = shape),
    content = content,
  )
}
