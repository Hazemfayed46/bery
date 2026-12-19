package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.arqoven.data.ArqFeedSort
import com.example.arqoven.data.ArqMediaItem
import com.example.arqoven.data.ArqNotificationDoc
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.ArqQuotedPost
import com.example.arqoven.data.ArqSearchField
import com.example.arqoven.data.ArqSearchFilters
import com.example.arqoven.data.ArqSearchOrder
import com.example.arqoven.data.ArqSearchType
import com.example.arqoven.data.ArqSubscriptionDoc
import com.example.arqoven.data.BeryConversationDoc
import com.example.arqoven.data.BeryDeviceAccount
import com.example.arqoven.data.BeryDeviceAccountStore
import com.example.arqoven.data.BeryDeviceVault
import com.example.arqoven.data.BeryDirectMessageDoc
import com.example.arqoven.data.BerySeedPosts
import com.example.arqoven.data.PublicProfileDoc
import com.example.arqoven.notifications.BeryLiveDeckStore
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.ui.ArqGlobalUiState
import com.example.arqoven.ui.components.ArqComposerSheet
import com.example.arqoven.ui.components.ArqUserStatsSheet
import com.example.arqoven.ui.components.ArqovenCompanyBadge
import com.example.arqoven.ui.components.BeryReportDialog
import com.example.arqoven.ui.screens.ActiveDmTarget
import com.example.arqoven.ui.screens.ArqFeedScreen
import com.example.arqoven.ui.screens.ArqMediaGalleryScreen
import com.example.arqoven.ui.screens.ArqNotificationsScreen
import com.example.arqoven.ui.screens.ArqProfileScreen
import com.example.arqoven.ui.screens.ArqThreadScreen
import com.example.arqoven.ui.screens.BeryMessagesScreen
import com.example.arqoven.ui.screens.BeryPrivacyPolicyScreen
import com.example.arqoven.ui.screens.BeryPromoVideoScreen
import com.example.arqoven.util.ArqRanking
import com.example.arqoven.util.BeryForYouAlgorithm
import com.example.arqoven.util.BeryShareLinks
import com.example.ui.screens.BeryDeviceSetupScreen
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.GreentextBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.google.firebase.Timestamp
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class BeryBottomTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  FEED("الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_feed"),
  PROFILE("حسابي", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
}

private enum class BeryOverlayPage { NONE, MESSAGES, NOTIFICATIONS }

private sealed interface LocalComposerMode {
  data object NewPost : LocalComposerMode
  data class Quote(val target: ArqPost) : LocalComposerMode
  data class Edit(val target: ArqPost) : LocalComposerMode
  data class RichReply(val parentPost: ArqPost, val replyTo: ArqPost?) : LocalComposerMode
}

/**
 * Primary Device-Bound Bery Shell (no forced Google Sign-In!).
 * - Persistent account bound to device via ANDROID_ID with random transfer code + confirmation
 * - Instant switching between saved device accounts
 * - Bottom navigation with ONLY 2 tabs (الرئيسية / حسابي)
 * - Compact Messages & Notifications buttons in the top header beside Refresh
 * - Unified "لك" feed combining 50% Priority (Endorsed/Circle/Interactions/Long Watch) + 50% Random Suggestions
 * - Dynamic re-shuffling on EVERY refresh
 * - Floating Circle Bubble ("الدائرة") & Notifications Quick Deck synced with random posts + messages
 */
