package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AlarmSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundPlayer {
    private val scope = CoroutineScope(Dispatchers.IO)
    private var playJob: Job? = null

    /**
     * Plays a locally synthesized offline PCM alert tone using AudioTrack.
     * Zero network calls, zero external files required.
     */
    fun play(context: Context, sound: AlarmSound, volume: Float, vibrate: Boolean = true) {
        val safeVol = volume.coerceIn(0f, 1f)
        if (vibrate) triggerVibration(context)
        if (safeVol <= 0.01f) return

        playJob?.cancel()
        playJob = scope.launch {
            try {
                val sampleRate = 22050
                val samples = synthesize(sound, sampleRate, safeVol)
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferSize = maxOf(samples.size * 2, minBuf)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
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
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 120L
                kotlinx.coroutines.delay(durationMs)
                runCatching {
                    track.stop()
                    track.release()
                }
            } catch (_: Throwable) {
                // Gracefully ignore if audio hardware unavailable in headless container
            }
        }
    }

    private fun synthesize(sound: AlarmSound, sampleRate: Int, volume: Float): ShortArray {
        val durationSec = when (sound) {
            AlarmSound.CHIME -> 1.15
            AlarmSound.BELL -> 1.35
            AlarmSound.DIGITAL_BEEP -> 0.90
            AlarmSound.SOFT_PULSE -> 1.10
            AlarmSound.SERENE_CHORD -> 1.50
        }
        val count = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(count)
        val gain = 26000.0 * volume

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val value = when (sound) {
                AlarmSound.CHIME -> {
                    val n1 = note(t, 0.0, 523.25, 4.5)   // C5
                    val n2 = note(t, 0.22, 659.25, 4.5)  // E5
                    val n3 = note(t, 0.44, 783.99, 3.2)  // G5
                    (n1 + n2 + n3) * 0.55
                }
                AlarmSound.BELL -> {
                    val fund = sin(2.0 * PI * 880.0 * t) * exp(-3.2 * t)
                    val harm = 0.4 * sin(2.0 * PI * 1760.0 * t) * exp(-5.0 * t)
                    val over = 0.2 * sin(2.0 * PI * 2637.0 * t) * exp(-7.0 * t)
                    val env = (t / 0.012).coerceAtMost(1.0)
                    (fund + harm + over) * env * 0.65
                }
                AlarmSound.DIGITAL_BEEP -> {
                    val pulse = when {
                        t in 0.0..0.14 -> 1.0
                        t in 0.22..0.36 -> 1.0
                        t in 0.44..0.68 -> 1.0
                        else -> 0.0
                    }
                    sin(2.0 * PI * 1046.5 * t) * pulse * 0.6
                }
                AlarmSound.SOFT_PULSE -> {
                    val p1 = note(t, 0.0, 440.0, 3.5)
                    val p2 = note(t, 0.45, 587.33, 3.5)
                    (p1 + p2) * 0.65
                }
                AlarmSound.SERENE_CHORD -> {
                    val a = note(t, 0.0, 392.0, 2.0)    // G4
                    val b = note(t, 0.12, 493.88, 2.0)  // B4
                    val c = note(t, 0.24, 587.33, 1.9)  // D5
                    val d = note(t, 0.36, 783.99, 1.8)  // G5
                    (a + b + c + d) * 0.36
                }
            }
            pcm[i] = (value * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun note(t: Double, start: Double, freq: Double, decay: Double): Double {
        if (t < start) return 0.0
        val local = t - start
        val attack = (local / 0.015).coerceAtMost(1.0)
        return sin(2.0 * PI * freq * local) * exp(-decay * local) * attack
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(180L)
            }
        }
    }
}

object NotificationHelper {
    const val CHANNEL_TASKS = "daily_plus_tasks"
    const val CHANNEL_PRAYERS = "daily_plus_prayers"
    const val CHANNEL_POMODORO = "daily_plus_pomodoro"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_TASKS,
                context.getString(R.string.notif_channel_tasks),
                NotificationManager.IMPORTANCE_DEFAULT
            ),
            NotificationChannel(
                CHANNEL_PRAYERS,
                context.getString(R.string.notif_channel_prayers),
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_POMODORO,
                context.getString(R.string.notif_channel_pomodoro),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun post(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        runCatching {
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        }
    }
}
