package com.example.arqoven.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ArqMediaHelper {
  /**
   * Compresses a user-selected image URI into a crisp JPEG data URL small enough
   * to sync cleanly inside Firestore documents (target <= 95 KB base64).
   */
  suspend fun encodeCompressedImageDataUrl(
    context: Context,
    uri: Uri,
    maxDimension: Int = 720,
    targetMaxChars: Int = 115_000,
  ): String? = withContext(Dispatchers.IO) {
    runCatching {
      val originalBytes =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(originalBytes, 0, originalBytes.size, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

      var sampleSize = 1
      val largest = max(bounds.outWidth, bounds.outHeight)
      while (largest / sampleSize > maxDimension * 2) sampleSize *= 2

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded =
        BitmapFactory.decodeByteArray(originalBytes, 0, originalBytes.size, decodeOpts)
          ?: return@runCatching null

      val scale = min(1f, maxDimension.toFloat() / max(decoded.width, decoded.height).toFloat())
      val resized =
        if (scale < 0.99f) {
          Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true,
          ).also { if (it !== decoded) decoded.recycle() }
        } else {
          decoded
        }

      var quality = 76
      var encoded = ""
      while (quality >= 32) {
        val baos = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        encoded = "data:image/jpeg;base64,$b64"
        if (encoded.length <= targetMaxChars) break
        quality -= 10
      }
      resized.recycle()
      encoded.takeIf { it.length <= targetMaxChars }
    }.getOrNull()
  }

  /**
   * Resolves a bundled `res://drawable_name` media reference to an Android drawable resource ID.
   */
  fun resolveDrawableResId(context: Context, source: String?): Int {
    if (source.isNullOrBlank() || !source.startsWith("res://")) return 0
    val name = source.removePrefix("res://").trim()
    if (name.isEmpty()) return 0
    return context.resources.getIdentifier(name, "drawable", context.packageName)
  }

  /**
   * Decodes either a base64 `data:image/...` string into a Bitmap or returns null
   * so Coil can load normal HTTPS URLs. Strips accidental whitespace/newlines first.
   */
  fun decodeDataUrlBitmap(source: String?): Bitmap? {
    if (source.isNullOrBlank() || !source.startsWith("data:image/")) return null
    val commaIdx = source.indexOf(',')
    if (commaIdx <= 0) return null
    return runCatching {
      val cleanB64 = source.substring(commaIdx + 1).replace("\\s+".toRegex(), "")
      val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }

  /**
   * Decodes a preview Bitmap from either `data:image/...` or `res://...` for use inside
   * Android notifications (BigPictureStyle) and the floating overlay bubble.
   */
  fun resolvePreviewBitmap(context: Context, source: String?, maxDimension: Int = 720): Bitmap? {
    if (source.isNullOrBlank()) return null
    val raw =
      when {
        source.startsWith("data:image/") -> decodeDataUrlBitmap(source)
        source.startsWith("res://") -> {
          val resId = resolveDrawableResId(context, source)
          if (resId != 0) runCatching { BitmapFactory.decodeResource(context.resources, resId) }.getOrNull()
          else null
        }
        else -> null
      } ?: return null

    val largest = max(raw.width, raw.height)
    if (largest <= maxDimension) return raw
    val scale = maxDimension.toFloat() / largest.toFloat()
    return runCatching {
      Bitmap.createScaledBitmap(
        raw,
        (raw.width * scale).toInt().coerceAtLeast(1),
        (raw.height * scale).toInt().coerceAtLeast(1),
        true,
      )
    }.getOrDefault(raw)
  }

  /**
   * Encodes a short recorded voice clip (.m4a) into a compact base64 data URL
   * so other users can play it seamlessly across devices.
   */
  suspend fun encodeVoiceDataUrl(file: File, targetMaxChars: Int = 180_000): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        if (!file.exists() || file.length() == 0L) return@runCatching null
        val bytes = file.readBytes()
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val dataUrl = "data:audio/mp4;base64,$b64"
        if (dataUrl.length <= targetMaxChars) dataUrl else null
      }.getOrNull()
    }

  /**
   * Converts a `data:audio/...` URL into a cached playable .m4a file for MediaPlayer.
   */
  suspend fun materializeAudioPath(context: Context, source: String): String? =
    withContext(Dispatchers.IO) {
      if (!source.startsWith("data:audio/")) return@withContext source
      runCatching {
        val commaIdx = source.indexOf(',')
        if (commaIdx <= 0) return@runCatching null
        val dir = File(context.cacheDir, "arq_voice_cache").apply { mkdirs() }
        val file = File(dir, "clip_${source.hashCode()}.m4a")
        if (!file.exists() || file.length() == 0L) {
          val bytes = Base64.decode(source.substring(commaIdx + 1), Base64.DEFAULT)
          file.writeBytes(bytes)
        }
        file.absolutePath
      }.getOrNull()
    }
}

class ArqVoiceRecorder(private val context: Context) {
  private var recorder: MediaRecorder? = null
  private var outputFile: File? = null

  fun start(): File? = runCatching {
    stop()
    val dir = File(context.cacheDir, "arq_voice").apply { mkdirs() }
    val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
    outputFile = file
    val mr =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
      } else {
        @Suppress("DEPRECATION")
        MediaRecorder()
      }
    mr.setAudioSource(MediaRecorder.AudioSource.MIC)
    mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
    mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
    mr.setAudioEncodingBitRate(24_000)
    mr.setAudioSamplingRate(16_000)
    mr.setOutputFile(file.absolutePath)
    mr.prepare()
    mr.start()
    recorder = mr
    file
  }.getOrNull()

  fun stop(): File? {
    val mr = recorder
    recorder = null
    if (mr != null) {
      runCatching { mr.stop() }
      runCatching { mr.release() }
    }
    val f = outputFile
    outputFile = null
    return f?.takeIf { it.exists() && it.length() > 0L }
  }

  fun cancel() {
    val f = stop()
    f?.delete()
  }
}

class ArqAudioPlayer {
  private var player: MediaPlayer? = null
  private var currentPath: String? = null

  fun play(
    filePath: String,
    speed: Float = 1f,
    onPrepared: (durationMs: Int) -> Unit = {},
    onComplete: () -> Unit = {},
  ): Boolean {
    return runCatching {
      if (currentPath != filePath || player == null) {
        release()
        currentPath = filePath
        player =
          MediaPlayer().apply {
            setDataSource(filePath)
            prepare()
            setOnCompletionListener { onComplete() }
          }
      }
      val mp = player ?: return false
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
      }
      onPrepared(mp.duration)
      mp.start()
      true
    }.getOrDefault(false)
  }

  fun pause() {
    runCatching { player?.pause() }
  }

  fun seekTo(positionMs: Int) {
    runCatching { player?.seekTo(positionMs.coerceAtLeast(0)) }
  }

  fun setSpeed(speed: Float) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      runCatching {
        val mp = player ?: return
        mp.playbackParams = mp.playbackParams.setSpeed(speed)
      }
    }
  }

  fun currentPosition(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)

  fun duration(): Int = runCatching { player?.duration ?: 0 }.getOrDefault(0)

  fun isPlaying(): Boolean = runCatching { player?.isPlaying ?: false }.getOrDefault(false)

  fun release() {
    runCatching { player?.release() }
    player = null
    currentPath = null
  }
}
