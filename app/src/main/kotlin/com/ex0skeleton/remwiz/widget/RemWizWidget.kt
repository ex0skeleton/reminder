package com.ex0skeleton.remwiz.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ex0skeleton.remwiz.MainActivity
import com.ex0skeleton.remwiz.R
import com.ex0skeleton.remwiz.data.local.RemWizDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class RemWizWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val active = withContext(Dispatchers.IO) {
      runCatching { RemWizDatabase.getInstance(context).reminderDao().getActiveSync() }
        .getOrDefault(emptyList())
    }
    val nextReminder = active.firstOrNull()
    val nextTitle = nextReminder?.title ?: "No active reminders"
    val nextTime = nextReminder?.let {
      Instant.ofEpochMilli(it.triggerAtMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("h:mm a • EEE, MMM d"))
    } ?: "Tap Quick Task to speak one"

    provideContent {
      WidgetContent(
        activeCount = active.size,
        nextTitle = nextTitle,
        nextTime = nextTime,
        context = context,
      )
    }
  }

  @Composable
  private fun WidgetContent(
    activeCount: Int,
    nextTitle: String,
    nextTime: String,
    context: Context,
  ) {
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val quickVoiceIntent = Intent(context, QuickVoiceCaptureActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Box(
      modifier = GlanceModifier
        .fillMaxSize()
        .background(ImageProvider(R.drawable.bg_widget_glass))
        .padding(14.dp)
        .clickable(actionStartActivity(openAppIntent)),
    ) {
      Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Image(
            provider = ImageProvider(R.drawable.remwiz_logo),
            contentDescription = "RemWiz",
            modifier = GlanceModifier.size(22.dp).cornerRadius(6.dp),
          )
          Spacer(GlanceModifier.width(8.dp))
          Text(
            text = "RemWiz",
            style = TextStyle(
              color = ColorProvider(Color.White),
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
            ),
          )
          Spacer(GlanceModifier.defaultWeight())
          Text(
            text = "$activeCount active",
            style = TextStyle(
              color = ColorProvider(Color(0xFFB8B8C2)),
              fontSize = 11.sp,
            ),
          )
        }

        Spacer(GlanceModifier.height(10.dp))

        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
              text = nextTitle,
              maxLines = 1,
              style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
              ),
            )
            Spacer(GlanceModifier.height(2.dp))
            Text(
              text = nextTime,
              maxLines = 1,
              style = TextStyle(
                color = ColorProvider(Color(0xFFB8B8C2)),
                fontSize = 12.sp,
              ),
            )
          }

          Spacer(GlanceModifier.width(10.dp))

          // Quick Voice Task button directly on the widget
          Box(
            modifier = GlanceModifier
              .background(Color(0xFFFFFFFF))
              .cornerRadius(14.dp)
              .clickable(actionStartActivity(quickVoiceIntent))
              .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Quick Task",
              style = TextStyle(
                color = ColorProvider(Color(0xFF050506)),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              ),
            )
          }
        }
      }
    }
  }
}

class RemWizWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = RemWizWidget()
}

object RemWizWidgetUpdater {
  suspend fun refreshAll(context: Context) {
    runCatching {
      val manager = GlanceAppWidgetManager(context)
      val ids = manager.getGlanceIds(RemWizWidget::class.java)
      ids.forEach { id -> RemWizWidget().update(context, id) }
    }
  }
}
