package com.example.feedback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.viewmodel.HapticSignal

/**
 * Triggers crisp physical vibration via Vibrator/VibrationEffect so haptic feedback
 * is consistently felt across devices (including OEM ROMs that mute weak CLOCK_TICK constants).
 * Valid cell placements intentionally do not vibrate.
 */
object HapticFeedbackPlayer {

  fun perform(context: Context, view: View, signal: HapticSignal) {
    if (signal == HapticSignal.HINT) {
      runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
      return
    }

    val vibrator = resolveVibrator(context)
    val canVibrate = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)

    if (canVibrate && vibrator != null) {
      val triggered =
        runCatching {
            val effect = buildEffect(vibrator, signal)
            if (effect != null) {
              vibrator.vibrate(effect)
              true
            } else {
              false
            }
          }
          .getOrDefault(false)
      if (triggered) return
    }

    // Fallback to Android view haptic constants when vibrator is unavailable
    val fallbackConstant =
      when (signal) {
        HapticSignal.TAP_REJECT,
        HapticSignal.LOSE -> HapticFeedbackConstants.REJECT
        HapticSignal.WIN -> HapticFeedbackConstants.CONFIRM
        HapticSignal.DRAW -> HapticFeedbackConstants.LONG_PRESS
        HapticSignal.MATCH_READY -> HapticFeedbackConstants.CLOCK_TICK
        HapticSignal.HINT -> HapticFeedbackConstants.CLOCK_TICK
      }
    runCatching { view.performHapticFeedback(fallbackConstant) }
  }

  private fun resolveVibrator(context: Context): Vibrator? =
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val manager =
            context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          manager?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
      }
      .getOrNull()

  private fun buildEffect(vibrator: Vibrator, signal: HapticSignal): VibrationEffect? {
    val hasAmplitude = runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false)
    return when (signal) {
      HapticSignal.TAP_REJECT ->
        if (hasAmplitude) {
          VibrationEffect.createWaveform(
            longArrayOf(0L, 32L, 42L, 36L),
            intArrayOf(0, 185, 0, 225),
            -1,
          )
        } else {
          VibrationEffect.createWaveform(longArrayOf(0L, 35L, 40L, 35L), -1)
        }
      HapticSignal.WIN ->
        if (hasAmplitude) {
          VibrationEffect.createWaveform(
            longArrayOf(0L, 45L, 55L, 85L),
            intArrayOf(0, 165, 0, 255),
            -1,
          )
        } else {
          VibrationEffect.createWaveform(longArrayOf(0L, 45L, 55L, 80L), -1)
        }
      HapticSignal.LOSE ->
        if (hasAmplitude) {
          VibrationEffect.createWaveform(
            longArrayOf(0L, 90L, 50L, 115L),
            intArrayOf(0, 200, 0, 225),
            -1,
          )
        } else {
          VibrationEffect.createWaveform(longArrayOf(0L, 85L, 50L, 110L), -1)
        }
      HapticSignal.DRAW ->
        if (hasAmplitude) {
          VibrationEffect.createOneShot(55L, 145)
        } else {
          VibrationEffect.createOneShot(55L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
      HapticSignal.MATCH_READY ->
        if (hasAmplitude) {
          VibrationEffect.createOneShot(38L, 125)
        } else {
          VibrationEffect.createOneShot(38L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
      HapticSignal.HINT -> null
    }
  }
}
