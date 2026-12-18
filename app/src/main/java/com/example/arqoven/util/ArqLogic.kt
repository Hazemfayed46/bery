package com.example.arqoven.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.TextPrimary
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L
const val ARQ_URL_TAG = "ARQ_URL"

object ArqRegions {
  private val regions: Map<String, Set<String>> =
    mapOf(
      "ARAB" to
        setOf(
          "SA", "AE", "EG", "IQ", "JO", "KW", "QA", "BH", "OM", "YE",
          "SY", "LB", "PS", "SD", "LY", "TN", "DZ", "MA", "MR", "SO", "DJ", "KM",
        ),
      "EU" to
        setOf(
          "DE", "FR", "ES", "IT", "NL", "BE", "AT", "PT", "GR", "IE",
          "PL", "SE", "DK", "FI", "CZ", "RO", "HU", "BG", "HR",
        ),
      "NORDIC" to setOf("SE", "NO", "DK", "FI", "IS"),
      "LATAM" to
        setOf(
          "MX", "BR", "AR", "CO", "CL", "PE", "VE", "EC", "UY", "PY", "BO", "CR", "PA", "DO", "GT",
        ),
    )

  private val neighborGroups: Map<String, Set<String>> =
    mapOf(
      "SA" to setOf("AE", "KW", "QA", "BH", "OM", "EG", "JO", "IQ", "YE"),
      "EG" to setOf("SA", "AE", "SD", "LY", "JO", "PS", "MA", "LB"),
      "AE" to setOf("SA", "OM", "QA", "BH", "KW", "EG", "JO"),
      "MA" to setOf("DZ", "TN", "EG", "ES", "FR"),
      "US" to setOf("CA", "MX", "GB"),
      "CA" to setOf("US", "GB", "FR"),
      "GB" to setOf("IE", "FR", "DE", "US", "CA"),
      "DE" to setOf("FR", "AT", "NL", "PL", "GB", "ES"),
      "FR" to setOf("DE", "ES", "IT", "BE", "GB", "MA"),
      "ES" to setOf("FR", "PT", "MA", "BR"),
      "JP" to setOf("KR", "IN", "US"),
      "KR" to setOf("JP", "IN", "US"),
      "TR" to setOf("DE", "SA", "EG", "AE", "FR"),
      "BR" to setOf("ES", "US", "MX"),
      "IN" to setOf("AE", "SA", "JP", "KR", "GB"),
    )

  fun getRegion(countryCode: String?): String? {
    val code = countryCode?.trim()?.uppercase(Locale.ROOT) ?: return null
    return regions.entries.firstOrNull { code in it.value }?.key
  }

  fun areNeighbors(countryA: String?, countryB: String?): Boolean {
    val a = countryA?.trim()?.uppercase(Locale.ROOT) ?: return false
    val b = countryB?.trim()?.uppercase(Locale.ROOT) ?: return false
    if (a == b || a.length != 2 || b.length != 2) return false
    if (neighborGroups[a]?.contains(b) == true || neighborGroups[b]?.contains(a) == true) return true
    val regA = getRegion(a)
    val regB = getRegion(b)
    return regA != null && regA == regB
  }

  fun countryFlagEmoji(countryCode: String?): String {
    val code = countryCode?.trim()?.uppercase(Locale.ROOT) ?: return ""
    if (code.length != 2 || !code.all { it in 'A'..'Z' }) return code
    val first = Character.codePointAt(code, 0) - 0x41 + 0x1F1E6
    val second = Character.codePointAt(code, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
  }
}

object ArqRanking {
  /**
   * Builds each country's feed from its local content + up to 10% content from
   * neighboring countries or major high-engagement news.
   */
  fun <T> blendCountryAndNeighborPosts(
    allItems: List<T>,
    activeCountry: String?,
    countryOf: (T) -> String?,
    isAlwaysIncluded: (T) -> Boolean = { false },
    isMajorNews: (T) -> Boolean,
    engagementOf: (T) -> Double,
  ): List<T> {
    val target = activeCountry?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 } ?: return allItems
    val localItems = allItems.filter { isAlwaysIncluded(it) || countryOf(it).equals(target, ignoreCase = true) }
    val outsideItems = allItems.filter { !isAlwaysIncluded(it) && !countryOf(it).equals(target, ignoreCase = true) }
    if (outsideItems.isEmpty()) return localItems

