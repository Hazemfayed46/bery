package com.example.arqoven.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.ARQ_COUNTRY_OPTIONS
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.PublicProfileDoc
import com.example.arqoven.util.ArqTextUtils
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireCoral
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Author profile sheet:
 * - Works for ALL users (including starter authors & regular members)
 * - Endorse (مؤيد), Direct Message (مراسلة), Share Profile Link, Block, and Author Posts list
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArqUserStatsSheet(
  profile: PublicProfileDoc,
  isSelf: Boolean,
  isSubscribed: Boolean,
  userPosts: List<ArqPost> = emptyList(),
  onToggleSubscribe: () -> Unit,
  onMessageAuthor: () -> Unit,
  onBlockAuthor: (() -> Unit)? = null,
  onOpenPost: (String) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val countryLabel =
    profile.country?.let { code ->
      ARQ_COUNTRY_OPTIONS.firstOrNull { it.code.equals(code, ignoreCase = true) }?.nameAr ?: code
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ArqAvatarImage(
        avatarSource = profile.avatarData,
        displayName = profile.displayName,
        size = 70.dp,
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = profile.displayName,
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        if (!countryLabel.isNullOrBlank()) {
          Text(
            text = countryLabel,
            color = ArqAzureLight,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
        if (!profile.renamedFrom.isNullOrBlank()) {
          Text(
            text = "الاسم السابق: ${profile.renamedFrom}",
            color = TextMuted,
            fontSize = 11.5.sp,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatPill(
          label = "المنشورات",
          value = "${profile.postsCount}",
          accent = ArqAzureLight,
          modifier = Modifier.weight(1f),
        )
        StatPill(
          label = "الردود",
          value = "${profile.repliesCount}",
          accent = ArqAmber,
          modifier = Modifier.weight(1f),
        )
        StatPill(
          label = "الإشعال",
          value = "${profile.totalReactions}",
          accent = FlameOrange,
          modifier = Modifier.weight(1f),
        )
      }

      if (!isSelf) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onToggleSubscribe,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isSubscribed) CharcoalElevated else ArqAmber,
                contentColor = Color.White,
              ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("stats_follow_button"),
          ) {
            Icon(
              imageVector =
                if (isSubscribed) Icons.Outlined.PersonRemove else Icons.Outlined.PersonAdd,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isSubscribed) "مؤيَّد ✓" else "تأييد",
              fontWeight = FontWeight.Bold,
            )
          }

          OutlinedButton(
            onClick = {
              onDismiss()
              onMessageAuthor()
            },
            border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("stats_message_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Chat,
              contentDescription = null,
              tint = ArqAzureLight,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("مراسلة الكاتب", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
      }

      // Share Profile Link Button (read-only view via vayval.xo.je)
      OutlinedButton(
        onClick = {
          val link = com.example.arqoven.util.BeryShareLinks.buildProfileShareUrl(profile, userPosts)
          val shareText = "شاهد ملف ${profile.displayName} على Bery (مشاهدة فقط):\n$link"
          val intent =
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, shareText)
            }
          runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة الملف الشخصي")) }
        },
        border = BorderStroke(1.dp, HairlineBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stats_share_profile_button"),
      ) {
        Icon(Icons.Outlined.Share, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text("مشاركة رابط الملف عبر vayval.xo.je", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
      }

      if (userPosts.isNotEmpty()) {
        var postsLimit by remember(profile.userId) { mutableIntStateOf(30) }
        val visibleUserPosts = remember(userPosts, postsLimit) { userPosts.take(postsLimit) }
        Text(
          text = "منشورات ${profile.displayName} (${userPosts.size})",
          color = ArqAzureLight,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          modifier = Modifier.align(Alignment.Start),
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(visibleUserPosts, key = { it.id }) { p ->
            Surface(
              color = CharcoalElevated,
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable {
                    onDismiss()
                    onOpenPost(p.parentId ?: p.id)
                  },
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (p.subject.isNotBlank()) {
                  Text(p.subject, color = ArqAmber, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (p.content.isNotBlank()) {
                  BeryExpandableText(
                    text = p.content,
                    style = TextStyle(color = TextSecondary, fontSize = 12.sp, lineHeight = 18.sp),
                    collapsedMaxLines = 2,
                  )
                }
                if (p.media.isNotEmpty()) {
                  ArqMediaGrid(
                    mediaItems = p.media,
                    compact = true,
                    onImageClick = {
                      onDismiss()
                      onOpenPost(p.parentId ?: p.id)
                    },
                  )
                }
                Text(
                  text = "${ArqTextUtils.formatRelativeTimeArabic(p.createdAtMillis)} • ${p.reactionsCount} إشعال • ${p.repliesCount} رد",
                  color = TextMuted,
                  fontSize = 10.5.sp,
                )
              }
            }
          }
          if (userPosts.size > visibleUserPosts.size) {
            item(key = "stats_posts_load_more") {
              OutlinedButton(
                onClick = { postsLimit += 30 },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("stats_posts_load_more"),
              ) {
                Text("عرض المزيد (${visibleUserPosts.size} من ${userPosts.size})", color = ArqAzureLight, fontSize = 12.sp)
              }
            }
          }
        }
      }

      if (!isSelf && onBlockAuthor != null) {
        TextButton(
          onClick = {
            onDismiss()
            onBlockAuthor()
          },
          colors = ButtonDefaults.textButtonColors(contentColor = FireCoral),
          modifier = Modifier.testTag("stats_block_button"),
        ) {
          Icon(Icons.Outlined.Block, null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("حظر هذا المستخدم", fontSize = 12.5.sp)
        }
      }

      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun StatPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = CharcoalElevated,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, HairlineBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        color = accent,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
      )
      Text(
        text = label,
        color = TextSecondary,
        fontSize = 11.5.sp,
      )
    }
  }
}
