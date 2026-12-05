package com.example.core.data.audio

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the podcast player is doing. [path] is null when nothing is loaded. */
data class PlaybackState(
  val path: String? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0,
  val durationMs: Long = 0
)

/**
 * The app's one audio output: the device French voice (rule texts, generated texts) and the
 * podcast player. App-scoped so starting one from any screen stops the other.
 */
class AudioController internal constructor(context: Context, private val scope: CoroutineScope) {

  private val speech = FrenchAudioHelper(context)

  val isSpeaking: StateFlow<Boolean> = speech.isSpeaking

  /** Word the device voice is saying, for highlighting in the text being read. */
  val spokenRange: StateFlow<SpokenRange?> = speech.spokenRange

  private var player: MediaPlayer? = null
  private var positionTicker: Job? = null
  private val _playback = MutableStateFlow(PlaybackState())
  /** The podcast audio currently loaded in the player. */
  val playback: StateFlow<PlaybackState> = _playback.asStateFlow()

  fun speak(text: String) {
    stopPodcast()
    speech.speak(text)
  }

  fun stopSpeaking() = speech.stop()

  /** Plays or pauses [path]; another file already loaded is stopped first. */
  fun togglePlayback(path: String) {
    val current = player
    if (_playback.value.path == path && current != null) {
      if (current.isPlaying) {
        current.pause()
        positionTicker?.cancel()
        _playback.update { it.copy(isPlaying = false) }
      } else {
        current.start()
        _playback.update { it.copy(isPlaying = true) }
        startPositionTicker()
      }
      return
    }
    startPlayback(path, fromMs = 0)
  }

  /** Jumps to [positionMs] in [path], starting playback if needed (tapping a line of the script). */
  fun seekPlayback(path: String, positionMs: Long) {
    val current = player
    if (_playback.value.path == path && current != null) {
      current.seekTo(positionMs.toInt())
      if (!current.isPlaying) current.start()
      _playback.update { it.copy(isPlaying = true, positionMs = positionMs) }
      startPositionTicker()
    } else {
      startPlayback(path, fromMs = positionMs)
    }
  }

  fun stopPodcast() {
    positionTicker?.cancel()
    player?.let {
      runCatching { if (it.isPlaying) it.stop() }
      it.release()
    }
    player = null
    _playback.value = PlaybackState()
  }

  private fun startPlayback(path: String, fromMs: Long) {
    stopPodcast()
    speech.stop()
    runCatching {
      val created = MediaPlayer().apply {
        setDataSource(path)
        setOnCompletionListener {
          positionTicker?.cancel()
          _playback.update { it.copy(isPlaying = false, positionMs = 0) }
        }
        prepare()
        if (fromMs > 0) seekTo(fromMs.toInt())
        start()
      }
      player = created
      _playback.value = PlaybackState(path = path, isPlaying = true, positionMs = fromMs, durationMs = created.duration.toLong())
      startPositionTicker()
    }
  }

  /** Publishes the playback position about 20 times a second, for the word highlight. */
  private fun startPositionTicker() {
    positionTicker?.cancel()
    positionTicker = scope.launch {
      while (true) {
        val current = player ?: break
        val position = runCatching { current.currentPosition.toLong() }.getOrNull() ?: break
        _playback.update { it.copy(positionMs = position) }
        delay(50)
      }
    }
  }
}
