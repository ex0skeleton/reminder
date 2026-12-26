package com.ex0skeleton.remwiz.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ex0skeleton.remwiz.ui.theme.GlassBorderBright
import com.ex0skeleton.remwiz.ui.theme.GlassBorderSubtle
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Monochrome animated ambient canvas placed behind Haze-enabled Liquid Glass cards so the
 * frosted blur and specular highlights read clearly while preserving deep Black/Grey/White aesthetics.
 */
@Composable
fun MonochromeLiquidBackdrop(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "liquid_backdrop")
  val drift by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 16_000, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "backdrop_drift",
  )

  Canvas(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBlack)
  ) {
    val w = size.width
    val h = size.height
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x2EFFFFFF), Color(0x0D888894), Color.Transparent),
        center = Offset(w * (0.2f + 0.18f * drift), h * (0.14f + 0.08f * drift)),
        radius = w * 0.72f,
      ),
      center = Offset(w * (0.2f + 0.18f * drift), h * (0.14f + 0.08f * drift)),
      radius = w * 0.72f,
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x24D8D8E0), Color(0x085A5A64), Color.Transparent),
        center = Offset(w * (0.85f - 0.15f * drift), h * (0.58f - 0.1f * drift)),
        radius = w * 0.68f,
      ),
      center = Offset(w * (0.85f - 0.15f * drift), h * (0.58f - 0.1f * drift)),
      radius = w * 0.68f,
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x1EFFFFFF), Color.Transparent),
        center = Offset(w * 0.38f, h * (0.88f - 0.06f * drift)),
        radius = w * 0.55f,
      ),
      center = Offset(w * 0.38f, h * (0.88f - 0.06f * drift)),
      radius = w * 0.55f,
    )
  }
}

/**
 * Liquid Glass container with real backdrop blur (via Haze on API 31+ / fallback tint on older APIs),
 * soft drop shadow, protective contrast scrim for crisp White/Silver typography, and 1dp specular border.
 */
@Composable
fun LiquidGlassCard(
  modifier: Modifier = Modifier,
  hazeState: HazeState? = null,
  cornerRadius: Dp = 24.dp,
  shape: Shape = RoundedCornerShape(cornerRadius),
  elevation: Dp = 14.dp,
  surfaceAlpha: Float = 0.72f,
  content: @Composable BoxScope.() -> Unit,
) {
  val specularBorder = Brush.linearGradient(
    colors = listOf(
      GlassBorderBright,
      GlassBorderSubtle,
      Color(0x2AFFFFFF),
    ),
  )
  val glassOverlay = Brush.verticalGradient(
    colors = listOf(
      Color(0x22FFFFFF),
      Color(0x0EFFFFFF),
      Color(0x06FFFFFF),
    ),
  )

  val hazeModifier = if (hazeState != null) {
    Modifier.hazeEffect(
      state = hazeState,
      style = HazeStyle(
        backgroundColor = Color(0xFF0C0C0F),
        tint = HazeTint(Color(0xFF0E0E12).copy(alpha = surfaceAlpha)),
        blurRadius = 24.dp,
        noiseFactor = 0.04f,
      ),
    )
  } else {
    Modifier.background(Color(0xFF121216).copy(alpha = 0.90f))
  }

  Box(
    modifier = modifier
      .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = Color.Black,
        spotColor = Color.Black,
      )
      .clip(shape)
      .then(hazeModifier)
      .background(glassOverlay)
      .border(width = 1.dp, brush = specularBorder, shape = shape),
    content = content,
  )
}
