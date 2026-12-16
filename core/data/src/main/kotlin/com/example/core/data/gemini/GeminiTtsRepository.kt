package com.example.core.data.gemini

import com.example.core.data.podcast.DialogueScript
import com.example.core.data.podcast.DialogueTurn
import com.example.core.data.podcast.PodcastTimeline
import com.example.core.data.podcast.SpeechAlignment
import com.example.core.data.podcast.TimedTurn
import com.example.core.model.NarratorVoice
import com.example.core.model.PodcastSpeaker
import com.example.core.model.PodcastVoices
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

/**
 * Calls the Gemini API's dedicated text-to-speech models (Interactions API, multi-speaker
 * speech_config) to synthesize a two-speaker podcast script into real spoken
 * audio, instead of re-reading the script with the device's built-in TextToSpeech engine — which
 * is what made generated "podcasts" sound flat and robotic, since that engine has no idea two
 * different speakers exist and just reads the whole script, speaker labels and all, in one voice.
 *
 * Same API key as GeminiGenerationRepository — kept in local SharedPreferences only, never
 * bundled with the app or sent anywhere but Google's own generativelanguage.googleapis.com.
 *
 * NOTE on model naming: exactly like the main generation model, Gemini's TTS model names are
 * versioned and Google periodically retires older ones for new API keys (see
 * GeminiGenerationRepository's gemini-2.5-flash -> gemini-3.6-flash history — this is the same
 * kind of rotation, just for the *-tts family instead of the plain generation family). If this
 * ever 404s with a "model no longer available" error, swap the MODELS list below for whatever exact model
 * name the error message specifies, the same way the main generator's model string was fixed.
 */
class GeminiTtsRepository {

  private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    // Each request now carries one chunk (~180 words, about a minute of speech), not the whole
    // 7-8 minute script, so it fits comfortably in these limits.
    .readTimeout(150, TimeUnit.SECONDS)
    .writeTimeout(60, TimeUnit.SECONDS)
    .callTimeout(180, TimeUnit.SECONDS)
    .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  companion object {
    // Newest first; the next one is tried when a model is overloaded.
    // gemini-3.1-flash-tts-preview is shut down on 2026-12-18; the 3.8 pair replaces it.
    private val MODELS = listOf("gemini-3.8-flash-tts", "gemini-3.8-flash-lite-tts")
    private const val DEFAULT_SAMPLE_RATE_HZ = 24000
    private const val CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16
    private const val PARALLEL_REQUESTS = 2
    private const val GAP_BETWEEN_CHUNKS_MS = 300
    // Delivery for the single-voice overview: a teacher explaining, unhurried.
    private const val NARRATOR_STYLE = "warm, clear and unhurried, like a teacher explaining a point of grammar"
  }

  /** A synthesized podcast: the WAV file content and when each turn and word is spoken. */
  class PodcastAudio(val wav: ByteArray, val timeline: PodcastTimeline)

  /**
   * Synthesizes a two-speaker script (lines like "Camille : ..." / "Nadia : ...") into a WAV
   * with a word timeline. The script is split into chunks of a few turns, synthesized two at a
   * time, each retried on its own if Gemini is overloaded, then joined back together.
   * [onProgress] reports finished chunks; failures are [GeminiException]s.
   */
  suspend fun synthesizePodcast(
    script: String,
    voices: PodcastVoices,
    apiKey: String,
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    onRetry: (attempt: Int, maxAttempts: Int) -> Unit = { _, _ -> }
  ): Result<PodcastAudio> = withContext(Dispatchers.IO) {
    runCatching {
      if (apiKey.isBlank()) throw GeminiException(GeminiErrorKind.INVALID_KEY)
      val turns = DialogueScript.parse(script)
      if (turns.isEmpty()) throw GeminiException(GeminiErrorKind.EMPTY, detail = "No dialogue lines found")
      val speakers = assignVoices(turns.map { it.speaker }.distinct().take(2), voices)
      synthesizeChunks(DialogueScript.chunk(turns), Voicing.Dialogue(speakers), apiKey, onProgress, onRetry)
    }.recoverCatching { throw if (it is kotlinx.coroutines.CancellationException) it else GeminiHttp.classify(it) }
  }