    val neighborOrMajor =
      outsideItems
        .filter { isMajorNews(it) || ArqRegions.areNeighbors(target, countryOf(it)) }
        .sortedByDescending { item ->
          val neighborBonus = if (ArqRegions.areNeighbors(target, countryOf(item))) 40.0 else 0.0
          val majorBonus = if (isMajorNews(item)) 25.0 else 0.0
          neighborBonus + majorBonus + engagementOf(item)
        }
        .ifEmpty { outsideItems.sortedByDescending(engagementOf) }

    if (localItems.isEmpty()) {
      return neighborOrMajor
    }
    // 10% neighbor/major-news share -> ~1 external post per 9 local posts (minimum 1 if available)
    val externalQuota = (localItems.size / 9).coerceAtLeast(1)
    return localItems + neighborOrMajor.take(externalQuota)
  }
  /**
   * Upgraded smart feed ranking score matching ARQOVEN's algorithm
   * with deterministic per-post jitter so scrolling never jumps unpredictably.
   */
  fun computeScore(
    postId: String,
    createdAtMillis: Long,
    reactionsCount: Int,
    repliesCount: Int,
    authorUid: String,
    authorCountry: String?,
    subscribedUids: Set<String>,
    myCountry: String?,
    nowMillis: Long = System.currentTimeMillis(),
  ): Double {
    val ageHours = ((nowMillis - createdAtMillis).coerceAtLeast(0L)) / 3_600_000.0
    val recency = -ageHours * 1.2
    val interactions = (reactionsCount.toDouble() + repliesCount.toDouble() * 4.0) * 3.0
    val subBoost = if (authorUid in subscribedUids) 50.0 else 0.0
    val myRegion = ArqRegions.getRegion(myCountry)
    val geoBoost =
      when {
        !myCountry.isNullOrBlank() && authorCountry.equals(myCountry, ignoreCase = true) -> 40.0
        myRegion != null && ArqRegions.getRegion(authorCountry) == myRegion -> 12.0
        else -> 0.0
      }
    // Deterministic 0..30 discovery boost matching original PHP mt_rand(0,3000)/100.0
    val hash = (postId.hashCode() and 0x7FFFFFFF) % 3000
    val discovery = hash / 100.0
    return recency + interactions + subBoost + geoBoost + discovery
  }

  /**
   * Instagram-inspired "For You" algorithm:
   * - Time-decay engagement velocity (flames + weighted replies)
   * - Direct following & 2nd-degree circle affinity
   * - Media richness boost (visual posts stand out naturally)
   * - Subtle deterministic discovery jitter so fresh content surfaces
   */
  fun computeForYouScore(
    postId: String,
    createdAtMillis: Long,
    reactionsCount: Int,
    repliesCount: Int,
    hasVisualMedia: Boolean,
    hasAudioMedia: Boolean,
    authorUid: String,
    subscribedUids: Set<String>,
    circleUids: Set<String>,
    nowMillis: Long = System.currentTimeMillis(),
  ): Double {
    val ageHours = ((nowMillis - createdAtMillis).coerceAtLeast(0L)) / 3_600_000.0
    val engagement = reactionsCount.toDouble() * 2.5 + repliesCount.toDouble() * 6.0
    // Gravity time decay (Hacker News / Instagram-style velocity)
    val velocity = (engagement + 2.0) / Math.pow(ageHours + 2.0, 0.85) * 18.0
    val friendAffinity =
      when {
        authorUid in subscribedUids -> 38.0
        authorUid in circleUids -> 22.0
        else -> 0.0
      }
    val mediaBoost = (if (hasVisualMedia) 12.0 else 0.0) + (if (hasAudioMedia) 5.0 else 0.0)
    val discovery = ((postId.hashCode() and 0x7FFFFFFF) % 1800) / 100.0 // 0..18
    return velocity + friendAffinity + mediaBoost + discovery
  }

  /**
   * Friends & Circle algorithm: prioritizes people you follow and authors active
   * in the same threads you participate in (your inner circle).
   */
  fun computeCircleScore(
    createdAtMillis: Long,
    reactionsCount: Int,
    repliesCount: Int,
    authorUid: String,
    currentUserId: String,
    subscribedUids: Set<String>,
    circleUids: Set<String>,
    nowMillis: Long = System.currentTimeMillis(),
  ): Double {
    val ageHours = ((nowMillis - createdAtMillis).coerceAtLeast(0L)) / 3_600_000.0
    val tier =
      when {
        authorUid in subscribedUids -> 200.0
        authorUid in circleUids -> 120.0
        authorUid == currentUserId -> 90.0
        else -> 0.0
      }
    val freshness = -ageHours * 1.1
    val interactions = reactionsCount * 1.5 + repliesCount * 3.0
    return tier + freshness + interactions
  }

