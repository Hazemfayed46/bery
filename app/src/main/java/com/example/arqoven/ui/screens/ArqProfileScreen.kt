package com.example.arqoven.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.ARQ_COUNTRY_OPTIONS
import com.example.arqoven.data.ArqPost
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.overlay.BeryFloatingBubbleService
import com.example.arqoven.ui.ArqGlobalUiState
import com.example.arqoven.ui.components.ArqAvatarImage
import com.example.arqoven.ui.components.ArqPostCard
import com.example.arqoven.ui.components.ArqovenCompanyBadge
import com.example.arqoven.ui.components.BeryAdBanner
import com.example.arqoven.util.ArqMediaHelper
import com.example.arqoven.util.ArqRanking
import com.example.arqoven.util.ArqTextUtils
import com.example.arqoven.util.BeryShareLinks
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FireCoral
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.launch

@Composable
fun ArqProfileScreen(
  state: ArqGlobalUiState,
  currentUserId: String,
  userEmail: String?,
  onUpdateAvatar: (String) -> Unit,
  onChangeName: (String, () -> Unit) -> Unit,
  onUpdateMyCountry: (String) -> Unit = {},
  onSelectPageSize: (Int) -> Unit,
  onOpenSavedPosts: () -> Unit,
  onToggleFollowPush: (Boolean) -> Unit,
  onToggleQuickDeck: (Boolean) -> Unit,
  onToggleFloatingBubble: (Boolean) -> Unit,
  onWatchPromo: () -> Unit = {},
  onOpenPrivacyPolicy: () -> Unit,
  onToggleSubscribe: (targetUid: String, targetName: String, currentlySubscribed: Boolean) -> Unit,
  onMessageAuthor: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onUnblockUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onAuthorClick: (String) -> Unit,
  onOpenThread: (String) -> Unit = {},
  onToggleReaction: (ArqPost) -> Unit = {},
  onToggleBookmark: (ArqPost) -> Unit = {},
  onQuotePost: (ArqPost) -> Unit = {},
  onRepost: (ArqPost) -> Unit = {},
  onEditPost: (ArqPost) -> Unit = {},
  onDeletePost: (ArqPost) -> Unit = {},
  onImageClick: (ArqPost, Int) -> Unit = { _, _ -> },
  onSignOut: () -> Unit,
  isGuest: Boolean = false,
  onRequestSignIn: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val profile = state.myProfile
  var showRenameDialog by remember { mutableStateOf(false) }
  var showOverlayExplainDialog by remember { mutableStateOf(false) }
  var renameInput by remember { mutableStateOf("") }
  var userSearchQuery by remember { mutableStateOf("") }
  var userSearchLimit by remember { mutableIntStateOf(30) }
  var myPostsLimit by remember { mutableIntStateOf(30) }
  var subsLimit by remember { mutableIntStateOf(30) }
  var bubbleActive by remember { mutableStateOf(BeryFloatingBubbleService.isRunning) }

  LaunchedEffect(userSearchQuery) {
    userSearchLimit = 30
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) onToggleQuickDeck(true)
    }

  val avatarPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val encoded = ArqMediaHelper.encodeCompressedImageDataUrl(context, uri, maxDimension = 320, targetMaxChars = 90_000)
          if (encoded != null) onUpdateAvatar(encoded)
        }
      }
    }

  val daysLeft = remember(profile?.lastNameChangeMillis) {
    ArqTextUtils.daysLeftForRename(profile?.lastNameChangeMillis ?: 0L)
  }

  val subIds = remember(state.subscriptions) {
    state.subscriptions.map { it.targetUid }.toSet()
  }

  val allMatchedUsers = remember(state.allProfiles, userSearchQuery, currentUserId) {
    val normQ = ArqRanking.normalizeForSearch(userSearchQuery)
    val candidates = state.allProfiles.filter { it.userId != currentUserId }
    if (normQ.isBlank()) candidates
    else candidates.filter {
      ArqRanking.normalizeForSearch(it.displayName).contains(normQ) ||
        it.country?.lowercase()?.contains(normQ) == true
    }
  }
  val matchedUsers = remember(allMatchedUsers, userSearchLimit) {
    allMatchedUsers.take(userSearchLimit)
  }

  val myPosts = remember(state.allPostsRaw, currentUserId) {
    state.allPostsRaw
      .filter { it.authorUid == currentUserId && it.parentId == null }
      .sortedByDescending { it.createdAtMillis }
  }
  val displayedMyPosts = remember(myPosts, myPostsLimit) {
    myPosts.take(myPostsLimit)
  }
  val displayedSubs = remember(state.subscriptions, subsLimit) {
    state.subscriptions.take(subsLimit)
  }

  val shareProfileLink: (String, String) -> Unit = { uid, name ->
    val targetProfile = state.allProfiles.firstOrNull { it.userId == uid }
    val targetPosts =
      state.allPostsRaw
        .filter { it.authorUid == uid && it.parentId == null }
        .sortedByDescending { it.createdAtMillis }
    val webLink =
      BeryShareLinks.buildProfileShareUrl(
        userId = uid,
        fullName = name,
        username = null,
        postsCount = maxOf(targetProfile?.postsCount ?: 0, targetPosts.size),
        repliesCount = targetProfile?.repliesCount ?: 0,
        totalReactions = targetProfile?.totalReactions ?: 0,
        country = targetProfile?.country,
        recentPosts = targetPosts,
      )
    val appLink = "bery://profile/$uid"
    val shareText = "شاهد ملف $name على Bery (للمشاهدة فقط عبر vayval.xo.je):\n$webLink\n($appLink)"
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة الملف الشخصي")) }
  }

  Box(modifier = modifier.fillMaxSize().background(VoidBlack)) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Account Hero
      item(key = "profile_hero") {
        Surface(color = CharcoalElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
              Box(contentAlignment = Alignment.BottomEnd) {
                ArqAvatarImage(
                  avatarSource = profile?.avatarData,
                  displayName = profile?.displayName ?: "عضو",
                  size = 66.dp,
                )
                Surface(
                  color = ArqAmber,
                  shape = RoundedCornerShape(10.dp),
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clickable {
                        if (isGuest) onRequestSignIn()
                        else avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                      }
                      .testTag("change_avatar_button"),
                ) {
                  Icon(
                    Icons.Outlined.CameraAlt,
                    contentDescription = "تغيير الصورة",
                    tint = Color.White,
                    modifier = Modifier.padding(5.dp).size(15.dp),
                  )
                }
              }

              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = if (isGuest) "زائر في bery" else (profile?.displayName ?: "عضو bery"),
                  style = MaterialTheme.typography.titleLarge,
                  color = GreentextLime,
                  fontWeight = FontWeight.Bold,
                )
                if (isGuest) {
                  Text(
                    text = "سجّل الدخول للنشر والتأييد والمراسلة وتخصيص حسابك",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                  )
                } else if (!userEmail.isNullOrBlank()) {
                  Text(userEmail, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
              }

              IconButton(
                onClick = {
                  shareProfileLink(currentUserId, profile?.displayName ?: "حسابي في bery")
                },
                modifier = Modifier.testTag("share_my_profile_button"),
              ) {
                Icon(Icons.Outlined.Share, contentDescription = "مشاركة رابط ملفي الشخصي", tint = ArqAzureLight)
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ProfileStat("منشورات", "${maxOf(profile?.postsCount ?: 0, myPosts.size)}", Modifier.weight(1f))
              ProfileStat("ردود", "${profile?.repliesCount ?: 0}", Modifier.weight(1f))
              ProfileStat("إشعالات", "${profile?.totalReactions ?: 0}", Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  if (isGuest) {
                    onRequestSignIn()
                  } else {
                    renameInput = profile?.displayName.orEmpty()
                    showRenameDialog = true
                  }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("open_rename_dialog_button"),
              ) {
                Icon(Icons.Outlined.Edit, null, tint = ArqAzureLight, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  if (isGuest) "تسجيل الدخول" else if (daysLeft > 0) "بعد $daysLeft يوم" else "تغيير الاسم",
                  color = TextPrimary,
                  fontSize = 12.sp,
                )
              }
              OutlinedButton(
                onClick = onOpenSavedPosts,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("open_saved_posts_button"),
              ) {
                Icon(Icons.Outlined.BookmarkBorder, null, tint = ArqAzureLight, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("المحفوظات (${state.bookmarkedIds.size})", color = TextPrimary, fontSize = 12.sp)
              }
            }

            OutlinedButton(
              onClick = {
                shareProfileLink(currentUserId, profile?.displayName ?: "حسابي في bery")
              },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth().height(46.dp).testTag("share_my_profile_wide_button"),
            ) {
              Icon(Icons.Outlined.Share, null, tint = ArqAzureLight, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("مشاركة رابط ملفي الشخصي مع الأصدقاء", color = ArqAzureLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      // Discover & Search Users + Endorse + Chat + Share Profile Link
      item(key = "user_directory_search") {
        Surface(color = CharcoalElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Outlined.Search, null, tint = ArqAzureLight, modifier = Modifier.size(20.dp))
              Text("البحث عن مستخدمين وتأييدهم", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            OutlinedTextField(
              value = userSearchQuery,
              onValueChange = { userSearchQuery = it },
              placeholder = { Text("ابحث بالاسم أو رمز البلد (مثل EG, US, JP)...", color = TextMuted, fontSize = 12.5.sp) },
              leadingIcon = { Icon(Icons.Outlined.Search, null, tint = TextMuted) },
              trailingIcon = {
                if (userSearchQuery.isNotEmpty()) {
                  IconButton(onClick = { userSearchQuery = "" }) {
                    Icon(Icons.Outlined.Close, contentDescription = "مسح البحث", tint = TextMuted)
                  }
                }
              },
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
              modifier = Modifier.fillMaxWidth().testTag("profile_user_search_input"),
            )

            if (matchedUsers.isEmpty()) {
              Text(
                text = "لا يوجد مستخدمون مطابقون للبحث حالياً",
                color = TextMuted,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(vertical = 6.dp),
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                matchedUsers.forEach { user ->
                  val isSub = user.userId in subIds
                  Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .clickable { onAuthorClick(user.userId) }
                        .testTag("user_search_card_${user.userId}"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      ArqAvatarImage(avatarSource = user.avatarData, displayName = user.displayName, size = 38.dp)
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                          Text(
                            text = user.displayName,
                            color = GreentextLime,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                          )
                          if (!user.country.isNullOrBlank()) {
                            Surface(color = CharcoalElevated, shape = RoundedCornerShape(4.dp)) {
                              Text(
                                text = user.country.uppercase(),
                                color = ArqAzureLight,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                              )
                            }
                          }
                        }
                        Text(
                          text = "${user.postsCount} منشور • ${user.totalReactions} إشعال",
                          color = TextMuted,
                          fontSize = 11.sp,
                        )
                      }

                      Surface(
                        color = if (isSub) ArqAmberContainer else CharcoalElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isSub) ArqAmber else ArqAzureLight.copy(alpha = 0.45f)),
                        modifier =
                          Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onToggleSubscribe(user.userId, user.displayName, isSub) }
                            .testTag("search_endorse_${user.userId}"),
                      ) {
                        Text(
                          text = if (isSub) "مؤيَّد ✓" else "تأييد",
                          color = if (isSub) ArqAzureLight else TextPrimary,
                          fontSize = 11.sp,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                      }

                      IconButton(
                        onClick = { onMessageAuthor(user.userId, user.displayName) },
                        modifier = Modifier.testTag("search_chat_${user.userId}"),
                      ) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "مراسلة", tint = ArqAzureLight, modifier = Modifier.size(19.dp))
                      }

                      IconButton(
                        onClick = { shareProfileLink(user.userId, user.displayName) },
                        modifier = Modifier.testTag("search_share_${user.userId}"),
                      ) {
                        Icon(Icons.Outlined.Share, contentDescription = "مشاركة الملف", tint = TextSecondary, modifier = Modifier.size(18.dp))
                      }
                    }
                  }
                }
                if (allMatchedUsers.size > matchedUsers.size) {
                  OutlinedButton(
                    onClick = { userSearchLimit += 30 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("user_search_load_more"),
                  ) {
                    Text(
                      text = "عرض المزيد (${matchedUsers.size} من ${allMatchedUsers.size})",
                      color = ArqAzureLight,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // My Published Posts Section
      item(key = "my_posts_header") {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "منشوراتي (${myPosts.size})",
            color = ArqAzureLight,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
          )
        }
      }

      if (myPosts.isEmpty()) {
        item(key = "my_posts_empty") {
          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "لم تنشر أي منشورات بعد. ستظهر هنا كل منشوراتك لتتمكن من متابعتها أو تعديلها أو مشاركتها.",
              color = TextMuted,
              fontSize = 12.5.sp,
              lineHeight = 19.sp,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(displayedMyPosts, key = { "my_post_${it.id}" }) { post ->
          Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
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
              onEditPost = onEditPost,
              onDeletePost = onDeletePost,
              onAuthorClick = onAuthorClick,
              onImageClick = onImageClick,
              showReplyPreviews = true,
            )
          }
        }
        if (myPosts.size > displayedMyPosts.size) {
          item(key = "my_posts_load_more") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              OutlinedButton(
                onClick = { myPostsLimit += 30 },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("my_posts_load_more"),
              ) {
                Text(
                  text = "عرض المزيد من منشوراتي (${displayedMyPosts.size} من ${myPosts.size})",
                  color = ArqAzureLight,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      // Account Country Selector (Global Community)
      item(key = "my_country_card") {
        val countryList = remember { ARQ_COUNTRY_OPTIONS.filter { it.code != "ALL" } }
        val activeCode = profile?.country?.uppercase().orEmpty()
        Surface(color = CharcoalElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Outlined.Public, null, tint = ArqAzureLight, modifier = Modifier.size(20.dp))
              Text("بلد منشوراتك وحسابك", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
              text = "تظهر منشوراتك الجديدة تلقائياً في خلاصة هذا البلد مع خوارزميات الترتيب العالمية.",
              color = TextMuted,
              fontSize = 12.sp,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              countryList.forEach { opt ->
                val selected = activeCode.equals(opt.code, ignoreCase = true)
                Surface(
                  color = if (selected) ArqAmber else ObsidianSurface,
                  shape = RoundedCornerShape(12.dp),
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clickable { onUpdateMyCountry(opt.code) }
                      .testTag("my_country_${opt.code}"),
                ) {
                  Text(
                    text = opt.nameAr,
                    color = if (selected) Color.White else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Display & Batch Size Settings (20 / 30 / 50)
      item(key = "display_settings") {
        Surface(color = CharcoalElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Outlined.Tune, null, tint = ArqAzureLight, modifier = Modifier.size(20.dp))
              Text("عدد المنشورات في كل دفعة", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
              text = "اختر عدداً مناسباً لضمان تصفح سريع وخفيف على جهازك:",
              color = TextMuted,
              fontSize = 12.sp,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(30, 60, 90).forEach { sz ->
                val selected = state.pageSize == sz
                Surface(
                  color = if (selected) ArqAmber else ObsidianSurface,
                  shape = RoundedCornerShape(12.dp),
                  modifier =
                    Modifier
                      .weight(1f)
                      .minimumInteractiveComponentSize()
                      .clickable { onSelectPageSize(sz) }
                      .testTag("page_size_$sz"),
                ) {
                  Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                      text = "$sz منشوراً",
                      color = if (selected) Color.White else TextSecondary,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 13.sp,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Phone Notifications & Quick Deck Controls
      item(key = "notif_settings_card") {
        Surface(color = CharcoalElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Outlined.NotificationsActive, null, tint = ArqAzureLight, modifier = Modifier.size(20.dp))
              Text("إشعارات الهاتف والتفاعل السريع", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            SettingToggleRow(
              title = "تنبيهات المؤيَّدين فقط",
              subtitle = "لا تصلك الإشعارات إلا من الأشخاص الذين أيّدتهم مع عرض الوسائط والرد السريع",
              checked = state.followPushEnabled,
              onCheckedChange = onToggleFollowPush,
              testTag = "toggle_follow_push",
            )

            SettingToggleRow(
              title = "لوحة المنشورات داخل الإشعارات",
              subtitle = "تصفح التالي والسابق والتعليق والنشر السريع من شريط الإشعارات",
              checked = state.quickDeckNotifEnabled,
              onCheckedChange = { enable ->
                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                  !BeryNotificationHelper.canPostNotifications(context)
                ) {
                  notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onToggleQuickDeck(enable)
                }
              },
              testTag = "toggle_quick_deck",
            )
          }
        }
      }

      // Floating Overlay Bubble Control
      item(key = "floating_bubble_card") {
        Surface(color = CharcoalElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Outlined.BubbleChart, null, tint = ArqAzureLight, modifier = Modifier.size(20.dp))
              Text("الدائرة العائمة فوق التطبيقات", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
              text = "اسحب يميناً أو يساراً داخل الدائرة لتقليب المنشورات وعرض الوسائط والتفاعل أثناء فتح أي تطبيق آخر.",
              color = TextMuted,
              fontSize = 12.sp,
              lineHeight = 18.sp,
            )
            SettingToggleRow(
              title = if (bubbleActive || state.floatingBubbleEnabled) "الدائرة العائمة مفعلة" else "تفعيل الدائرة العائمة",
              subtitle = "اختياري ويتطلب إذن الظهور فوق التطبيقات الأخرى",
              checked = bubbleActive,
              onCheckedChange = { wantEnable ->
                if (wantEnable) {
                  if (Settings.canDrawOverlays(context)) {
                    val started = BeryFloatingBubbleService.start(context)
                    bubbleActive = started
                    onToggleFloatingBubble(started)
                  } else {
                    showOverlayExplainDialog = true
                  }
                } else {
                  BeryFloatingBubbleService.stop(context)
                  bubbleActive = false
                  onToggleFloatingBubble(false)
                }
              },
              testTag = "toggle_floating_bubble",
            )
          }
        }
      }

      // Endorsed (المؤيدون) list
      if (state.subscriptions.isNotEmpty()) {
        item(key = "subs_title") {
          Text("المؤيَّدون (${state.subscriptions.size})", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        items(displayedSubs, key = { it.targetUid }) { sub ->
          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().clickable { onAuthorClick(sub.targetUid) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(sub.targetName, color = GreentextLime, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onMessageAuthor(sub.targetUid, sub.targetName) }) {
                  Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "مراسلة", tint = ArqAzureLight, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onToggleSubscribe(sub.targetUid, sub.targetName, true) }) {
                  Icon(Icons.Outlined.PersonRemove, contentDescription = "إلغاء التأييد", tint = TextMuted, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
        if (state.subscriptions.size > displayedSubs.size) {
          item(key = "subs_load_more") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              OutlinedButton(
                onClick = { subsLimit += 30 },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("subs_load_more"),
              ) {
                Text(
                  text = "عرض المزيد (${displayedSubs.size} من ${state.subscriptions.size})",
                  color = ArqAzureLight,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      // Blocked users list
      if (state.blockedUserIds.isNotEmpty()) {
        item(key = "blocked_title") {
          Text("المحظورون (${state.blockedUserIds.size})", color = FireCoral, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        items(state.blockedUserIds.toList(), key = { "blk_$it" }) { blockedUid ->
          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Block, contentDescription = null, tint = FireCoral, modifier = Modifier.size(16.dp))
                Text("عضو محظور (${blockedUid.take(6)})", color = TextSecondary, fontSize = 13.sp)
              }
              TextButton(onClick = { onUnblockUser(blockedUid, "العضو") }) {
                Text("إلغاء الحظر", color = ArqAzureLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Promo Video (replaces Onboarding) & Privacy Policy
      item(key = "support_links") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().clickable { onWatchPromo() }.testTag("watch_promo_video_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, tint = ArqAmber, modifier = Modifier.size(22.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("الفيديو الإعلاني للتطبيق (10 ثوانٍ)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("شاهد الإعلان المتحرك أو شاركه مع أصدقائك", color = TextMuted, fontSize = 11.5.sp)
              }
            }
          }

          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().clickable { onOpenPrivacyPolicy() }.testTag("open_privacy_policy_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Outlined.Policy, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(20.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("سياسة الخصوصية والأمان", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("البيانات المستخدمة والصلاحيات وحقوق المستخدم", color = TextMuted, fontSize = 11.5.sp)
              }
            }
          }
        }
      }

      // Google AdMob banner at bottom of settings
      if (state.adsEnabled) {
        item(key = "profile_ad_banner") {
          BeryAdBanner()
        }
      }

      // Sign in (Guest) or Sign out (Authenticated)
      item(key = "sign_out_item") {
        if (isGuest) {
          Button(
            onClick = onRequestSignIn,
            colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("profile_guest_sign_in_button"),
          ) {
            Text("تسجيل الدخول أو إنشاء حساب", fontWeight = FontWeight.Bold, fontSize = 15.sp)
          }
        } else {
          Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed.copy(alpha = 0.14f), contentColor = DangerRed),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("عرض رمز نقل الجهاز", fontWeight = FontWeight.Bold)
          }
        }
      }

      item(key = "arqoven_brand_footer") {
        Box(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 18.dp),
          contentAlignment = Alignment.Center,
        ) {
          ArqovenCompanyBadge(compact = true)
        }
      }
    }
  }

  // Rename Dialog
  if (showRenameDialog) {
    AlertDialog(
      onDismissRequest = { showRenameDialog = false },
      containerColor = ObsidianSurface,
      title = { Text("تغيير اسم العرض", color = ArqAzureLight) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text =
              if (daysLeft > 0) "متبقي $daysLeft يوم قبل السماح بتغيير الاسم مجدداً."
              else "اختر اسماً فريداً (يُسمح بالتغيير كل 30 يوماً).",
            color = if (daysLeft > 0) FireCoral else TextSecondary,
            fontSize = 13.sp,
          )
          if (daysLeft == 0) {
            OutlinedTextField(
              value = renameInput,
              onValueChange = { if (it.length <= 30) renameInput = it },
              singleLine = true,
              label = { Text("الاسم الجديد") },
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = ArqAmber,
                  unfocusedBorderColor = HairlineBorder,
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("rename_input"),
            )
          }
        }
      },
      confirmButton = {
        if (daysLeft == 0) {
          Button(
            onClick = {
              val clean = renameInput.trim()
              if (clean.length >= 2) onChangeName(clean) { showRenameDialog = false }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
          ) {
            Text("حفظ", fontWeight = FontWeight.Bold)
          }
        } else {
          TextButton(onClick = { showRenameDialog = false }) { Text("حسناً", color = ArqAzureLight) }
        }
      },
      dismissButton = {
        if (daysLeft == 0) {
          TextButton(onClick = { showRenameDialog = false }) { Text("إلغاء", color = TextSecondary) }
        }
      },
    )
  }

  // Overlay Permission Disclosure Dialog
  if (showOverlayExplainDialog) {
    AlertDialog(
      onDismissRequest = { showOverlayExplainDialog = false },
      containerColor = ObsidianSurface,
      title = { Text("تفعيل إذن الدائرة العائمة", color = ArqAzureLight) },
      text = {
        Text(
          "يتطلب عرض الدائرة العائمة فوق التطبيقات الأخرى تفعيل إذن «الظهور فوق التطبيقات الأخرى» من إعدادات النظام. لن تُستخدم الصلاحية إلا عند تشغيلك للدائرة يدوياً.",
          color = TextSecondary,
          fontSize = 13.sp,
          lineHeight = 20.sp,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showOverlayExplainDialog = false
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            runCatching { context.startActivity(intent) }
          },
          colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
        ) {
          Text("فتح الإعدادات", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showOverlayExplainDialog = false }) { Text("إلغاء", color = TextSecondary) }
      },
    )
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
      Text(subtitle, color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = ArqAmber,
          uncheckedThumbColor = TextSecondary,
          uncheckedTrackColor = ObsidianSurface,
        ),
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(modifier = modifier, color = ObsidianSurface, shape = RoundedCornerShape(10.dp)) {
    Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(value, color = ArqAzureLight, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
      Text(label, color = TextSecondary, fontSize = 11.sp)
    }
  }
}