  /**
   * Synthesizes a single-voice script (an overview) into a WAV with a word timeline. Paragraphs
   * become the "turns" of one narrator, so chunking, retries and alignment work as for a podcast.
   */
  suspend fun synthesizeOverview(
    script: String,
    narrator: NarratorVoice,
    apiKey: String,
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    onRetry: (attempt: Int, maxAttempts: Int) -> Unit = { _, _ -> }
  ): Result<PodcastAudio> = withContext(Dispatchers.IO) {
    runCatching {
      if (apiKey.isBlank()) throw GeminiException(GeminiErrorKind.INVALID_KEY)
      val turns = DialogueScript.narration(script)
      if (turns.isEmpty()) throw GeminiException(GeminiErrorKind.EMPTY, detail = "No narration found")
      synthesizeChunks(DialogueScript.chunk(turns), Voicing.Narrator(narrator.voice), apiKey, onProgress, onRetry)
    }.recoverCatching { throw if (it is kotlinx.coroutines.CancellationException) it else GeminiHttp.classify(it) }
  }

  private suspend fun synthesizeChunks(
    chunks: List<List<DialogueTurn>>,
    voicing: Voicing,
    apiKey: String,
    onProgress: (done: Int, total: Int) -> Unit,
    onRetry: (attempt: Int, maxAttempts: Int) -> Unit
  ): PodcastAudio {
      val done = AtomicInteger(0)
      onProgress(0, chunks.size)

      val gate = Semaphore(PARALLEL_REQUESTS)
      val audio = coroutineScope {
        chunks.map { chunk ->
          async {
            gate.withPermit {
              GeminiHttp.withRetry(maxAttempts = 4, onRetry = onRetry) { attempt ->
                requestChunk(MODELS[(attempt - 1).coerceAtMost(MODELS.lastIndex)], chunk, voicing, apiKey)
              }.also { onProgress(done.incrementAndGet(), chunks.size) }
            }
          }
        }.awaitAll()
      }

      val sampleRate = audio.first().second
      val gap = ByteArray(sampleRate * GAP_BETWEEN_CHUNKS_MS / 1000 * 2)
      val pcm = java.io.ByteArrayOutputStream()
      val timed = mutableListOf<TimedTurn>()
      audio.forEachIndexed { i, (chunkPcm, rate) ->
        val offsetMs = pcm.size().toLong() * 1000 / (rate * 2)
        timed += SpeechAlignment.align(chunkPcm, rate, chunks[i], offsetMs)
        pcm.write(chunkPcm)
        if (i < audio.lastIndex) pcm.write(gap)
      }
    return PodcastAudio(pcmToWav(pcm.toByteArray(), sampleRate), PodcastTimeline(timed))
  }

  /** One TTS request for a few turns; returns raw PCM and its sample rate. */
  /**
   * Gives each speaker of the script its voice: by name when the script uses the expected names,
   * otherwise in order of appearance.
   */
  private fun assignVoices(names: List<String>, voices: PodcastVoices): List<PodcastSpeaker> {
    val byName = voices.speakers.associateBy { it.name.lowercase() }
    val unused = voices.speakers.filter { it.name.lowercase() !in names.map(String::lowercase) }.toMutableList()
    val assigned = names.map { name ->
      byName[name.lowercase()]?.let { PodcastSpeaker(name, it.voice) }
        ?: PodcastSpeaker(name, unused.removeAt(0).voice)
    }
    // Multi-speaker TTS needs exactly two voices, even if the script only has one speaker.
    return (assigned + unused).take(2)
  }

  /** Who reads a chunk: two named speakers, or one narrator. */
  private sealed interface Voicing {
    class Dialogue(val speakers: List<PodcastSpeaker>) : Voicing
    class Narrator(val voice: String) : Voicing
  }

