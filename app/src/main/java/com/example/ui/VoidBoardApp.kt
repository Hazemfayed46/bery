package com.example.ui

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.arqoven.data.ArqActionState
import com.example.arqoven.data.ArqFeedSort
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.ArqQuotedPost
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.overlay.BeryFloatingBubbleService
import com.example.arqoven.ui.ArqMainViewModel
import com.example.arqoven.ui.components.ArqComposerSheet
import com.example.arqoven.ui.components.ArqUserStatsSheet
import com.example.arqoven.ui.components.BeryReportDialog
import com.example.arqoven.ui.screens.ArqFeedScreen
import com.example.arqoven.ui.screens.ArqMediaGalleryScreen
import com.example.arqoven.ui.screens.ArqNotificationsScreen
import com.example.arqoven.ui.screens.ArqProfileScreen
import com.example.arqoven.ui.screens.ArqThreadScreen
import com.example.arqoven.ui.screens.BeryMessagesScreen
import com.example.arqoven.ui.screens.BeryPrivacyPolicyScreen
import com.example.arqoven.ui.screens.BeryPromoVideoScreen
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutUser
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireCoral
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

private enum class ArqTab(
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

private sealed interface ComposerMode {
  data object NewPost : ComposerMode
  data class Quote(val target: ArqPost) : ComposerMode
  data class Edit(val target: ArqPost) : ComposerMode
  data class RichReply(val parentPost: ArqPost, val replyTo: ArqPost?) : ComposerMode
}

private sealed interface ReportTarget {
  data class Post(val post: ArqPost) : ReportTarget
  data class User(val uid: String, val name: String) : ReportTarget
}

@Composable
fun VoidBoardApp(
  container: VoidBoardContainer,
  deepLink: Pair<String, String?>? = null,
  onDeepLinkConsumed: () -> Unit = {},
) {
  val authUser by remember { Firebase.auth.authStateFlow() }
    .collectAsState(initial = Firebase.auth.currentUser)

  var showPreAuthPrivacyPolicy by remember { mutableStateOf(false) }
  var showPreAuthPromo by remember { mutableStateOf(false) }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    val activeUser = authUser
    if (activeUser == null) {
      if (showPreAuthPromo) {
        com.example.arqoven.ui.screens.BeryPromoVideoScreen(
          ctaLabel = "سجّل وجرّب bery الآن",
          onDismiss = { showPreAuthPromo = false },
        )
      } else if (showPreAuthPrivacyPolicy) {
        BeryPrivacyPolicyScreen(onBack = { showPreAuthPrivacyPolicy = false })
      } else {
        AuthScreen(
          onAuthSuccess = {},
          onOpenPrivacyPolicy = { showPreAuthPrivacyPolicy = true },
          onWatchPromo = { showPreAuthPromo = true },
        )
      }
    } else {
      key(activeUser.uid) {
        ArqAuthenticatedShell(
          container = container,
          user = activeUser,
          deepLink = deepLink,
          onDeepLinkConsumed = onDeepLinkConsumed,
        )
      }
    }
  }
}

