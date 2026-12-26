package com.ex0skeleton.remwiz.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ex0skeleton.remwiz.ui.theme.GlassBorderSubtle
import com.ex0skeleton.remwiz.ui.theme.MutedGrey
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

object AdMobConfig {
  // Google's official Test Banner Ad Unit ID. Replace with your live AdMob Banner ID before Play Store release.
  const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
}

/**
 * Policy-compliant anchored bottom banner dock:
 * - Only rendered on the main app footer (never in notifications, lock screen, or home widget).
 * - Visually separated from interactive controls to prevent accidental taps.
 */
@Composable
fun AdBannerSlot(
  enabled: Boolean,
  modifier: Modifier = Modifier,
) {
  if (!enabled) return
  val isPreview = LocalInspectionMode.current

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(Color(0xF208080A))
      .border(width = 0.5.dp, color = GlassBorderSubtle),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (isPreview) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text("AdMob Banner Dock", color = MutedGrey, fontSize = 11.sp)
      }
    } else {
      AndroidView(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        factory = { ctx ->
          AdView(ctx).apply {
            val density = ctx.resources.displayMetrics.density
            val widthDp = (ctx.resources.displayMetrics.widthPixels / density).toInt().coerceAtLeast(320)
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
            adUnitId = AdMobConfig.BANNER_AD_UNIT_ID
            loadAd(AdRequest.Builder().build())
          }
        },
      )
    }
  }
}
