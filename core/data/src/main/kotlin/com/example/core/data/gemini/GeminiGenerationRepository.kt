package com.example.core.data.gemini

import com.example.core.model.GenerationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Calls the public Gemini Developer API (generativelanguage.googleapis.com) directly with the
 * user's own Google AI Studio API key — no Firebase project, no server-side key management.
 * The key is kept in local SharedPreferences only (see AppPreferences.geminiApiKey).
 *
 * Uses the streaming endpoint (server-sent events): text arrives as it is written, so a long
 * podcast script never sits silent long enough to hit a read timeout, and the screen can show
 * the text growing instead of a spinner. Overloaded or rate-limited calls are retried with
 * backoff as long as nothing has been received yet.
 */
class GeminiGenerationRepository {

  private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    // Time allowed between two chunks, not for the whole answer: the model "thinks" before the
    // first chunk, which can take a while for a 1,000-word script.
    .readTimeout(120, TimeUnit.SECONDS)
    .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  /**
   * Generates the text for [request], calling [onPartial] with the text received so far as it
   * streams in, and [onRetry] before each automatic retry. Failures are [GeminiException]s.
   */
  suspend fun generate(
    request: GenerationRequest,
    apiKey: String,
    onPartial: (String) -> Unit = {},
    onRetry: (attempt: Int, maxAttempts: Int) -> Unit = { _, _ -> }
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      if (apiKey.isBlank()) throw GeminiException(GeminiErrorKind.INVALID_KEY)
      val body = requestBody(GenerationPrompts.build(request))
      // Each retry moves down the chain: a busy model is skipped instead of hammered again.
      GeminiHttp.withRetry(maxAttempts = MODELS.size + 1, onRetry = onRetry) { attempt ->
        streamOnce(MODELS[(attempt - 1).coerceAtMost(MODELS.lastIndex)], body, apiKey, onPartial)
      }
    }.recoverCatching { throw if (it is kotlinx.coroutines.CancellationException) it else GeminiHttp.classify(it) }
  }

  private fun requestBody(prompt: String): String = JSONObject().apply {
    put(
      "contents",
      JSONArray().put(
        JSONObject().put(
          "parts",
          JSONArray().put(JSONObject().put("text", prompt))
        )
      )
    )
    put(
      "generationConfig",
      JSONObject().apply {
        // No temperature: sampling parameters are deprecated for Gemini 3 and later.
        put("maxOutputTokens", 16384)
        put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
      }
    )
  }.toString()

  private suspend fun streamOnce(model: String, body: String, apiKey: String, onPartial: (String) -> Unit): String {
    val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:streamGenerateContent?alt=sse"
    val call = client.newCall(
      Request.Builder().url(url).header(GeminiHttp.API_KEY_HEADER, apiKey).post(body.toRequestBody(jsonMediaType)).build()
    )
    // Cancelling the coroutine (new generation, screen closed) aborts the HTTP call too.
    val job = currentCoroutineContext()[Job]
    val handle = job?.invokeOnCompletion { call.cancel() }
    try {
      // IMPORTANT: execute() is blocking and must stay off the main thread (the caller is on
      // Dispatchers.IO); Android throws NetworkOnMainThreadException otherwise.
      call.execute().use { response ->
        if (!response.isSuccessful) throw GeminiHttp.errorFrom(response)
        val source = response.body?.source() ?: throw GeminiException(GeminiErrorKind.EMPTY)
        val text = StringBuilder()
        var blocked = false
        while (true) {
          val line = source.readUtf8Line() ?: break
          if (!line.startsWith("data:")) continue
          val chunk = runCatching { JSONObject(line.removePrefix("data:").trim()) }.getOrNull() ?: continue
          chunk.optJSONObject("error")?.let { throw GeminiHttp.errorFrom(it) }
          if (chunk.optJSONObject("promptFeedback")?.has("blockReason") == true) blocked = true
          val candidate = chunk.optJSONArray("candidates")?.optJSONObject(0) ?: continue
          if (candidate.optString("finishReason") in BLOCKED_REASONS) blocked = true
          val parts = candidate.optJSONObject("content")?.optJSONArray("parts") ?: continue
          var grew = false
          for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            if (part.optBoolean("thought")) continue // reasoning summary, not the answer
            val piece = part.optString("text")
            if (piece.isNotEmpty()) {
              text.append(piece)
              grew = true
            }
          }
          if (grew) onPartial(text.toString())
        }
        val result = text.toString().trim()
        if (result.isEmpty()) {
          throw GeminiException(if (blocked) GeminiErrorKind.BLOCKED else GeminiErrorKind.EMPTY)
        }
        return result
      }
    } finally {
      handle?.dispose()
    }
  }

  private companion object {
    // Newest first; older stable models are tried when the newest is overloaded.
    val MODELS = listOf("gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.5-flash-lite")
    val BLOCKED_REASONS = setOf("SAFETY", "PROHIBITED_CONTENT", "BLOCKLIST", "SPII", "RECITATION")
  }

}