  /**
   * Anti-clustering diversity pass (like Instagram feed interleaving):
   * avoids showing 2 consecutive posts from the same author when alternatives exist.
   */
  fun <T> diversifyByAuthor(items: List<T>, authorOf: (T) -> String): List<T> {
    if (items.size <= 2) return items
    val remaining = items.toMutableList()
    val result = ArrayList<T>(items.size)
    while (remaining.isNotEmpty()) {
      val lastAuthor = result.lastOrNull()?.let(authorOf)
      val pickIdx =
        if (lastAuthor == null) 0
        else remaining.indexOfFirst { authorOf(it) != lastAuthor }.takeIf { it >= 0 } ?: 0
      result.add(remaining.removeAt(pickIdx))
    }
    return result
  }

  /**
   * Deterministic session-seeded shuffle for the Random Discovery feed tab.
   */
  fun <T> shuffleWithSeed(items: List<T>, seed: Long): List<T> =
    items.shuffled(kotlin.random.Random(seed))

  /**
   * Restores the original PHP smart layout & card size algorithm:
   * layout: "stack" | "side" | "side-rev"
   * size: "xs" | "s" | "m" | "l"
   */
  fun computePostLayoutAndSize(
    postId: String,
    textLength: Int,
    visualCount: Int,
    hasVideo: Boolean = false,
    aspectRatio: Float? = null,
  ): Pair<String, String> {
    var size = "m"
    var layout = "stack"
    when {
      textLength > 900 || visualCount >= 4 -> size = "l"
      visualCount >= 2 -> size = "m"
      visualCount == 1 && hasVideo -> size = "l"
      textLength < 80 && visualCount == 0 -> {
        size = if ((postId.hashCode() and 1) == 0) "xs" else "s"
      }
      visualCount == 1 && aspectRatio != null -> {
        if (aspectRatio > 1.5f) {
          size = "l"
          layout = "side"
        } else if (aspectRatio < 0.75f) {
          size = "s"
        }
      }
    }
    if (visualCount == 1 && textLength < 350) {
      layout = if (((postId.hashCode() ushr 2) and 1) == 0) "side" else "stack"
    }
    return layout to size
  }

  /**
   * Normalizes Arabic & Latin text for accurate fuzzy matching.
   * Fixes the PHP levenshtein() UTF-8 bug on Arabic multi-byte strings!
   */
  fun normalizeForSearch(input: String): String =
    input
      .lowercase(Locale.ROOT)
      .replace(Regex("""[\u064B-\u065F\u0670]"""), "") // strip Arabic tashkeel
      .replace('أ', 'ا')
      .replace('إ', 'ا')
      .replace('آ', 'ا')
      .replace('ة', 'ه')
      .replace('ى', 'ي')
      .trim()

  fun unicodeLevenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    var prev = IntArray(b.length + 1) { it }
    var curr = IntArray(b.length + 1)
    for (i in 1..a.length) {
      curr[0] = i
      for (j in 1..b.length) {
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
      }
      val tmp = prev
      prev = curr
      curr = tmp
    }
    return prev[b.length]
  }

  fun fuzzyRankScore(fields: List<String>, query: String): Int {
    val normQ = normalizeForSearch(query)
    if (normQ.isEmpty()) return 0
    var best = 999
    for (raw in fields) {
      if (raw.isBlank()) continue
      val normText = normalizeForSearch(raw.take(400))
      if (normText.contains(normQ)) return 0
      val words = normText.split(Regex("""\s+""")).filter { it.isNotBlank() }
      for (w in words) {
        val d = unicodeLevenshtein(normQ, w.take(32))
        if (d < best) best = d
      }
    }
    return best
  }
}

data class LinkPlatformInfo(
  val url: String,
  val name: String,
  val badge: String,
  val color: Color,
)

object ArqTextUtils {
  private val urlRegex = Regex("""https?://[^\s<>"']+""")

  fun extractUrls(text: String): List<String> =
    urlRegex.findAll(text).map { it.value.trimEnd('.', ',', ')', ']') }.distinct().toList()

