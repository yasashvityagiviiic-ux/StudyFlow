package com.example.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.AudioLineEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val currentLineIndex: Int = -1,
    val isReady: Boolean = false,
    val error: String? = null,
)

/**
 * Plays two-host Audio Overviews aloud using on-device Android TextToSpeech,
 * alternating voice pitch/cadence between Alex and Maya.
 */
class AudioOverviewPlayer(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var lines: List<AudioLineEntity> = emptyList()

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (!_state.value.isPlaying) return@post
                            val nextIdx = _state.value.currentLineIndex + 1
                            if (nextIdx < lines.size) {
                                speakLine(nextIdx)
                            } else {
                                _state.value = _state.value.copy(isPlaying = false, currentLineIndex = -1)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            _state.value = _state.value.copy(isPlaying = false, error = "Audio playback unavailable on this device.")
                        }
                    }
                })
                _state.value = _state.value.copy(isReady = true)
            } else {
                _state.value = _state.value.copy(isReady = false, error = "Speech engine unavailable.")
            }
        }
    }

    fun playAll(script: List<AudioLineEntity>, startIndex: Int = 0) {
        if (script.isEmpty()) return
        lines = script
        if (!_state.value.isReady) {
            _state.value = _state.value.copy(error = "Voice engine is initializing, tap play again in a moment.")
            return
        }
        speakLine(startIndex.coerceIn(0, script.lastIndex))
    }

    fun skipTo(index: Int, script: List<AudioLineEntity>) {
        if (script.isEmpty()) return
        lines = script
        if (!_state.value.isReady) {
            _state.value = _state.value.copy(error = "Voice engine is initializing, tap play again in a moment.")
            return
        }
        val target = index.coerceIn(0, script.lastIndex)
        speakLine(target)
    }

    private fun speakLine(index: Int) {
        val item = lines.getOrNull(index) ?: return
        val isMaya = item.speaker.equals("Maya", ignoreCase = true)
        tts?.setPitch(if (isMaya) 1.14f else 0.90f)
        tts?.setSpeechRate(if (isMaya) 1.03f else 0.98f)
        _state.value = _state.value.copy(isPlaying = true, currentLineIndex = index, error = null)
        tts?.speak(item.line, TextToSpeech.QUEUE_FLUSH, null, "line_$index")
    }

    fun pause() {
        mainHandler.removeCallbacksAndMessages(null)
        tts?.stop()
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
