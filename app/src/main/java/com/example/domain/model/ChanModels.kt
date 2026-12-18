package com.example.domain.model

import com.example.data.remote.BoardDto
import com.example.data.remote.PostDto
import com.example.util.ChanHtmlParser
import java.util.Locale

enum class CatalogSortOrder {
  BUMP,
  REPLIES,
  IMAGES,
  NEWEST,
}

data class BoardInfo(
  val code: String,
  val title: String,
  val description: String,
  val isPinned: Boolean = false,
)

data class CatalogThread(
  val no: Long,
  val boardCode: String,
  val subject: String,
  val commentHtml: String,
  val plainPreview: String,
  val author: String,
  val trip: String?,
  val thumbnailUrl: String?,
  val fullMediaUrl: String?,
  val isWebm: Boolean,
  val replies: Int,
  val images: Int,
  val timeSeconds: Long,
  val sticky: Boolean,
  val closed: Boolean,
  val bumpOrder: Int,
)

data class ThreadPost(
  val no: Long,
  val resto: Long,
  val boardCode: String,
  val isOp: Boolean,
  val subject: String,
  val commentHtml: String,
  val author: String,
  val trip: String?,
  val posterId: String?,
  val capcode: String?,
  val countryName: String?,
  val thumbnailUrl: String?,
  val fullMediaUrl: String?,
  val filename: String?,
  val ext: String?,
  val width: Int,
  val height: Int,
  val fileSizeBytes: Long,
  val timeSeconds: Long,
  val nowLabel: String,
  val sticky: Boolean,
  val closed: Boolean,
  val isWebm: Boolean,
  val referencedPostIds: List<Long>,
  val repliedByPostIds: List<Long>,
)

fun BoardDto.toDomain(isPinned: Boolean = false): BoardInfo =
  BoardInfo(
    code = code,
    title = title,
    description = ChanHtmlParser.stripHtmlToPlainText(metaDescription),
    isPinned = isPinned,
  )

fun PostDto.toCatalogThread(boardCode: String, bumpOrder: Int): CatalogThread {
  val cleanSubject = ChanHtmlParser.stripHtmlToPlainText(sub)
  val plainComment = ChanHtmlParser.stripHtmlToPlainText(com)
  val extLower = ext?.lowercase(Locale.ROOT).orEmpty()
  val thumbUrl = tim?.let { "https://i.4cdn.org/$boardCode/${it}s.jpg" }
  val mediaUrl = if (tim != null && ext != null) "https://i.4cdn.org/$boardCode/$tim$ext" else null
  return CatalogThread(
    no = no,
    boardCode = boardCode,
    subject = cleanSubject,
    commentHtml = com.orEmpty(),
    plainPreview = plainComment,
    author = ChanHtmlParser.stripHtmlToPlainText(name).ifBlank { "Anonymous" },
    trip = trip,
    thumbnailUrl = thumbUrl,
    fullMediaUrl = mediaUrl,
    isWebm = extLower == ".webm" || extLower == ".mp4",
    replies = replies,
    images = images,
    timeSeconds = timeSeconds,
    sticky = sticky == 1,
    closed = closed == 1,
    bumpOrder = bumpOrder,
  )
}

fun List<PostDto>.toThreadPosts(boardCode: String): List<ThreadPost> {
  if (isEmpty()) return emptyList()
  val opNo = first().no
  val parsedRefsMap = mutableMapOf<Long, List<Long>>()
  val backlinksMap = mutableMapOf<Long, MutableList<Long>>()

  for (dto in this) {
    val parsed = ChanHtmlParser.parseComment(dto.com, opPostNo = opNo)
    parsedRefsMap[dto.no] = parsed.referencedPostIds
    for (target in parsed.referencedPostIds) {
      backlinksMap.getOrPut(target) { mutableListOf() }.add(dto.no)
    }
  }

  return mapIndexed { index, dto ->
    val extLower = dto.ext?.lowercase(Locale.ROOT).orEmpty()
    val thumbUrl = dto.tim?.let { "https://i.4cdn.org/$boardCode/${it}s.jpg" }
    val mediaUrl =
      if (dto.tim != null && dto.ext != null) {
        "https://i.4cdn.org/$boardCode/${dto.tim}${dto.ext}"
      } else {
        null
      }
    ThreadPost(
      no = dto.no,
      resto = dto.resto,
      boardCode = boardCode,
      isOp = index == 0 || dto.resto == 0L,
      subject = ChanHtmlParser.stripHtmlToPlainText(dto.sub),
      commentHtml = dto.com.orEmpty(),
      author = ChanHtmlParser.stripHtmlToPlainText(dto.name).ifBlank { "Anonymous" },
      trip = dto.trip,
      posterId = dto.posterId,
      capcode = dto.capcode,
      countryName = dto.countryName,
      thumbnailUrl = thumbUrl,
      fullMediaUrl = mediaUrl,
      filename = dto.filename?.let { ChanHtmlParser.decodeHtmlEntities(it) },
      ext = dto.ext,
      width = dto.width,
      height = dto.height,
      fileSizeBytes = dto.fileSize,
      timeSeconds = dto.timeSeconds,
      nowLabel = dto.now,
      sticky = dto.sticky == 1,
      closed = dto.closed == 1,
      isWebm = extLower == ".webm" || extLower == ".mp4",
      referencedPostIds = parsedRefsMap[dto.no].orEmpty(),
      repliedByPostIds = backlinksMap[dto.no]?.distinct().orEmpty(),
    )
  }
}

fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return ""
  return when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
  }
}

fun formatRelativeTime(timeSeconds: Long, nowMillis: Long = System.currentTimeMillis()): String {
  if (timeSeconds <= 0L) return ""
  val diffSec = ((nowMillis / 1000L) - timeSeconds).coerceAtLeast(0L)
  return when {
    diffSec < 60L -> "الآن"
    diffSec < 3600L -> "منذ ${diffSec / 60L} د"
    diffSec < 86400L -> "منذ ${diffSec / 3600L} س"
    else -> "منذ ${diffSec / 86400L} ي"
  }
}

fun buildThreadWebUrl(boardCode: String, threadNo: Long): String =
  "https://boards.4chan.org/$boardCode/thread/$threadNo"
