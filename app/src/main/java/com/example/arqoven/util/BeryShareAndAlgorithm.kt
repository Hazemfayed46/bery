package com.example.arqoven.util

import android.util.Base64
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.PublicProfileDoc
import java.nio.charset.StandardCharsets
import kotlin.random.Random
import org.json.JSONArray
import org.json.JSONObject

object BeryShareLinks {
  const val VAYVAL_BASE_URL = "https://vayval.xo.je/"

  fun buildPostShareUrl(post: ArqPost): String {
    val targetId = post.parentId ?: post.id
    val json =
      JSONObject().apply {
        put("kind", "post")
        put("id", targetId)
        put("author", post.authorName)
        put("country", post.country.orEmpty())
        put("subject", post.subject.take(160))
        put("content", post.content.take(1200))
        put("reactions", post.reactionsCount)
        put("replies", post.repliesCount)
        put("ts", post.createdAtMillis)
        val hasAudio = post.media.any { it.type == "audio" }
        val imgCount = post.media.count { it.type == "image" }
        put("imgCount", imgCount)
        put("hasAudio", hasAudio)
        val httpImages =
          post.media
            .filter { it.type == "image" && (it.url.startsWith("http://") || it.url.startsWith("https://")) }
            .take(4)
            .map { it.url }
        if (httpImages.isNotEmpty()) {
          put("images", JSONArray(httpImages))
        }
      }
    val encoded = encodeBase64Url(json.toString())
    return "${VAYVAL_BASE_URL}?post=${UriCodec.encode(targetId)}#data=$encoded"
  }

  fun buildProfileShareUrl(
    userId: String,
    fullName: String,
    username: String?,
    postsCount: Int,
    repliesCount: Int,
    totalReactions: Int,
    country: String? = null,
    recentPosts: List<ArqPost> = emptyList(),
  ): String {
    val json =
      JSONObject().apply {
        put("kind", "profile")
        put("id", userId)
        put("name", fullName.take(60))
        if (!username.isNullOrBlank()) put("username", username.take(30))
        put("country", country.orEmpty())
        put("posts", postsCount)
        put("replies", repliesCount)
        put("reactions", totalReactions)
        val items = JSONArray()
        recentPosts.take(6).forEach { p ->
          items.put(
            JSONObject().apply {
              put("id", p.id)
              put("subject", p.subject.take(120))
              put("content", p.content.take(260))
              put("reactions", p.reactionsCount)
              put("replies", p.repliesCount)
              put("ts", p.createdAtMillis)
            },
          )
        }
        if (items.length() > 0) put("recent", items)
      }
    val encoded = encodeBase64Url(json.toString())
    return "${VAYVAL_BASE_URL}?user=${UriCodec.encode(userId)}#data=$encoded"
  }

  fun buildProfileShareUrl(profile: PublicProfileDoc, recentPosts: List<ArqPost> = emptyList()): String =
    buildProfileShareUrl(
      userId = profile.userId,
      fullName = profile.displayName,
      username = null,
      postsCount = maxOf(profile.postsCount, recentPosts.size),
      repliesCount = profile.repliesCount,
      totalReactions = profile.totalReactions,
      country = profile.country,
      recentPosts = recentPosts,
    )

  private fun encodeBase64Url(raw: String): String {
    val bytes = raw.toByteArray(StandardCharsets.UTF_8)
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
  }

  private object UriCodec {
    fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")
  }
}

/**
 * Unified single "لك" algorithm combining ALL discovery & affinity signals:
 * - 50% Priority Pool: Endorsed (مؤيد), Circle (الدائرة), frequent interaction,
 *   and long dwell/watch time (المشاهدة الطويلة).
 * - 50% Suggestions Pool: Random discovery + 90/10 country & neighbor/global blend.
 * - Dynamic shuffle seeded on EVERY refresh so posts always change and never stay static.
 */
object BeryForYouAlgorithm {

