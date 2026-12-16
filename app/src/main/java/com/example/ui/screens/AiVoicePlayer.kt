package com.example.ui.screens

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Stable
internal class AiVoicePlayer(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var isShutDown: Boolean = false
    private var pendingSpeak: Pair<String, String>? = null
    private var activeFinalUtteranceId: String? = null

    var speakingKey by mutableStateOf<String?>(null)
        private set

    var isUnavailable by mutableStateOf(false)
        private set

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                mainHandler.post {
                    if (isShutDown) return@post
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts ?: return@post
                        val localeResult = engine.setLanguage(Locale.getDefault())
                        if (localeResult == TextToSpeech.LANG_MISSING_DATA ||
                            localeResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            engine.setLanguage(Locale.US)
                        }
                        engine.setSpeechRate(1.0f)
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit

                            override fun onDone(utteranceId: String?) {
                                mainHandler.post {
                                    if (utteranceId == activeFinalUtteranceId) {
                                        speakingKey = null
                                        activeFinalUtteranceId = null
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Android API")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post {
                                    if (utteranceId == activeFinalUtteranceId || speakingKey != null) {
                                        speakingKey = null
                                        activeFinalUtteranceId = null
                                    }
                                }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                mainHandler.post {
                                    speakingKey = null
                                    activeFinalUtteranceId = null
                                }
                            }
                        })
                        isReady = true
                        pendingSpeak?.let { (key, text) ->
                            pendingSpeak = null
                            speakInternal(key, text)
                        }
                    } else {
                        isUnavailable = true
                        speakingKey = null
                        pendingSpeak = null
                    }
                }
            }
        } catch (_: Exception) {
            isUnavailable = true
        }
    }

    fun toggleSpeak(key: String, rawText: String) {
        if (speakingKey == key) {
            stop()
            return
        }
        val cleanText = cleanForSpeech(rawText)
        if (cleanText.isBlank()) return
        if (isUnavailable) return

        if (!isReady) {
            speakingKey = key
            pendingSpeak = key to cleanText
            return
        }
        speakInternal(key, cleanText)
    }

    fun stop() {
        pendingSpeak = null
        activeFinalUtteranceId = null
        speakingKey = null
        try {
            tts?.stop()
        } catch (_: Exception) {
            // Ignore TTS engine stop errors
        }
    }

    fun shutdown() {
        isShutDown = true
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
            // Ignore shutdown errors
        }
        tts = null
    }

    private fun speakInternal(key: String, text: String) {
        val engine = tts ?: return
        val chunks = splitIntoTtsChunks(text)
        if (chunks.isEmpty()) return

        speakingKey = key
        val sessionPrefix = "${key}_${System.currentTimeMillis()}"
        activeFinalUtteranceId = "${sessionPrefix}_${chunks.lastIndex}"

        chunks.forEachIndexed { idx, chunk ->
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(chunk, queueMode, null, "${sessionPrefix}_$idx")
        }
    }

    private fun cleanForSpeech(raw: String): String {
        return raw
            .replace(Regex("[#*_`~]+"), "")
            .replace("•", ". ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun splitIntoTtsChunks(text: String, maxLen: Int = 1800): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val chunks = mutableListOf<String>()
        var remaining = text
        while (remaining.isNotEmpty()) {
            if (remaining.length <= maxLen) {
                chunks.add(remaining)
                break
            }
            val window = remaining.substring(0, maxLen)
            val breakAt = listOf(
                window.lastIndexOf(". "),
                window.lastIndexOf("! "),
                window.lastIndexOf("? "),
                window.lastIndexOf('\n'),
                window.lastIndexOf(' ')
            ).firstOrNull { it > maxLen / 3 }?.plus(1) ?: maxLen

            chunks.add(remaining.substring(0, breakAt).trim())
            remaining = remaining.substring(breakAt).trim()
        }
        return chunks.filter { it.isNotBlank() }
    }
}

@Composable
internal fun rememberAiVoicePlayer(): AiVoicePlayer {
    val context = LocalContext.current
    val player = remember(context) { AiVoicePlayer(context) }
    DisposableEffect(player) {
        onDispose {
            player.shutdown()
        }
    }
    return player
}
