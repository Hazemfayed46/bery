package com.example.arqoven.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arqoven.data.ArqActionState
import com.example.arqoven.data.ArqFeedSort
import com.example.arqoven.data.ArqMediaItem
import com.example.arqoven.data.ArqNotificationDoc
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.ArqPostDoc
import com.example.arqoven.data.ArqPreferences
import com.example.arqoven.data.ArqQuotedPost
import com.example.arqoven.data.ArqRepository
import com.example.arqoven.data.ArqSearchField
import com.example.arqoven.data.ArqSearchFilters
import com.example.arqoven.data.ArqSearchOrder
import com.example.arqoven.data.ArqSearchType
import com.example.arqoven.data.ArqSubscriptionDoc
import com.example.arqoven.data.BeryConversationDoc
import com.example.arqoven.data.BeryDirectMessageDoc
import com.example.arqoven.data.BeryReportReason
import com.example.arqoven.data.BerySeedPosts
import com.example.arqoven.data.PublicProfileDoc
import com.example.arqoven.notifications.BeryLiveDeckStore
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.ui.screens.ActiveDmTarget
import com.example.arqoven.util.ArqRanking
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BeryBannerAlert(
  val title: String,
  val postId: String,
  val replyId: String? = null,
)

data class ArqGlobalUiState(
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val errorMessage: String? = null,
  val myProfile: PublicProfileDoc? = null,
  val allProfiles: List<PublicProfileDoc> = emptyList(),
  val topAuthors: List<PublicProfileDoc> = emptyList(),
  val subscriptions: List<ArqSubscriptionDoc> = emptyList(),
  val notifications: List<ArqNotificationDoc> = emptyList(),
  val conversations: List<BeryConversationDoc> = emptyList(),
  val unreadNotificationsCount: Int = 0,
  val feedPosts: List<ArqPost> = emptyList(),
  val allPostsRaw: List<ArqPost> = emptyList(),
  val totalFeedCount: Int = 0,
  val visibleCount: Int = 30,
  val hasMorePosts: Boolean = false,
  val pageSize: Int = 30,
  val feedSort: ArqFeedSort = ArqFeedSort.RANKED,
  val selectedCountry: String = "ALL",
  val readingScale: Float = 1.0f,
  val reactionStates: Map<String, Boolean> = emptyMap(),
  val bookmarkedIds: Set<String> = emptySet(),
  val blockedUserIds: Set<String> = emptySet(),
  val followPushEnabled: Boolean = true,
  val quickDeckNotifEnabled: Boolean = false,
  val floatingBubbleEnabled: Boolean = false,
  val onboardingCompleted: Boolean = true,
  val adsEnabled: Boolean = true,
)

private data class LiveBundle(
  val posts: List<ArqPostDoc>,
  val profiles: List<PublicProfileDoc>,
  val subs: List<ArqSubscriptionDoc>,
  val myProfile: PublicProfileDoc?,
  val notifs: List<ArqNotificationDoc>,
  val conversations: List<BeryConversationDoc>,
)

