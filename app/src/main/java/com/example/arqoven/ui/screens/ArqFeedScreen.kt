package com.example.arqoven.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.ArqFeedSort
import com.example.arqoven.data.ArqMediaItem
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.ArqSearchField
import com.example.arqoven.data.ArqSearchFilters
import com.example.arqoven.data.ArqSearchOrder
import com.example.arqoven.data.ArqSearchType
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.ui.ArqGlobalUiState
import com.example.arqoven.ui.components.ArqPostCard
import com.example.arqoven.ui.components.ArqovenBrandHeader
import com.example.arqoven.ui.components.BeryAdBanner
import com.example.arqoven.ui.components.BeryFeedSkeletonLoader
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.launch

/**
 * Native bery Feed Screen:
 * - Zero dividers between posts (seamless pure-black rhythm)
 * - Swipe-up hides top & bottom bars, swipe-down reveals them smoothly
 * - Pull-to-refresh + Refresh button
 * - Instagram-style algorithm chips (For You / Endorsed & Circle / Random / Trending / Newest / Saved)
 * - 4chan-style reply previews under every post + Report / Block controls
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArqFeedScreen(
  state: ArqGlobalUiState,
  searchFilters: ArqSearchFilters,
  searchResults: List<ArqPost>,
  currentUserId: String,
  isSubmittingPost: Boolean,
  listState: LazyListState = rememberLazyListState(),
  barsVisible: Boolean = true,
  onBarsVisibilityChange: (Boolean) -> Unit = {},
  onRefreshFeed: () -> Unit = {},
  onSelectSort: (ArqFeedSort) -> Unit,
  onRefreshRandom: () -> Unit,
  onLoadMore: () -> Unit,
  onUpdateSearchFilters: ((ArqSearchFilters) -> ArqSearchFilters) -> Unit,
  onOpenNewPost: () -> Unit,
  onQuickInlineReply: (parentPost: ArqPost, replyTo: ArqPost?, text: String, media: List<ArqMediaItem>) -> Unit,
  onOpenThread: (postId: String) -> Unit,
  onToggleReaction: (ArqPost) -> Unit,
  onToggleBookmark: (ArqPost) -> Unit,
  onToggleSubscribe: (targetUid: String, targetName: String, currentlySubscribed: Boolean) -> Unit,
  onQuotePost: (ArqPost) -> Unit,
  onRepost: (ArqPost) -> Unit,
  onReportPost: (ArqPost) -> Unit,
  onReportUser: (authorUid: String, authorName: String) -> Unit = { _, _ -> },
  onBlockAuthor: (authorUid: String, authorName: String) -> Unit = { _, _ -> },
  onMessageAuthor: (authorUid: String, authorName: String) -> Unit,
  onEditPost: (ArqPost) -> Unit,
  onDeletePost: (ArqPost) -> Unit,
  onAuthorClick: (authorUid: String) -> Unit,
  onImageClick: (post: ArqPost, imageIndex: Int) -> Unit,
  onEnableNotifications: () -> Unit,
  onOpenNotifications: () -> Unit = {},
  onOpenMessages: () -> Unit = {},
  onAuthorWatched: (authorUid: String, seconds: Long) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showSearchPanel by remember { mutableStateOf(false) }
  var searchActive by remember { mutableStateOf(false) }
  var searchVisibleLimit by remember { mutableIntStateOf(30) }
  var notifGranted by remember { mutableStateOf(BeryNotificationHelper.canPostNotifications(context)) }

  LaunchedEffect(searchFilters.query, searchFilters.type, searchFilters.field, searchFilters.order, searchFilters.hasMediaOnly, searchActive) {
    searchVisibleLimit = 30
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      notifGranted = granted
      if (granted) onEnableNotifications()
    }

  val showScrollTop by remember {
    derivedStateOf { listState.firstVisibleItemIndex >= 4 }
  }

  LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
    if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24) {
      onBarsVisibilityChange(true)
    }
  }

  LaunchedEffect(listState.firstVisibleItemIndex, state.feedPosts) {
    val idx = (listState.firstVisibleItemIndex - 2).coerceAtLeast(0)
    val visibleAuthor = state.feedPosts.getOrNull(idx)?.authorUid ?: return@LaunchedEffect
    kotlinx.coroutines.delay(4_000L)
    onAuthorWatched(visibleAuthor, 4L)
  }

  val nestedScrollConnection = remember {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < -10f && listState.firstVisibleItemIndex >= 1) {
          onBarsVisibilityChange(false)
        } else if (available.y > 10f) {
          onBarsVisibilityChange(true)
        }
        return Offset.Zero
      }
    }
  }

  val pagedSearchResults = remember(searchResults, searchVisibleLimit) {
    searchResults.take(searchVisibleLimit)
  }
  val activePosts = if (searchActive) pagedSearchResults else state.feedPosts

  Box(modifier = modifier.fillMaxSize().background(VoidBlack).nestedScroll(nestedScrollConnection)) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.TopCenter)) {
      // 1. Scroll-aware top brand header
      AnimatedVisibility(
        visible = barsVisible || showSearchPanel,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
      ) {
        ArqovenBrandHeader(
          compact = true,
          trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onOpenMessages,
                modifier = Modifier.testTag("feed_messages_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.Chat,
                  contentDescription = "الرسائل",
                  tint = ArqAzureLight,
                  modifier = Modifier.size(20.dp),
                )
              }
              IconButton(
                onClick = {
                  if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                  onOpenNotifications()
                },
                modifier = Modifier.testTag("feed_notifications_button"),
              ) {
                if (state.unreadNotificationsCount > 0) {
                  BadgedBox(
                    badge = {
                      Badge(containerColor = Color(0xFFE11D48), contentColor = Color.White) {
                        Text(
                          if (state.unreadNotificationsCount > 9) "9+"
                          else "${state.unreadNotificationsCount}",
                        )
                      }
                    },
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Notifications,
                      contentDescription = "الإشعارات",
                      tint = ArqAzureLight,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                } else {
                  Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "الإشعارات",
                    tint = ArqAzureLight,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              IconButton(
                onClick = onRefreshFeed,
                modifier = Modifier.testTag("feed_refresh_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Refresh,
                  contentDescription = "تحديث المنشورات",
                  tint = ArqAzureLight,
                  modifier = Modifier.size(20.dp),
                )
              }
              IconButton(
                onClick = { showSearchPanel = !showSearchPanel },
                modifier = Modifier.testTag("toggle_search_button"),
              ) {
                Icon(
                  imageVector = if (showSearchPanel) Icons.Filled.Close else Icons.Outlined.Search,
                  contentDescription = "بحث متقدم",
                  tint = if (showSearchPanel || searchActive) ArqAzureLight else TextPrimary,
                  modifier = Modifier.size(21.dp),
                )
              }
            }
          },
        )
      }

      if (isSubmittingPost) {
        LinearProgressIndicator(
          color = ArqAmber,
          trackColor = ObsidianSurface,
          modifier = Modifier.fillMaxWidth().height(2.dp),
        )
      }

      PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefreshFeed,
        modifier = Modifier.weight(1f).fillMaxWidth(),
      ) {
        LazyColumn(
          state = listState,
          contentPadding = PaddingValues(bottom = 96.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          // 2. Expandable Advanced Search Panel
          item(key = "search_panel") {
            androidx.compose.animation.AnimatedVisibility(visible = showSearchPanel) {
              Column(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .background(CharcoalElevated, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedTextField(
                  value = searchFilters.query,
                  onValueChange = { q ->
                    onUpdateSearchFilters { it.copy(query = q) }
                    searchActive = q.isNotBlank() || searchFilters.hasMediaOnly
                  },
                  placeholder = { Text("ابحث في المنشورات أو الردود أو الأسماء...", color = TextMuted, fontSize = 13.sp) },
                  leadingIcon = { Icon(Icons.Outlined.Search, null, tint = TextMuted) },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = ArqAmber,
                      unfocusedBorderColor = HairlineBorder,
                      focusedTextColor = TextPrimary,
                      unfocusedTextColor = TextPrimary,
                      focusedContainerColor = ObsidianSurface,
                      unfocusedContainerColor = ObsidianSurface,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("search_query_input"),
                )

                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  ArqSearchType.entries.forEach { t ->
                    val selected = searchFilters.type == t
                    NativeFilterChip(
                      label = t.label,
                      selected = selected,
                      onClick = { onUpdateSearchFilters { it.copy(type = t) } },
                    )
                  }
                  NativeFilterChip(
                    label = "وسائط فقط",
                    selected = searchFilters.hasMediaOnly,
                    onClick = {
                      val next = !searchFilters.hasMediaOnly
                      onUpdateSearchFilters { it.copy(hasMediaOnly = next) }
                      searchActive = next || searchFilters.query.isNotBlank()
                    },
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  ArqSearchField.entries.forEach { f ->
                    NativeFilterChip(
                      label = f.label,
                      selected = searchFilters.field == f,
                      onClick = { onUpdateSearchFilters { it.copy(field = f) } },
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArqSearchOrder.entries.forEach { o ->
                      NativeFilterChip(
                        label = o.label,
                        selected = searchFilters.order == o,
                        onClick = { onUpdateSearchFilters { it.copy(order = o) } },
                      )
                    }
                  }
                  TextButton(
                    onClick = {
                      onUpdateSearchFilters { ArqSearchFilters() }
                      searchActive = false
                      showSearchPanel = false
                    },
                  ) {
                    Text("مسح", color = ArqAzureLight, fontSize = 12.5.sp)
                  }
                }
              }
            }
          }

          // 3. No feed mode bar on default feed — always hybrid random algorithm.
          //    Show a minimal back pill only when the user explicitly opened Saved Posts from Profile.
          if (state.feedSort == ArqFeedSort.SAVED) {
            item(key = "saved_only_banner") {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = ArqAmberContainer,
                  shape = RoundedCornerShape(20.dp),
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clickable {
                        searchActive = false
                        onSelectSort(ArqFeedSort.RANKED)
                        onRefreshRandom()
                      }
                      .testTag("saved_back_to_feed_pill"),
                ) {
                  Text(
                    text = "المحفوظات • اضغط للعودة للخلاصة العشوائية",
                    color = ArqAzureLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }

          // 4. Feed Content or Loading Skeleton
          when {
            state.isLoading -> {
              item(key = "loading_skeleton") {
                BeryFeedSkeletonLoader(count = 3)
              }
            }
            activePosts.isEmpty() -> {
              item(key = "empty_state") {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text =
                      when {
                        searchActive -> "لا توجد نتائج مطابقة للبحث"
                        state.feedSort == ArqFeedSort.SAVED -> "لم تحفظ أي منشورات بعد"
                        else -> "لا توجد منشورات في هذا القسم حالياً"
                      },
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                  )
                  Text(
                    text =
                      if (state.feedSort == ArqFeedSort.SAVED) "اضغط على أيقونة الحفظ أسفل أي منشور لإضافته هنا."
                      else "ابدأ بمشاركة فكرة أو صورة جديدة عبر زر الإضافة.",
                    color = TextMuted,
                    fontSize = 13.sp,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Button(
                    onClick = {
                      if (searchActive || state.feedSort == ArqFeedSort.SAVED) {
                        searchActive = false
                        onSelectSort(ArqFeedSort.RANKED)
                      } else {
                        onOpenNewPost()
                      }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Text(
                      text = if (searchActive || state.feedSort == ArqFeedSort.SAVED) "العودة للرئيسية" else "منشور جديد",
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
            else -> {
              itemsIndexed(
                items = activePosts,
                key = { _, post -> post.id },
              ) { index, post ->
                ArqPostCard(
                  post = post,
                  currentUserId = currentUserId,
                  readingScale = state.readingScale,
                  onOpenThread = onOpenThread,
                  onToggleReaction = onToggleReaction,
                  onToggleBookmark = onToggleBookmark,
                  onToggleSubscribe = onToggleSubscribe,
                  onQuotePost = onQuotePost,
                  onRepost = onRepost,
                  onReportPost = onReportPost,
                  onReportUser = onReportUser,
                  onMessageAuthor = onMessageAuthor,
                  onBlockAuthor = onBlockAuthor,
                  onEditPost = onEditPost,
                  onDeletePost = onDeletePost,
                  onAuthorClick = onAuthorClick,
                  onImageClick = onImageClick,
                  onQuickInlineReply = onQuickInlineReply,
                  showReplyPreviews = true,
                )

                if (state.adsEnabled && (index + 1) % 6 == 0) {
                  BeryAdBanner()
                }
              }

              if (!searchActive && state.hasMorePosts) {
                item(key = "load_more_footer") {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    OutlinedButton(
                      onClick = onLoadMore,
                      shape = RoundedCornerShape(14.dp),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = ArqAzureLight),
                      modifier = Modifier.testTag("load_more_posts_button"),
                    ) {
                      if (isSubmittingPost) {
                        CircularProgressIndicator(color = ArqAzureLight, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                      }
                      Text(
                        text = "تحميل المزيد (${state.visibleCount} من ${state.totalFeedCount})",
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              } else if (searchActive && searchResults.size > activePosts.size) {
                item(key = "load_more_search_footer") {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    OutlinedButton(
                      onClick = { searchVisibleLimit += 30 },
                      shape = RoundedCornerShape(14.dp),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = ArqAzureLight),
                      modifier = Modifier.testTag("load_more_search_button"),
                    ) {
                      Text(
                        text = "عرض المزيد (${activePosts.size} من ${searchResults.size})",
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Native Compose Floating Action Button for New Post
    FloatingActionButton(
      onClick = onOpenNewPost,
      containerColor = ArqAmber,
      contentColor = Color.White,
      shape = RoundedCornerShape(16.dp),
      elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
      modifier =
        Modifier
          .align(Alignment.BottomStart)
          .padding(16.dp)
          .testTag("fab_new_post"),
    ) {
      Icon(imageVector = Icons.Filled.Add, contentDescription = "منشور جديد", modifier = Modifier.size(26.dp))
    }

    // Scroll-to-top native button (appears after scrolling down)
    AnimatedVisibility(
      visible = showScrollTop,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    ) {
      SmallFloatingActionButton(
        onClick = {
          onBarsVisibilityChange(true)
          scope.launch { listState.animateScrollToItem(0) }
        },
        containerColor = SlateHighlight,
        contentColor = ArqAzureLight,
        shape = CircleShape,
        modifier = Modifier.testTag("scroll_top_button"),
      ) {
        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "العودة للأعلى")
      }
    }
  }
}

@Composable
private fun NativeFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    color = if (selected) ArqAmberContainer else ObsidianSurface,
    shape = RoundedCornerShape(10.dp),
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      color = if (selected) ArqAzureLight else TextSecondary,
      fontSize = 12.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }
}
