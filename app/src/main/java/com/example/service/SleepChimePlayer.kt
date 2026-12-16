package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import com.example.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Plays a loud, continuous looping alert sound using MediaPlayer + LoudnessEnhancer
 * on the bundled `R.raw.isabicare_loud_notification` asset until explicitly stopped.
 *
 * Automatically selects an audible audio stream (preferring ALARM so it plays loudly
 * even in sleep/silent mode, falling back to MEDIA if the alarm volume is muted) and
 * includes a system alarm ringtone fallback so playback never fails silently.
 */
class SleepChimePlayer {

    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var fallbackRingtone: Ringtone? = null

    /**
     * Starts looping the loud custom alarm sound continuously until [stop] is called.
     * Safe to call multiple times; any existing playback is stopped first.
     */
    fun play(context: Context) {
        synchronized(lock) {
            stopLocked()
            val appContext = context.applicationContext
            val usage = resolveAudibleUsage(appContext)
            val attrs = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val startedMediaPlayer = runCatching {
                val afd = appContext.resources.openRawResourceFd(R.raw.isabicare_loud_notification)
                    ?: return@runCatching false
                val player = MediaPlayer()
                try {
                    player.setAudioAttributes(attrs)
                    player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    player.isLooping = true
                    player.setVolume(1.0f, 1.0f)
                    player.setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        synchronized(lock) {
                            if (mediaPlayer === mp) {
                                mediaPlayer = null
                                releaseEnhancerLocked()
                            }
                        }
                        startRingtoneFallbackLocked(appContext, attrs)
                        true
                    }
                    player.prepare()
                    attachLoudnessBoostLocked(player.audioSessionId)
                    player.start()
                    mediaPlayer = player
                    true
                } catch (_: Exception) {
                    runCatching { afd.close() }
                    releaseEnhancerLocked()
                    runCatching { player.release() }
                    false
                }
            }.getOrDefault(false)

            if (!startedMediaPlayer) {
                startRingtoneFallbackLocked(appContext, attrs)
            }
        }
    }

    /**
     * Alias for continuous looping loud alert playback for movement and review alerts.
     */
    fun playNotificationAlert(context: Context) {
        play(context)
    }

    /**
     * Immediately stops and releases any playing sound.
     */
    fun stop() {
        synchronized(lock) {
            stopLocked()
        }
    }

    private fun attachLoudnessBoostLocked(audioSessionId: Int) {
        releaseEnhancerLocked()
        if (audioSessionId == AudioManager.ERROR) return
        runCatching {
            val enhancer = LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(LOUDNESS_BOOST_MILLIBELS)
                enabled = true
            }
            loudnessEnhancer = enhancer
        }
    }

    private fun releaseEnhancerLocked() {
        val enhancer = loudnessEnhancer ?: return
        loudnessEnhancer = null
        runCatching { enhancer.enabled = false }
        runCatching { enhancer.release() }
    }

    private fun resolveAudibleUsage(context: Context): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return AudioAttributes.USAGE_ALARM
        val alarmVol = runCatching { am.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(1)
        if (alarmVol > 0) return AudioAttributes.USAGE_ALARM
        val mediaVol = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(1)
        if (mediaVol > 0) return AudioAttributes.USAGE_MEDIA
        val ringVol = runCatching { am.getStreamVolume(AudioManager.STREAM_RING) }.getOrDefault(0)
        if (ringVol > 0) return AudioAttributes.USAGE_NOTIFICATION_RINGTONE
        return AudioAttributes.USAGE_ALARM
    }

    private fun startRingtoneFallbackLocked(context: Context, attrs: AudioAttributes) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return
            ringtone.audioAttributes = attrs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.isLooping = true
                ringtone.volume = 1.0f
            }
            ringtone.play()
            fallbackRingtone = ringtone
        }
    }

    private fun stopLocked() {
        releaseEnhancerLocked()

        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }

        val ringtone = fallbackRingtone
        fallbackRingtone = null
        if (ringtone != null) {
            runCatching { ringtone.stop() }
        }
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE = 22_050
        private const val PHRASE_DURATION_SEC = 3.2
        private const val LOUDNESS_BOOST_MILLIBELS = 1000 // +10 dB hardware DSP boost

        /**
         * Synthesizes a loud, resonant ascending bell chime PCM phrase tuned to mobile
         * speaker output (880 Hz – 1760 Hz) with soft-clipped compression.
         */
        fun generateTwilightChimePcm(sampleRate: Int = DEFAULT_SAMPLE_RATE): ShortArray {
            val totalSamples = (sampleRate * PHRASE_DURATION_SEC).toInt()
            val mix = DoubleArray(totalSamples)

            val notes = listOf(
                ChimeNote(880.00, 0.00, 1.45, 0.72),
                ChimeNote(1108.73, 0.22, 1.45, 0.72),
                ChimeNote(1318.51, 0.44, 1.55, 0.76),
                ChimeNote(1760.00, 0.68, 1.65, 0.80),
                ChimeNote(1318.51, 1.55, 1.35, 0.74),
                ChimeNote(1760.00, 1.78, 1.35, 0.82)
            )

            val attackSec = 0.012

            for (note in notes) {
                val startSample = (note.startSec * sampleRate).toInt().coerceIn(0, totalSamples)
                val endSample = ((note.startSec + note.durationSec) * sampleRate)
                    .toInt()
                    .coerceIn(startSample, totalSamples)

                for (i in startSample until endSample) {
                    val t = (i - startSample).toDouble() / sampleRate.toDouble()
                    val attackEnv = if (t < attackSec) t / attackSec else 1.0
                    val decayEnv = exp(-1.45 * t)
                    val remaining = note.durationSec - t
                    val tailFade = if (remaining < 0.04) (remaining / 0.04).coerceIn(0.0, 1.0) else 1.0
                    val env = attackEnv * decayEnv * tailFade

                    val fundamental = sin(2.0 * PI * note.frequencyHz * t)
                    val secondHarmonic = 0.45 * sin(2.0 * PI * (note.frequencyHz * 2.0) * t) * exp(-1.1 * t)
                    val bellShimmer = 0.22 * sin(2.0 * PI * (note.frequencyHz * 3.0) * t) * exp(-2.0 * t)

                    mix[i] += note.amplitude * env * (fundamental + secondHarmonic + bellShimmer)
                }
            }

            var peak = 0.0
            for (sample in mix) {
                val absVal = abs(sample)
                if (absVal > peak) peak = absVal
            }
            val invPeak = if (peak > 0.0) 1.0 / peak else 0.0
            var compressedPeak = 0.0
            for (i in 0 until totalSamples) {
                val shaped = tanh(1.9 * mix[i] * invPeak)
                mix[i] = shaped
                val absVal = abs(shaped)
                if (absVal > compressedPeak) compressedPeak = absVal
            }
            val scale = if (compressedPeak > 0.0) (0.98 * Short.MAX_VALUE) / compressedPeak else 0.0

            val pcm = ShortArray(totalSamples)
            for (i in 0 until totalSamples) {
                pcm[i] = (mix[i] * scale)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            return pcm
        }
    }

    private data class ChimeNote(
        val frequencyHz: Double,
        val startSec: Double,
        val durationSec: Double,
        val amplitude: Double
    )
}