@Composable
private fun ArqAuthenticatedShell(
  container: VoidBoardContainer,
  user: FirebaseUser,
  deepLink: Pair<String, String?>?,
  onDeepLinkConsumed: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val repository = remember(user.uid) { container.arqRepositoryForUser(user) }
  val vm: ArqMainViewModel =
    viewModel(
      key = "arq_main_${user.uid}",
      factory =
        arqMainViewModelFactory(
          repository = repository,
          preferences = container.arqPreferences,
          userId = user.uid,
          appContext = container.appContext,
        ),
    )

  val state by vm.uiState.collectAsStateWithLifecycle()
  val searchFilters by vm.searchFilters.collectAsStateWithLifecycle()
  val searchResults by vm.searchResults.collectAsStateWithLifecycle()
  val actionState by vm.actionState.collectAsStateWithLifecycle()
  val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
  val bannerAlert by vm.bannerAlert.collectAsStateWithLifecycle()
  val activeDmTarget by vm.activeDmTarget.collectAsStateWithLifecycle()
  val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(toastMessage) {
    val msg = toastMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    vm.consumeToast()
  }

  LaunchedEffect(bannerAlert) {
    if (bannerAlert != null) {
      delay(6_000L)
      vm.dismissBanner()
    }
  }

  var currentTab by remember { mutableStateOf(ArqTab.FEED) }
  var openThreadId by remember { mutableStateOf<String?>(null) }
  var highlightReplyId by remember { mutableStateOf<String?>(null) }
  var composerMode by remember { mutableStateOf<ComposerMode?>(null) }
  var statsAuthorUid by remember { mutableStateOf<String?>(null) }
  var pendingDeletePost by remember { mutableStateOf<ArqPost?>(null) }
  var pendingReportTarget by remember { mutableStateOf<ReportTarget?>(null) }
  var gallerySources by remember { mutableStateOf<List<String>?>(null) }
  var galleryInitialIndex by remember { mutableIntStateOf(0) }
  var showPrivacyPolicy by remember { mutableStateOf(false) }
  var showPromoVideo by remember { mutableStateOf(false) }
  var barsVisible by remember { mutableStateOf(true) }
  val feedListState = rememberLazyListState()

  LaunchedEffect(currentTab, openThreadId) {
    barsVisible = true
  }

  LaunchedEffect(deepLink) {
    val link = deepLink ?: return@LaunchedEffect
    if (link.first.startsWith("profile:")) {
      statsAuthorUid = link.first.removePrefix("profile:")
      openThreadId = null
      highlightReplyId = null
    } else {
      openThreadId = link.first.removePrefix("post:")
      highlightReplyId = link.second
    }
    showPrivacyPolicy = false
    showPromoVideo = false
    barsVisible = true
    onDeepLinkConsumed()
  }

  val openGallery: (ArqPost, Int) -> Unit = { post, idx ->
    val imgs = post.media.filter { it.type == "image" && it.url.isNotBlank() }.map { it.url }
    if (imgs.isNotEmpty()) {
      gallerySources = imgs
      galleryInitialIndex = idx
    }
  }

  val openThread: (String, String?) -> Unit = { postId, replyId ->
    openThreadId = postId
    highlightReplyId = replyId
  }

  val messageAuthor: (String, String) -> Unit = { authorUid, authorName ->
    openThreadId = null
    highlightReplyId = null
    currentTab = ArqTab.MESSAGES
    vm.openDmChat(authorUid, authorName)
  }

  if (!state.onboardingCompleted) {
    BeryPromoVideoScreen(
      ctaLabel = "ابدأ التصفح في bery",
      onDismiss = vm::completeOnboarding,
    )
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

  if (showPromoVideo) {
    com.example.arqoven.ui.screens.BeryPromoVideoScreen(
      ctaLabel = "ابدأ التصفح في bery",
      onDismiss = { showPromoVideo = false },
    )
    return
  }

  if (showPrivacyPolicy) {
    BeryPrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
    return
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
    val useRail = maxWidth >= 600.dp
    val showChrome = openThreadId == null && !(currentTab == ArqTab.MESSAGES && activeDmTarget != null)

    Scaffold(
      containerColor = VoidBlack,
      snackbarHost = {
        SnackbarHost(snackbarHostState) { data ->
          Snackbar(
            snackbarData = data,
            containerColor = CharcoalElevated,
            contentColor = TextPrimary,
            actionColor = ArqAmber,
          )
        }
      },
      bottomBar = {
        AnimatedVisibility(
          visible = !useRail && showChrome && (barsVisible || currentTab != ArqTab.FEED),
          enter = slideInVertically { it } + fadeIn(),
          exit = slideOutVertically { it } + fadeOut(),
        ) {
          NavigationBar(containerColor = ObsidianSurface, tonalElevation = 0.dp) {
            ArqTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  ArqTabIcon(
                    tab = tab,
                    selected = selected,
                    unreadCount = state.unreadNotificationsCount,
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
            ArqTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  ArqTabIcon(
                    tab = tab,
                    selected = selected,
                    unreadCount = state.unreadNotificationsCount,
                  )
                },
                label = {
                  Text(
                    text = tab.label,
                    maxLines = 1,
                  )
                },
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
            val threadPost = vm.postById(activeThreadId)
            val threadReplies = vm.repliesFor(activeThreadId)
            ArqThreadScreen(
              post = threadPost,
              replies = threadReplies,
              highlightReplyId = highlightReplyId,
              currentUserId = user.uid,
              subscribedIds = state.subscriptions.map { it.targetUid }.toSet(),
              readingScale = state.readingScale,
              onBack = {
                openThreadId = null
                highlightReplyId = null
              },
              onToggleReaction = vm::toggleReaction,
              onToggleBookmark = vm::toggleBookmark,
              onToggleSubscribe = vm::toggleSubscription,
              onQuotePost = { composerMode = ComposerMode.Quote(it) },
              onReportPost = { pendingReportTarget = ReportTarget.Post(it) },
              onReportUser = { uid, name -> pendingReportTarget = ReportTarget.User(uid, name) },
              onMessageAuthor = messageAuthor,
              onBlockAuthor = vm::toggleBlockUser,
              onEditPost = { composerMode = ComposerMode.Edit(it) },
              onDeletePost = { pendingDeletePost = it },
              onAuthorClick = { statsAuthorUid = it },
              onImageClick = openGallery,
              onQuickSendReply = { replyTo, text, media ->
                if (threadPost != null) {
                  vm.createReply(threadPost, replyTo, text, media)
                }
              },
              onOpenRichReplyComposer = { replyTo ->
                if (threadPost != null) {
                  composerMode = ComposerMode.RichReply(threadPost, replyTo)
                }
              },
              onOpenQuotedPost = { quotedId -> openThread(quotedId, null) },
            )
          } else {
            when (currentTab) {
              ArqTab.FEED ->
                ArqFeedScreen(
                  state = state,
                  searchFilters = searchFilters,
                  searchResults = searchResults,
                  currentUserId = user.uid,
                  isSubmittingPost = actionState is ArqActionState.Working,
                  listState = feedListState,
                  barsVisible = barsVisible,
                  onBarsVisibilityChange = { barsVisible = it },
                  onRefreshFeed = vm::refreshFeed,
                  onSelectSort = vm::setSort,
                  onRefreshRandom = vm::refreshRandomDiscovery,
                  onLoadMore = vm::loadMorePosts,
                  onUpdateSearchFilters = vm::updateSearchFilters,
                  onOpenNewPost = { composerMode = ComposerMode.NewPost },
                  onQuickInlineReply = { parentPost, replyTo, text, media ->
                    vm.createReply(parentPost, replyTo, text, media)
                  },
                  onOpenThread = { postId -> openThread(postId, null) },
                  onToggleReaction = vm::toggleReaction,
                  onToggleBookmark = vm::toggleBookmark,
                  onToggleSubscribe = vm::toggleSubscription,
                  onQuotePost = { composerMode = ComposerMode.Quote(it) },
                  onRepost = vm::repost,
                  onReportPost = { pendingReportTarget = ReportTarget.Post(it) },
                  onReportUser = { uid, name -> pendingReportTarget = ReportTarget.User(uid, name) },
                  onBlockAuthor = vm::toggleBlockUser,
                  onMessageAuthor = messageAuthor,
                  onEditPost = { composerMode = ComposerMode.Edit(it) },
                  onDeletePost = { pendingDeletePost = it },
                  onAuthorClick = { statsAuthorUid = it },
                  onImageClick = openGallery,
                  onEnableNotifications = {
                    vm.setFollowPushEnabled(true)
                    if (state.quickDeckNotifEnabled) {
                      BeryNotificationHelper.showOrUpdateQuickDeck(context)
                    }
                  },
                )

              ArqTab.MESSAGES ->
                BeryMessagesScreen(
                  currentUserId = user.uid,
                  conversations = state.conversations,
                  directoryProfiles = state.allProfiles,
                  activeTarget = activeDmTarget,
                  messages = activeMessages,
                  isSending = actionState is ArqActionState.Working,
                  onSelectTarget = { target -> vm.openDmChat(target.userId, target.displayName) },
                  onCloseChat = vm::closeDmChat,
                  onSendMessage = vm::sendDirectMessage,
                  onBlockUser = vm::toggleBlockUser,
                )

              ArqTab.NOTIFICATIONS ->
                ArqNotificationsScreen(
                  notifications = state.notifications,
                  allPostsRaw = state.allPostsRaw,
                  quickDeckEnabled = state.quickDeckNotifEnabled,
                  onOpenNotification = { notif ->
                    if (!notif.isReadFlag) vm.markNotificationRead(notif.id)
                    openThread(notif.postId, notif.replyId)
                  },
                  onMarkAllRead = vm::markAllNotificationsRead,
                  onToggleQuickDeck = {
                    vm.setQuickDeckNotifEnabled(!state.quickDeckNotifEnabled)
                  },
                  onOpenBubbleSettings = { currentTab = ArqTab.PROFILE },
                  onRefreshFeed = vm::refreshFeed,
                  onOpenMessages = { currentTab = ArqTab.MESSAGES },
                )

              ArqTab.PROFILE ->
                ArqProfileScreen(
                  state = state,
                  currentUserId = user.uid,
                  userEmail = user.email,
                  onUpdateAvatar = vm::updateAvatar,
                  onChangeName = { name, onDone -> vm.changeDisplayName(name, onDone) },
                  onUpdateMyCountry = vm::updateMyCountry,
                  onSelectPageSize = vm::setPageSize,
                  onOpenSavedPosts = {
                    vm.setSort(ArqFeedSort.SAVED)
                    currentTab = ArqTab.FEED
                  },
                  onToggleFollowPush = vm::setFollowPushEnabled,
                  onToggleQuickDeck = vm::setQuickDeckNotifEnabled,
                  onToggleFloatingBubble = vm::setFloatingBubbleEnabled,
                  onWatchPromo = { showPromoVideo = true },
                  onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                  onToggleSubscribe = vm::toggleSubscription,
                  onMessageAuthor = messageAuthor,
                  onUnblockUser = vm::toggleBlockUser,
                  onAuthorClick = { statsAuthorUid = it },
                  onOpenThread = { postId -> openThread(postId, null) },
                  onToggleReaction = vm::toggleReaction,
                  onToggleBookmark = vm::toggleBookmark,
                  onQuotePost = { composerMode = ComposerMode.Quote(it) },
                  onRepost = vm::repost,
                  onEditPost = { composerMode = ComposerMode.Edit(it) },
                  onDeletePost = { pendingDeletePost = it },
                  onImageClick = openGallery,
                  onSignOut = {
                    BeryFloatingBubbleService.stop(context)
                    BeryNotificationHelper.cancelQuickDeck(context)
                    vm.setFloatingBubbleEnabled(false)
                    signOutUser(credentialManager = credentialManager, scope = scope)
                  },
                )
            }
          }
        }
      }
    }

    // Slide-down live notifBadge alert banner
    AnimatedVisibility(
      visible = bannerAlert != null,
      enter = slideInVertically { -it } + fadeIn(),
      exit = slideOutVertically { -it } + fadeOut(),
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      val alert = bannerAlert
      if (alert != null) {
        Surface(
          color = CharcoalElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ArqAmber),
          shadowElevation = 8.dp,
          modifier =
            Modifier
              .widthIn(max = 560.dp)
              .fillMaxWidth()
              .clickable {
                vm.dismissBanner()
                openThread(alert.postId, alert.replyId)
              }
              .testTag("notif_badge_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = alert.title,
              color = ArqAzureLight,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = vm::dismissBanner,
              modifier = Modifier.testTag("dismiss_notif_banner"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "إغلاق التنبيه",
                tint = TextMuted,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }

  // Composer Modal (New Post / Quote / Edit / Rich Reply)
  when (val mode = composerMode) {
    null -> Unit
    ComposerMode.NewPost -> {
      ArqComposerSheet(
        title = "منشور جديد",
        isSubmitting = actionState is ArqActionState.Working,
        onDismiss = { composerMode = null },
        onSubmit = { subject, content, media ->
          vm.createPost(subject, content, media, null, null) {
            composerMode = null
            vm.clearActionState()
          }
        },
      )
    }

    is ComposerMode.Quote -> {
      val q =
        ArqQuotedPost(
          postId = mode.target.parentId ?: mode.target.id,
          authorName = mode.target.authorName,
          subject = mode.target.subject,
          excerpt = mode.target.content.take(240),
        )
      ArqComposerSheet(
        title = "اقتباس منشور",
        quotedPost = q,
        isSubmitting = actionState is ArqActionState.Working,
        submitLabel = "نشر الاقتباس",
        onDismiss = { composerMode = null },
        onSubmit = { subject, content, media ->
          vm.createPost(subject, content, media, q, if (mode.target.isSeedPost) null else mode.target.authorUid) {
            composerMode = null
            vm.clearActionState()
          }
        },
      )
    }

    is ComposerMode.Edit -> {
      ArqComposerSheet(
        title = "تعديل المنشور",
        initialSubject = mode.target.subject,
        initialContent = mode.target.content,
        showSubjectField = mode.target.parentId == null,
        isEditing = true,
        isSubmitting = actionState is ArqActionState.Working,
        submitLabel = "حفظ التعديل",
        onDismiss = { composerMode = null },
        onSubmit = { subject, content, _ ->
          vm.editPost(mode.target, subject, content) {
            composerMode = null
            vm.clearActionState()
          }
        },
      )
    }

    is ComposerMode.RichReply -> {
      ArqComposerSheet(
        title =
          if (mode.replyTo != null) "رد على ${mode.replyTo.authorName}"
          else "إضافة رد مع وسائط",
        showSubjectField = false,
        isSubmitting = actionState is ArqActionState.Working,
        submitLabel = "إرسال الرد",
        onDismiss = { composerMode = null },
        onSubmit = { _, content, media ->
          vm.createReply(mode.parentPost, mode.replyTo, content, media) {
            composerMode = null
            vm.clearActionState()
          }
        },
      )
    }
  }

  // Author Stats Bottom Sheet (with Direct Message action, no country flag)
  val authorUid = statsAuthorUid
  if (authorUid != null) {
    val profile = state.allProfiles.firstOrNull { it.userId == authorUid }
    if (profile != null) {
      val isSub = state.subscriptions.any { it.targetUid == authorUid }
      val authorPosts =
        state.allPostsRaw
          .filter { it.authorUid == authorUid && it.parentId == null }
          .sortedByDescending { it.createdAtMillis }
      ArqUserStatsSheet(
        profile = profile,
        isSelf = authorUid == user.uid,
        isSubscribed = isSub,
        userPosts = authorPosts,
        onToggleSubscribe = {
          vm.toggleSubscription(profile.userId, profile.displayName, isSub)
        },
        onMessageAuthor = { messageAuthor(profile.userId, profile.displayName) },
        onBlockAuthor = { vm.toggleBlockUser(profile.userId, profile.displayName) },
        onOpenPost = { postId ->
          statsAuthorUid = null
          openThread(postId, null)
        },
        onDismiss = { statsAuthorUid = null },
      )
    } else {
      statsAuthorUid = null
    }
  }

  // UGC Report Dialog (Post or User)
  when (val target = pendingReportTarget) {
    null -> Unit
    is ReportTarget.Post -> {
      BeryReportDialog(
        authorName = target.post.authorName,
        isUserReport = false,
        onDismiss = { pendingReportTarget = null },
        onSubmit = { reason, details ->
          pendingReportTarget = null
          vm.submitReport(target.post, reason, details)
        },
      )
    }
    is ReportTarget.User -> {
      BeryReportDialog(
        authorName = target.name,
        isUserReport = true,
        onDismiss = { pendingReportTarget = null },
        onSubmit = { reason, details ->
          pendingReportTarget = null
          vm.submitUserReport(target.uid, target.name, reason, details)
        },
      )
    }
  }

  // Delete Confirmation Dialog
  val toDelete = pendingDeletePost
  if (toDelete != null) {
    AlertDialog(
      onDismissRequest = { pendingDeletePost = null },
      containerColor = ObsidianSurface,
      title = { Text("تأكيد الحذف", color = FireCoral) },
      text = {
        Text(
          "هل أنت متأكد من حذف هذا المنشور نهائياً؟ لا يمكن التراجع عن هذا الإجراء.",
          color = TextSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            pendingDeletePost = null
            vm.deletePost(toDelete) {
              if (openThreadId == toDelete.id) openThreadId = null
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = FireCoral, contentColor = Color.White),
          modifier = Modifier.testTag("confirm_delete_button"),
        ) {
          Text("حذف", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeletePost = null }) {
          Text("إلغاء", color = ArqAzureLight)
        }
      },
    )
  }
}

@Composable
private fun ArqTabIcon(
  tab: ArqTab,
  selected: Boolean,
  unreadCount: Int,
) {
  val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
  if (tab == ArqTab.NOTIFICATIONS && unreadCount > 0) {
    BadgedBox(
      badge = {
        Badge(containerColor = FireCoral, contentColor = Color.White) {
          Text(if (unreadCount > 99) "99+" else "$unreadCount")
        }
      },
    ) {
      Icon(imageVector = icon, contentDescription = tab.label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = tab.label)
  }
}
