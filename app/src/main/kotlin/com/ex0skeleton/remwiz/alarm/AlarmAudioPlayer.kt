package com.ex0skeleton.remwiz.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.ex0skeleton.remwiz.R

object AlarmAudioPlayer {
  private var mediaPlayer: MediaPlayer? = null

  @Synchronized
  fun play(context: Context, soundUriString: String?, vibrate: Boolean) {
    stop()
    val appCtx = context.applicationContext
    val alarmAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    val player = MediaPlayer()
    var prepared = false
    if (!soundUriString.isNullOrBlank()) {
      prepared = runCatching {
        player.setAudioAttributes(alarmAttrs)
        player.setDataSource(appCtx, Uri.parse(soundUriString))
        player.prepare()
        true
      }.getOrDefault(false)
    }

    if (!prepared) {
      runCatching {
        player.reset()
        val afd = appCtx.resources.openRawResourceFd(R.raw.default_beep)
        player.setAudioAttributes(alarmAttrs)
        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        afd.close()
        player.prepare()
        prepared = true
      }
    }

    if (prepared) {
      player.setOnCompletionListener { mp ->
        runCatching { mp.release() }
        if (mediaPlayer === mp) mediaPlayer = null
      }
      mediaPlayer = player
      runCatching { player.start() }
    } else {
      runCatching { player.release() }
    }

    if (vibrate) {
      triggerVibration(appCtx, alarmAttrs)
    }
  }

  @Synchronized
  fun stop() {
    mediaPlayer?.let { mp ->
      runCatching {
        if (mp.isPlaying) mp.stop()
        mp.release()
      }
    }
    mediaPlayer = null
  }

  @Suppress("DEPRECATION")
  private fun triggerVibration(context: Context, attrs: AudioAttributes) {
    runCatching {
      val pattern = longArrayOf(0, 260, 140, 260)
      val effect = VibrationEffect.createWaveform(pattern, -1)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator?.vibrate(effect, attrs)
      } else {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        vibrator?.vibrate(effect, attrs)
      }
    }
  }
}
