package com.example.arqoven.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.PublicProfileDoc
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
 * Clean native author profile sheet:
 * - No country flag or country label
 * - No fire icon next to username
 * - Follow/Unfollow + Direct Message action
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArqUserStatsSheet(
  profile: PublicProfileDoc,
  isSelf: Boolean,
  isSubscribed: Boolean,
  onToggleSubscribe: () -> Unit,
  onMessageAuthor: () -> Unit,
  onBlockAuthor: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val isSeed = profile.userId.startsWith("seed_")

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ArqAvatarImage(
        avatarSource = profile.avatarData,
        displayName = profile.displayName,
        size = 72.dp,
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
        if (!profile.renamedFrom.isNullOrBlank()) {
          Text(
            text = "الاسم السابق: ${profile.renamedFrom}",
            color = TextMuted,
            fontSize = 12.sp,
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

      if (!isSelf && !isSeed) {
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
              text = if (isSubscribed) "إلغاء التأييد" else "تأييد (مؤيِّد)",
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
            Text("مراسلة", color = ArqAzureLight, fontWeight = FontWeight.Bold)
          }
        }

        if (onBlockAuthor != null) {
          androidx.compose.material3.TextButton(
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
      }

      Spacer(Modifier.height(14.dp))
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
