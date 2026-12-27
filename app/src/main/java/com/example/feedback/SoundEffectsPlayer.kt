package com.example.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-dependency procedural sound synthesizer.
 * Plays clean tactile UI/game chimes without bundling audio files or requesting permissions.
 */
class SoundEffectsPlayer {
  private val executor = Executors.newSingleThreadExecutor()

  fun playPlaceX() {
    playSequence(listOf(Tone(frequencyHz = 523.25, durationMs = 70, gain = 0.24)))
  }

  fun playPlaceO() {
    playSequence(listOf(Tone(frequencyHz = 392.00, durationMs = 75, gain = 0.24)))
  }

  fun playHint() {
    playSequence(
      listOf(
        Tone(frequencyHz = 659.25, durationMs = 55, gain = 0.16),
        Tone(frequencyHz = 880.00, durationMs = 80, gain = 0.14),
      )
    )
  }

  fun playWin() {
    playSequence(
      listOf(
        Tone(frequencyHz = 523.25, durationMs = 85, gain = 0.22),
        Tone(frequencyHz = 659.25, durationMs = 85, gain = 0.22),
        Tone(frequencyHz = 783.99, durationMs = 110, gain = 0.24),
        Tone(frequencyHz = 1046.50, durationMs = 180, gain = 0.22),
      )
    )
  }

  fun playDraw() {
    playSequence(
      listOf(
        Tone(frequencyHz = 440.00, durationMs = 95, gain = 0.18),
        Tone(frequencyHz = 440.00, durationMs = 130, gain = 0.14),
      )
    )
  }

  fun playLose() {
    playSequence(
      listOf(
        Tone(frequencyHz = 392.00, durationMs = 110, gain = 0.20),
        Tone(frequencyHz = 329.63, durationMs = 120, gain = 0.20),
        Tone(frequencyHz = 261.63, durationMs = 180, gain = 0.18),
      )
    )
  }

  private fun playSequence(tones: List<Tone>) {
    if (executor.isShutdown) return
    runCatching {
      executor.execute {
        runCatching {
          val sampleRate = 22050
          val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 }
          if (totalSamples <= 0) return@runCatching

          val pcm = ShortArray(totalSamples)
          var offset = 0
          for (tone in tones) {
            val count = (sampleRate * tone.durationMs) / 1000
            for (i in 0 until count) {
              val t = i.toDouble() / sampleRate
              val progress = i.toDouble() / count
              // Smooth attack and exponential decay envelope for warm click-free chime
              val attack = (i.toDouble() / (sampleRate * 0.006)).coerceAtMost(1.0)
              val decay = exp(-progress * 4.5)
              val fundamental = sin(2.0 * PI * tone.frequencyHz * t)
              val harmonic = 0.2 * sin(4.0 * PI * tone.frequencyHz * t)
              val sample = (fundamental + harmonic) * attack * decay * tone.gain
              pcm[offset + i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            offset += count
          }

          val track =
            AudioTrack.Builder()
              .setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_GAME)
                  .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                  .build()
              )
              .setAudioFormat(
                AudioFormat.Builder()
                  .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                  .setSampleRate(sampleRate)
                  .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                  .build()
              )
              .setBufferSizeInBytes(pcm.size * 2)
              .setTransferMode(AudioTrack.MODE_STATIC)
              .build()

          track.write(pcm, 0, pcm.size)
          track.play()
          // Wait roughly for playback completion before releasing AudioTrack safely
          val sleepMs = tones.sumOf { it.durationMs }.toLong() + 60L
          Thread.sleep(sleepMs)
          track.stop()
          track.release()
        }
      }
    }
  }

  fun release() {
    if (!executor.isShutdown) {
      executor.shutdownNow()
    }
  }

  private data class Tone(val frequencyHz: Double, val durationMs: Int, val gain: Double)
}
