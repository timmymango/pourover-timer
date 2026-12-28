package com.timmymango.pourover.wear.haptic

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticPlayer(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(VibratorManager::class.java)
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    var enabled: Boolean = true

    fun play(cue: HapticCue) {
        if (!enabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        val timings = HapticPatterns.timings(cue.kind)
        val amplitudes = HapticPatterns.amplitudes(cue.kind)
        val effect = if (device.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
        device.vibrate(effect)
    }

    fun playAll(cues: List<HapticCue>) {
        cues.forEach { play(it) }
    }

    fun cancel() {
        vibrator?.cancel()
    }
}
