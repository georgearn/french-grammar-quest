package com.example.core.data.ondevice

import com.example.core.data.gemini.GeminiErrorKind
import com.example.core.data.gemini.GeminiException
import com.example.core.data.gemini.GeminiHttp
import com.example.core.data.gemini.GenerationPrompts
import com.example.core.model.GenerationRequest
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/** Whether Gemini Nano (through AICore) can write on this device right now. */
enum class OnDeviceStatus {
  /** Not asked yet. */
  UNKNOWN,
  /** No Gemini Nano on this device, or it needs a system or AICore update. */
  UNAVAILABLE,
  /** Supported, but the model is not on the device yet. */
  DOWNLOADABLE,
  DOWNLOADING,
  AVAILABLE
}

/** Model download progress; [total] is 0 until the size is known. */
data class DownloadProgress(val done: Long, val total: Long) {
  val fraction: Float? get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null
}

/**
 * Writes reading texts with Gemini Nano on the device, through the ML Kit GenAI Prompt API. Nothing
 * leaves the phone and no key is needed. It only runs while the app is on screen, and only on
 * devices that ship AICore with Nano (see developer.android.com/ai/gemini-nano).
 */
class OnDeviceTextRepository {

  private val model: GenerativeModel by lazy { Generation.getClient() }

  /** Asks AICore; any failure means "unavailable" rather than a crash. */
  suspend fun status(): OnDeviceStatus = runCatching {
    when (model.checkStatus()) {
      FeatureStatus.AVAILABLE -> OnDeviceStatus.AVAILABLE
      FeatureStatus.DOWNLOADABLE -> OnDeviceStatus.DOWNLOADABLE
      FeatureStatus.DOWNLOADING -> OnDeviceStatus.DOWNLOADING
      else -> OnDeviceStatus.UNAVAILABLE
    }
  }.getOrElse { if (it is CancellationException) throw it else OnDeviceStatus.UNAVAILABLE }

  /** Downloads the model; completes when it is ready, throws a [GeminiException] on failure. */
  fun download(): Flow<DownloadProgress> = flow {
    var total = 0L
    model.download().collect { state ->
      when (state) {
        is DownloadStatus.DownloadStarted -> {
          total = state.bytesToDownload
          emit(DownloadProgress(0, total))
        }
        is DownloadStatus.DownloadProgress -> emit(DownloadProgress(state.totalBytesDownloaded, total))
        is DownloadStatus.DownloadCompleted -> emit(DownloadProgress(total, total))
        is DownloadStatus.DownloadFailed -> throw state.e
      }
    }
  }
    .catch { throw if (it is CancellationException) it else classify(it) }
    .flowOn(Dispatchers.IO)

  /**
   * Streams the text for [request] and returns it whole; [onPartial] gets the text so far. A busy
   * model is retried a couple of times. Failures are [GeminiException]s.
   */
  suspend fun generate(
    request: GenerationRequest,
    onPartial: (String) -> Unit = {},
    onRetry: (attempt: Int, maxAttempts: Int) -> Unit = { _, _ -> }
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val prompt = GenerationPrompts.build(request, onDevice = true)
      GeminiHttp.withRetry(maxAttempts = 3, baseDelayMs = 1_500, onRetry = onRetry) { streamOnce(prompt, onPartial) }
    }.recoverCatching { throw if (it is CancellationException) it else classify(it) }
  }

  private suspend fun streamOnce(prompt: String, onPartial: (String) -> Unit): String {
    val content = generateContentRequest(TextPart(prompt)) {
      temperature = 0.8f
      maxOutputTokens = 1_536
    }
    val text = StringBuilder()
    model.generateContentStream(content).collect { chunk ->
      val piece = chunk.candidates.firstOrNull()?.text.orEmpty()
      if (piece.isNotEmpty()) {
        text.append(piece)
        onPartial(text.toString())
      }
    }
    val result = text.toString().trim()
    if (result.isEmpty()) throw GeminiException(GeminiErrorKind.EMPTY)
    return result
  }

  private fun classify(t: Throwable): GeminiException {
    if (t !is GenAiException) return GeminiHttp.classify(t)
    val kind = when (t.errorCode) {
      GenAiException.ErrorCode.BUSY -> GeminiErrorKind.OVERLOADED
      GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED -> GeminiErrorKind.ON_DEVICE_QUOTA
      GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED -> GeminiErrorKind.ON_DEVICE_BACKGROUND
      GenAiException.ErrorCode.NOT_ENOUGH_DISK_SPACE -> GeminiErrorKind.ON_DEVICE_STORAGE
      GenAiException.ErrorCode.NOT_AVAILABLE,
      GenAiException.ErrorCode.NOT_SUPPORTED,
      GenAiException.ErrorCode.NEEDS_SYSTEM_UPDATE,
      GenAiException.ErrorCode.FEATURE_NOT_FOUND,
      GenAiException.ErrorCode.AICORE_INCOMPATIBLE -> GeminiErrorKind.ON_DEVICE_UNAVAILABLE
      else -> GeminiErrorKind.OTHER
    }
    val retryMs = t.retryDelay?.toMillis()?.takeIf { it > 0 }
    return GeminiException(kind, detail = t.message, retryAfterMs = retryMs, cause = t)
  }
}
