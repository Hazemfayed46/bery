package com.example.arqoven.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.arqDataStore by preferencesDataStore(name = "arqoven_prefs")

class ArqPreferences(private val context: Context) {
  private object Keys {
    val READING_SCALE = floatPreferencesKey("reading_scale")
    val COUNTRY_CODE = stringPreferencesKey("country_code")
    val FEED_SORT = stringPreferencesKey("feed_sort")
    val FOLLOW_PUSH_ENABLED = booleanPreferencesKey("follow_push_enabled")
    val QUICK_DECK_NOTIF_ENABLED = booleanPreferencesKey("quick_deck_notif_enabled")
    val FLOATING_BUBBLE_ENABLED = booleanPreferencesKey("floating_bubble_enabled")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val PAGE_SIZE = intPreferencesKey("page_size")
    val BOOKMARKED_IDS = stringSetPreferencesKey("bookmarked_ids")
    val SEED_REACTION_IDS = stringSetPreferencesKey("seed_reaction_ids")
    val BLOCKED_USER_IDS = stringSetPreferencesKey("blocked_user_ids")
    val ADS_ENABLED = booleanPreferencesKey("ads_enabled")
    val FEED_COUNTRY = stringPreferencesKey("feed_country")
  }

  val readingScale: Flow<Float> =
    context.arqDataStore.data.map { prefs ->
      (prefs[Keys.READING_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f)
    }

  val countryCode: Flow<String?> =
    context.arqDataStore.data.map { prefs ->
      prefs[Keys.COUNTRY_CODE]?.takeIf { it.isNotBlank() }
    }

  val feedCountry: Flow<String> =
    context.arqDataStore.data.map { prefs ->
      prefs[Keys.FEED_COUNTRY]?.takeIf { it.isNotBlank() } ?: "ALL"
    }

  val feedSort: Flow<ArqFeedSort> =
    context.arqDataStore.data.map { prefs ->
      runCatching { ArqFeedSort.valueOf(prefs[Keys.FEED_SORT] ?: ArqFeedSort.RANKED.name) }
        .getOrDefault(ArqFeedSort.RANKED)
    }

  val followPushEnabled: Flow<Boolean> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.FOLLOW_PUSH_ENABLED] ?: true }

  val quickDeckNotifEnabled: Flow<Boolean> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.QUICK_DECK_NOTIF_ENABLED] ?: false }

  val floatingBubbleEnabled: Flow<Boolean> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.FLOATING_BUBBLE_ENABLED] ?: false }

  val onboardingCompleted: Flow<Boolean> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.ONBOARDING_COMPLETED] ?: false }

  val pageSize: Flow<Int> =
    context.arqDataStore.data.map { prefs ->
      when (val raw = prefs[Keys.PAGE_SIZE] ?: 30) {
        20, 30, 50 -> raw
        else -> 30
      }
    }

  val bookmarkedIds: Flow<Set<String>> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.BOOKMARKED_IDS] ?: emptySet() }

  val seedReactionIds: Flow<Set<String>> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.SEED_REACTION_IDS] ?: emptySet() }

  val blockedUserIds: Flow<Set<String>> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.BLOCKED_USER_IDS] ?: emptySet() }

  val adsEnabled: Flow<Boolean> =
    context.arqDataStore.data.map { prefs -> prefs[Keys.ADS_ENABLED] ?: true }

  suspend fun setReadingScale(scale: Float) {
    context.arqDataStore.edit { it[Keys.READING_SCALE] = scale.coerceIn(0.85f, 1.35f) }
  }

  suspend fun setCountryCode(code: String?) {
    context.arqDataStore.edit { prefs ->
      if (code.isNullOrBlank()) prefs.remove(Keys.COUNTRY_CODE)
      else prefs[Keys.COUNTRY_CODE] = code.trim().uppercase().take(6)
    }
  }

  suspend fun setFeedCountry(code: String) {
    val clean = code.trim().uppercase().ifBlank { "ALL" }.take(6)
    context.arqDataStore.edit { it[Keys.FEED_COUNTRY] = clean }
  }

  suspend fun setFeedSort(sort: ArqFeedSort) {
    context.arqDataStore.edit { it[Keys.FEED_SORT] = sort.name }
  }

  suspend fun setFollowPushEnabled(enabled: Boolean) {
    context.arqDataStore.edit { it[Keys.FOLLOW_PUSH_ENABLED] = enabled }
  }

  suspend fun setQuickDeckNotifEnabled(enabled: Boolean) {
    context.arqDataStore.edit { it[Keys.QUICK_DECK_NOTIF_ENABLED] = enabled }
  }

  suspend fun setFloatingBubbleEnabled(enabled: Boolean) {
    context.arqDataStore.edit { it[Keys.FLOATING_BUBBLE_ENABLED] = enabled }
  }

  suspend fun setOnboardingCompleted(done: Boolean) {
    context.arqDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
  }

  suspend fun setPageSize(size: Int) {
    val safe = when (size) {
      30 -> 30
      50 -> 50
      else -> 20
    }
    context.arqDataStore.edit { it[Keys.PAGE_SIZE] = safe }
  }

  suspend fun toggleBookmark(postId: String): Boolean {
    var nowSaved = false
    context.arqDataStore.edit { prefs ->
      val current = prefs[Keys.BOOKMARKED_IDS]?.toMutableSet() ?: mutableSetOf()
      nowSaved = if (postId in current) {
        current.remove(postId)
        false
      } else {
        current.add(postId)
        true
      }
      prefs[Keys.BOOKMARKED_IDS] = current
    }
    return nowSaved
  }

  suspend fun toggleSeedReaction(postId: String): Boolean {
    var nowReacted = false
    context.arqDataStore.edit { prefs ->
      val current = prefs[Keys.SEED_REACTION_IDS]?.toMutableSet() ?: mutableSetOf()
      nowReacted = if (postId in current) {
        current.remove(postId)
        false
      } else {
        current.add(postId)
        true
      }
      prefs[Keys.SEED_REACTION_IDS] = current
    }
    return nowReacted
  }

  suspend fun toggleBlockUser(targetUid: String): Boolean {
    var nowBlocked = false
    context.arqDataStore.edit { prefs ->
      val current = prefs[Keys.BLOCKED_USER_IDS]?.toMutableSet() ?: mutableSetOf()
      nowBlocked = if (targetUid in current) {
        current.remove(targetUid)
        false
      } else {
        current.add(targetUid)
        true
      }
      prefs[Keys.BLOCKED_USER_IDS] = current
    }
    return nowBlocked
  }
}
