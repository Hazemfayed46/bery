package com.example.arqoven.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.ArqNotificationDoc
import com.example.arqoven.data.ArqPost
import com.example.arqoven.ui.components.ArqMediaGrid
import com.example.arqoven.ui.components.BeryExpandableText
import com.example.arqoven.util.ArqTextUtils
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun ArqNotificationsScreen(
  notifications: List<ArqNotificationDoc>,
  allPostsRaw: List<ArqPost> = emptyList(),
  quickDeckEnabled: Boolean,
  onOpenNotification: (ArqNotificationDoc) -> Unit,
  onMarkAllRead: () -> Unit,
  onToggleQuickDeck: () -> Unit,
  onOpenBubbleSettings: () -> Unit,
  onRefreshFeed: () -> Unit = {},
  onOpenMessages: () -> Unit = {},
  isGuest: Boolean = false,
  onRequestSignIn: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val hasUnread = notifications.any { !it.isReadFlag }
  var visibleLimit by remember { mutableIntStateOf(30) }
  val visibleNotifications = remember(notifications, visibleLimit) { notifications.take(visibleLimit) }

  Box(modifier = modifier.fillMaxSize().background(VoidBlack)) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.TopCenter)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("إشعارات المؤيَّدين", style = MaterialTheme.typography.headlineSmall, color = ArqAmber)
          Text("تصلك فقط من الحسابات التي أيّدتها", color = TextMuted, fontSize = 11.5.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onRefreshFeed, modifier = Modifier.testTag("notif_refresh_button")) {
            Icon(Icons.Outlined.Refresh, contentDescription = "تحديث المنشورات", tint = ArqAzureLight)
          }
          IconButton(onClick = onOpenMessages, modifier = Modifier.testTag("notif_chat_button")) {
            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "مراسلة الأصدقاء", tint = ArqAzureLight)
          }
          if (hasUnread) {
            TextButton(onClick = onMarkAllRead, modifier = Modifier.testTag("mark_all_read_button")) {
              Icon(Icons.Outlined.DoneAll, null, tint = ArqAmber, modifier = Modifier.size(16.dp))
              Text(" الكل مقروء", color = ArqAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      // Quick Action Shortcuts inside Notifications tab
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = if (quickDeckEnabled) ArqAmberContainer else ObsidianSurface,
          shape = RoundedCornerShape(6.dp),
          border = BorderStroke(1.dp, if (quickDeckEnabled) ArqAmber else HairlineBorder),
          modifier = Modifier.weight(1f).clickable(onClick = onToggleQuickDeck).testTag("notif_deck_shortcut"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.NotificationsActive, null, tint = ArqAmber, modifier = Modifier.size(18.dp))
            Text(
              text = if (quickDeckEnabled) "المتصفح مفعّل ✓" else "متصفح الإشعارات والدردشة",
              color = ArqAmber,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          color = ObsidianSurface,
          shape = RoundedCornerShape(6.dp),
          border = BorderStroke(1.dp, HairlineBorder),
          modifier = Modifier.weight(1f).clickable(onClick = onOpenBubbleSettings).testTag("notif_bubble_shortcut"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.BubbleChart, null, tint = ArqAzureLight, modifier = Modifier.size(18.dp))
            Text("الدائرة العائمة", color = ArqAzureLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      if (notifications.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Outlined.NotificationsNone, null, tint = TextMuted, modifier = Modifier.size(52.dp))
            Text(
              text = if (isGuest) "الدائرة ومتصفح الإشعارات متاحان لك" else "لا توجد إشعارات من المؤيَّدين حالياً",
              color = TextSecondary,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text =
                if (isGuest) {
                  "يمكنك تشغيل الدائرة العائمة ومتصفح الإشعارات من الأزرار أعلاه، وسجّل الدخول لتصلك تنبيهات المؤيَّدين المباشرة."
                } else {
                  "اضغط على «تأييد» عند أي كاتب لتصلك إشعارات منشوراته ووسائطه وردوده فقط."
                },
              color = TextMuted,
              fontSize = 12.sp,
            )
            if (isGuest) {
              Button(
                onClick = onRequestSignIn,
                colors = ButtonDefaults.buttonColors(containerColor = ArqAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(top = 6.dp).testTag("notif_guest_sign_in_button"),
              ) {
                Text("تسجيل الدخول لتفعيل التنبيهات المباشرة", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxSize().testTag("notifications_list"),
        ) {
          items(visibleNotifications, key = { it.id }) { notif ->
            val linkedPost = remember(notif.postId, notif.replyId, allPostsRaw) {
              allPostsRaw.firstOrNull { it.id == (notif.replyId ?: notif.postId) }
                ?: allPostsRaw.firstOrNull { it.id == notif.postId }
            }
            val (icon, tint, container, verb) =
              when (notif.type) {
                "reaction" -> Quad(Icons.Outlined.LocalFireDepartment, FlameOrange, FlameOrange.copy(alpha = 0.14f), "أشعل منشورك")
                "quote" -> Quad(Icons.Outlined.FormatQuote, ArqAmber, ArqAmberContainer, "اقتبس منشورك")
                "reply_to_reply" -> Quad(Icons.AutoMirrored.Outlined.Reply, ArqAzureLight, ArqAzureContainer, "رد على تعليقك")
                else -> Quad(Icons.AutoMirrored.Outlined.Reply, ArqAzureLight, ArqAzureContainer, "رد على منشورك")
              }
            Surface(
              color = if (notif.isReadFlag) ObsidianSurface else ArqAmberContainer.copy(alpha = 0.45f),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (notif.isReadFlag) HairlineBorder else ArqAmber.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().clickable { onOpenNotification(notif) }.testTag("notification_item_${notif.id}"),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  verticalAlignment = Alignment.Top,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Surface(color = container, shape = CircleShape, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp)) }
                  }
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(notif.fromName, color = GreentextLime, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                      Text(verb, color = TextSecondary, fontSize = 11.sp)
                    }
                    if (notif.content.isNotBlank()) {
                      BeryExpandableText(
                        text = notif.content,
                        style = TextStyle(color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp),
                        collapsedMaxLines = 2,
                      )
                    }
                    Text(ArqTextUtils.formatRelativeTimeArabic(notif.createdAt?.time ?: 0L), color = TextMuted, fontSize = 10.sp)
                  }
                  if (!notif.isReadFlag) {
                    Box(modifier = Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(ArqAmber))
                  }
                }
                if (linkedPost != null && linkedPost.media.isNotEmpty()) {
                  ArqMediaGrid(
                    mediaItems = linkedPost.media.take(1),
                    compact = true,
                    onImageClick = { onOpenNotification(notif) },
                  )
                }
              }
            }
          }
          if (notifications.size > visibleNotifications.size) {
            item(key = "notif_load_more") {
              Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                OutlinedButton(
                  onClick = { visibleLimit += 30 },
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = ArqAzureLight),
                  modifier = Modifier.testTag("notif_load_more_button"),
                ) {
                  Text("عرض المزيد (${visibleNotifications.size} من ${notifications.size})", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    }
  }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