  fun buildUnifiedFeed(
    allPosts: List<ArqPost>,
    currentUserId: String,
    activeCountry: String?,
    subscribedUids: Set<String>,
    circleUids: Set<String>,
    interactionScores: Map<String, Int>,
    watchSecondsByAuthor: Map<String, Long>,
    refreshSeed: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<ArqPost> {
    if (allPosts.isEmpty()) return emptyList()
    val rng = Random(refreshSeed)

    // 1. Apply 90% local country / 10% neighbor & major news blending first
    val blended =
      ArqRanking.blendCountryAndNeighborPosts(
        allItems = allPosts,
        activeCountry = activeCountry,
        countryOf = { it.country },
        isAlwaysIncluded = {
          it.authorUid == currentUserId ||
            it.authorUid in subscribedUids ||
            it.authorUid in circleUids
        },
        isMajorNews = { (it.reactionsCount + it.repliesCount * 3) >= 20 },
        engagementOf = { it.reactionsCount * 3.0 + it.repliesCount * 5.0 },
      )

    // 2. Compute hybrid Instagram-style weighted priority + random factor for EVERY post
    //    No static ordering: every refresh generates a new random seed so posts always change!
    val priorityScored = mutableListOf<Pair<ArqPost, Double>>()
    val suggestedScored = mutableListOf<Pair<ArqPost, Double>>()

    blended.forEach { post ->
      val isEndorsed = post.authorUid in subscribedUids
      val isCircle = post.authorUid in circleUids
      val interCount = interactionScores[post.authorUid] ?: 0
      val watchSec = watchSecondsByAuthor[post.authorUid] ?: 0L
      val isMine = post.authorUid == currentUserId

      val ageHours = ((nowMillis - post.createdAtMillis).coerceAtLeast(0L)) / 3_600_000.0
      val freshness = 1.0 / Math.pow(ageHours + 2.0, 0.50)
      val engagement = post.reactionsCount * 1.4 + post.repliesCount * 2.6

      val hasAffinity = isEndorsed || isCircle || interCount >= 1 || watchSec >= 8L || isMine
      if (hasAffinity) {
        // Ratios inside Priority pool: Endorsed (~38%), Circle (~24%), Interaction (~18%), Long Watch (~20%)
        val affinityBase =
          (if (isEndorsed) 38.0 else 0.0) +
            (if (isCircle) 24.0 else 0.0) +
            (if (isMine) 14.0 else 0.0) +
            (interCount.coerceAtMost(20) * 1.8) +
            ((watchSec.coerceAtMost(300L)) * 0.14) +
            (freshness * 18.0) +
            (engagement * 0.45)
        // Heavy multiplicative + additive randomness so priority authors rotate organically every refresh
        val hybridScore = affinityBase * rng.nextDouble(0.55, 1.45) + rng.nextDouble(0.0, 42.0)
        priorityScored.add(post to hybridScore)
      } else {
        // Discovery / random pool blends engagement momentum with full randomness
        val discoveryScore = (freshness * 16.0) + (engagement * 0.4) + rng.nextDouble(0.0, 100.0)
        suggestedScored.add(post to discoveryScore)
      }
    }

    val priorityList = priorityScored.sortedByDescending { it.second }.map { it.first }
    val suggestionsList = suggestedScored.sortedByDescending { it.second }.map { it.first }

    if (priorityList.isEmpty()) {
      return ArqRanking.diversifyByAuthor(suggestionsList.ifEmpty { blended.shuffled(rng) }) { it.authorUid }
    }
    if (suggestionsList.isEmpty()) {
      return ArqRanking.diversifyByAuthor(priorityList.shuffled(rng)) { it.authorUid }
    }

    // 3. Probabilistic ~50% Priority / ~50% Random Discovery interleave (Instagram-style hybrid flow)
    val result = mutableListOf<ArqPost>()
    var pi = 0
    var si = 0
    while (pi < priorityList.size || si < suggestionsList.size) {
      val pickPriority =
        when {
          pi >= priorityList.size -> false
          si >= suggestionsList.size -> true
          else -> rng.nextDouble() < 0.50
        }
      if (pickPriority) {
        result.add(priorityList[pi++])
      } else {
        result.add(suggestionsList[si++])
      }
    }
    return ArqRanking.diversifyByAuthor(result) { it.authorUid }
  }
}
