package com.ex0skeleton.remwiz.notification

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.ex0skeleton.remwiz.R
import com.ex0skeleton.remwiz.RemWizApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/**
 * Floating Liquid-Glass Heads-Up Banner that appears when the screen is ON and stays visible
 * until the user taps Done / Repeat or Swipes Up to delay it into the notification bar.
 */
class HeadsUpOverlayService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var windowManager: WindowManager? = null
  private var overlayView: View? = null
  private var currentReminderId: Long = -1L

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    RemWizNotifier.createChannels(this)
    val foregroundNotif = NotificationCompat.Builder(this, RemWizNotifier.CHANNEL_OVERLAY_SERVICE)
      .setSmallIcon(R.drawable.ic_notif_bell)
      .setContentTitle("RemWiz Reminder Active")
      .setPriority(NotificationCompat.PRIORITY_MIN)
      .setSilent(true)
      .build()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        FOREGROUND_ID,
        foregroundNotif,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      )
    } else {
      startForeground(FOREGROUND_ID, foregroundNotif)
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_DISMISS -> {
        val targetId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (targetId <= 0L || targetId == currentReminderId) {
          removeOverlayAndStop()
        }
        return START_NOT_STICKY
      }
      ACTION_SHOW -> {
        if (!Settings.canDrawOverlays(this)) {
          stopSelf()
          return START_NOT_STICKY
        }
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) {
          stopSelf()
          return START_NOT_STICKY
        }
        showForReminder(reminderId)
      }
      else -> stopSelf()
    }
    return START_NOT_STICKY
  }

  @SuppressLint("ClickableViewAccessibility", "InflateParams")
  private fun showForReminder(reminderId: Long) {
    val app = applicationContext as RemWizApp
    serviceScope.launch {
      val reminder = app.container.reminderRepository.getById(reminderId)
      if (reminder == null) {
        removeOverlayAndStop()
        return@launch
      }
      currentReminderId = reminder.id
      removeViewOnly()

      val root = LayoutInflater.from(this@HeadsUpOverlayService)
        .inflate(R.layout.overlay_heads_up_banner, null)
      val card = root.findViewById<View>(R.id.overlay_card)
      val titleView = root.findViewById<TextView>(R.id.overlay_title)
      val metaView = root.findViewById<TextView>(R.id.overlay_meta)
      val noteView = root.findViewById<TextView>(R.id.overlay_note)
      val hintView = root.findViewById<TextView>(R.id.overlay_swipe_hint)
      val btnDone = root.findViewById<Button>(R.id.overlay_btn_done)
      val btnRepeat = root.findViewById<Button>(R.id.overlay_btn_repeat)
      val btnRow = root.findViewById<LinearLayout>(R.id.overlay_actions_row)

      titleView.text = reminder.title.ifBlank { "RemWiz Reminder" }
      val formattedTime = Instant.ofEpochMilli(reminder.triggerAtMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("h:mm a • MMM d"))
      metaView.text = formattedTime
      if (reminder.note.isNotBlank()) {
        noteView.visibility = View.VISIBLE
        noteView.text = reminder.note
      } else {
        noteView.visibility = View.GONE
      }

      val delayMins = if (reminder.snoozeEnabled) reminder.snoozeMinutes else 10
      hintView.text = "Swipe up to keep in bar & re-alert in ${delayMins}m"

      if (reminder.isRepeating) {
        btnRepeat.visibility = View.VISIBLE
        btnRow.gravity = Gravity.CENTER
        val doneParams = btnDone.layoutParams as LinearLayout.LayoutParams
        doneParams.width = 0
        doneParams.weight = 1f
        btnDone.layoutParams = doneParams
      } else {
        btnRepeat.visibility = View.GONE
        btnRow.gravity = Gravity.CENTER
        val doneParams = btnDone.layoutParams as LinearLayout.LayoutParams
        doneParams.width = LinearLayout.LayoutParams.WRAP_CONTENT
        doneParams.weight = 0f
        btnDone.layoutParams = doneParams
      }

      btnDone.setOnClickListener {
        serviceScope.launch(Dispatchers.IO) {
          app.container.reminderRepository.markDone(reminder.id)
        }
        animateDismissUp(card) { removeOverlayAndStop() }
      }

      btnRepeat.setOnClickListener {
        serviceScope.launch(Dispatchers.IO) {
          app.container.reminderRepository.markRepeatNext(reminder.id)
        }
        animateDismissUp(card) { removeOverlayAndStop() }
      }

      var downY = 0f
      var tracking = false
      card.setOnTouchListener { v, event ->
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            downY = event.rawY
            tracking = true
            false
          }
          MotionEvent.ACTION_MOVE -> {
            if (!tracking) return@setOnTouchListener false
            val dy = event.rawY - downY
            if (dy < 0f) {
              v.translationY = dy
              v.alpha = (1f - abs(dy) / 500f).coerceIn(0.35f, 1f)
            }
            abs(dy) > 16f
          }
          MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            if (!tracking) return@setOnTouchListener false
            tracking = false
            val dy = event.rawY - downY
            if (dy < -110f) {
              // Swiped up -> keep in notification bar and re-pop after 10 min (or snooze time)
              serviceScope.launch(Dispatchers.IO) {
                app.container.reminderRepository.scheduleDelayedRePop(reminder.id, stopAudio = true)
              }
              animateDismissUp(v) { removeOverlayAndStop() }
              true
            } else {
              v.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(240L)
                .setInterpolator(OvershootInterpolator(1.2f))
                .start()
              false
            }
          }
          else -> false
        }
      }

      val layoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT
      ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        y = (resources.displayMetrics.density * 36).toInt()
      }

      overlayView = root
      runCatching {
        windowManager?.addView(root, layoutParams)
        card.translationY = -280f
        card.alpha = 0f
        card.animate()
          .translationY(0f)
          .alpha(1f)
          .setDuration(420L)
          .setInterpolator(OvershootInterpolator(1.05f))
          .start()
      }.onFailure {
        removeOverlayAndStop()
      }
    }
  }

  private fun animateDismissUp(view: View, onEnd: () -> Unit) {
    ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, view.translationY, -600f).apply {
      duration = 220L
      addListener(object : AnimatorListenerAdapter() {
        override fun onAnimationEnd(animation: Animator) {
          onEnd()
        }
      })
      start()
    }
  }

  private fun removeViewOnly() {
    overlayView?.let { v ->
      runCatching { windowManager?.removeViewImmediate(v) }
    }
    overlayView = null
  }

  private fun removeOverlayAndStop() {
    removeViewOnly()
    currentReminderId = -1L
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  override fun onDestroy() {
    removeViewOnly()
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val FOREGROUND_ID = 9101
    const val ACTION_SHOW = "com.ex0skeleton.remwiz.OVERLAY_SHOW"
    const val ACTION_DISMISS = "com.ex0skeleton.remwiz.OVERLAY_DISMISS"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"

    fun show(context: Context, reminderId: Long) {
      val intent = Intent(context, HeadsUpOverlayService::class.java).apply {
        action = ACTION_SHOW
        putExtra(EXTRA_REMINDER_ID, reminderId)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun dismissIfShowing(context: Context, reminderId: Long) {
      val intent = Intent(context, HeadsUpOverlayService::class.java).apply {
        action = ACTION_DISMISS
        putExtra(EXTRA_REMINDER_ID, reminderId)
      }
      runCatching { context.startService(intent) }
    }
  }
}