private data class PrefBundle(
  val scale: Float,
  val followPush: Boolean,
  val quickDeck: Boolean,
  val bubble: Boolean,
  val onboardingDone: Boolean,
  val pageSize: Int,
  val bookmarks: Set<String>,
  val seedReactions: Set<String>,
  val blockedUids: Set<String>,
  val adsEnabled: Boolean,
  val feedCountry: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ArqMainViewModel(
  private val repository: ArqRepository,
  private val preferences: ArqPreferences,
  val currentUserId: String,
  private val appContext: Context? = null,
) : ViewModel() {

  private val _sort = MutableStateFlow(ArqFeedSort.RANKED)
  private val _selectedCountry = MutableStateFlow("ALL")
  private val _reactions = MutableStateFlow<Map<String, Boolean>>(emptyMap())
  private val _searchFilters = MutableStateFlow(ArqSearchFilters())
  val searchFilters: StateFlow<ArqSearchFilters> = _searchFilters.asStateFlow()

  private val _randomSeed = MutableStateFlow(System.currentTimeMillis())
  private val _visibleLimit = MutableStateFlow(30)
  private val _isRefreshing = MutableStateFlow(false)

  private val _actionState = MutableStateFlow<ArqActionState>(ArqActionState.Idle)
  val actionState: StateFlow<ArqActionState> = _actionState.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _bannerAlert = MutableStateFlow<BeryBannerAlert?>(null)
  val bannerAlert: StateFlow<BeryBannerAlert?> = _bannerAlert.asStateFlow()

  private val _activeDmTarget = MutableStateFlow<ActiveDmTarget?>(null)
  val activeDmTarget: StateFlow<ActiveDmTarget?> = _activeDmTarget.asStateFlow()

  private val conversationsFlow =
    repository.observeConversations().catch { e ->
      if (e is CancellationException) throw e
      emit(emptyList())
    }

  val activeMessages: StateFlow<List<BeryDirectMessageDoc>> =
    combine(_activeDmTarget, conversationsFlow) { target, convs ->
      target?.let {
        val cid = repository.conversationIdFor(it.userId)
        if (convs.any { c -> c.id == cid }) cid else null
      }
    }
      .flatMapLatest { existingConvId ->
        if (existingConvId == null) flowOf(emptyList())
        else repository.observeMessages(existingConvId)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  private val checkedReactionIds = mutableSetOf<String>()
  private var initialPostsLoaded = false
  private val seenPostIds = mutableSetOf<String>()
  private var initialNotifsLoaded = false
  private val seenNotifIds = mutableSetOf<String>()

  private val liveBundleFlow =
    combine(
      combine(
        repository.observeAllPosts().catch { e ->
          if (e is CancellationException) throw e
          emit(emptyList())
        },
        repository.observePublicProfiles().catch { e ->
          if (e is CancellationException) throw e
          emit(emptyList())
        },
        repository.observeSubscriptions().catch { e ->
          if (e is CancellationException) throw e
          emit(emptyList())
        },
      ) { posts, profiles, subs -> Triple(posts, profiles, subs) },
      combine(
        repository.observeMyProfile().catch { e ->
          if (e is CancellationException) throw e
          emit(null)
        },
        repository.observeNotifications().catch { e ->
          if (e is CancellationException) throw e
          emit(emptyList())
        },
        conversationsFlow,
      ) { myProf, notifs, convs -> Triple(myProf, notifs, convs) },
    ) { left, right ->
      LiveBundle(
        posts = left.first,
        profiles = left.second,
        subs = left.third,
        myProfile = right.first,
        notifs = right.second,
        conversations = right.third,
      )
    }

  private val prefBundleFlow =
    combine(
      combine(
        preferences.readingScale,
        preferences.followPushEnabled,
        preferences.quickDeckNotifEnabled,
        preferences.floatingBubbleEnabled,
      ) { s, fp, qd, fb -> listOf<Any>(s, fp, qd, fb) },
      combine(
        combine(
          preferences.onboardingCompleted,
          preferences.pageSize,
          preferences.bookmarkedIds,
        ) { ob, ps, bm -> Triple(ob, ps, bm) },
        combine(
          preferences.seedReactionIds,
          preferences.blockedUserIds,
          preferences.adsEnabled,
          preferences.feedCountry,
        ) { sr, blk, ae, fc -> listOf<Any>(sr, blk, ae, fc) },
      ) { left, right -> left to right },
    ) { a, b ->
      @Suppress("UNCHECKED_CAST")
      PrefBundle(
        scale = a[0] as Float,
        followPush = a[1] as Boolean,
        quickDeck = a[2] as Boolean,
        bubble = a[3] as Boolean,
        onboardingDone = b.first.first,
        pageSize = b.first.second,
        bookmarks = b.first.third,
        seedReactions = b.second[0] as Set<String>,
        blockedUids = b.second[1] as Set<String>,
        adsEnabled = b.second[2] as Boolean,
        feedCountry = b.second[3] as String,
      )
    }

  val uiState: StateFlow<ArqGlobalUiState> =
    combine(
      liveBundleFlow,
      combine(_sort, _reactions, _randomSeed, _visibleLimit, _isRefreshing) { sort, rx, seed, lim, ref ->
        listOf<Any>(sort, rx, seed, lim, ref)
      },
      combine(_selectedCountry, prefBundleFlow) { c, p -> c to p },
    ) { live, ctrl, countryPrefs ->
      @Suppress("UNCHECKED_CAST")
      val sort = ctrl[0] as ArqFeedSort
      @Suppress("UNCHECKED_CAST")
      val reactionMap = ctrl[1] as Map<String, Boolean>
      val randomSeed = ctrl[2] as Long
      val visibleLimit = ctrl[3] as Int
      val isRefreshing = ctrl[4] as Boolean
      val selectedCountry = countryPrefs.first
      val prefs = countryPrefs.second

      val allProfiles =
        (live.profiles + BerySeedPosts.seedAuthors).filter { it.userId !in prefs.blockedUids }
      val topAuthors =
        allProfiles
          .filter { it.totalReactions > 0 }
          .sortedByDescending { it.totalReactions }
          .take(3)
      val topIds = topAuthors.map { it.userId }.toSet()
      val subIds = live.subs.map { it.targetUid }.toSet()

      val rawLivePosts =
        live.posts
          .filter { doc ->
            // UGC Safety: auto-delete/hide when 10 reports are reached or author is blocked
            doc.reportsCount < 10 && doc.authorUid !in prefs.blockedUids
          }
          .map { doc ->
            val created = doc.createdAt?.time ?: 0L
            val updated = doc.updatedAt?.time ?: created
            val visualMedia = doc.media.filter { it.type == "image" }
            val (layout, size) =
              ArqRanking.computePostLayoutAndSize(
                postId = doc.id,
                textLength = doc.content.length,
                visualCount = visualMedia.size,
                aspectRatio = visualMedia.firstOrNull()?.aspectRatio,
              )
            ArqPost(
              id = doc.id,
              authorUid = doc.authorUid,
              parentId = doc.parentId?.takeIf { it.isNotBlank() },
              replyToId = doc.replyToId?.takeIf { it.isNotBlank() },
              authorName = doc.authorName.ifBlank { "عضو" },
              authorAvatar = doc.authorAvatar,
              country = doc.country?.takeIf { it.isNotBlank() },
              renamedFrom = doc.renamedFrom,
              subject = doc.subject,
              content = doc.content,
              media = doc.media,
              quoted = doc.quoted,
              reactionsCount = doc.reactionsCount,
              repliesCount = doc.repliesCount,
              reportsCount = doc.reportsCount,
              createdAtMillis = created,
              updatedAtMillis = updated,
              isReactedByMe = reactionMap[doc.id] == true,
              isBookmarked = doc.id in prefs.bookmarks,
              isTopAuthor = doc.authorUid in topIds,
              isSubscribed = doc.authorUid in subIds,
              isSeedPost = false,
              layout = layout,
              size = size,
            )
          }

      // Compute 2nd-degree circle authors (anyone who posted/replied in threads where the user engaged)
      val myActiveParentIds =
        rawLivePosts
          .filter { it.authorUid == currentUserId }
          .map { it.parentId ?: it.id }
          .toSet()
      val circleUids =
        rawLivePosts
          .filter { (it.parentId ?: it.id) in myActiveParentIds && it.authorUid != currentUserId }
          .map { it.authorUid }
          .toSet()

      val repliesByParent =
        rawLivePosts
          .filter { it.parentId != null }
          .groupBy { it.parentId!! }

      val liveRootPosts =
        rawLivePosts
          .filter { it.parentId == null }
          .map { root ->
            val children = repliesByParent[root.id].orEmpty().sortedByDescending { it.createdAtMillis }
            root.copy(previewReplies = children.take(3))
          }

      // Merge starter posts with live Firestore replies and endorse state
      val seedRoots =
        BerySeedPosts.buildSeedPosts()
          .filter { it.authorUid !in prefs.blockedUids }
          .map { sp ->
            val localReacted = sp.id in prefs.seedReactions
            val mappedSeedReplies =
              sp.previewReplies
                .filter { it.authorUid !in prefs.blockedUids }
                .map { rep ->
                  val repReacted = rep.id in prefs.seedReactions
                  rep.copy(
                    isReactedByMe = repReacted,
                    isSubscribed = rep.authorUid in subIds,
                    reactionsCount = rep.reactionsCount + (if (repReacted) 1 else 0),
                    isBookmarked = rep.id in prefs.bookmarks,
                  )
                }
            val liveChildren = repliesByParent[sp.id].orEmpty()
            val mergedPreview = (liveChildren + mappedSeedReplies).sortedByDescending { it.createdAtMillis }
            sp.copy(
              isReactedByMe = localReacted,
              isSubscribed = sp.authorUid in subIds,
              reactionsCount = sp.reactionsCount + (if (localReacted) 1 else 0),
              repliesCount = sp.repliesCount + liveChildren.size,
              isBookmarked = sp.id in prefs.bookmarks,
              previewReplies = mergedPreview,
            )
          }
      val seedRepliesOnly =
        seedRoots.flatMap { root -> root.previewReplies.filter { it.isSeedPost } }

      val combinedRoots = liveRootPosts + seedRoots
      val combinedAll = rawLivePosts + seedRoots + seedRepliesOnly
      val now = System.currentTimeMillis()
      val activeCountry =
        live.myProfile?.country?.trim()?.uppercase()?.takeIf { it.length == 2 }
          ?: java.util.Locale.getDefault().country.trim().uppercase().takeIf { it.length == 2 }

      // Each country receives its own content + 10% from neighboring countries or major news
      val countryBlendedRoots =
        if (sort == ArqFeedSort.FRIENDS_CIRCLE || sort == ArqFeedSort.SAVED) {
          combinedRoots
        } else {
          ArqRanking.blendCountryAndNeighborPosts(
            allItems = combinedRoots,
            activeCountry = activeCountry,
            countryOf = { it.country },
            isAlwaysIncluded = { it.authorUid == currentUserId || it.authorUid in subIds },
            isMajorNews = { (it.reactionsCount + it.repliesCount * 3) >= 25 },
            engagementOf = { it.reactionsCount * 3.0 + it.repliesCount * 5.0 },
          )
        }

      val orderedAll =
        when (sort) {
          ArqFeedSort.NEWEST -> countryBlendedRoots.sortedByDescending { it.createdAtMillis }
          ArqFeedSort.TRENDING ->
            countryBlendedRoots.sortedByDescending { p ->
              val ageH = ((now - p.createdAtMillis).coerceAtLeast(0L)) / 3_600_000.0
              (p.reactionsCount * 3.0 + p.repliesCount * 5.0) / Math.pow(ageH + 2.0, 0.7)
            }
          ArqFeedSort.FRIENDS_CIRCLE ->
            countryBlendedRoots.sortedByDescending { p ->
              ArqRanking.computeCircleScore(
                createdAtMillis = p.createdAtMillis,
                reactionsCount = p.reactionsCount,
                repliesCount = p.repliesCount,
                authorUid = p.authorUid,
                currentUserId = currentUserId,
                subscribedUids = subIds,
                circleUids = circleUids,
                nowMillis = now,
              )
            }
          ArqFeedSort.RANDOM -> ArqRanking.shuffleWithSeed(countryBlendedRoots, randomSeed)
          ArqFeedSort.SAVED -> countryBlendedRoots.filter { it.isBookmarked }.sortedByDescending { it.createdAtMillis }
          ArqFeedSort.RANKED -> {
            val scored =
              countryBlendedRoots.sortedByDescending { p ->
                val baseScore =
                  ArqRanking.computeForYouScore(
                    postId = p.id,
                    createdAtMillis = p.createdAtMillis,
                    reactionsCount = p.reactionsCount,
                    repliesCount = p.repliesCount,
                    hasVisualMedia = p.media.any { it.type == "image" },
                    hasAudioMedia = p.media.any { it.type == "audio" },
                    authorUid = p.authorUid,
                    subscribedUids = subIds,
                    circleUids = circleUids,
                    nowMillis = now,
                  )
                val countryAffinity =
                  if (!activeCountry.isNullOrBlank() && p.country.equals(activeCountry, ignoreCase = true)) {
                    24.0
                  } else {
                    0.0
                  }
                baseScore + countryAffinity
              }
            ArqRanking.diversifyByAuthor(scored) { it.authorUid }
          }
        }

      val effectiveLimit = visibleLimit.coerceAtLeast(prefs.pageSize)
      val pagedFeed = orderedAll.take(effectiveLimit)
      val filteredConversations =
        live.conversations.filter { conv ->
          val other = conv.participants.firstOrNull { it != currentUserId }
          other == null || other !in prefs.blockedUids
        }
      // Strictly show & trigger notifications ONLY from endorsed (مؤيد) accounts and non-blocked users
      val endorsedNotifications =
        live.notifs.filter { n ->
          n.fromUid in subIds && n.fromUid !in prefs.blockedUids
        }

      ArqGlobalUiState(
        isLoading = false,
        isRefreshing = isRefreshing,
        myProfile = live.myProfile,
        allProfiles = allProfiles,
        topAuthors = topAuthors,
        subscriptions = live.subs,
        notifications = endorsedNotifications,
        conversations = filteredConversations,
        unreadNotificationsCount = endorsedNotifications.count { !it.isReadFlag },
        feedPosts = pagedFeed,
        allPostsRaw = combinedAll,
        totalFeedCount = orderedAll.size,
        visibleCount = pagedFeed.size,
        hasMorePosts = orderedAll.size > pagedFeed.size,
        pageSize = prefs.pageSize,
        feedSort = sort,
        selectedCountry = selectedCountry,
        readingScale = prefs.scale,
        reactionStates = reactionMap,
        bookmarkedIds = prefs.bookmarks,
        blockedUserIds = prefs.blockedUids,
        followPushEnabled = prefs.followPush,
        quickDeckNotifEnabled = prefs.quickDeck,
        floatingBubbleEnabled = prefs.bubble,
        onboardingCompleted = prefs.onboardingDone,
        adsEnabled = prefs.adsEnabled,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = ArqGlobalUiState(),
    )

  val searchResults: StateFlow<List<ArqPost>> =
    combine(uiState, _searchFilters) { state, filters ->
      val query = filters.query.trim()
      val base =
        state.allPostsRaw.filter { post ->
          val typeOk =
            when (filters.type) {
              ArqSearchType.ALL -> true
              ArqSearchType.POSTS -> post.parentId == null
              ArqSearchType.REPLIES -> post.parentId != null
            }
          val mediaOk = !filters.hasMediaOnly || post.media.isNotEmpty()
          val likesOk = post.reactionsCount >= filters.minReactions
          val fromOk = filters.fromMillis <= 0L || post.createdAtMillis >= filters.fromMillis
          val toOk = filters.toMillis <= 0L || post.createdAtMillis <= filters.toMillis
          typeOk && mediaOk && likesOk && fromOk && toOk
        }

      val scored =
        if (query.isEmpty()) {
          base.map { it to 0 }
        } else {
          base.mapNotNull { post ->
            val fields =
              when (filters.field) {
                ArqSearchField.ALL -> listOf(post.authorName, post.subject, post.content)
                ArqSearchField.NAME -> listOf(post.authorName)
                ArqSearchField.SUBJECT -> listOf(post.subject)
                ArqSearchField.CONTENT -> listOf(post.content)
              }
            val dist = ArqRanking.fuzzyRankScore(fields, query)
            val maxAllowed = if (query.length <= 3) 0 else 2
            if (dist <= maxAllowed) post to dist else null
          }
        }

      when (filters.order) {
        ArqSearchOrder.RELEVANCE ->
          scored.sortedWith(compareBy<Pair<ArqPost, Int>> { it.second }.thenByDescending { it.first.createdAtMillis })
            .map { it.first }
        ArqSearchOrder.NEWEST -> scored.sortedByDescending { it.first.createdAtMillis }.map { it.first }
        ArqSearchOrder.POPULAR ->
          scored.sortedByDescending { it.first.reactionsCount + it.first.repliesCount * 3 }.map { it.first }
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  init {
    BeryLiveDeckStore.onRefreshRequested = { refreshFeed() }
    viewModelScope.launch {
      repository.ensureAccountInitialized()
    }
    viewModelScope.launch {
      preferences.feedSort.collect { saved -> _sort.value = saved }
    }
    viewModelScope.launch {
      preferences.feedCountry.collect { saved -> _selectedCountry.value = saved }
    }
    viewModelScope.launch {
      preferences.pageSize.collect { sz -> _visibleLimit.value = sz }
    }
    viewModelScope.launch {
      uiState.collect { state ->
        BeryLiveDeckStore.updateSnapshot(
          posts = state.feedPosts.ifEmpty { state.allPostsRaw.filter { it.parentId == null } },
          myProfile = state.myProfile,
          userId = currentUserId,
          conversations = state.conversations,
          profiles = state.allProfiles,
        )
        if (appContext != null && state.quickDeckNotifEnabled) {
          BeryNotificationHelper.showOrUpdateQuickDeck(appContext)
        }

        val livePostIds = state.allPostsRaw.filter { !it.isSeedPost }.map { it.id }
        val unchecked = livePostIds.filter { it !in checkedReactionIds }.take(40)
        if (unchecked.isNotEmpty()) {
          checkedReactionIds.addAll(unchecked)
          viewModelScope.launch {
            val fetched = repository.checkReactionsBatch(unchecked)
            _reactions.update { it + fetched }
          }
        }

        val subIds = state.subscriptions.map { it.targetUid }.toSet()
        val rootPosts = state.allPostsRaw.filter { it.parentId == null && !it.isSeedPost }
        if (!initialPostsLoaded && rootPosts.isNotEmpty()) {
          initialPostsLoaded = true
          seenPostIds.addAll(rootPosts.map { it.id })
        } else if (initialPostsLoaded) {
          val fresh = rootPosts.filter { it.id !in seenPostIds }
          fresh.forEach { post ->
            seenPostIds.add(post.id)
            if (post.authorUid != currentUserId && post.authorUid in subIds) {
              _bannerAlert.value = BeryBannerAlert("نشر المؤيَّد ${post.authorName} منشوراً جديداً", post.id)
              if (appContext != null && state.followPushEnabled) {
                BeryNotificationHelper.postFollowedPostAlert(appContext, post)
              }
            }
          }
        }

        if (!initialNotifsLoaded && state.notifications.isNotEmpty()) {
          initialNotifsLoaded = true
          seenNotifIds.addAll(state.notifications.map { it.id })
        } else if (initialNotifsLoaded) {
          val freshNotifs =
            state.notifications.filter {
              it.id !in seenNotifIds && !it.isReadFlag && it.fromUid in subIds
            }
          if (freshNotifs.isNotEmpty()) {
            val latest = freshNotifs.first()
            seenNotifIds.addAll(freshNotifs.map { it.id })
            val verb =
              when (latest.type) {
                "reaction" -> "أشعل منشورك"
                "quote" -> "اقتبس منشورك"
                "reply_to_reply" -> "رد على تعليقك"
                else -> "رد عليك"
              }
            val linked = state.allPostsRaw.firstOrNull { it.id == latest.postId }
            _bannerAlert.value = BeryBannerAlert("${latest.fromName} $verb", latest.postId, latest.replyId)
            if (appContext != null && state.followPushEnabled) {
              BeryNotificationHelper.postSocialInteractionAlert(
                context = appContext,
                notifKey = latest.id,
                fromName = latest.fromName,
                verb = verb,
                content = latest.content,
                postId = latest.postId,
                replyId = latest.replyId,
                linkedPost = linked,
              )
            }
          }
        }
      }
    }
  }

  override fun onCleared() {
    BeryLiveDeckStore.onRefreshRequested = null
    super.onCleared()
  }

  fun setSort(sort: ArqFeedSort) {
    if (sort == ArqFeedSort.RANDOM) {
      _randomSeed.value = System.currentTimeMillis()
    }
    _sort.value = sort
    _visibleLimit.value = uiState.value.pageSize
    viewModelScope.launch { preferences.setFeedSort(sort) }
  }

  fun setFeedCountry(code: String) {
    val clean = code.trim().uppercase().ifBlank { "ALL" }.take(6)
    _selectedCountry.value = clean
    _visibleLimit.value = uiState.value.pageSize
    viewModelScope.launch { preferences.setFeedCountry(clean) }
  }

  fun updateMyCountry(code: String) {
    val clean = code.trim().uppercase().take(6)
    if (clean.length < 2) return
    viewModelScope.launch {
      repository.updateCountry(clean)
        .onSuccess { _toastMessage.value = "تم تحديث بلد حسابك" }
        .onFailure { _toastMessage.value = "تعذر تحديث البلد" }
    }
  }

  fun refreshFeed() {
    viewModelScope.launch {
      _isRefreshing.value = true
      _randomSeed.value = System.currentTimeMillis()
      kotlinx.coroutines.delay(450L)
      _isRefreshing.value = false
      _toastMessage.value = "تم تحديث المنشورات"
    }
  }

  fun refreshRandomDiscovery() {
    _randomSeed.value = System.currentTimeMillis()
    _toastMessage.value = "تم تحديث الترتيب العشوائي"
  }

  fun setPageSize(size: Int) {
    viewModelScope.launch {
      preferences.setPageSize(size)
      _visibleLimit.value = size
      _toastMessage.value = "عدد العرض الآن $size منشوراً في كل دفعة"
    }
  }

  fun loadMorePosts() {
    _visibleLimit.update { it + uiState.value.pageSize }
  }

  fun completeOnboarding() {
    viewModelScope.launch { preferences.setOnboardingCompleted(true) }
  }

  fun replayOnboarding() {
    viewModelScope.launch { preferences.setOnboardingCompleted(false) }
  }

  fun setReadingScale(scale: Float) {
    viewModelScope.launch { preferences.setReadingScale(scale.coerceIn(0.85f, 1.35f)) }
  }

  fun setFollowPushEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setFollowPushEnabled(enabled) }
  }

  fun setQuickDeckNotifEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setQuickDeckNotifEnabled(enabled)
      if (appContext != null) {
        if (enabled) BeryNotificationHelper.showOrUpdateQuickDeck(appContext)
        else BeryNotificationHelper.cancelQuickDeck(appContext)
      }
    }
  }

  fun setFloatingBubbleEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setFloatingBubbleEnabled(enabled) }
  }

  fun updateSearchFilters(transform: (ArqSearchFilters) -> ArqSearchFilters) {
    _searchFilters.update(transform)
  }

  fun consumeToast() {
    _toastMessage.value = null
  }

  fun dismissBanner() {
    _bannerAlert.value = null
  }

  fun clearActionState() {
    _actionState.value = ArqActionState.Idle
  }

  fun toggleBookmark(post: ArqPost) {
    viewModelScope.launch {
      val nowSaved = preferences.toggleBookmark(post.id)
      _toastMessage.value = if (nowSaved) "تم حفظ المنشور" else "تمت الإزالة من المحفوظات"
    }
  }

  fun toggleReaction(post: ArqPost) {
    if (post.isSeedPost) {
      viewModelScope.launch {
        val nowReacted = preferences.toggleSeedReaction(post.id)
        BeryLiveDeckStore.markReactionLocally(post.id, nowReacted)
      }
      return
    }
    val myName = uiState.value.myProfile?.displayName ?: "عضو"
    val previous = _reactions.value[post.id] == true
    _reactions.update { it + (post.id to !previous) }
    viewModelScope.launch {
      val result = repository.toggleReaction(post, myName)
      result.onFailure {
        _reactions.update { map -> map + (post.id to previous) }
        _toastMessage.value = it.localizedMessage ?: "تعذر تحديث التفاعل"
      }
      result.onSuccess { nowReacted ->
        _reactions.update { map -> map + (post.id to nowReacted) }
        BeryLiveDeckStore.markReactionLocally(post.id, nowReacted)
      }
    }
  }

  fun toggleSubscription(targetUid: String, targetName: String, currentlySubscribed: Boolean) {
    if (targetUid == currentUserId || targetUid.isBlank()) return
    viewModelScope.launch {
      repository.toggleSubscription(targetUid, targetName, currentlySubscribed)
        .onSuccess { nowSub ->
          _toastMessage.value = if (nowSub) "أصبحت مؤيداً لـ $targetName" else "تم إلغاء تأييد $targetName"
        }
        .onFailure {
          _toastMessage.value = it.localizedMessage ?: "تعذر تحديث التأييد"
        }
    }
  }

  fun submitReport(post: ArqPost, reason: BeryReportReason, details: String) {
    if (post.isSeedPost) {
      _toastMessage.value = "تم تسجيل ملاحظتك للمراجعة"
      return
    }
    viewModelScope.launch {
      repository.submitReport(post.id, reason.code, details)
        .onSuccess { autoDeleted ->
          _toastMessage.value =
            if (autoDeleted) "تم حذف المنشور تلقائياً لتجاوزه 10 بلاغات"
            else "تم إرسال البلاغ للمراجعة"
        }
        .onFailure { _toastMessage.value = "تعذر إرسال البلاغ، حاول لاحقاً" }
    }
  }

  fun submitUserReport(targetUid: String, targetName: String, reason: BeryReportReason, details: String) {
    viewModelScope.launch {
      repository.submitUserReport(targetUid, targetName, reason.code, details)
        .onSuccess { _toastMessage.value = "تم إرسال بلاغ ضد $targetName للمراجعة" }
        .onFailure { _toastMessage.value = "تعذر إرسال البلاغ، حاول لاحقاً" }
    }
  }

  fun toggleBlockUser(targetUid: String, targetName: String) {
    if (targetUid == currentUserId) return
    viewModelScope.launch {
      val nowBlocked = preferences.toggleBlockUser(targetUid)
      _toastMessage.value = if (nowBlocked) "تم حظر $targetName بنجاح" else "تم إلغاء حظر $targetName"
    }
  }

  fun openDmChat(userId: String, displayName: String) {
    if (userId == currentUserId || userId.isBlank()) return
    _activeDmTarget.value = ActiveDmTarget(userId, displayName)
  }

  fun closeDmChat() {
    _activeDmTarget.value = null
  }

  fun sendDirectMessage(targetUid: String, targetName: String, text: String) {
    val myName = resolvedOrFallbackProfile().displayName
    viewModelScope.launch {
      _actionState.value = ArqActionState.Working
      repository.sendDirectMessage(targetUid, targetName, myName, text)
        .onSuccess { _actionState.value = ArqActionState.Idle }
        .onFailure { err ->
          _actionState.value = ArqActionState.Idle
          _toastMessage.value = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "تعذر إرسال الرسالة"
        }
    }
  }

  fun repost(target: ArqPost) {
    val q =
      ArqQuotedPost(
        postId = target.parentId ?: target.id,
        authorName = target.authorName,
        subject = target.subject,
        excerpt = target.content.take(240),
      )
    createPost("", "", emptyList(), q, if (target.isSeedPost) null else target.authorUid) {
      _toastMessage.value = "تمت إعادة النشر"
    }
  }

  private fun resolvedOrFallbackProfile(): PublicProfileDoc =
    uiState.value.myProfile
      ?: PublicProfileDoc(
        userId = currentUserId,
        displayName = "عضو_${currentUserId.take(5).lowercase()}",
        country = _selectedCountry.value.takeIf { it != "ALL" },
      )

  fun createPost(
    subject: String,
    content: String,
    media: List<ArqMediaItem>,
    quoted: ArqQuotedPost?,
    quotedAuthorUid: String?,
    onSuccess: (String) -> Unit,
  ) {
    val profile = resolvedOrFallbackProfile()
    viewModelScope.launch {
      _actionState.value = ArqActionState.Working
      repository.createPost(profile, subject, content, media, quoted, quotedAuthorUid)
        .onSuccess { newId ->
          _actionState.value = ArqActionState.Success("تم النشر")
          _toastMessage.value = "تم النشر بنجاح"
          onSuccess(newId)
        }
        .onFailure { e ->
          _actionState.value = ArqActionState.Error(e.localizedMessage ?: "فشل النشر")
          _toastMessage.value = e.localizedMessage ?: "فشل النشر"
        }
    }
  }

  fun createReply(
    parentPost: ArqPost,
    replyToPost: ArqPost?,
    content: String,
    media: List<ArqMediaItem>,
    onSuccess: (String) -> Unit = {},
  ) {
    val profile = resolvedOrFallbackProfile()
    viewModelScope.launch {
      _actionState.value = ArqActionState.Working
      repository.createReply(profile, parentPost, replyToPost, content, media)
        .onSuccess { newId ->
          _actionState.value = ArqActionState.Success("تم الإرسال")
          _toastMessage.value = "تم إرسال الرد"
          onSuccess(newId)
        }
        .onFailure { e ->
          _actionState.value = ArqActionState.Error(e.localizedMessage ?: "فشل الإرسال")
          _toastMessage.value = e.localizedMessage ?: "فشل الإرسال"
        }
    }
  }

  fun editPost(post: ArqPost, newSubject: String, newContent: String, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _actionState.value = ArqActionState.Working
      repository.editPost(post, newSubject, newContent)
        .onSuccess {
          _actionState.value = ArqActionState.Success("تم التعديل")
          _toastMessage.value = "تم حفظ التعديلات"
          onSuccess()
        }
        .onFailure { e ->
          _actionState.value = ArqActionState.Error(e.localizedMessage ?: "فشل التعديل")
          _toastMessage.value = e.localizedMessage ?: "فشل التعديل"
        }
    }
  }

  fun deletePost(post: ArqPost, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      repository.deletePost(post)
        .onSuccess {
          _toastMessage.value = "تم حذف المنشور"
          onSuccess()
        }
        .onFailure { e ->
          _toastMessage.value = e.localizedMessage ?: "فشل الحذف"
        }
    }
  }

  fun changeDisplayName(newName: String, onSuccess: () -> Unit = {}) {
    val profile = uiState.value.myProfile ?: return
    viewModelScope.launch {
      _actionState.value = ArqActionState.Working
      repository.changeDisplayName(profile, newName)
        .onSuccess { updated ->
          _actionState.value = ArqActionState.Success("تم تغيير اسمك إلى $updated")
          _toastMessage.value = "تم تغيير الاسم"
          onSuccess()
        }
        .onFailure { e ->
          _actionState.value = ArqActionState.Error(e.localizedMessage ?: "تعذر تغيير الاسم")
          _toastMessage.value = e.localizedMessage ?: "تعذر تغيير الاسم"
        }
    }
  }

  fun updateAvatar(dataUrl: String) {
    viewModelScope.launch {
      _actionState.value = ArqActionState.Working
      repository.updateAvatar(dataUrl)
        .onSuccess {
          _actionState.value = ArqActionState.Success("تم التحديث")
          _toastMessage.value = "تم تحديث الصورة"
        }
        .onFailure { e ->
          _actionState.value = ArqActionState.Error(e.localizedMessage ?: "فشل رفع الصورة")
          _toastMessage.value = e.localizedMessage ?: "فشل رفع الصورة"
        }
    }
  }

  fun markNotificationRead(notifId: String) {
    viewModelScope.launch { repository.markNotificationRead(notifId) }
  }

  fun markAllNotificationsRead() {
    val unread = uiState.value.notifications.filter { !it.isReadFlag }.map { it.id }
    if (unread.isEmpty()) return
    viewModelScope.launch {
      repository.markAllNotificationsRead(unread)
        .onSuccess { _toastMessage.value = "تم تحديد الكل كمقروء" }
    }
  }

  fun repliesFor(parentId: String): List<ArqPost> =
    uiState.value.allPostsRaw
      .filter { it.parentId == parentId }
      .sortedByDescending { it.createdAtMillis }

  fun postById(postId: String): ArqPost? =
    uiState.value.allPostsRaw.firstOrNull { it.id == postId }
}
