package com.example

import com.example.arqoven.util.ArqRanking
import com.example.arqoven.util.ArqRegions
import com.example.arqoven.util.ArqTextUtils
import com.example.arqoven.util.THIRTY_DAYS_MILLIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArqLogicTest {

  @Test
  fun normalizeForSearch_handlesArabicVariantsAndTashkeel() {
    assertEquals("احمد", ArqRanking.normalizeForSearch("أَحْمَد"))
    assertEquals("مدرسه", ArqRanking.normalizeForSearch("مدرسة"))
    assertEquals("علي", ArqRanking.normalizeForSearch("على"))
  }

  @Test
  fun unicodeLevenshtein_worksAccuratelyOnArabic() {
    assertEquals(0, ArqRanking.unicodeLevenshtein("مرحبا", "مرحبا"))
    assertEquals(1, ArqRanking.unicodeLevenshtein("مرحبا", "مرحبه"))
    assertEquals(0, ArqRanking.fuzzyRankScore(listOf("تجربة تقنية في أرقوفن"), "ارقوفن"))
    assertTrue(ArqRanking.fuzzyRankScore(listOf("تطوير تطبيقات الأندرويد"), "تطوبر") <= 1)
  }

  @Test
  fun computeScore_boostsSubscribedAndSameCountry() {
    val now = 1_700_000_000_000L
    val base =
      ArqRanking.computeScore(
        postId = "abc123",
        createdAtMillis = now - 3_600_000L,
        reactionsCount = 2,
        repliesCount = 1,
        authorUid = "u1",
        authorCountry = "US",
        subscribedUids = emptySet(),
        myCountry = "SA",
        nowMillis = now,
      )
    val boosted =
      ArqRanking.computeScore(
        postId = "abc123",
        createdAtMillis = now - 3_600_000L,
        reactionsCount = 2,
        repliesCount = 1,
        authorUid = "u1",
        authorCountry = "SA",
        subscribedUids = setOf("u1"),
        myCountry = "SA",
        nowMillis = now,
      )
    assertTrue(boosted - base >= 89.0)
  }

  @Test
  fun renameCooldown_calculatesDaysLeftCorrectly() {
    val now = 1_700_000_000_000L
    assertEquals(0, ArqTextUtils.daysLeftForRename(0L, now))
    assertEquals(0, ArqTextUtils.daysLeftForRename(now - THIRTY_DAYS_MILLIS - 1000L, now))
    assertEquals(10, ArqTextUtils.daysLeftForRename(now - (20L * 86_400_000L), now))
  }

  @Test
  fun sha256Hex_producesConsistentValidIdForArabicNames() {
    val hash1 = ArqTextUtils.sha256Hex("أحمد علي")
    val hash2 = ArqTextUtils.sha256Hex("احمد على")
    assertEquals(hash1, hash2)
    assertEquals(64, hash1.length)
    assertTrue(hash1.matches(Regex("^[a-f0-9]+$")))
  }

  @Test
  fun regions_andFlagEmoji_workCorrectly() {
    assertEquals("ARAB", ArqRegions.getRegion("SA"))
    assertEquals("EU", ArqRegions.getRegion("de"))
    assertEquals("🇸🇦", ArqRegions.countryFlagEmoji("SA"))
  }

  @Test
  fun urlExtractor_andPlatformClassifier_safeAndAccurate() {
    val urls = ArqTextUtils.extractUrls("شاهد هذا https://youtu.be/xyz123 وتابعه على https://github.com/test.")
    assertEquals(2, urls.size)
    assertEquals("YouTube", ArqTextUtils.classifyPlatform(urls[0]).name)
    assertEquals("GitHub", ArqTextUtils.classifyPlatform(urls[1]).name)
  }

  @Test
  fun computePostLayoutAndSize_matchesOriginalPhpRules() {
    val longPost = ArqRanking.computePostLayoutAndSize("p1", textLength = 1000, visualCount = 0)
    assertEquals("l", longPost.second)

    val multiMedia = ArqRanking.computePostLayoutAndSize("p2", textLength = 50, visualCount = 4)
    assertEquals("l", multiMedia.second)

    val wideImage = ArqRanking.computePostLayoutAndSize("p3", textLength = 120, visualCount = 1, aspectRatio = 1.8f)
    assertEquals("l", wideImage.second)

    val shortText = ArqRanking.computePostLayoutAndSize("p4", textLength = 20, visualCount = 0)
    assertTrue(shortText.second == "xs" || shortText.second == "s")
  }

  @Test
  fun formatFullDateArabic_matchesPhpFormat() {
    val millis = 1_700_000_000_000L
    val formatted = ArqTextUtils.formatFullDateArabic(millis)
    assertTrue(
      "Expected dd/MM/yy(اليوم)HH:mm:ss but got: $formatted",
      formatted.matches(Regex("""^\d{2}/\d{2}/\d{2}\([^\)]+\)\d{2}:\d{2}:\d{2}$""")),
    )
    assertEquals("", ArqTextUtils.formatFullDateArabic(0L))
  }

  @Test
  fun computeScore_discoveryBoostStaysWithinZeroToThirty() {
    val now = 1_700_000_000_000L
    val scoreA =
      ArqRanking.computeScore(
        postId = "alpha_post",
        createdAtMillis = now,
        reactionsCount = 0,
        repliesCount = 0,
        authorUid = "u1",
        authorCountry = null,
        subscribedUids = emptySet(),
        myCountry = null,
        nowMillis = now,
      )
    val scoreB =
      ArqRanking.computeScore(
        postId = "zeta_post_999",
        createdAtMillis = now,
        reactionsCount = 0,
        repliesCount = 0,
        authorUid = "u1",
        authorCountry = null,
        subscribedUids = emptySet(),
        myCountry = null,
        nowMillis = now,
      )
    assertTrue(scoreA in 0.0..30.0)
    assertTrue(scoreB in 0.0..30.0)
  }

  @Test
  fun computeForYouScore_boostsFriendsCircleAndMedia() {
    val now = 1_700_000_000_000L
    val plain =
      ArqRanking.computeForYouScore(
        postId = "post_same",
        createdAtMillis = now - 7_200_000L,
        reactionsCount = 3,
        repliesCount = 1,
        hasVisualMedia = false,
        hasAudioMedia = false,
        authorUid = "stranger",
        subscribedUids = setOf("friend"),
        circleUids = setOf("circle_member"),
        nowMillis = now,
      )
    val circle =
      ArqRanking.computeForYouScore(
        postId = "post_same",
        createdAtMillis = now - 7_200_000L,
        reactionsCount = 3,
        repliesCount = 1,
        hasVisualMedia = true,
        hasAudioMedia = false,
        authorUid = "circle_member",
        subscribedUids = setOf("friend"),
        circleUids = setOf("circle_member"),
        nowMillis = now,
      )
    val friend =
      ArqRanking.computeForYouScore(
        postId = "post_same",
        createdAtMillis = now - 7_200_000L,
        reactionsCount = 3,
        repliesCount = 1,
        hasVisualMedia = true,
        hasAudioMedia = true,
        authorUid = "friend",
        subscribedUids = setOf("friend"),
        circleUids = setOf("circle_member"),
        nowMillis = now,
      )
    assertTrue(circle > plain + 30.0)
    assertTrue(friend > circle + 15.0)
  }

  @Test
  fun computeCircleScore_ranksSubscribedAboveCircleAboveOthers() {
    val now = 1_700_000_000_000L
    val sub =
      ArqRanking.computeCircleScore(now, 0, 0, "u_sub", "me", setOf("u_sub"), setOf("u_cir"), now)
    val cir =
      ArqRanking.computeCircleScore(now, 0, 0, "u_cir", "me", setOf("u_sub"), setOf("u_cir"), now)
    val other =
      ArqRanking.computeCircleScore(now, 0, 0, "u_other", "me", setOf("u_sub"), setOf("u_cir"), now)
    assertTrue(sub > cir)
    assertTrue(cir > other)
  }

  @Test
  fun diversifyByAuthor_avoidsConsecutiveSameAuthorWhenPossible() {
    val items = listOf("a1", "a2", "a3", "b1", "c1")
    val diversified = ArqRanking.diversifyByAuthor(items) { it.first().toString() }
    assertEquals(items.size, diversified.size)
    for (i in 0 until diversified.lastIndex) {
      assertTrue(
        "Expected adjacent authors to differ in $diversified",
        diversified[i].first() != diversified[i + 1].first(),
      )
    }
  }

  @Test
  fun shuffleWithSeed_isDeterministicForSameSeedAndChangesAcrossSeeds() {
    val items = (1..20).toList()
    assertEquals(ArqRanking.shuffleWithSeed(items, 42L), ArqRanking.shuffleWithSeed(items, 42L))
    assertTrue(ArqRanking.shuffleWithSeed(items, 42L) != ArqRanking.shuffleWithSeed(items, 99L))
  }

  @Test
  fun globalCountries_andSeedPosts_coverMultipleCountries() {
    val countries = com.example.arqoven.data.BerySeedPosts.buildSeedPosts().mapNotNull { it.country }.toSet()
    assertTrue(countries.size >= 5)
    assertTrue(com.example.arqoven.data.ARQ_COUNTRY_OPTIONS.any { it.code == "ALL" })
    assertTrue(com.example.arqoven.data.ARQ_COUNTRY_OPTIONS.any { it.code == "JP" })
    assertTrue(com.example.arqoven.data.ARQ_COUNTRY_OPTIONS.any { it.code == "US" })
  }

  @Test
  fun neighborDetection_andTenPercentFeedBlend_workAccurately() {
    assertTrue(ArqRegions.areNeighbors("EG", "SA"))
    assertTrue(ArqRegions.areNeighbors("US", "CA"))
    assertTrue(!ArqRegions.areNeighbors("EG", "EG"))

    data class Item(val id: String, val country: String, val score: Double, val major: Boolean = false)

    val local = (1..18).map { Item("eg_$it", "EG", 10.0) }
    val neighbors = listOf(Item("sa_1", "SA", 50.0), Item("ae_1", "AE", 40.0), Item("jp_news", "JP", 120.0, major = true))
    val blended =
      ArqRanking.blendCountryAndNeighborPosts(
        allItems = local + neighbors,
        activeCountry = "EG",
        countryOf = { it.country },
        isMajorNews = { it.major },
        engagementOf = { it.score },
      )
    // 18 local + floor(18 / 9) = 2 neighbor/major posts (~10% of feed)
    assertEquals(20, blended.size)
    assertEquals(18, blended.count { it.country == "EG" })
    assertEquals(2, blended.count { it.country != "EG" })
  }
}
