package com.example.core.data.podcast

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Why exporting a podcast to Downloads failed. */
enum class ExportFailure { MISSING_FILE, CANNOT_CREATE, CANNOT_WRITE }

class ExportException(val failure: ExportFailure) : Exception(failure.name)

/**
 * Podcast WAV files and their word timelines (same name, `.json`). Fresh audio goes to the cache;
 * saving moves it to app storage, which the OS never wipes.
 */
class PodcastStorage internal constructor(private val context: Context) {

  suspend fun writeFresh(wav: ByteArray, timeline: PodcastTimeline): String = withContext(Dispatchers.IO) {
    val file = File(context.cacheDir, "podcast_${System.currentTimeMillis()}.wav")
    file.writeBytes(wav)
    timelineFile(file.absolutePath).writeText(timeline.toJson())
    file.absolutePath
  }

  /** Copies cached audio (and its timeline) into app storage; null when the copy failed. */
  suspend fun persist(cachePath: String): String? = withContext(Dispatchers.IO) {
    runCatching {
      val cacheFile = File(cachePath)
      val destFile = File(context.filesDir, cacheFile.name)
      cacheFile.copyTo(destFile, overwrite = true)
      timelineFile(cachePath).takeIf { it.exists() }?.copyTo(timelineFile(destFile.absolutePath), overwrite = true)
      destFile.absolutePath
    }.getOrNull()
  }

  suspend fun delete(path: String) = withContext(Dispatchers.IO) {
    File(path).delete()
    timelineFile(path).delete()
  }

  /** Timeline stored next to a podcast WAV, if it was synthesized with one. */
  suspend fun timelineFor(audioPath: String): PodcastTimeline? = withContext(Dispatchers.IO) {
    timelineFile(audioPath).takeIf { it.exists() }?.let { PodcastTimeline.fromJson(it.readText()) }
  }

  /**
   * Copies a podcast WAV into the public Download/FrenchGrammarQuest folder via MediaStore, so the
   * user can find, share or move it. minSdk is 31, so this always goes through scoped storage and
   * needs no storage permission.
   */
  suspend fun exportToDownloads(sourcePath: String): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val sourceFile = File(sourcePath)
      if (!sourceFile.exists()) throw ExportException(ExportFailure.MISSING_FILE)
      val resolver = context.contentResolver
      val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
        put(MediaStore.Downloads.MIME_TYPE, "audio/wav")
        put(MediaStore.Downloads.RELATIVE_PATH, "Download/FrenchGrammarQuest")
      }
      val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: throw ExportException(ExportFailure.CANNOT_CREATE)
      resolver.openOutputStream(uri)?.use { out -> sourceFile.inputStream().use { it.copyTo(out) } }
        ?: throw ExportException(ExportFailure.CANNOT_WRITE)
      Unit
    }
  }

  private fun timelineFile(audioPath: String): File {
    val audio = File(audioPath)
    return File(audio.parentFile, audio.nameWithoutExtension + ".json")
  }
}
