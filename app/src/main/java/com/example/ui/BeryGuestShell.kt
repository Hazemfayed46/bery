package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.arqoven.data.ArqFeedSort
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.ArqSearchField
import com.example.arqoven.data.ArqSearchFilters
import com.example.arqoven.data.ArqSearchOrder
import com.example.arqoven.data.ArqSearchType
import com.example.arqoven.data.BerySeedPosts
import com.example.arqoven.notifications.BeryLiveDeckStore
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.overlay.BeryFloatingBubbleService
import com.example.arqoven.ui.ArqGlobalUiState
import com.example.arqoven.ui.components.ArqUserStatsSheet
import com.example.arqoven.ui.screens.ArqFeedScreen
import com.example.arqoven.ui.screens.ArqMediaGalleryScreen
import com.example.arqoven.ui.screens.ArqNotificationsScreen
import com.example.arqoven.ui.screens.ArqProfileScreen
import com.example.arqoven.ui.screens.ArqThreadScreen
import com.example.arqoven.ui.screens.BeryMessagesScreen
import com.example.arqoven.ui.screens.BeryPrivacyPolicyScreen
import com.example.arqoven.ui.screens.BeryPromoVideoScreen
import com.example.arqoven.util.ArqRanking
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class GuestTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  FEED("الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_feed"),
  MESSAGES("الرسائل", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_messages"),
  NOTIFICATIONS("الإشعارات", Icons.Filled.Notifications, Icons.Outlined.Notifications, "nav_notifications"),
  PROFILE("حسابي", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
}

private const val GUEST_USER_ID = "guest_viewer"

/**
 * Full read-only browsing experience when the user has not signed in yet.
 * Zero Firestore reads or listeners are executed while unauthenticated;
 * Floating Bubble ("الدائرة") and Quick Deck Notifications work immediately
 * with public community posts, and any write/social/follow action triggers
 * the Sign-In modal via [onRequireAuth].
 */
@Composable
fun BeryGuestShell(
  container: VoidBoardContainer,
  onRequireAuth: (reason: String) -> Unit,
  onOpenPrivacyPolicy: () -> Unit,
  onOpenPromoVideo: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val prefs = container.arqPreferences

  val quickDeckEnabled by prefs.quickDeckNotifEnabled.collectAsStateWithLifecycle(initialValue = false)
  val bubbleEnabled by prefs.floatingBubbleEnabled.collectAsStateWithLifecycle(initialValue = false)
  val followPushEnabled by prefs.followPushEnabled.collectAsStateWithLifecycle(initialValue = true)
  val readingScale by prefs.readingScale.collectAsStateWithLifecycle(initialValue = 1.0f)
  val pageSize by prefs.pageSize.collectAsStateWithLifecycle(initialValue = 30)

  var currentTab by remember { mutableStateOf(GuestTab.FEED) }
  var feedSort by remember { mutableStateOf(ArqFeedSort.RANKED) }
  var randomSeed by remember { mutableStateOf(System.currentTimeMillis()) }
  var visibleLimit by remember { mutableIntStateOf(30) }
  var isRefreshing by remember { mutableStateOf(false) }
  var searchFilters by remember { mutableStateOf(ArqSearchFilters()) }
  var openThreadId by remember { mutableStateOf<String?>(null) }
  var statsAuthorUid by remember { mutableStateOf<String?>(null) }
  var gallerySources by remember { mutableStateOf<List<String>?>(null) }
  var galleryInitialIndex by remember { mutableIntStateOf(0) }
  var barsVisible by remember { mutableStateOf(true) }
  var showLocalPromo by remember { mutableStateOf(false) }
  var showLocalPrivacy by remember { mutableStateOf(false) }

  val feedListState = rememberLazyListState()

  val seedRoots = remember { BerySeedPosts.buildSeedPosts() }
  val seedReplies = remember(seedRoots) { seedRoots.flatMap { it.previewReplies } }
  val allPostsRaw = remember(seedRoots, seedReplies) { seedRoots + seedReplies }
  val allProfiles = remember { BerySeedPosts.seedAuthors }
  val topAuthors =
    remember(allProfiles) {
      allProfiles.sortedByDescending { it.totalReactions }.take(3)
    }

  val orderedRoots =
    remember(seedRoots, feedSort, randomSeed) {
      val now = System.currentTimeMillis()
      val activeCountry = Locale.getDefault().country.trim().uppercase().takeIf { it.length == 2 }
      val blended =
        if (feedSort == ArqFeedSort.FRIENDS_CIRCLE || feedSort == ArqFeedSort.SAVED) {
          seedRoots
        } else {
          ArqRanking.blendCountryAndNeighborPosts(
            allItems = seedRoots,
            activeCountry = activeCountry,
            countryOf = { it.country },
            isAlwaysIncluded = { false },
            isMajorNews = { (it.reactionsCount + it.repliesCount * 3) >= 25 },
            engagementOf = { it.reactionsCount * 3.0 + it.repliesCount * 5.0 },
          )
        }
      when (feedSort) {
        ArqFeedSort.NEWEST -> blended.sortedByDescending { it.createdAtMillis }
        ArqFeedSort.TRENDING ->
          blended.sortedByDescending { p ->
            val ageH = ((now - p.createdAtMillis).coerceAtLeast(0L)) / 3_600_000.0
            (p.reactionsCount * 3.0 + p.repliesCount * 5.0) / Math.pow(ageH + 2.0, 0.7)
          }
        ArqFeedSort.RANDOM -> ArqRanking.shuffleWithSeed(blended, randomSeed)
        ArqFeedSort.SAVED -> emptyList()
        ArqFeedSort.FRIENDS_CIRCLE -> blended.sortedByDescending { it.reactionsCount + it.repliesCount * 3 }
        ArqFeedSort.RANKED -> {
          val scored =
            blended.sortedByDescending { p ->
              val base =
                ArqRanking.computeForYouScore(
                  postId = p.id,
                  createdAtMillis = p.createdAtMillis,
                  reactionsCount = p.reactionsCount,
                  repliesCount = p.repliesCount,
                  hasVisualMedia = p.media.any { it.type == "image" },
                  hasAudioMedia = p.media.any { it.type == "audio" },
                  authorUid = p.authorUid,
                  subscribedUids = emptySet(),
                  circleUids = emptySet(),
                  nowMillis = now,
                )
              val countryBoost =
                if (!activeCountry.isNullOrBlank() && p.country.equals(activeCountry, ignoreCase = true)) 24.0 else 0.0
              base + countryBoost
            }
          ArqRanking.diversifyByAuthor(scored) { it.authorUid }
        }
      }
    }

  val searchResults =
    remember(allPostsRaw, searchFilters) {
      val query = searchFilters.query.trim()
      val base =
        allPostsRaw.filter { post ->
          val typeOk =
            when (searchFilters.type) {
              ArqSearchType.ALL -> true
              ArqSearchType.POSTS -> post.parentId == null
              ArqSearchType.REPLIES -> post.parentId != null
            }
          val mediaOk = !searchFilters.hasMediaOnly || post.media.isNotEmpty()
          val likesOk = post.reactionsCount >= searchFilters.minReactions
          typeOk && mediaOk && likesOk
        }
      val scored =
        if (query.isEmpty()) base.map { it to 0 }
        else {
          base.mapNotNull { post ->
            val fields =
              when (searchFilters.field) {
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
      when (searchFilters.order) {
        ArqSearchOrder.RELEVANCE ->
          scored.sortedWith(compareBy<Pair<ArqPost, Int>> { it.second }.thenByDescending { it.first.createdAtMillis })
            .map { it.first }
        ArqSearchOrder.NEWEST -> scored.sortedByDescending { it.first.createdAtMillis }.map { it.first }
        ArqSearchOrder.POPULAR ->
          scored.sortedByDescending { it.first.reactionsCount + it.first.repliesCount * 3 }.map { it.first }
      }
    }

  val pagedFeed = remember(orderedRoots, visibleLimit, pageSize) {
    orderedRoots.take(visibleLimit.coerceAtLeast(pageSize))
  }

  val guestUiState =
    remember(
      pagedFeed,
      allPostsRaw,
      orderedRoots.size,
      pageSize,
      feedSort,
      readingScale,
      followPushEnabled,
      quickDeckEnabled,
      bubbleEnabled,
      isRefreshing,
    ) {
      ArqGlobalUiState(
        isLoading = false,
        isRefreshing = isRefreshing,
        myProfile = null,
        allProfiles = allProfiles,
        topAuthors = topAuthors,
        subscriptions = emptyList(),
        notifications = emptyList(),
        conversations = emptyList(),
        unreadNotificationsCount = 0,
        feedPosts = pagedFeed,
        allPostsRaw = allPostsRaw,
        totalFeedCount = orderedRoots.size,
        visibleCount = pagedFeed.size,
        hasMorePosts = orderedRoots.size > pagedFeed.size,
        pageSize = pageSize,
        feedSort = feedSort,
        readingScale = readingScale,
        followPushEnabled = followPushEnabled,
        quickDeckNotifEnabled = quickDeckEnabled,
        floatingBubbleEnabled = bubbleEnabled,
        onboardingCompleted = true,
        adsEnabled = true,
      )
    }

  // Keep the Floating Bubble ("الدائرة") and Notification Quick Deck populated for guests
  LaunchedEffect(pagedFeed, allProfiles, quickDeckEnabled) {
    BeryLiveDeckStore.updateSnapshot(
      posts = pagedFeed.ifEmpty { seedRoots },
      myProfile = null,
      userId = GUEST_USER_ID,
      conversations = emptyList(),
      profiles = allProfiles,
    )
    if (quickDeckEnabled) {
      BeryNotificationHelper.showOrUpdateQuickDeck(context)
    }
  }

  LaunchedEffect(currentTab, openThreadId) {
    barsVisible = true
  }

  val openGallery: (ArqPost, Int) -> Unit = { post, idx ->
    val imgs = post.media.filter { it.type == "image" && it.url.isNotBlank() }.map { it.url }
    if (imgs.isNotEmpty()) {
      gallerySources = imgs
      galleryInitialIndex = idx
    }
  }

  if (showLocalPromo) {
    BeryPromoVideoScreen(ctaLabel = "ابدأ التصفح في bery", onDismiss = { showLocalPromo = false })
    return
  }

  if (showLocalPrivacy) {
    BeryPrivacyPolicyScreen(onBack = { showLocalPrivacy = false })
    return
  }

  val activeGallery = gallerySources
  if (activeGallery != null) {
    ArqMediaGalleryScreen(
      imageSources = activeGallery,
      initialIndex = galleryInitialIndex,
      onDismiss = { gallerySources = null },
    )
    return
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
    val useRail = maxWidth >= 600.dp
    val showChrome = openThreadId == null

    Scaffold(
      containerColor = VoidBlack,
      bottomBar = {
        AnimatedVisibility(
          visible = !useRail && showChrome && (barsVisible || currentTab != GuestTab.FEED),
          enter = slideInVertically { it } + fadeIn(),
          exit = slideOutVertically { it } + fadeOut(),
        ) {
          NavigationBar(containerColor = ObsidianSurface, tonalElevation = 0.dp) {
            GuestTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = {
                  Text(
                    text = tab.label,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = ArqAzureLight,
                    selectedTextColor = ArqAzureLight,
                    indicatorColor = ArqAmberContainer,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextMuted,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail && showChrome) {
          NavigationRail(
            containerColor = ObsidianSurface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            GuestTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label, maxLines = 1) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = ArqAzureLight,
                    selectedTextColor = ArqAzureLight,
                    indicatorColor = ArqAmberContainer,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextMuted,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          val activeThreadId = openThreadId
          if (activeThreadId != null) {
            val threadPost = allPostsRaw.firstOrNull { it.id == activeThreadId }
            val threadReplies =
              allPostsRaw
                .filter { it.parentId == activeThreadId }
                .sortedByDescending { it.createdAtMillis }
            ArqThreadScreen(
              post = threadPost,
              replies = threadReplies,
              highlightReplyId = null,
              currentUserId = GUEST_USER_ID,
              subscribedIds = emptySet(),
              readingScale = readingScale,
              onBack = { openThreadId = null },
              onToggleReaction = { onRequireAuth("سجّل دخولك للتفاعل وإشعال المنشورات") },
              onToggleBookmark = { onRequireAuth("سجّل دخولك لحفظ المنشورات في قائمتك") },
              onToggleSubscribe = { _, _, _ -> onRequireAuth("سجّل دخولك لتأييد الأعضاء وتلقي إشعاراتهم") },
              onQuotePost = { onRequireAuth("سجّل دخولك لاقتباس المنشورات والنشر") },
              onReportPost = { onRequireAuth("سجّل دخولك لإرسال بلاغ عن محتوى") },
              onReportUser = { _, _ -> onRequireAuth("سجّل دخولك لإرسال بلاغ عن مستخدم") },
              onMessageAuthor = { _, _ -> onRequireAuth("سجّل دخولك لمراسلة الأعضاء مباشرة") },
              onBlockAuthor = { _, _ -> onRequireAuth("سجّل دخولك لحظر الحسابات المزعجة") },
              onEditPost = { onRequireAuth("سجّل دخولك لتعديل منشوراتك") },
              onDeletePost = { onRequireAuth("سجّل دخولك لحذف منشوراتك") },
              onAuthorClick = { statsAuthorUid = it },
              onImageClick = openGallery,
              onQuickSendReply = { _, _, _ -> onRequireAuth("سجّل دخولك لإضافة رد أو تعليق صوتي") },
              onOpenRichReplyComposer = { onRequireAuth("سجّل دخولك لإضافة رد مع وسائط أو صوت") },
              onOpenQuotedPost = { quotedId -> openThreadId = quotedId },
            )
          } else {
            when (currentTab) {
              GuestTab.FEED ->
                ArqFeedScreen(
                  state = guestUiState,
                  searchFilters = searchFilters,
                  searchResults = searchResults,
                  currentUserId = GUEST_USER_ID,
                  isSubmittingPost = false,
                  listState = feedListState,
                  barsVisible = barsVisible,
                  onBarsVisibilityChange = { barsVisible = it },
                  onRefreshFeed = {
                    scope.launch {
                      isRefreshing = true
                      randomSeed = System.currentTimeMillis()
                      delay(400L)
                      isRefreshing = false
                    }
                  },
                  onSelectSort = { sort ->
                    if (sort == ArqFeedSort.SAVED) {
                      onRequireAuth("سجّل دخولك للوصول إلى منشوراتك المحفوظة")
                    } else {
                      if (sort == ArqFeedSort.RANDOM) randomSeed = System.currentTimeMillis()
                      feedSort = sort
                    }
                  },
                  onRefreshRandom = { randomSeed = System.currentTimeMillis() },
                  onLoadMore = { visibleLimit += pageSize },
                  onUpdateSearchFilters = { transform -> searchFilters = transform(searchFilters) },
                  onOpenNewPost = { onRequireAuth("سجّل دخولك لنشر منشور جديد في bery") },
                  onQuickInlineReply = { _, _, _, _ -> onRequireAuth("سجّل دخولك لإضافة رد أو تعليق صوتي") },
                  onOpenThread = { postId -> openThreadId = postId },
                  onToggleReaction = { onRequireAuth("سجّل دخولك للتفاعل وإشعال المنشورات") },
                  onToggleBookmark = { onRequireAuth("سجّل دخولك لحفظ المنشورات") },
                  onToggleSubscribe = { _, _, _ -> onRequireAuth("سجّل دخولك لتأييد الأعضاء وتلقي إشعاراتهم") },
                  onQuotePost = { onRequireAuth("سجّل دخولك لاقتباس المنشورات") },
                  onRepost = { onRequireAuth("سجّل دخولك لإعادة النشر") },
                  onReportPost = { onRequireAuth("سجّل دخولك للإبلاغ عن منشور") },
                  onReportUser = { _, _ -> onRequireAuth("سجّل دخولك للإبلاغ عن حساب") },
                  onBlockAuthor = { _, _ -> onRequireAuth("سجّل دخولك لحظر الحسابات المزعجة") },
                  onMessageAuthor = { _, _ -> onRequireAuth("سجّل دخولك لمراسلة الكاتب مباشرة") },
                  onEditPost = { onRequireAuth("سجّل دخولك لتعديل منشوراتك") },
                  onDeletePost = { onRequireAuth("سجّل دخولك لحذف منشوراتك") },
                  onAuthorClick = { statsAuthorUid = it },
                  onImageClick = openGallery,
                  onEnableNotifications = {
                    scope.launch {
                      prefs.setQuickDeckNotifEnabled(true)
                      BeryNotificationHelper.showOrUpdateQuickDeck(context)
                    }
                  },
                )

              GuestTab.MESSAGES ->
                BeryMessagesScreen(
                  currentUserId = GUEST_USER_ID,
                  conversations = emptyList(),
                  directoryProfiles = allProfiles,
                  activeTarget = null,
                  messages = emptyList(),
                  isSending = false,
                  onSelectTarget = { onRequireAuth("سجّل دخولك لبدء محادثة مباشرة ومكالمات فيديو") },
                  onCloseChat = {},
                  onSendMessage = { _, _, _ -> onRequireAuth("سجّل دخولك لإرسال الرسائل المباشرة") },
                  onBlockUser = { _, _ -> onRequireAuth("سجّل دخولك لحظر المستخدمين") },
                )

              GuestTab.NOTIFICATIONS ->
                ArqNotificationsScreen(
                  notifications = emptyList(),
                  allPostsRaw = allPostsRaw,
                  quickDeckEnabled = quickDeckEnabled,
                  onOpenNotification = { onRequireAuth("سجّل دخولك لمتابعة الإشعارات المباشرة") },
                  onMarkAllRead = {},
                  onToggleQuickDeck = {
                    scope.launch {
                      val next = !quickDeckEnabled
                      prefs.setQuickDeckNotifEnabled(next)
                      if (next) BeryNotificationHelper.showOrUpdateQuickDeck(context)
                      else BeryNotificationHelper.cancelQuickDeck(context)
                    }
                  },
                  onOpenBubbleSettings = { currentTab = GuestTab.PROFILE },
                  onRefreshFeed = { randomSeed = System.currentTimeMillis() },
                  onOpenMessages = { currentTab = GuestTab.MESSAGES },
                  isGuest = true,
                  onRequestSignIn = { onRequireAuth("سجّل دخولك لتصلك تنبيهات المؤيَّدين مباشرة") },
                )

              GuestTab.PROFILE ->
                ArqProfileScreen(
                  state = guestUiState,
                  currentUserId = GUEST_USER_ID,
                  userEmail = null,
                  onUpdateAvatar = { onRequireAuth("سجّل دخولك لتخصيص صورة حسابك") },
                  onChangeName = { _, _ -> onRequireAuth("سجّل دخولك لاختيار اسم العرض الخاص بك") },
                  onUpdateMyCountry = { onRequireAuth("سجّل دخولك لتحديد بلد حسابك ومنشوراتك") },
                  onSelectPageSize = { sz ->
                    scope.launch {
                      prefs.setPageSize(sz)
                      visibleLimit = sz
                    }
                  },
                  onOpenSavedPosts = { onRequireAuth("سجّل دخولك لعرض منشوراتك المحفوظة") },
                  onToggleFollowPush = { enabled ->
                    scope.launch { prefs.setFollowPushEnabled(enabled) }
                  },
                  onToggleQuickDeck = { enabled ->
                    scope.launch {
                      prefs.setQuickDeckNotifEnabled(enabled)
                      if (enabled) BeryNotificationHelper.showOrUpdateQuickDeck(context)
                      else BeryNotificationHelper.cancelQuickDeck(context)
                    }
                  },
                  onToggleFloatingBubble = { enabled ->
                    scope.launch { prefs.setFloatingBubbleEnabled(enabled) }
                  },
                  onWatchPromo = { onOpenPromoVideo() },
                  onOpenPrivacyPolicy = { onOpenPrivacyPolicy() },
                  onToggleSubscribe = { _, _, _ -> onRequireAuth("سجّل دخولك لتأييد الأعضاء") },
                  onMessageAuthor = { _, _ -> onRequireAuth("سجّل دخولك لمراسلة الأعضاء") },
                  onUnblockUser = { _, _ -> onRequireAuth("سجّل دخولك لإدارة قائمة الحظر") },
                  onAuthorClick = { statsAuthorUid = it },
                  onOpenThread = { postId -> openThreadId = postId },
                  onToggleReaction = { onRequireAuth("سجّل دخولك للتفاعل مع المنشورات") },
                  onToggleBookmark = { onRequireAuth("سجّل دخولك لحفظ المنشورات") },
                  onQuotePost = { onRequireAuth("سجّل دخولك للاقتباس والنشر") },
                  onRepost = { onRequireAuth("سجّل دخولك لإعادة النشر") },
                  onEditPost = { onRequireAuth("سجّل دخولك لتعديل المنشورات") },
                  onDeletePost = { onRequireAuth("سجّل دخولك لحذف المنشورات") },
                  onImageClick = openGallery,
                  onSignOut = {
                    BeryFloatingBubbleService.stop(context)
                    BeryNotificationHelper.cancelQuickDeck(context)
                  },
                  isGuest = true,
                  onRequestSignIn = { onRequireAuth("سجّل دخولك للانضمام والمشاركة في مجتمع bery") },
                )
            }
          }
        }
      }
    }
  }

  val authorUid = statsAuthorUid
  if (authorUid != null) {
    val profile = allProfiles.firstOrNull { it.userId == authorUid }
    if (profile != null) {
      val authorPosts =
        allPostsRaw
          .filter { it.authorUid == authorUid && it.parentId == null }
          .sortedByDescending { it.createdAtMillis }
      ArqUserStatsSheet(
        profile = profile,
        isSelf = false,
        isSubscribed = false,
        userPosts = authorPosts,
        onToggleSubscribe = { onRequireAuth("سجّل دخولك لتأييد ${profile.displayName}") },
        onMessageAuthor = { onRequireAuth("سجّل دخولك لمراسلة ${profile.displayName}") },
        onBlockAuthor = { onRequireAuth("سجّل دخولك لحظر الحسابات المزعجة") },
        onOpenPost = { postId ->
          statsAuthorUid = null
          openThreadId = postId
        },
        onDismiss = { statsAuthorUid = null },
      )
    } else {
      statsAuthorUid = null
    }
  }
}