@Composable
fun BeryDeviceAppShell(
  container: VoidBoardContainer,
  deviceStore: BeryDeviceAccountStore,
  vault: BeryDeviceVault,
  account: BeryDeviceAccount,
  deepLink: Pair<String, String?>? = null,
  onDeepLinkConsumed: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val prefs = container.arqPreferences
  val clipboard = LocalClipboardManager.current

  val quickDeckEnabled by prefs.quickDeckNotifEnabled.collectAsStateWithLifecycle(initialValue = false)
  val bubbleEnabled by prefs.floatingBubbleEnabled.collectAsStateWithLifecycle(initialValue = false)
  val followPushEnabled by prefs.followPushEnabled.collectAsStateWithLifecycle(initialValue = true)
  val readingScale by prefs.readingScale.collectAsStateWithLifecycle(initialValue = 1.0f)
  val pageSize by prefs.pageSize.collectAsStateWithLifecycle(initialValue = 30)

  val snackbarHostState = remember { SnackbarHostState() }
  val feedListState = rememberLazyListState()

  var currentTab by remember { mutableStateOf(BeryBottomTab.FEED) }
  var overlayPage by remember { mutableStateOf(BeryOverlayPage.NONE) }
  var feedSort by remember { mutableStateOf(ArqFeedSort.RANKED) }
  var refreshSeed by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var visibleLimit by remember { mutableIntStateOf(30) }
  var isRefreshing by remember { mutableStateOf(false) }
  var barsVisible by remember { mutableStateOf(true) }
  var searchFilters by remember { mutableStateOf(ArqSearchFilters()) }

  var openThreadId by remember { mutableStateOf<String?>(null) }
  var highlightReplyId by remember { mutableStateOf<String?>(null) }
  var statsAuthorUid by remember { mutableStateOf<String?>(null) }
  var activeDmTarget by remember { mutableStateOf<ActiveDmTarget?>(null) }
  var composerMode by remember { mutableStateOf<LocalComposerMode?>(null) }
  var reportTargetPost by remember { mutableStateOf<ArqPost?>(null) }
  var gallerySources by remember { mutableStateOf<List<String>?>(null) }
  var galleryInitialIndex by remember { mutableIntStateOf(0) }
  var showPromo by remember { mutableStateOf(false) }
  var showPrivacy by remember { mutableStateOf(false) }
  var showTransferDialog by remember { mutableStateOf(false) }

  val showToast: (String) -> Unit = { msg ->
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  val seedRoots = remember { BerySeedPosts.buildSeedPosts() }
  val myProfileDoc =
    remember(account, vault.localPosts, vault.reactedPostIds) {
      val myPosts = vault.localPosts.count { it.authorUid == account.accountId && it.parentId == null }
      val myReplies = vault.localPosts.count { it.authorUid == account.accountId && it.parentId != null }
      PublicProfileDoc(
        userId = account.accountId,
        displayName = "${account.fullName} (@${account.username})",
        avatarData = account.avatarData,
        country = account.country,
        postsCount = myPosts,
        repliesCount = myReplies,
        totalReactions = vault.reactedPostIds.size,
      )
    }

  val allProfiles =
    remember(myProfileDoc, vault.accounts, vault.blockedUids) {
      val otherSaved =
        vault.accounts
          .filter { it.accountId != account.accountId }
          .map { a ->
            PublicProfileDoc(
              userId = a.accountId,
              displayName = "${a.fullName} (@${a.username})",
              avatarData = a.avatarData,
              country = a.country,
            )
          }
      (listOf(myProfileDoc) + otherSaved + BerySeedPosts.seedAuthors).filter { it.userId !in vault.blockedUids }
    }

  // Merge user-authored posts + seed posts + replies + reaction/endorse/bookmark states
  val combinedBundle =
    remember(vault.localPosts, vault.reactedPostIds, vault.bookmarkedIds, vault.endorsedUids, vault.blockedUids, vault.reportCountsByPost, seedRoots) {
      val hiddenIds = vault.reportCountsByPost.filter { it.value >= 10 }.keys
      val localMapped =
        vault.localPosts
          .filter { it.authorUid !in vault.blockedUids && it.id !in hiddenIds }
          .map { p ->
            val reacted = p.id in vault.reactedPostIds
            p.copy(
              isReactedByMe = reacted,
              reactionsCount = p.reactionsCount + if (reacted) 1 else 0,
              isBookmarked = p.id in vault.bookmarkedIds,
              isSubscribed = p.authorUid in vault.endorsedUids,
            )
          }
      val repliesByParent = localMapped.filter { it.parentId != null }.groupBy { it.parentId!! }
      val localRoots =
        localMapped.filter { it.parentId == null }.map { root ->
          val kids = repliesByParent[root.id].orEmpty().sortedByDescending { it.createdAtMillis }
          root.copy(repliesCount = kids.size, previewReplies = kids.take(3))
        }
      val seedMapped =
        seedRoots
          .filter { it.authorUid !in vault.blockedUids && it.id !in hiddenIds }
          .map { sp ->
            val reacted = sp.id in vault.reactedPostIds
            val seedKids =
              sp.previewReplies
                .filter { it.authorUid !in vault.blockedUids && it.id !in hiddenIds }
                .map { r ->
                  val rr = r.id in vault.reactedPostIds
                  r.copy(
                    isReactedByMe = rr,
                    reactionsCount = r.reactionsCount + if (rr) 1 else 0,
                    isSubscribed = r.authorUid in vault.endorsedUids,
                    isBookmarked = r.id in vault.bookmarkedIds,
                  )
                }
            val liveKids = repliesByParent[sp.id].orEmpty()
            val merged = (liveKids + seedKids).sortedByDescending { it.createdAtMillis }
            sp.copy(
              isReactedByMe = reacted,
              reactionsCount = sp.reactionsCount + if (reacted) 1 else 0,
              repliesCount = sp.repliesCount + liveKids.size,
              isBookmarked = sp.id in vault.bookmarkedIds,
              isSubscribed = sp.authorUid in vault.endorsedUids,
              previewReplies = merged,
            )
          }
      val allRoots = localRoots + seedMapped
      val seedRepliesOnly = seedMapped.flatMap { it.previewReplies.filter { r -> r.isSeedPost } }
      allRoots to (localMapped + seedMapped + seedRepliesOnly)
    }

  val allRoots = combinedBundle.first
  val allPostsRaw = combinedBundle.second

  // Close circle = authors you replied to or messaged
  val circleUids =
    remember(vault.localMessages, vault.localPosts, account.accountId) {
      buildSet {
        vault.localMessages.forEach { m ->
          if (m.senderId == account.accountId) add(m.targetId) else add(m.senderId)
        }
        val myParents = vault.localPosts.filter { it.authorUid == account.accountId }.mapNotNull { it.parentId }.toSet()
        vault.localPosts.filter { it.id in myParents }.forEach { add(it.authorUid) }
      }
    }

  // Unified "لك" feed algorithm (50% Priority + 50% Random Suggestions, re-shuffled on every refresh!)
  val orderedRoots =
    remember(
      allRoots,
      feedSort,
      refreshSeed,
      account.accountId,
      account.country,
      vault.endorsedUids,
      circleUids,
      vault.interactionScoresByAuthor,
      vault.watchSecondsByAuthor,
    ) {
      if (feedSort == ArqFeedSort.SAVED) {
        allRoots.filter { it.isBookmarked }.sortedByDescending { it.createdAtMillis }
      } else {
        val activeCountry =
          account.country?.takeIf { it.length == 2 }
            ?: Locale.getDefault().country.trim().uppercase().takeIf { it.length == 2 }
        BeryForYouAlgorithm.buildUnifiedFeed(
          allPosts = allRoots,
          currentUserId = account.accountId,
          activeCountry = activeCountry,
          subscribedUids = vault.endorsedUids,
          circleUids = circleUids,
          interactionScores = vault.interactionScoresByAuthor,
          watchSecondsByAuthor = vault.watchSecondsByAuthor,
          refreshSeed = refreshSeed,
        )
      }
    }

  val pagedFeed = remember(orderedRoots, visibleLimit, pageSize) {
    orderedRoots.take(visibleLimit.coerceAtLeast(pageSize))
  }

  val searchResults =
    remember(allPostsRaw, searchFilters) {
      val query = searchFilters.query.trim()
      val base =
        allPostsRaw.filter { p ->
          val typeOk =
            when (searchFilters.type) {
              ArqSearchType.ALL -> true
              ArqSearchType.POSTS -> p.parentId == null
              ArqSearchType.REPLIES -> p.parentId != null
            }
          val mediaOk = !searchFilters.hasMediaOnly || p.media.isNotEmpty()
          typeOk && mediaOk && p.reactionsCount >= searchFilters.minReactions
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
            if (dist <= (if (query.length <= 3) 0 else 2)) post to dist else null
          }
        }
      when (searchFilters.order) {
        ArqSearchOrder.RELEVANCE -> scored.sortedBy { it.second }.map { it.first }
        ArqSearchOrder.NEWEST -> scored.sortedByDescending { it.first.createdAtMillis }.map { it.first }
        ArqSearchOrder.POPULAR -> scored.sortedByDescending { it.first.reactionsCount + it.first.repliesCount * 3 }.map { it.first }
      }
    }

  // Convert local messages & notifications into UI docs
  val conversations =
    remember(vault.localMessages, account.accountId) {
      vault.localMessages
        .groupBy { it.conversationId }
        .map { (convId, msgs) ->
          val latest = msgs.maxByOrNull { it.createdAtMillis }!!
          val otherId = if (latest.senderId == account.accountId) latest.targetId else latest.senderId
          val otherName = if (latest.senderId == account.accountId) latest.targetName else latest.senderName
          BeryConversationDoc(
            id = convId,
            participants = listOf(account.accountId, otherId),
            participantNames = mapOf(account.accountId to account.fullName, otherId to otherName),
            lastMessage = latest.text,
            lastSenderUid = latest.senderId,
            updatedAt = Date(latest.createdAtMillis),
          )
        }
        .sortedByDescending { it.updatedAt?.time ?: 0L }
    }

  val activeMessages =
    remember(activeDmTarget, vault.localMessages, account.accountId) {
      val target = activeDmTarget ?: return@remember emptyList()
      val convId = listOf(account.accountId, target.userId).sorted().joinToString("_")
      vault.localMessages
        .filter { it.conversationId == convId }
        .sortedBy { it.createdAtMillis }
        .map { m ->
          BeryDirectMessageDoc(
            id = m.id,
            senderUid = m.senderId,
            senderName = m.senderName,
            text = m.text,
            createdAt = Date(m.createdAtMillis),
          )
        }
    }

  val notifDocs =
    remember(vault.localNotifications) {
      vault.localNotifications.map { n ->
        ArqNotificationDoc(
          id = n.id,
          recipientUid = account.accountId,
          fromUid = n.fromUid,
          fromName = n.fromName,
          type = if (n.type == "message") "reply_to_post" else n.type,
          postId = n.postId.ifBlank { "dm" },
          replyId = n.replyId,
          content = n.content,
          isReadFlag = n.isRead,
          createdAt = Date(n.createdAtMillis),
        )
      }
    }

  val uiState =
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
      myProfileDoc,
      allProfiles,
      vault.endorsedUids,
      vault.bookmarkedIds,
      vault.blockedUids,
      conversations,
      notifDocs,
    ) {
      ArqGlobalUiState(
        isLoading = false,
        isRefreshing = isRefreshing,
        myProfile = myProfileDoc,
        allProfiles = allProfiles,
        topAuthors = allProfiles.sortedByDescending { it.totalReactions }.take(3),
        subscriptions =
          vault.endorsedUids.map { uid ->
            val name = allProfiles.firstOrNull { it.userId == uid }?.displayName ?: "عضو"
            ArqSubscriptionDoc(userId = account.accountId, targetUid = uid, targetName = name)
          },
        notifications = notifDocs,
        conversations = conversations,
        unreadNotificationsCount = notifDocs.count { !it.isReadFlag },
        feedPosts = pagedFeed,
        allPostsRaw = allPostsRaw,
        totalFeedCount = orderedRoots.size,
        visibleCount = pagedFeed.size,
        hasMorePosts = orderedRoots.size > pagedFeed.size,
        pageSize = pageSize,
        feedSort = feedSort,
        readingScale = readingScale,
        bookmarkedIds = vault.bookmarkedIds,
        blockedUserIds = vault.blockedUids,
        followPushEnabled = followPushEnabled,
        quickDeckNotifEnabled = quickDeckEnabled,
        floatingBubbleEnabled = bubbleEnabled,
        onboardingCompleted = true,
        adsEnabled = true,
      )
    }

  // Keep Floating Circle Bubble ("الدائرة") & Notification Quick Deck ALWAYS RANDOM + synced with Messages!
  LaunchedEffect(allRoots, refreshSeed, myProfileDoc, conversations, allProfiles, quickDeckEnabled) {
    val shuffledForCircle = allRoots.shuffled(kotlin.random.Random(refreshSeed))
    BeryLiveDeckStore.updateSnapshot(
      posts = shuffledForCircle,
      myProfile = myProfileDoc,
      userId = account.accountId,
      conversations = conversations,
      profiles = allProfiles,
    )
    BeryLiveDeckStore.onRefreshRequested = {
      refreshSeed = System.currentTimeMillis()
    }
    if (quickDeckEnabled) {
      BeryNotificationHelper.showOrUpdateQuickDeck(context)
    }
  }

  LaunchedEffect(deepLink) {
    val link = deepLink ?: return@LaunchedEffect
    if (link.first.startsWith("profile:")) {
      statsAuthorUid = link.first.removePrefix("profile:")
      openThreadId = null
    } else {
      openThreadId = link.first.removePrefix("post:")
      highlightReplyId = link.second
    }
    overlayPage = BeryOverlayPage.NONE
    onDeepLinkConsumed()
  }

  val openGallery: (ArqPost, Int) -> Unit = { post, idx ->
    val imgs = post.media.filter { it.type == "image" && it.url.isNotBlank() }.map { it.url }
    if (imgs.isNotEmpty()) {
      gallerySources = imgs
      galleryInitialIndex = idx
    }
  }

  val messageAuthor: (String, String) -> Unit = { uid, name ->
    openThreadId = null
    activeDmTarget = ActiveDmTarget(uid, name)
    overlayPage = BeryOverlayPage.MESSAGES
  }

  val handleRefresh: () -> Unit = {
    scope.launch {
      isRefreshing = true
      refreshSeed = System.currentTimeMillis() // ALWAYS re-shuffle posts on refresh!
      delay(380L)
      isRefreshing = false
      showToast("تم تحديث وخلط المنشورات")
    }
  }

  if (showPromo) {
    BeryPromoVideoScreen(ctaLabel = "ابدأ التصفح في Bery", onDismiss = { showPromo = false })
    return
  }

  if (showPrivacy) {
    BeryPrivacyPolicyScreen(onBack = { showPrivacy = false })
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

  if (overlayPage != BeryOverlayPage.NONE && openThreadId == null) {
    BackHandler {
      if (overlayPage == BeryOverlayPage.MESSAGES && activeDmTarget != null) {
        activeDmTarget = null
      } else {
        overlayPage = BeryOverlayPage.NONE
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
    val useRail = maxWidth >= 600.dp
    val showBottomChrome = openThreadId == null && overlayPage == BeryOverlayPage.NONE

    Scaffold(
      containerColor = VoidBlack,
      snackbarHost = {
        SnackbarHost(snackbarHostState) { data ->
          Snackbar(snackbarData = data, containerColor = CharcoalElevated, contentColor = TextPrimary, actionColor = ArqAmber)
        }
      },
      bottomBar = {
        AnimatedVisibility(
          visible = !useRail && showBottomChrome && (barsVisible || currentTab != BeryBottomTab.FEED),
          enter = slideInVertically { it } + fadeIn(),
          exit = slideOutVertically { it } + fadeOut(),
        ) {
          NavigationBar(containerColor = ObsidianSurface, tonalElevation = 0.dp) {
            BeryBottomTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                label = {
                  Text(tab.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        if (useRail && showBottomChrome) {
          NavigationRail(containerColor = ObsidianSurface, modifier = Modifier.fillMaxHeight()) {
            BeryBottomTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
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
          when {
            activeThreadId != null -> {
              val threadPost = allPostsRaw.firstOrNull { it.id == activeThreadId }
              val threadReplies = allPostsRaw.filter { it.parentId == activeThreadId }.sortedByDescending { it.createdAtMillis }
              ArqThreadScreen(
                post = threadPost,
                replies = threadReplies,
                highlightReplyId = highlightReplyId,
                currentUserId = account.accountId,
                subscribedIds = vault.endorsedUids,
                readingScale = readingScale,
                onBack = {
                  openThreadId = null
                  highlightReplyId = null
                },
                onToggleReaction = { p -> scope.launch { deviceStore.toggleReaction(p) } },
                onToggleBookmark = { p ->
                  scope.launch {
                    val saved = deviceStore.toggleBookmark(p.id)
                    showToast(if (saved) "تم حفظ المنشور" else "تمت الإزالة من المحفوظات")
                  }
                },
                onToggleSubscribe = { uid, name, _ ->
                  scope.launch {
                    val now = deviceStore.toggleEndorse(uid)
                    showToast(if (now) "أصبحت مؤيداً لـ $name" else "تم إلغاء تأييد $name")
                  }
                },
                onQuotePost = { composerMode = LocalComposerMode.Quote(it) },
                onReportPost = { reportTargetPost = it },
                onReportUser = { _, name -> showToast("تم تسجيل بلاغ ضد $name للمراجعة") },
                onMessageAuthor = messageAuthor,
                onBlockAuthor = { uid, name ->
                  scope.launch {
                    val b = deviceStore.toggleBlock(uid)
                    showToast(if (b) "تم حظر $name" else "تم إلغاء حظر $name")
                  }
                },
                onEditPost = { composerMode = LocalComposerMode.Edit(it) },
                onDeletePost = { p ->
                  scope.launch {
                    deviceStore.deleteLocalPost(p.id)
                    if (openThreadId == p.id) openThreadId = null
                    showToast("تم حذف المنشور")
                  }
                },
                onAuthorClick = { statsAuthorUid = it },
                onImageClick = openGallery,
                onQuickSendReply = { replyTo, text, media ->
                  if (threadPost != null) {
                    scope.launch {
                      val reply =
                        ArqPost(
                          id = "rep_${System.currentTimeMillis()}",
                          authorUid = account.accountId,
                          parentId = threadPost.id,
                          replyToId = replyTo?.id,
                          authorName = "${account.fullName} (@${account.username})",
                          authorAvatar = account.avatarData,
                          country = account.country,
                          renamedFrom = null,
                          subject = "",
                          content = text,
                          media = media,
                          quoted = null,
                          reactionsCount = 0,
                          repliesCount = 0,
                          createdAtMillis = System.currentTimeMillis(),
                          updatedAtMillis = System.currentTimeMillis(),
                        )
                      deviceStore.addLocalPost(reply)
                      showToast("تم إرسال الرد")
                    }
                  }
                },
                onOpenRichReplyComposer = { replyTo ->
                  if (threadPost != null) composerMode = LocalComposerMode.RichReply(threadPost, replyTo)
                },
                onOpenQuotedPost = { qid -> openThreadId = qid },
              )
            }

            overlayPage == BeryOverlayPage.MESSAGES -> {
              BeryMessagesScreen(
                currentUserId = account.accountId,
                conversations = conversations,
                directoryProfiles = allProfiles,
                activeTarget = activeDmTarget,
                messages = activeMessages,
                isSending = false,
                onSelectTarget = { target -> activeDmTarget = target },
                onCloseChat = {
                  if (activeDmTarget != null) activeDmTarget = null
                  else overlayPage = BeryOverlayPage.NONE
                },
                onSendMessage = { targetUid, targetName, text ->
                  scope.launch {
                    deviceStore.sendLocalMessage(targetUid, targetName, text)
                    showToast("تم إرسال الرسالة")
                  }
                },
                onBlockUser = { uid, name ->
                  scope.launch {
                    deviceStore.toggleBlock(uid)
                    showToast("تم حظر $name")
                  }
                },
              )
            }

            overlayPage == BeryOverlayPage.NOTIFICATIONS -> {
              Column(modifier = Modifier.fillMaxSize()) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TextButton(onClick = { overlayPage = BeryOverlayPage.NONE }) {
                    Text("→ العودة للرئيسية", color = ArqAzureLight, fontWeight = FontWeight.Bold)
                  }
                }
                ArqNotificationsScreen(
                  notifications = notifDocs,
                  allPostsRaw = allPostsRaw,
                  quickDeckEnabled = quickDeckEnabled,
                  onOpenNotification = { notif ->
                    scope.launch { deviceStore.markNotificationRead(notif.id) }
                    if (notif.postId != "dm" && notif.postId.isNotBlank()) {
                      overlayPage = BeryOverlayPage.NONE
                      openThreadId = notif.postId
                    } else {
                      overlayPage = BeryOverlayPage.MESSAGES
                    }
                  },
                  onMarkAllRead = { scope.launch { deviceStore.markAllNotificationsRead() } },
                  onToggleQuickDeck = {
                    scope.launch {
                      val next = !quickDeckEnabled
                      prefs.setQuickDeckNotifEnabled(next)
                      if (next) BeryNotificationHelper.showOrUpdateQuickDeck(context)
                      else BeryNotificationHelper.cancelQuickDeck(context)
                    }
                  },
                  onOpenBubbleSettings = {
                    overlayPage = BeryOverlayPage.NONE
                    currentTab = BeryBottomTab.PROFILE
                  },
                  onRefreshFeed = handleRefresh,
                  onOpenMessages = { overlayPage = BeryOverlayPage.MESSAGES },
                )
              }
            }

            currentTab == BeryBottomTab.FEED -> {
              ArqFeedScreen(
                state = uiState,
                searchFilters = searchFilters,
                searchResults = searchResults,
                currentUserId = account.accountId,
                isSubmittingPost = false,
                listState = feedListState,
                barsVisible = barsVisible,
                onBarsVisibilityChange = { barsVisible = it },
                onRefreshFeed = handleRefresh,
                onSelectSort = { feedSort = it },
                onRefreshRandom = {
                  refreshSeed = System.currentTimeMillis()
                  showToast("تم تبديل الترتيب العشوائي")
                },
                onLoadMore = { visibleLimit += pageSize },
                onUpdateSearchFilters = { transform -> searchFilters = transform(searchFilters) },
                onOpenNewPost = { composerMode = LocalComposerMode.NewPost },
                onQuickInlineReply = { parent, replyTo, text, media ->
                  scope.launch {
                    deviceStore.addLocalPost(
                      ArqPost(
                        id = "rep_${System.currentTimeMillis()}",
                        authorUid = account.accountId,
                        parentId = parent.id,
                        replyToId = replyTo?.id,
                        authorName = "${account.fullName} (@${account.username})",
                        authorAvatar = account.avatarData,
                        country = account.country,
                        renamedFrom = null,
                        subject = "",
                        content = text,
                        media = media,
                        quoted = null,
                        reactionsCount = 0,
                        repliesCount = 0,
                        createdAtMillis = System.currentTimeMillis(),
                        updatedAtMillis = System.currentTimeMillis(),
                      ),
                    )
                    showToast("تم إرسال الرد")
                  }
                },
                onOpenThread = { pid -> openThreadId = pid },
                onToggleReaction = { p -> scope.launch { deviceStore.toggleReaction(p) } },
                onToggleBookmark = { p ->
                  scope.launch {
                    val saved = deviceStore.toggleBookmark(p.id)
                    showToast(if (saved) "تم حفظ المنشور" else "تمت الإزالة من المحفوظات")
                  }
                },
                onToggleSubscribe = { uid, name, _ ->
                  scope.launch {
                    val now = deviceStore.toggleEndorse(uid)
                    showToast(if (now) "أصبحت مؤيداً لـ $name" else "تم إلغاء تأييد $name")
                  }
                },
                onQuotePost = { composerMode = LocalComposerMode.Quote(it) },
                onRepost = { target ->
                  val q = ArqQuotedPost(target.parentId ?: target.id, target.authorName, target.subject, target.content.take(220))
                  scope.launch {
                    deviceStore.addLocalPost(
                      ArqPost(
                        id = "post_${System.currentTimeMillis()}",
                        authorUid = account.accountId,
                        parentId = null,
                        replyToId = null,
                        authorName = "${account.fullName} (@${account.username})",
                        authorAvatar = account.avatarData,
                        country = account.country,
                        renamedFrom = null,
                        subject = "",
                        content = "",
                        media = emptyList(),
                        quoted = q,
                        reactionsCount = 0,
                        repliesCount = 0,
                        createdAtMillis = System.currentTimeMillis(),
                        updatedAtMillis = System.currentTimeMillis(),
                      ),
                    )
                    showToast("تمت إعادة النشر")
                  }
                },
                onReportPost = { reportTargetPost = it },
                onReportUser = { _, name -> showToast("تم إرسال بلاغ ضد $name") },
                onBlockAuthor = { uid, name ->
                  scope.launch {
                    val b = deviceStore.toggleBlock(uid)
                    showToast(if (b) "تم حظر $name" else "تم إلغاء حظر $name")
                  }
                },
                onMessageAuthor = messageAuthor,
                onEditPost = { composerMode = LocalComposerMode.Edit(it) },
                onDeletePost = { p -> scope.launch { deviceStore.deleteLocalPost(p.id); showToast("تم حذف المنشور") } },
                onAuthorClick = { statsAuthorUid = it },
                onImageClick = openGallery,
                onEnableNotifications = { scope.launch { prefs.setQuickDeckNotifEnabled(true) } },
                onOpenNotifications = { overlayPage = BeryOverlayPage.NOTIFICATIONS },
                onOpenMessages = { overlayPage = BeryOverlayPage.MESSAGES },
                onAuthorWatched = { uid, sec -> scope.launch { deviceStore.addWatchSeconds(uid, sec) } },
              )
            }

            else -> {
              // Profile Tab with Device Transfer Code + Saved Account Switcher + ARQOVEN Badge
              Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                  color = ObsidianSurface,
                  border = BorderStroke(1.dp, HairlineBorder),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Key, null, tint = GreentextBright, modifier = Modifier.size(19.dp))
                        Column {
                          Text("حساب الجهاز ورمز النقل", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                          Text(
                            text = "@${account.username} • ${account.transferCode}",
                            color = ArqAzureLight,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                          )
                        }
                      }
                      Row {
                        IconButton(
                          onClick = {
                            clipboard.setText(AnnotatedString(account.transferCode))
                            showToast("تم نسخ رمز النقل")
                          },
                        ) {
                          Icon(Icons.Outlined.Share, contentDescription = "نسخ الرمز", tint = ArqAzureLight, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                          onClick = { showTransferDialog = true },
                          modifier = Modifier.testTag("open_transfer_dialog_button"),
                        ) {
                          Icon(Icons.Outlined.SwapHoriz, contentDescription = "إدارة الحسابات والنقل", tint = GreentextBright, modifier = Modifier.size(20.dp))
                        }
                      }
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      ArqovenCompanyBadge(compact = true)
                      TextButton(onClick = { showTransferDialog = true }) {
                        Text("إعدادات رمز النقل", color = ArqAzureLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                }

                Box(modifier = Modifier.weight(1f)) {
                  ArqProfileScreen(
                    state = uiState,
                    currentUserId = account.accountId,
                    userEmail = account.email ?: account.phone,
                    onUpdateAvatar = { data -> scope.launch { deviceStore.updateActiveProfile(avatarData = data); showToast("تم تحديث الصورة") } },
                    onChangeName = { newName, onDone ->
                      scope.launch {
                        deviceStore.updateActiveProfile(fullName = newName)
                        showToast("تم تحديث الاسم الكامل")
                        onDone()
                      }
                    },
                    onUpdateMyCountry = { code ->
                      scope.launch { deviceStore.updateActiveProfile(country = code); showToast("تم تحديث بلدك") }
                    },
                    onSelectPageSize = { sz ->
                      scope.launch { prefs.setPageSize(sz); visibleLimit = sz }
                    },
                    onOpenSavedPosts = {
                      feedSort = ArqFeedSort.SAVED
                      currentTab = BeryBottomTab.FEED
                    },
                    onToggleFollowPush = { scope.launch { prefs.setFollowPushEnabled(it) } },
                    onToggleQuickDeck = { enabled ->
                      scope.launch {
                        prefs.setQuickDeckNotifEnabled(enabled)
                        if (enabled) BeryNotificationHelper.showOrUpdateQuickDeck(context)
                        else BeryNotificationHelper.cancelQuickDeck(context)
                      }
                    },
                    onToggleFloatingBubble = { scope.launch { prefs.setFloatingBubbleEnabled(it) } },
                    onWatchPromo = { showPromo = true },
                    onOpenPrivacyPolicy = { showPrivacy = true },
                    onToggleSubscribe = { uid, name, _ ->
                      scope.launch { deviceStore.toggleEndorse(uid); showToast("تم تحديث التأييد لـ $name") }
                    },
                    onMessageAuthor = messageAuthor,
                    onUnblockUser = { uid, name -> scope.launch { deviceStore.toggleBlock(uid); showToast("تم إلغاء حظر $name") } },
                    onAuthorClick = { statsAuthorUid = it },
                    onOpenThread = { pid -> openThreadId = pid },
                    onToggleReaction = { p -> scope.launch { deviceStore.toggleReaction(p) } },
                    onToggleBookmark = { p -> scope.launch { deviceStore.toggleBookmark(p.id) } },
                    onQuotePost = { composerMode = LocalComposerMode.Quote(it) },
                    onRepost = { showToast("تمت إعادة النشر") },
                    onEditPost = { composerMode = LocalComposerMode.Edit(it) },
                    onDeletePost = { p -> scope.launch { deviceStore.deleteLocalPost(p.id); showToast("تم حذف المنشور") } },
                    onImageClick = openGallery,
                    onSignOut = { showTransferDialog = true },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Composer Sheet
  when (val mode = composerMode) {
    null -> Unit
    LocalComposerMode.NewPost -> {
      ArqComposerSheet(
        title = "منشور جديد في Bery",
        isSubmitting = false,
        onDismiss = { composerMode = null },
        onSubmit = { subject, content, media ->
          scope.launch {
            deviceStore.addLocalPost(
              ArqPost(
                id = "post_${System.currentTimeMillis()}",
                authorUid = account.accountId,
                parentId = null,
                replyToId = null,
                authorName = "${account.fullName} (@${account.username})",
                authorAvatar = account.avatarData,
                country = account.country,
                renamedFrom = null,
                subject = subject,
                content = content,
                media = media,
                quoted = null,
                reactionsCount = 0,
                repliesCount = 0,
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis(),
              ),
            )
            composerMode = null
            showToast("تم النشر بنجاح")
          }
        },
      )
    }
    is LocalComposerMode.Quote -> {
      val q = ArqQuotedPost(mode.target.parentId ?: mode.target.id, mode.target.authorName, mode.target.subject, mode.target.content.take(240))
      ArqComposerSheet(
        title = "اقتباس منشور",
        quotedPost = q,
        isSubmitting = false,
        submitLabel = "نشر الاقتباس",
        onDismiss = { composerMode = null },
        onSubmit = { subject, content, media ->
          scope.launch {
            deviceStore.addLocalPost(
              ArqPost(
                id = "post_${System.currentTimeMillis()}",
                authorUid = account.accountId,
                parentId = null,
                replyToId = null,
                authorName = "${account.fullName} (@${account.username})",
                authorAvatar = account.avatarData,
                country = account.country,
                renamedFrom = null,
                subject = subject,
                content = content,
                media = media,
                quoted = q,
                reactionsCount = 0,
                repliesCount = 0,
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis(),
              ),
            )
            composerMode = null
            showToast("تم نشر الاقتباس")
          }
        },
      )
    }
    is LocalComposerMode.Edit -> {
      ArqComposerSheet(
        title = "تعديل المنشور",
        initialSubject = mode.target.subject,
        initialContent = mode.target.content,
        showSubjectField = mode.target.parentId == null,
        isEditing = true,
        isSubmitting = false,
        submitLabel = "حفظ التعديل",
        onDismiss = { composerMode = null },
        onSubmit = { subject, content, _ ->
          scope.launch {
            deviceStore.editLocalPost(mode.target.id, subject, content)
            composerMode = null
            showToast("تم حفظ التعديل")
          }
        },
      )
    }
    is LocalComposerMode.RichReply -> {
      ArqComposerSheet(
        title = "رد مع وسائط أو صوت",
        showSubjectField = false,
        isSubmitting = false,
        submitLabel = "إرسال الرد",
        onDismiss = { composerMode = null },
        onSubmit = { _, content, media ->
          scope.launch {
            deviceStore.addLocalPost(
              ArqPost(
                id = "rep_${System.currentTimeMillis()}",
                authorUid = account.accountId,
                parentId = mode.parentPost.id,
                replyToId = mode.replyTo?.id,
                authorName = "${account.fullName} (@${account.username})",
                authorAvatar = account.avatarData,
                country = account.country,
                renamedFrom = null,
                subject = "",
                content = content,
                media = media,
                quoted = null,
                reactionsCount = 0,
                repliesCount = 0,
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis(),
              ),
            )
            composerMode = null
            showToast("تم إرسال الرد")
          }
        },
      )
    }
  }

  // Report Dialog (auto-delete at 10 reports)
  val rPost = reportTargetPost
  if (rPost != null) {
    BeryReportDialog(
      authorName = rPost.authorName,
      isUserReport = false,
      onDismiss = { reportTargetPost = null },
      onSubmit = { _, _ ->
        reportTargetPost = null
        scope.launch {
          val deleted = deviceStore.reportPost(rPost.id)
          showToast(if (deleted) "تم حذف المنشور لتجاوزه 10 بلاغات" else "تم تسجيل البلاغ للمراجعة")
        }
      },
    )
  }

  // Author Stats Bottom Sheet (shows media!)
  val authorUid = statsAuthorUid
  if (authorUid != null) {
    val profile = allProfiles.firstOrNull { it.userId == authorUid }
    if (profile != null) {
      val isSub = authorUid in vault.endorsedUids
      val authorPosts = allPostsRaw.filter { it.authorUid == authorUid && it.parentId == null }.sortedByDescending { it.createdAtMillis }
      ArqUserStatsSheet(
        profile = profile,
        isSelf = authorUid == account.accountId,
        isSubscribed = isSub,
        userPosts = authorPosts,
        onToggleSubscribe = { scope.launch { deviceStore.toggleEndorse(authorUid); showToast("تم تحديث التأييد") } },
        onMessageAuthor = { messageAuthor(profile.userId, profile.displayName) },
        onBlockAuthor = { scope.launch { deviceStore.toggleBlock(profile.userId); showToast("تم الحظر") } },
        onOpenPost = { pid -> statsAuthorUid = null; openThreadId = pid },
        onDismiss = { statsAuthorUid = null },
      )
    } else {
      statsAuthorUid = null
    }
  }

  // Locked Device Account & Transfer Code Dialog (No switching or creating another account on this device)
  if (showTransferDialog) {
    AlertDialog(
      onDismissRequest = { showTransferDialog = false },
      containerColor = ObsidianSurface,
      title = { Text("حساب الجهاز الدائم ورمز النقل", color = ArqAzureLight, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "هذا الحساب مرتبط بهذا الجهاز بشكل دائم ولا يمكن إنشاء حساب جديد أو تغييره من هنا. يمكنك استخدام رمز النقل فقط لنقله إلى جهاز آخر بعد تأكيدك.",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp,
          )
          Surface(color = CharcoalElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("الاسم الكامل: ${account.fullName}", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
              Text("المعرّف الدائم: @${account.username}", color = ArqAzureLight, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp)
            }
          }
          Surface(color = CharcoalElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("رمز النقل العشوائي:", color = TextMuted, fontSize = 11.sp)
                Text(account.transferCode, color = GreentextBright, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              }
              Row {
                IconButton(
                  onClick = {
                    clipboard.setText(AnnotatedString(account.transferCode))
                    showToast("تم نسخ رمز النقل")
                  },
                ) {
                  Icon(Icons.Outlined.Share, contentDescription = "نسخ رمز النقل", tint = ArqAzureLight)
                }
                IconButton(
                  onClick = {
                    scope.launch {
                      val fresh = deviceStore.regenerateTransferCode(account.accountId)
                      showToast("تم توليد رمز جديد: $fresh")
                    }
                  },
                ) {
                  Icon(Icons.Outlined.Refresh, contentDescription = "توليد رمز جديد", tint = ArqAzureLight)
                }
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("طلب تأكيد عند النقل لجهاز آخر", color = TextPrimary, fontSize = 12.5.sp)
            Switch(
              checked = account.requireConfirmOnTransfer,
              onCheckedChange = { req -> scope.launch { deviceStore.setRequireConfirmOnTransfer(account.accountId, req) } },
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showTransferDialog = false }) { Text("إغلاق", color = ArqAzureLight) }
      },
    )
  }
}
