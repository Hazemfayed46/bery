package com.example.arqoven.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Policy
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.overlay.BeryFloatingBubbleService
import com.example.arqoven.ui.ArqGlobalUiState
import com.example.arqoven.ui.components.ArqAvatarImage
import com.example.arqoven.ui.components.BeryAdBanner
import com.example.arqoven.util.ArqMediaHelper
import com.example.arqoven.util.ArqTextUtils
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
  userEmail: String?,
  onUpdateAvatar: (String) -> Unit,
  onChangeName: (String, () -> Unit) -> Unit,
  onSelectPageSize: (Int) -> Unit,
  onOpenSavedPosts: () -> Unit,
  onToggleFollowPush: (Boolean) -> Unit,
  onToggleQuickDeck: (Boolean) -> Unit,
  onToggleFloatingBubble: (Boolean) -> Unit,
  onReplayOnboarding: () -> Unit,
  onWatchPromo: () -> Unit = {},
  onOpenPrivacyPolicy: () -> Unit,
  onToggleSubscribe: (targetUid: String, targetName: String, currentlySubscribed: Boolean) -> Unit,
  onUnblockUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
  onAuthorClick: (String) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val profile = state.myProfile
  var showRenameDialog by remember { mutableStateOf(false) }
  var showOverlayExplainDialog by remember { mutableStateOf(false) }
  var renameInput by remember { mutableStateOf("") }
  var bubbleActive by remember { mutableStateOf(BeryFloatingBubbleService.isRunning) }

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
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                  text = profile?.displayName ?: "جاري التحميل...",
                  style = MaterialTheme.typography.titleLarge,
                  color = GreentextLime,
                  fontWeight = FontWeight.Bold,
                )
                if (!userEmail.isNullOrBlank()) {
                  Text(userEmail, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ProfileStat("منشورات", "${profile?.postsCount ?: 0}", Modifier.weight(1f))
              ProfileStat("ردود", "${profile?.repliesCount ?: 0}", Modifier.weight(1f))
              ProfileStat("إشعالات", "${profile?.totalReactions ?: 0}", Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  renameInput = profile?.displayName.orEmpty()
                  showRenameDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("open_rename_dialog_button"),
              ) {
                Icon(Icons.Outlined.Edit, null, tint = ArqAzureLight, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  if (daysLeft > 0) "بعد $daysLeft يوم" else "تغيير الاسم",
                  color = TextPrimary,
                  fontSize = 12.5.sp,
                )
              }
              OutlinedButton(
                onClick = onOpenSavedPosts,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("open_saved_posts_button"),
              ) {
                Icon(Icons.Outlined.BookmarkBorder, null, tint = ArqAzureLight, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("المحفوظات (${state.bookmarkedIds.size})", color = TextPrimary, fontSize = 12.5.sp)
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
              listOf(20, 30, 50).forEach { sz ->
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
        items(state.subscriptions, key = { it.targetUid }) { sub ->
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
              IconButton(onClick = { onToggleSubscribe(sub.targetUid, sub.targetName, true) }) {
                Icon(Icons.Outlined.PersonRemove, contentDescription = "إلغاء التأييد", tint = TextMuted, modifier = Modifier.size(18.dp))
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

      // Onboarding replay & Privacy Policy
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
                Text("الفيديو الإعلاني للتطبيق", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("شاهد أو سجّل الإعلان المتحرك وشاركه مع أصدقائك", color = TextMuted, fontSize = 11.5.sp)
              }
            }
          }

          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().clickable { onReplayOnboarding() }.testTag("replay_onboarding_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(20.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("جولة تعريفية بالتطبيق", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("إعادة عرض الشرح المبسط لمميزات bery", color = TextMuted, fontSize = 11.5.sp)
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

      // Sign out
      item(key = "sign_out_item") {
        Button(
          onClick = onSignOut,
          colors = ButtonDefaults.buttonColors(containerColor = DangerRed.copy(alpha = 0.14f), contentColor = DangerRed),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Outlined.Logout, null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("تسجيل الخروج", fontWeight = FontWeight.Bold)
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