  fun classifyPlatform(url: String): LinkPlatformInfo {
    val lower = url.lowercase(Locale.ROOT)
    return when {
      lower.contains("youtube.com") || lower.contains("youtu.be") ->
        LinkPlatformInfo(url, "YouTube", "▶", Color(0xFFFF0000))
      lower.contains("x.com") || lower.contains("twitter.com") ->
        LinkPlatformInfo(url, "X", "𝕏", Color(0xFF1F242B))
      lower.contains("facebook.com") || lower.contains("fb.watch") ->
        LinkPlatformInfo(url, "Facebook", "f", Color(0xFF1877F2))
      lower.contains("instagram.com") ->
        LinkPlatformInfo(url, "Instagram", "IG", Color(0xFFE1306C))
      lower.contains("tiktok.com") ->
        LinkPlatformInfo(url, "TikTok", "♪", Color(0xFF1E2228))
      lower.contains("telegram") || lower.contains("t.me") ->
        LinkPlatformInfo(url, "Telegram", "✈", Color(0xFF0088CC))
      lower.contains("github.com") ->
        LinkPlatformInfo(url, "GitHub", "GH", Color(0xFF333B48))
      else -> LinkPlatformInfo(url, "Link", "↗", Color(0xFF555555))
    }
  }

  /**
   * Formats bery post content with greentext (>line), highlighted URLs, and safe rendering.
   */
  fun formatRichPostText(text: String): AnnotatedString = buildAnnotatedString {
    val lines = text.split("\n")
    lines.forEachIndexed { idx, line ->
      val isGreentext = line.trimStart().startsWith(">") && !line.trimStart().startsWith(">>")
      var cursor = 0
      val lineStart = length
      for (match in urlRegex.findAll(line)) {
        if (match.range.first > cursor) {
          val before = line.substring(cursor, match.range.first)
          val start = length
          append(before)
          if (!isGreentext) addStyle(SpanStyle(color = TextPrimary), start, length)
        }
        val url = match.value.trimEnd('.', ',', ')', ']')
        val start = length
        append(url)
        addStyle(
          SpanStyle(
            color = ArqAzureLight,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline,
          ),
          start,
          length,
        )
        addStringAnnotation(ARQ_URL_TAG, url, start, length)
        cursor = match.range.first + url.length
      }
      if (cursor < line.length) {
        val tail = line.substring(cursor)
        val start = length
        append(tail)
        if (!isGreentext) addStyle(SpanStyle(color = TextPrimary), start, length)
      }
      if (isGreentext && length > lineStart) {
        addStyle(SpanStyle(color = GreentextLime), lineStart, length)
      }
      if (idx < lines.lastIndex) append("\n")
    }
  }

  fun sha256Hex(raw: String): String {
    val normalized = ArqRanking.normalizeForSearch(raw)
    val bytes = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun formatRelativeTimeArabic(timeMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (timeMillis <= 0L) return "الآن"
    val diffSec = ((nowMillis - timeMillis) / 1000L).coerceAtLeast(0L)
    return when {
      diffSec < 60L -> "الآن"
      diffSec < 3600L -> "${diffSec / 60L} د"
      diffSec < 86400L -> "${diffSec / 3600L} س"
      diffSec < 604800L -> "${diffSec / 86400L} ي"
      else -> SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("ar-EG")).format(Date(timeMillis))
    }
  }

  /**
   * Exact original PHP format: dd/MM/yy(اليوم)HH:mm:ss
   */
  fun formatFullDateArabic(timeMillis: Long): String {
    if (timeMillis <= 0L) return ""
    val cal = java.util.Calendar.getInstance().apply { this.timeInMillis = timeMillis }
    val days = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    val dayName = days[(cal.get(java.util.Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    val dd = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.DAY_OF_MONTH))
    val mm = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.MONTH) + 1)
    val yy = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.YEAR) % 100)
    val hh = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.HOUR_OF_DAY))
    val min = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.MINUTE))
    val ss = String.format(Locale.US, "%02d", cal.get(java.util.Calendar.SECOND))
    return "$dd/$mm/$yy($dayName)$hh:$min:$ss"
  }

  fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "${safe / 60}:${String.format(Locale.US, "%02d", safe % 60)}"
  }

  fun daysLeftForRename(lastChangeMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
    if (lastChangeMillis <= 0L) return 0
    val elapsed = nowMillis - lastChangeMillis
    if (elapsed >= THIRTY_DAYS_MILLIS) return 0
    return kotlin.math.ceil((THIRTY_DAYS_MILLIS - elapsed) / 86_400_000.0).toInt().coerceAtLeast(1)
  }
}