  private suspend fun requestChunk(model: String, chunk: List<DialogueTurn>, voicing: Voicing, apiKey: String): Pair<ByteArray, Int> {
    val url = "https://generativelanguage.googleapis.com/v1beta/interactions"
    // Interactions API. Two voices: every turn is its own text part tagged with its speaker
    // (speech_metadata), and speech_config is an object listing both. One voice: a single text part and
    // speech_config is an array of one voice. A "Name: line" prompt is rejected either way.
    val parts = JSONArray()
    val speechConfig: Any = when (voicing) {
      is Voicing.Dialogue -> {
        chunk.forEach { turn ->
          parts.put(
            JSONObject()
              .put("type", "text")
              .put("text", turn.text)
              .put("annotations", JSONArray().put(JSONObject().put("type", "speech_metadata").put("speaker", turn.speaker)))
          )
        }
        val speakerConfigs = JSONArray()
        voicing.speakers.forEach { speakerConfigs.put(JSONObject().put("speaker", it.name).put("voice", it.voice)) }
        // No "mode": the API has rejected speech_config.mode with a 400 since late October 2026.
        JSONObject().put("speakers", speakerConfigs)
      }
      is Voicing.Narrator -> {
        parts.put(
          JSONObject()
            .put("type", "text")
            .put("text", chunk.joinToString("\n\n") { it.text })
            .put("annotations", JSONArray().put(JSONObject().put("type", "speech_metadata").put("style", NARRATOR_STYLE)))
        )
        JSONArray().put(JSONObject().put("voice", voicing.voice))
      }
    }

    val body = JSONObject().apply {
      put("model", model)
      put("input", JSONArray().put(JSONObject().put("type", "user_input").put("content", parts)))
      put(
        "response_format",
        JSONObject().put("type", "audio").put("mime_type", "audio/l16").put("sample_rate", DEFAULT_SAMPLE_RATE_HZ)
      )
      put(
        "generation_config",
        JSONObject().put("speech_config", speechConfig)
      )
    }

    val call = client.newCall(
      Request.Builder().url(url).header(GeminiHttp.API_KEY_HEADER, apiKey).post(body.toString().toRequestBody(jsonMediaType)).build()
    )
    val handle = currentCoroutineContext()[Job]?.invokeOnCompletion { call.cancel() }
    try {
      val responseText = call.execute().use { response ->
        if (!response.isSuccessful) throw GeminiHttp.errorFrom(response)
        response.body?.string().orEmpty()
      }
      return extractAudio(responseText) ?: throw GeminiException(GeminiErrorKind.EMPTY)
    } finally {
      handle?.dispose()
    }
  }

  /** Returns raw PCM bytes plus the sample rate (24 kHz mono 16-bit unless a WAV header says otherwise). */
  private fun extractAudio(raw: String): Pair<ByteArray, Int>? {
    val steps = JSONObject(raw).optJSONArray("steps") ?: return null
    for (i in 0 until steps.length()) {
      val content = steps.getJSONObject(i).optJSONArray("content") ?: continue
      for (j in 0 until content.length()) {
        val item = content.getJSONObject(j)
        if (item.optString("type") != "audio") continue
        val base64Data = item.optString("data").takeIf { it.isNotBlank() } ?: continue
        var pcm = Base64.decode(base64Data, Base64.DEFAULT)
        var sampleRate = DEFAULT_SAMPLE_RATE_HZ
        // The server may answer with WAV even when raw L16 was asked for: drop the header.
        if (pcm.size > 44 && String(pcm, 0, 4, Charsets.US_ASCII) == "RIFF") {
          sampleRate = ByteBuffer.wrap(pcm, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int
          pcm = pcm.copyOfRange(44, pcm.size)
        }
        return pcm to sampleRate
      }
    }
    return null
  }

  /** Wraps raw 16-bit PCM in a minimal 44-byte WAV header so MediaPlayer can play it directly. */
  private fun pcmToWav(pcm: ByteArray, sampleRate: Int): ByteArray {
    val byteRate = sampleRate * CHANNELS * BITS_PER_SAMPLE / 8
    val blockAlign = CHANNELS * BITS_PER_SAMPLE / 8
    val dataSize = pcm.size
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
      put("RIFF".toByteArray())
      putInt(36 + dataSize)
      put("WAVE".toByteArray())
      put("fmt ".toByteArray())
      putInt(16) // PCM fmt chunk size
      putShort(1) // audio format = PCM
      putShort(CHANNELS.toShort())
      putInt(sampleRate)
      putInt(byteRate)
      putShort(blockAlign.toShort())
      putShort(BITS_PER_SAMPLE.toShort())
      put("data".toByteArray())
      putInt(dataSize)
    }.array()
    return header + pcm
  }
}
